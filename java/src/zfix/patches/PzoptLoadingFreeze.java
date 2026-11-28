package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.Label;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * PZ Optimization freezes the loading screen (pzopt built from revision 3d39148846, profiled 2026-11-28: ~24 s twice
 * while joining a server).
 *
 * Its luaZombieHz option runs pzopt.LuaZombie.frameStart at the start of every main thread step, and that reads the
 * OnZombieUpdate event under the monitor of LuaEventManager's event map (refresh -> LuaEventManager.pzoptEvent). While a
 * world loads, GameLoadingState's loader thread holds that monitor for as long as each Lua event it fires runs (the
 * game's triggerEvent synchronises on the map), so the main thread waits for the mods' load-time Lua and the loading
 * screen stops drawing and answering until it is done.
 *
 * Fix: frameStart returns at once while the loader thread is alive (GameLoadingState.loader, set when loading starts,
 * cleared in its exit). No zombie updates run then, so there is nothing for it to plan; the first frame in game does
 * the refresh. Only applies where PZ Optimization is installed; without it the class never loads.
 */
public final class PzoptLoadingFreeze {
   private static final ClassDesc LOADING = ClassDesc.ofInternalName("zombie/gameStates/GameLoadingState");
   private static final ClassDesc THREAD = ClassDesc.of("java.lang.Thread");

   public static final Patch PATCH = new Patch(
      "PzoptLoadingFreeze",
      "pzopt/LuaZombie",
      "frameStart", "()V",
      // PZ Optimization for 42.22.2 (3d39148846): upstream release 52286a9f (2026-11-28) and earlier builds since 20f89d32
      Set.of("621d596348157ddf"),
      new CodeTransform() {
         @Override
         public void atStart(CodeBuilder b) {
            Label go = b.newLabel();
            b.getstatic(LOADING, "loader", THREAD).ifnull(go)
               .getstatic(LOADING, "loader", THREAD).invokevirtual(THREAD, "isAlive", MethodTypeDesc.of(ConstantDescs.CD_boolean)).ifeq(go)
               .return_()
               .labelBinding(go);
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            b.with(e);
         }
      });

   private PzoptLoadingFreeze() {
   }
}
