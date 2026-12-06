package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.Label;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * A timed action whose arguments the server cannot rebuild hangs at 100% (42.22.2, traced 2026-10 / 2026-11-29).
 *
 * NetTimedAction.parse (server, a Request) rebuilds the action's arguments with PZNetKahluaTableImpl.load, and some of
 * its loaders throw instead of returning nil: loadComponent / loadResource on an entity net ID with no entity (a forge,
 * kiln or furnace whose ID moved), a vehicle part of a vehicle that is gone. The exception leaves parse, the server's
 * packet loop swallows it, and neither Accept nor Reject is sent: the client's bar sits at 100% with the queue behind
 * it waiting. The Lua fix StuckActions stops such an action on the client after a while.
 *
 * Fix: the load runs in zfix.rt.SafeArgs; if it throws, the error is logged, the action is left null and parse returns,
 * so processServer takes its existing reject path and answers the client at once. Server only, no new packet.
 */
public final class TimedActionReject {
   private static final ClassDesc TABLE = ClassDesc.ofInternalName("zombie/network/PZNetKahluaTableImpl");
   private static final ClassDesc READER = ClassDesc.ofInternalName("zombie/core/network/ByteBufferReader");
   private static final ClassDesc CONNECTION = ClassDesc.ofInternalName("zombie/network/IConnection");
   private static final ClassDesc ACTION = ClassDesc.ofInternalName("zombie/core/NetTimedAction");
   private static final ClassDesc KAHLUA_TABLE = ClassDesc.ofInternalName("se/krka/kahlua/vm/KahluaTable");
   private static final ClassDesc RUNTIME = ClassDesc.ofInternalName("zfix/rt/SafeArgs");

   public static final Patch PATCH = new Patch(
      "TimedActionReject",
      "zombie/core/NetTimedAction",
      "parse", "(Lzombie/core/network/ByteBufferReader;Lzombie/network/IConnection;)V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace NetTimedAction
      Set.of("9b0099c705ba2817", "9a1d210e475c5010"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof InvokeInstruction i && i.owner().asSymbol().equals(TABLE) && i.name().equalsString("load")) {
               Label loaded = b.newLabel();
               b.invokestatic(RUNTIME, "load", MethodTypeDesc.of(ConstantDescs.CD_boolean, TABLE, READER, CONNECTION))
                  .ifne(loaded)
                  .aload(0).aconst_null().putfield(ACTION, "action", KAHLUA_TABLE)
                  .return_()
                  .labelBinding(loaded);
               return;
            }
            b.with(e);
         }
      });

   private TimedActionReject() {
   }
}
