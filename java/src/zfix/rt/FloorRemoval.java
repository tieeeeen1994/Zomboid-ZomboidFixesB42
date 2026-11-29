package zfix.rt;

import zombie.core.network.ByteBufferReader;
import zombie.core.network.ByteBufferWriter;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoObject;
import zombie.iso.IsoWorld;
import zombie.iso.objects.IsoWorldInventoryObject;
import zombie.network.GameServer;

/**
 * patches.GhostFloorItems: the item ID a server adds behind a RemoveItemFromSquare packet, and how a client uses it.
 * A packet is filled and written (server), or parsed and processed (client), in one go on the main thread, so the ID
 * waits in a static beside the packet it belongs to.
 */
public final class FloorRemoval {
   /** Marks our trailing bytes: this byte, then the item ID (int). A game without the add-on never reads them. */
   private static final byte MARK = 0x5A;

   private static Object setPacket;
   private static int setId;
   private static Object parsedPacket;
   private static int parsedId;

   private FloorRemoval() {
   }

   /** RemoveItemFromSquarePacket.set (server): the object about to be removed. */
   public static void remember(Object packet, IsoObject obj) {
      setPacket = null;
      if (GameServer.server && obj instanceof IsoWorldInventoryObject worldItem && worldItem.getItem() != null) {
         setPacket = packet;
         setId = worldItem.getItem().getID();
      }
   }

   /** The end of RemoveItemFromSquarePacket.write: a floor item's ID behind the vanilla fields. */
   public static void writeId(Object packet, ByteBufferWriter b) {
      if (packet == setPacket && GameServer.server) {
         b.putByte(MARK);
         b.putInt(setId);
      }
   }

   /** The end of RemoveItemFromSquarePacket.parse (client): the ID, when the server sent one. */
   public static void readId(Object packet, ByteBufferReader b) {
      parsedPacket = null;
      if (b.remaining() == 5 && b.getByte() == MARK) {
         parsedPacket = packet;
         parsedId = b.getInt();
      }
   }

   /**
    * The start of RemoveItemFromSquarePacket.processClient: the index to remove. With an ID from the server it is where
    * this client has that item on the square, or -1 (remove nothing) when it does not have it there; without one, the
    * server's index as in vanilla.
    */
   public static short index(Object packet, int x, int y, int z, short index) {
      if (packet != parsedPacket) {
         return index;
      }
      parsedPacket = null;
      if (IsoWorld.instance.currentCell == null) {
         return index;
      }
      IsoGridSquare sq = IsoWorld.instance.currentCell.getGridSquare(x, y, z);
      if (sq == null) {
         // vanilla delays the packet; it is parsed again then
         return index;
      }
      for (int i = 0; i < sq.getObjects().size(); i++) {
         if (sq.getObjects().get(i) instanceof IsoWorldInventoryObject worldItem && worldItem.getItem() != null
            && worldItem.getItem().getID() == parsedId) {
            return (short) i;
         }
      }
      return -1;
   }
}
