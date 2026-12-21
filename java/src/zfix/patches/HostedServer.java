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
 * Hosted games (Host on the main menu) run the Java add-on on their server too.
 *
 * Host starts the server as a second Java process (42.22.2 CoopMaster.launchServer ~73): java.home's java with memory,
 * library and class path, user.dir / user.home, a few -D flags and the garbage collector, then zombie.network.GameServer
 * -coop ... -cachedir=<the client's>. No -javaagent is passed on, so every Java fix that works on the server side (fast
 * forward, consistent saves, timed action reject, the server profile...) never ran in a hosted game. Here the command
 * list goes through zfix.rt.HostAgent.withAgent right before `new ProcessBuilder(command)`, which puts this add-on's
 * -javaagent (as the client was started with it) after the java path. The server's agent reads the same java.ini and,
 * with the same -cachedir, the same Lua/ZomboidFixesB42_java.ini, so the main menu's switches apply to it. PZ
 * Optimization passes its own agent on just before this call (pzopt.CoopAgent in its CoopMaster); ours goes behind it
 * (zfix.rt.HostAgent.place says why).
 */
public final class HostedServer {
   private static final ClassDesc LIST = ClassDesc.of("java.util.List");
   private static final ClassDesc BUILDER = ClassDesc.of("java.lang.ProcessBuilder");

   public static final Patch PATCH = new Patch(
      "HostedServer",
      "zombie/network/CoopMaster",
      "launchServer", "(Ljava/lang/String;Ljava/lang/String;IZ)V",
      // 42.22.2 (3d39148846): the game's code, and PZ Optimization's CoopMaster (release 52286a9f, the same command
      // building).
      Set.of("49ada3f6d05c2b5d", "30f7fb1c54206d45"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof InvokeInstruction i && i.owner().asSymbol().equals(BUILDER) && i.name().equalsString("<init>")
               && i.typeSymbol().parameterCount() == 1 && i.typeSymbol().parameterType(0).equals(LIST)) {
               // stack: builder, builder, command
               b.invokestatic(ClassDesc.ofInternalName("zfix/rt/HostAgent"), "withAgent", MethodTypeDesc.of(LIST, LIST));
            }
            b.with(e);
         }
      });

   private HostedServer() {
   }
}
