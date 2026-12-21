package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.ReturnInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * For testing (server): a profile of the dedicated server's main loop in <Zomboid>/zfix-server-profile.out, the server's
 * counterpart of PZ Optimization's client profiler (which a server does not run). Changes nothing in the game.
 *
 * The loop (42.22.2 GameServer.main ~880-1233): every pass handles the queued packets (mainLoopDealWithNetData, one call
 * per packet, ~5 ms passes), and every 100 ms a frame: ServerMap.preupdate (chunks in, saves), IngameState.update (the
 * world: IsoWorld.update and every Lua OnTick), VehicleManager.serverUpdate, ServerMap.postupdate, each connection's
 * PlayerDownloadServer.update (chunks sent to players), ZipBackup.onPeriod, NetworkPlayerManager.update (stat syncs),
 * WorldMapVisitedServer.update last. Each of those methods is timed from entry to every return (zfix.rt.ServerProfile
 * enter / exit; an exception that escapes one is closed at the next frame or packet). Lua: Event.trigger calls each
 * handler through LuaCaller.protectedCallVoid; that call goes through ServerProfile.lua, timed per handler with its event,
 * file and line. A watchdog thread takes the main thread's stack when a frame or one packet runs past the spike limit.
 * Every patch only adds calls around the game's own code; the recorder does nothing unless GameServer.server.
 */
public final class ServerProfile {
   private static final ClassDesc RT = ClassDesc.ofInternalName("zfix/rt/ServerProfile");
   private static final MethodTypeDesc INT_VOID = MethodTypeDesc.of(ConstantDescs.CD_void, ConstantDescs.CD_int);
   private static final ClassDesc NET_DATA = ClassDesc.ofInternalName("zombie/network/ZomboidNetData");
   private static final ClassDesc CALLER = ClassDesc.ofInternalName("se/krka/kahlua/integration/LuaCaller");
   private static final ClassDesc THREAD = ClassDesc.ofInternalName("se/krka/kahlua/vm/KahluaThread");
   private static final ClassDesc EVENT = ClassDesc.ofInternalName("zombie/Lua/Event");

   /** enter(id) at the start, exit(id) before every return. */
   private static CodeTransform timed(int id) {
      return new CodeTransform() {
         @Override
         public void atStart(CodeBuilder b) {
            b.loadConstant(id);
            b.invokestatic(RT, "enter", INT_VOID);
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof ReturnInstruction) {
               b.loadConstant(id);
               b.invokestatic(RT, "exit", INT_VOID);
            }
            b.with(e);
         }
      };
   }

   private static Patch timed(int id, String className, String method, String desc, String... fingerprints) {
      return new Patch("ServerProfile", className, method, desc, Set.of(fingerprints), timed(id));
   }

   // ids: zfix.rt.ServerProfile.PHASES. Fingerprints: 42.22.2 (3d39148846), the game's code (PZ Optimization replaces none
   // of these on a server, which it does not run on).
   public static final Patch PACKETS = new Patch("ServerProfile", "zombie/network/GameServer", "mainLoopDealWithNetData",
      "(Lzombie/network/ZomboidNetData;)V", Set.of("eead43542771107e", "007f3587f501688b"),
      new CodeTransform() {
         @Override
         public void atStart(CodeBuilder b) {
            b.aload(0);
            b.invokestatic(RT, "packet", MethodTypeDesc.of(ConstantDescs.CD_void, NET_DATA));
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof ReturnInstruction) {
               b.loadConstant(0);
               b.invokestatic(RT, "exit", INT_VOID);
            }
            b.with(e);
         }
      });
   // e191..., 805b..., dfbd...: PZ Optimization 3111ad8e (2026-12-20) in a hosted server, where its agent does run; the
   // timers only wrap a method. Its Event.trigger calls handlers its own way (pzopt.LuaTick): the Lua column stays skipped.
   public static final Patch MAP_IN = timed(1, "zombie/network/ServerMap", "preupdate", "()V", "c5e3405a46b9b0ec", "e8665bcd59cf33fa", "e191639cd6786fc1");
   public static final Patch WORLD = timed(2, "zombie/gameStates/IngameState", "update",
      "()Lzombie/gameStates/GameStateMachine$StateAction;", "63fa92a770211c69");
   public static final Patch CELL = timed(3, "zombie/iso/IsoWorld", "update", "()V", "909a4bc8aa79358b", "805b2c5c33f56eac");
   public static final Patch VEHICLES = timed(4, "zombie/vehicles/VehicleManager", "serverUpdate", "()V", "453decb16acc424e", "dfbd1413e6aecf23");
   public static final Patch MAP_OUT = timed(5, "zombie/network/ServerMap", "postupdate", "()V", "f0d5056e8c8b28da");
   public static final Patch DOWNLOADS = timed(6, "zombie/network/PlayerDownloadServer", "update", "()V", "1f76b84b5558301e", "80a014faf4b058b9");
   public static final Patch BACKUP = timed(7, "zombie/core/backup/ZipBackup", "onPeriod", "()V", "a1007da82639acfc");
   public static final Patch PLAYER_SYNC = timed(8, "zombie/network/NetworkPlayerManager", "update", "()V", "1dee45fdc26d5f94");
   public static final Patch FRAME_END = timed(9, "zombie/worldMap/WorldMapVisitedServer", "update", "()V", "8a9a5f5d44137bb0");

   public static final Patch LUA = new Patch("ServerProfile", "zombie/Lua/Event", "trigger",
      "(Lse/krka/kahlua/vm/KahluaTable;Lse/krka/kahlua/integration/LuaCaller;[Ljava/lang/Object;)Z", Set.of("9721c0c571bf12e8", "96727a1dccfe1c31"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof InvokeInstruction i && i.owner().asSymbol().equals(CALLER) && i.name().equalsString("protectedCallVoid")
               && i.typeSymbol().parameterCount() == 3 && i.typeSymbol().parameterType(2).isArray()) {
               // stack: caller, thread, closure, params
               b.aload(0);
               b.invokestatic(RT, "lua", MethodTypeDesc.of(ConstantDescs.CD_void, CALLER, THREAD, ConstantDescs.CD_Object,
                  ConstantDescs.CD_Object.arrayType(), EVENT));
               return;
            }
            b.with(e);
         }
      });

   private ServerProfile() {
   }
}
