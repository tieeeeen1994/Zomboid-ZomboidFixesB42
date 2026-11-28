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
 * The main menu's ZOMBOID FIXES item (2026-11-29): runs <game>/ZomboidFixesB42/menu.lua (zfix.rt.MenuLua) at the end of
 * LuaManager.LoadDirBase(), the game's load of shared + client Lua at start-up (GameWindow), on a Lua reload (Core) and
 * when a game starts (IngameState). The file is in no Lua load list, so the multiplayer file check never sees it.
 */
public final class MainMenu {
   private static final ClassDesc RUNTIME = ClassDesc.ofInternalName("zfix/rt/MenuLua");

   public static final Patch PATCH = new Patch(
      "MainMenu",
      "zombie/Lua/LuaManager",
      "LoadDirBase", "()V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace LuaManager
      Set.of("da1496ecc910b30d"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof ReturnInstruction) {
               b.invokestatic(RUNTIME, "run", MethodTypeDesc.of(ConstantDescs.CD_void));
            }
            b.with(e);
         }
      });

   private MainMenu() {
   }
}
