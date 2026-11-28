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
 * Item transfers ignore fast forward on a server (42.22.2, traced 2026-10 / 2026-11-29).
 *
 * An item transaction's length is Transaction.getDuration (real milliseconds: 120 per weight unit and so on), set as
 * endTime = start + duration when the server opens it; the game speed is not in it, so at 40x looting a crate takes as
 * long as at 1x. The Lua fix (ZomboidFixesB42_Transfer.lua, server FastForwardTransfer.lua) sends each batch as its own
 * server-timed command instead while fast forward runs.
 *
 * Fix: on a server, every value getDuration returns is divided by the game speed (zfix.rt.TransferTime.scale), so a
 * transaction opened during fast forward is that much shorter, and the server's Accept tells the client the shorter
 * length. The server announces this to clients in the fast forward state (javaTransfers), and their Lua then lets
 * vanilla transactions through and stretches the bar back to vanilla's length at the running speed. A batch already
 * running when the speed changes keeps its length, as with the Lua path. Server only; a client without the Java
 * add-on still gets vanilla packets.
 */
public final class FastForwardTransfers {
   private static final ClassDesc RUNTIME = ClassDesc.ofInternalName("zfix/rt/TransferTime");

   public static final Patch PATCH = new Patch(
      "FastForwardTransfers",
      "zombie/core/Transaction",
      "getDuration", "()F",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace Transaction
      Set.of("92714b2f5ab595a3"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof ReturnInstruction) {
               b.invokestatic(RUNTIME, "scale", MethodTypeDesc.of(ConstantDescs.CD_float, ConstantDescs.CD_float));
            }
            b.with(e);
         }
      });

   private FastForwardTransfers() {
   }
}
