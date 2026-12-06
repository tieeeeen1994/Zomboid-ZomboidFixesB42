package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.util.Set;
import zfix.Patch;

/**
 * The hidden Ctrl shortcuts of a -debug multiplayer client (42.22.2, traced 2026-11-10; moved here from the PZ
 * Optimization fork's NetworkPlayerAI override on 2026-11-29).
 *
 * NetworkPlayerAI.update runs checkDebugInput every update on a client launched with -debug. While the left Ctrl key is
 * held it acts on six keys that are in no key binding and no Lua, with no role check on the client: A sends `animal add`
 * for an Angus bull in front of the player (a real server animal), D sets the player's health to 0, R sends `vehicle
 * repair` for the near vehicle, S resets the network AI state, V sends `/addvehicle Base.SportsCar`, Z `/createhorde2` for
 * one zombie. Ctrl+A is also the inventory's Select All, so an admin who keeps -debug for the Lua console spawned a bull
 * every time they selected all their items (reported 2026-11-10).
 *
 * Fix: checkDebugInput returns at once. The Lua console, the debug menu and everything else -debug gives stay. Client
 * only; a server never runs it.
 */
public final class NoDebugShortcuts {
   public static final Patch PATCH = new Patch(
      "NoDebugShortcuts",
      "zombie/characters/NetworkPlayerAI",
      "checkDebugInput", "()V",
      // 42.22.2 (3d39148846), the game's code (upstream PZ Optimization does not replace NetworkPlayerAI)
      Set.of("a36a4bf917069cb4", "4f16aa2834b50355"),
      new CodeTransform() {
         @Override
         public void atStart(CodeBuilder b) {
            b.return_();
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            // the game's body is dropped
         }
      });

   private NoDebugShortcuts() {
   }
}
