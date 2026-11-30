package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.instruction.ReturnInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * Instant item transfers wait for the server's next frame (42.22.2, traced 2026-11-30).
 *
 * Since 42.22 Transaction.getDuration is 0 for a player with the Fast Timed Actions cheat (isTimedActionInstant). But
 * ItemTransactionPacket.processServer (run as the packet arrives, every ~5 ms) only accepts: setTimeData (endTime =
 * now + 0), TransactionManager.add, Accept to the client. The move and its Done happen in TransactionManager.update,
 * which only IngameState.updateManagers calls, once per server frame (10 a second on a dedicated server). The client
 * opens the next batch only after the Done (ISInventoryTransferAction:perform; a grab with duration 0 never gets a
 * maxTime either and also waits for Done), so every batch, one item unless they weigh 0.1 or less, paid a round trip
 * plus 0-100 ms. The Lua fix FastTransfers moves the batch in OnClientCommand, which runs as the packet arrives.
 *
 * Fix: processServer ends with TransactionManager.update(), so a transaction already due (duration 0) moves and sends
 * its Done right behind its Accept (same ordered channel, reliability 3). Others due by now move a little earlier than
 * the next frame would have; nothing else changes. Server only, no new packet: clients with or without the add-on get
 * vanilla's packets. The server announces it in the fast forward state (javaInstantTransfers) so clients' Lua
 * FastTransfers steps aside.
 */
public final class InstantTransfers {
   private static final ClassDesc MANAGER = ClassDesc.ofInternalName("zombie/core/TransactionManager");

   public static final Patch PATCH = new Patch(
      "InstantTransfers",
      "zombie/network/packets/ItemTransactionPacket",
      "processServer", "(Lzombie/network/PacketTypes$PacketType;Lzombie/core/raknet/UdpConnection;)V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace ItemTransactionPacket
      Set.of("7c2ead4bfb0965b2"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof ReturnInstruction) {
               b.invokestatic(MANAGER, "update", MethodTypeDesc.of(ConstantDescs.CD_void));
            }
            b.with(e);
         }
      });

   private InstantTransfers() {
   }
}
