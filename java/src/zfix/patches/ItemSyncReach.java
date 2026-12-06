package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * Any client can change any item the server has loaded (42.22.2, traced 2026-11-29).
 *
 * SyncItemFieldsPacket (client to server, capability LoginOnServer only) names an item by ContainerID + item ID, and
 * the server applies what the client says to it: condition, head condition, times repaired, name, read and written
 * pages, clothing holes, patches, blood and dirt, the whole mod data (wiped and replaced), and already while parsing,
 * the item's fluid contents and a map's markings. isConsistent only asks that the container and the item exist. The
 * player's own inventory is addressed by the sender's connection (ConnectionPlayer), so other players' inventories
 * cannot be named, but every world container can, anywhere a chunk is loaded: furniture by square and index, vehicle
 * parts by vehicle ID, floor items and corpses. A modified client can break the tools, empty the bottles and wipe the
 * mod data in someone else's base from the other side of the map.
 *
 * The values themselves cannot be checked: vanilla's own client code changes them and syncs (weapon wear from combat,
 * the fluid transfer window, writing a journal, renaming), and so do mods.
 *
 * Fix (server): right after the ContainerID is parsed, zfix.rt.ItemSyncGuard.check allows the packet only for an item
 * the sender carries or one in a world container within 10 tiles of the sender's character (roles with Edit Item:
 * anywhere, the admin item editor uses this packet). A refused packet is dropped the way the game drops one whose
 * container it cannot find. Server only; clients need nothing and legitimate play never syncs an item out of reach.
 */
public final class ItemSyncReach {
   private static final ClassDesc PACKET = ClassDesc.ofInternalName("zombie/network/packets/SyncItemFieldsPacket");
   private static final ClassDesc CONTAINER_ID = ClassDesc.ofInternalName("zombie/network/fields/ContainerID");
   private static final ClassDesc CONNECTION = ClassDesc.ofInternalName("zombie/network/IConnection");
   private static final ClassDesc RUNTIME = ClassDesc.ofInternalName("zfix/rt/ItemSyncGuard");

   public static final Patch PATCH = new Patch(
      "ItemSyncReach",
      "zombie/network/packets/SyncItemFieldsPacket",
      "parse", "(Lzombie/core/network/ByteBufferReader;Lzombie/network/IConnection;)V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace this packet
      Set.of("e34d03248a466c85", "395b7ca06ffa17ad"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            b.with(e);
            if (e instanceof InvokeInstruction i && i.owner().asSymbol().equals(CONTAINER_ID) && i.name().equalsString("parse")) {
               b.aload(0).getfield(PACKET, "containerId", CONTAINER_ID).aload(2)
                  .invokestatic(RUNTIME, "check", MethodTypeDesc.of(ConstantDescs.CD_void, CONTAINER_ID, CONNECTION));
            }
         }
      });

   private ItemSyncReach() {
   }
}
