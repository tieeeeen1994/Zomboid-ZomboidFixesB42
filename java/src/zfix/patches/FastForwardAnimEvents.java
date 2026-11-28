package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * Timed actions driven by animation events ignore fast forward on a server (42.22.2, traced 2026-10 / 2026-11-29).
 *
 * A server runs no animations, so an action's serverStart asks AnimEventEmulator to fire its events: emulateAnimEvent
 * every periodMs (milking a litre per "update", reading a page, drinking, filling fluids, chopping, reloading) or
 * emulateAnimEventOnce after delayMs (a magazine's loadFinished, a rack). AnimEventEmulator.update times them in real
 * milliseconds (GameTime.getServerTimeMills) and fires each at most once per server update, so at 40x a cow is still
 * milked a litre per 0.8 s and a book read under fast forward ends with pages unread. The Lua fix FastForwardAnimEvents
 * fires the missing events itself from OnTick.
 *
 * Fix: update's whole body is zfix.rt.AnimEvents.update(this.events): the same events on a clock that follows the game
 * speed (exactly vanilla at 1x). Server only (clients have no emulator). Mid-action speed changes are followed from the
 * next update.
 */
public final class FastForwardAnimEvents {
   private static final ClassDesc EMULATOR = ClassDesc.ofInternalName("zombie/network/server/AnimEventEmulator");
   private static final ClassDesc LIST = ClassDesc.of("java.util.ArrayList");
   private static final ClassDesc RUNTIME = ClassDesc.ofInternalName("zfix/rt/AnimEvents");

   public static final Patch PATCH = new Patch(
      "FastForwardAnimEvents",
      "zombie/network/server/AnimEventEmulator",
      "update", "()V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace AnimEventEmulator
      Set.of("42b46758e50102da"),
      new CodeTransform() {
         @Override
         public void atStart(CodeBuilder b) {
            b.aload(0).getfield(EMULATOR, "events", LIST)
               .invokestatic(RUNTIME, "update", MethodTypeDesc.of(ConstantDescs.CD_void, LIST))
               .return_();
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            // the game's body is dropped: AnimEvents.update does all of it
         }
      });

   private FastForwardAnimEvents() {
   }
}
