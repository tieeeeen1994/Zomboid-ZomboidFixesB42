package zfix.rt;

import java.util.LinkedHashMap;
import java.util.Map;
import zombie.inventory.InventoryItem;
import zombie.inventory.ItemContainer;
import zombie.iso.IsoObject;
import zombie.network.GameServer;
import zombie.vehicles.BaseVehicle;

/**
 * patches.BagContentsSync: GameServer's five container sends, for a bag in a car or in furniture.
 *
 * GameServer.sendAddItem(s)ToContainer / sendRemoveItem(s)FromContainer / sendReplaceItemInContainer pick who gets the
 * packet from the container itself: its character's player, else the players near its parent, else near the bag's world
 * item. A bag lying in a vehicle part has none of the three, so every change the server makes in it reaches nobody; a
 * bag deeper in a car, or in a crate, also has an address no client can resolve (ContainerID). Same rules as the Lua fix
 * BagContentsSync, which wraps the Lua globals of the same name and so misses Java's own calls:
 *
 *   route  a bag directly in a vehicle part: its container gets the vehicle as parent for the call (enter), and its own
 *          parent back afterwards (exit, also on an exception); the packet then goes to the players near the car with
 *          vanilla's own address.
 *   resend a bag no client can address: the call runs as vanilla, then the outermost bag is sent again whole
 *          (sendReplaceItemInContainer, the client swaps its copy by ID), once per server update however many changes.
 */
public final class BagSends {
   private static final int MAX_DEPTH = 10;
   private static final Object NONE = new Object();

   private record Route(IsoObject oldParent) {
   }

   private record Resend(ItemContainer container, InventoryItem bag) {
   }

   private static final Map<Integer, Resend> PENDING = new LinkedHashMap<>();

   private BagSends() {
   }

   /** Before a send: returns what exit needs (NONE: vanilla as it is). */
   public static Object enter(ItemContainer container) {
      if (!GameServer.server || container == null) {
         return NONE;
      }
      InventoryItem holder = container.getContainingItem();
      if (holder == null || holder.getWorldItem() != null || container.getCharacter() != null) {
         return NONE;
      }
      ItemContainer outer = holder.getContainer();
      if (outer == null) {
         return NONE;
      }
      if (outer.getContainingItem() == null) {
         IsoObject parent = outer.getParent();
         if (parent == null) {
            return NONE;
         }
         if (parent instanceof BaseVehicle vehicle) {
            Route route = new Route(container.getParent());
            container.setParent(vehicle);
            return route;
         }
         return new Resend(outer, holder);
      }
      // deeper: climb to the bag that lies in a world or vehicle container
      InventoryItem bag = outer.getContainingItem();
      for (int i = 0; i < MAX_DEPTH && bag != null; i++) {
         if (bag.getWorldItem() != null) {
            return NONE;
         }
         ItemContainer around = bag.getContainer();
         if (around == null) {
            return NONE;
         }
         InventoryItem up = around.getContainingItem();
         if (up == null) {
            return around.getParent() == null ? NONE : new Resend(around, bag);
         }
         bag = up;
      }
      return NONE;
   }

   /** After a send (or when it threw): the parent back, or the outermost bag queued for its resend. */
   public static void exit(ItemContainer container, Object token) {
      if (token instanceof Route route) {
         container.setParent(route.oldParent());
      } else if (token instanceof Resend resend) {
         PENDING.put(resend.bag().getID(), resend);
      }
   }

   /** Once per server update (ServerMap.preupdate): each queued bag sent again whole. */
   public static void flush() {
      if (PENDING.isEmpty()) {
         return;
      }
      Resend[] due = PENDING.values().toArray(new Resend[0]);
      PENDING.clear();
      for (Resend r : due) {
         // gone since (moved, picked up): the move sent it the normal way
         if (r.container().containsID(r.bag().getID())) {
            GameServer.sendReplaceItemInContainer(r.container(), r.bag(), r.bag());
         }
      }
   }
}
