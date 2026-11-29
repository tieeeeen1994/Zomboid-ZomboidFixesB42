package zfix.rt;

import zombie.characters.Capability;
import zombie.characters.IsoPlayer;
import zombie.inventory.ItemContainer;
import zombie.iso.IsoGridSquare;
import zombie.network.GameServer;
import zombie.network.IConnection;
import zombie.network.fields.ContainerID;

/** patches.ItemSyncReach: which items a client's SyncItemFields packet may change on the server. */
public final class ItemSyncGuard {
   /** Tiles (each axis) between one of the sender's characters and the container. The loot window reaches 1. */
   private static final float REACH = 10.0F;
   private static long lastLogMs;

   private ItemSyncGuard() {
   }

   /**
    * Right after the packet's ContainerID is parsed (server). Allowed: a sender whose role may edit items, a container
    * in the inventory of one of the sender's own characters, or one in the world (furniture, a vehicle, the floor, a
    * corpse, bags in those) within REACH of one. Anything else: the ContainerID is emptied, so the rest of the parse
    * touches no item (it loads the fluid contents and map markings straight into the item) and the game drops the
    * packet as not consistent, as it does for a container it cannot find.
    */
   public static void check(ContainerID id, IConnection connection) {
      if (!GameServer.server || connection == null) {
         return;
      }
      ItemContainer container = id.getContainer();
      if (container == null) {
         return;
      }
      if (connection.getRole() != null && connection.getRole().hasCapability(Capability.EditItem)) {
         return;
      }
      boolean carried = container.getCharacter() != null;
      IsoGridSquare square = carried ? null : container.getSquare();
      float x = square != null ? square.getX() : id.x;
      float y = square != null ? square.getY() : id.y;
      for (int i = 0; i < 4; i++) {
         IsoPlayer player = connection.getPlayerAt(i);
         if (player == null) {
            continue;
         }
         if (container.isInCharacterInventory(player)) {
            return;
         }
         if (!carried && Math.abs(player.getX() - x) <= REACH && Math.abs(player.getY() - y) <= REACH) {
            return;
         }
      }
      id.copy(new ContainerID());
      long now = System.currentTimeMillis();
      if (now - lastLogMs > 5000L) {
         lastLogMs = now;
         System.out.println("[ZomboidFixesB42] ItemSyncReach: refused an item change from \"" + connection.getUserName() + "\" at "
            + (int) x + "," + (int) y + (carried ? " (someone else's inventory)" : " (out of reach)"));
      }
   }
}
