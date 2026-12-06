package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.instruction.ReturnInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import java.util.function.Consumer;
import zfix.Patch;

/**
 * Floor items removed by position instead of by ID (42.22.2; traced 2026-10 for the Lua Transfer Resync).
 *
 * When the server takes an item off the floor (a pick-up, a craft using it, rot, any GameServer.RemoveItemFromMap) it
 * sends RemoveItemFromSquare with the object's index in the server's object list of that square, and the client removes
 * whatever it has at that index (RemoveItemFromSquarePacket.processClient). A client whose list is in another order
 * (items that reached it in another order, a local copy added late such as a knocked-off hat) removes a different item:
 * the picked-up one stays on its floor as a ghost that can never be picked up, and a real item vanishes from its screen
 * until the chunk reloads.
 *
 * Fix, in the same packet: a server with this on writes the floor item's ID behind the vanilla fields (a marker byte and
 * an int); a game without the add-on never reads past the fields it knows, so it behaves as before. A client with this
 * on that finds the ID removes the object holding that item wherever it is in its own list, and removes nothing when it
 * does not have the item there (vanilla removed a bystander). Without an ID (a server without the add-on, or an object
 * that is not a floor item) the index is used as in vanilla. So it needs both sides to help and changes nothing with one.
 */
public final class GhostFloorItems {
   private static final String PACKET_NAME = "zombie/network/packets/RemoveItemFromSquarePacket";
   private static final ClassDesc PACKET = ClassDesc.ofInternalName(PACKET_NAME);
   private static final ClassDesc RUNTIME = ClassDesc.ofInternalName("zfix/rt/FloorRemoval");
   private static final ClassDesc ISO_OBJECT = ClassDesc.ofInternalName("zombie/iso/IsoObject");
   private static final ClassDesc WRITER = ClassDesc.ofInternalName("zombie/core/network/ByteBufferWriter");
   private static final ClassDesc READER = ClassDesc.ofInternalName("zombie/core/network/ByteBufferReader");

   private static Patch patch(String method, String desc, Set<String> fingerprints, Consumer<CodeBuilder> atStart, Consumer<CodeBuilder> beforeReturn) {
      return new Patch("GhostFloorItems", PACKET_NAME, method, desc, fingerprints, new CodeTransform() {
         @Override
         public void atStart(CodeBuilder b) {
            if (atStart != null) {
               atStart.accept(b);
            }
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (beforeReturn != null && e instanceof ReturnInstruction) {
               beforeReturn.accept(b);
            }
            b.with(e);
         }
      });
   }

   // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace this packet
   public static final Patch SET = patch("set", "(Lzombie/iso/IsoObject;)V", Set.of("38e6ce861f78f842"),
      b -> b.aload(0).aload(1).invokestatic(RUNTIME, "remember", MethodTypeDesc.of(ConstantDescs.CD_void, ConstantDescs.CD_Object, ISO_OBJECT)),
      null);

   public static final Patch WRITE = patch("write", "(Lzombie/core/network/ByteBufferWriter;)V", Set.of("a9f8c2baf5c01236"), null,
      b -> b.aload(0).aload(1).invokestatic(RUNTIME, "writeId", MethodTypeDesc.of(ConstantDescs.CD_void, ConstantDescs.CD_Object, WRITER)));

   public static final Patch PARSE = patch("parse", "(Lzombie/core/network/ByteBufferReader;Lzombie/network/IConnection;)V", Set.of("a61debf3a7f55851"), null,
      b -> b.aload(0).aload(1).invokestatic(RUNTIME, "readId", MethodTypeDesc.of(ConstantDescs.CD_void, ConstantDescs.CD_Object, READER)));

   public static final Patch PROCESS = patch("processClient", "(Lzombie/core/raknet/UdpConnection;)V", Set.of("5fcd06db5f55a8d2", "ede375c11a0c4b8f"),
      b -> b.aload(0).aload(0)
         .aload(0).getfield(PACKET, "x", ConstantDescs.CD_int)
         .aload(0).getfield(PACKET, "y", ConstantDescs.CD_int)
         .aload(0).getfield(PACKET, "z", ConstantDescs.CD_byte)
         .aload(0).getfield(PACKET, "index", ConstantDescs.CD_short)
         .invokestatic(RUNTIME, "index", MethodTypeDesc.of(ConstantDescs.CD_short, ConstantDescs.CD_Object, ConstantDescs.CD_int,
            ConstantDescs.CD_int, ConstantDescs.CD_int, ConstantDescs.CD_short))
         .putfield(PACKET, "index", ConstantDescs.CD_short),
      null);

   private GhostFloorItems() {
   }
}
