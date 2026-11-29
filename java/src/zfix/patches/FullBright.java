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
 * Full Bright with the game's own no-lighting mode (42.22.2, traced 2026-10 / 2026-11-29).
 *
 * The debug option FBORenderChunk.NoLighting draws every tile, object, item and character at full brightness (IsoObject
 * prepareToRender, IsoGridSquare, FBORenderCell, the model shaders: about twenty reads of
 * DebugOptions.instance.fboRenderChunk.nolighting.getValue()) and stops the per-chunk lighting updates. It is a
 * debug-only option: BooleanDebugOption.getValue answers the default (false) without the -debug launch option, so Lua
 * cannot use it, and the Lua Full Bright power lights rooms with a grid of invisible lamps instead (steps between
 * squares, a refresh every few seconds, nothing below ground outside rooms without extra work).
 *
 * Two patches. SWITCH: DebugOptions.setBoolean(name, value), which Lua can call, first hands its arguments to
 * zfix.rt.FullBright.set; the name "ZomboidFixesB42.FullBright" is no option, so a game without the add-on ignores the
 * call. VALUE: BooleanDebugOption.getValue answers true for the NoLighting option while that switch is on. The Lua
 * power flips the switch instead of placing lamps when the add-on's status file says this fix is on. Client only, the
 * player's own screen; nothing is sent.
 */
public final class FullBright {
   private static final ClassDesc RUNTIME = ClassDesc.ofInternalName("zfix/rt/FullBright");
   private static final ClassDesc OPTION = ClassDesc.ofInternalName("zombie/debug/BooleanDebugOption");

   public static final Patch SWITCH = new Patch(
      "FullBright",
      "zombie/debug/DebugOptions",
      "setBoolean", "(Ljava/lang/String;Z)V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace DebugOptions
      Set.of("dd62376aa2520115"),
      new CodeTransform() {
         @Override
         public void atStart(CodeBuilder b) {
            b.aload(1).iload(2).invokestatic(RUNTIME, "set", MethodTypeDesc.of(ConstantDescs.CD_void, ConstantDescs.CD_String, ConstantDescs.CD_boolean));
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            b.with(e);
         }
      });

   public static final Patch VALUE = new Patch(
      "FullBright",
      "zombie/debug/BooleanDebugOption",
      "getValue", "()Z",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace BooleanDebugOption
      Set.of("fe08057c13ee932f"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof ReturnInstruction) {
               // stack: result -> this, result (swap) -> value(this, result)
               b.aload(0).swap().invokestatic(RUNTIME, "value", MethodTypeDesc.of(ConstantDescs.CD_boolean, OPTION, ConstantDescs.CD_boolean));
            }
            b.with(e);
         }
      });

   private FullBright() {
   }
}
