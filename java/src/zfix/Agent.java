package zfix;

import java.io.Reader;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.ProtectionDomain;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import zfix.patches.AnimalPenCatchUp;
import zfix.patches.BagContentsSync;
import zfix.patches.ConsistentSaves;
import zfix.patches.AnimalPenClientReplay;
import zfix.patches.CraftAddInputOnce;
import zfix.patches.CraftInputItems;
import zfix.patches.CraftManualInputsScope;
import zfix.patches.CraftQueuedAmount;
import zfix.patches.FastForwardAnimEvents;
import zfix.patches.FastForwardItems;
import zfix.patches.FastForwardTransfers;
import zfix.patches.HandcraftRecipeCacheLeak;
import zfix.patches.MainMenu;
import zfix.patches.NoDebugShortcuts;
import zfix.patches.QuietHotbarRadios;
import zfix.patches.PzoptLoadingFreeze;
import zfix.patches.TimedActionReject;
import zfix.patches.VehicleSpeedLimit;
import zfix.patches.ZombiePopInLog;
import zfix.patches.FullBright;
import zfix.patches.ItemSyncReach;
import zfix.patches.GhostFloorItems;
import zfix.patches.ServerProfile;
import zfix.patches.HostedServer;
import zfix.patches.ZombieOwnerChecks;
import zfix.patches.InstantTransfers;

/**
 * Zomboid Fixes B42, Java part: a Java agent that edits single game methods as their classes load.
 *
 * Launcher order: -javaagent:pzopt/agent/pzopt-agent.jar (PZ Optimization, optional) first, then this one, then any
 * other agent (ZombieBuddy). The JVM hands each agent's output to the next, so a class PZ Optimization replaces reaches
 * us as PZ Optimization's class and every other class as the game's own. A patch names the method it edits and the
 * exact code it was written against (Patch.fingerprints): any other code there (a game update, PZ Optimization editing
 * the same method) leaves that method alone and logs why. The transformer is registered without retransform support,
 * like PZ Optimization's, so a later agent that retransforms a class starts from our output.
 *
 * premain must never throw (the game would not start) and must load no game class (PZ Optimization's agent runs the
 * game stock when an agent before it loaded one of its classes; ZombieBuddy's checks may do the same).
 *
 * Files, all in one folder of the game folder (<game>/ZomboidFixesB42/): zfix-agent.jar (this), java.ini (one line per
 * fix, "Option=true" turns it on; a fix whose line is missing or not "true" stays off), agent.log.
 *
 * A player's own switches: <Zomboid>/Lua/ZomboidFixesB42_java.ini, written by the Lua mod's page in Options > Mods; any
 * line there wins over java.ini. Beside it the agent writes ZomboidFixesB42_java_status.txt, one "Option=on|off|skipped"
 * line per fix (skipped = its game code differs), which that page reads, and deletes it when the game closes. <Zomboid> is the game's cache folder: the
 * -cachedir= argument, else user.home/Zomboid (ZomboidFileSystem.getCacheDir). Lua can only read and write there.
 */
public final class Agent {
   /** Every fix. A new one goes here and gets its line in java/java.ini. */
   static final Patch[] PATCHES = { HandcraftRecipeCacheLeak.PATCH, CraftInputItems.PATCH, CraftQueuedAmount.PATCH, CraftManualInputsScope.PATCH,
      CraftAddInputOnce.PATCH, NoDebugShortcuts.PATCH, PzoptLoadingFreeze.PATCH, MainMenu.PATCH,
      AnimalPenClientReplay.PATCH, AnimalPenCatchUp.FROZEN, AnimalPenCatchUp.OVERLAP, AnimalPenCatchUp.HUTCH, AnimalPenCatchUp.SAVE, AnimalPenCatchUp.RESTART, TimedActionReject.PATCH,
      FastForwardAnimEvents.PATCH, FastForwardItems.STEP, FastForwardItems.COOKING, FastForwardItems.SPEED, FastForwardItems.COOKING_TICKS,
      FastForwardTransfers.PATCH,
      BagContentsSync.ADD, BagContentsSync.ADD_ALL, BagContentsSync.REPLACE, BagContentsSync.REMOVE, BagContentsSync.REMOVE_ALL,
      BagContentsSync.FLUSH,
      ConsistentSaves.ENTITY_SAVE, ConsistentSaves.BACKUP_TOPLEVEL, ConsistentSaves.BACKUP_QUIET,
      VehicleSpeedLimit.PATCH, VehicleSpeedLimit.MAX, VehicleSpeedLimit.SEND_JOIN, VehicleSpeedLimit.SEND_RELOAD, VehicleSpeedLimit.RECEIVE,
      GhostFloorItems.SET, GhostFloorItems.WRITE, GhostFloorItems.PARSE, GhostFloorItems.PROCESS,
      ItemSyncReach.PATCH,
      FullBright.SWITCH, FullBright.VALUE,
      ZombiePopInLog.PATCH, ZombiePopInLog.TELEPORT, ZombiePopInLog.RELAY, ZombiePopInLog.OWNER,
      ServerProfile.PACKETS, ServerProfile.MAP_IN, ServerProfile.WORLD, ServerProfile.CELL, ServerProfile.VEHICLES,
      ServerProfile.MAP_OUT, ServerProfile.DOWNLOADS, ServerProfile.BACKUP, ServerProfile.PLAYER_SYNC, ServerProfile.FRAME_END,
      ServerProfile.LUA, HostedServer.PATCH, ZombieOwnerChecks.PATCH, InstantTransfers.PATCH,
      QuietHotbarRadios.EQUIP, QuietHotbarRadios.OVERHEAD };

   private static Path logFile;
   private static Path statusFile;
   private static final Map<String, String> STATUS = new java.util.LinkedHashMap<>();

   private Agent() {
   }

   public static void premain(String args, Instrumentation inst) {
      try {
         startConsole();
         install(inst);
      } catch (Throwable t) {
         log("not active, the game runs without the Java fixes: " + t);
      }
   }

   private static void install(Instrumentation inst) throws Exception {
      Path dir = Path.of(Agent.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toAbsolutePath().getParent();
      logFile = dir.resolve("agent.log");
      Properties ini = new Properties();
      Path iniFile = dir.resolve("java.ini");
      if (Files.isRegularFile(iniFile)) {
         try (Reader r = Files.newBufferedReader(iniFile, StandardCharsets.UTF_8)) {
            ini.load(r);
         }
      }
      System.setProperty("zfix.dir", dir.toString()); // zfix.rt.MenuLua finds menu.lua beside the jar
      System.setProperty("zfix.zomboid", zomboidDir().toString()); // zfix.rt.ServerProfile writes its .out there
      Path luaDir = zomboidDir().resolve("Lua");
      Path userIni = luaDir.resolve("ZomboidFixesB42_java.ini");
      if (Files.isRegularFile(userIni)) {
         Properties user = new Properties();
         try (Reader r = Files.newBufferedReader(userIni, StandardCharsets.UTF_8)) {
            user.load(r);
         }
         ini.putAll(user);
         log("player's switches read from " + userIni);
      }
      // A server never writes it: a hosted game's server shares the client's Lua folder, and its status (no PZ
      // Optimization classes there) would replace what the main menu shows for the client.
      boolean server = System.getProperty("sun.java.command", "").startsWith("zombie.network.GameServer");
      if (!server && Files.isDirectory(luaDir)) {
         statusFile = luaDir.resolve("ZomboidFixesB42_java_status.txt");
         // Gone with the game, or the next start without the agent (uninstalled, or a game update reset the launcher
         // file) would read this run's "on" lines and keep the Lua fixes off with no Java fix in their place (found
         // 2026-12-15). A crash still leaves the file; the next start with the agent rewrites it.
         Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
               Files.deleteIfExists(statusFile);
            } catch (Throwable ignored) {
            }
         }, "zfix-status"));
      }
      for (Patch p : PATCHES) {
         STATUS.put(p.option(), "true".equalsIgnoreCase(ini.getProperty(p.option(), "").trim()) ? "on" : "off");
      }
      STATUS.put("Verify", "true".equalsIgnoreCase(ini.getProperty("Verify", "").trim()) ? "on" : "off");
      writeStatus();
      if ("true".equalsIgnoreCase(ini.getProperty("Verify", "").trim())) {
         System.setProperty("zfix.verify", "true"); // runtime self-checks (QueuedAmount) compare with the game's code
      }
      Map<String, List<Patch>> byClass = new HashMap<>();
      List<String> on = new ArrayList<>();
      for (Patch p : PATCHES) {
         if ("true".equalsIgnoreCase(ini.getProperty(p.option(), "").trim())) {
            byClass.computeIfAbsent(p.className(), k -> new ArrayList<>()).add(p);
            if (!on.contains(p.option())) {
               on.add(p.option()); // one java.ini line can carry several patches (CraftQueuedAmount)
            }
         }
      }
      if (byClass.isEmpty()) {
         log("every fix is off in " + iniFile);
         return;
      }
      ClassLoader system = ClassLoader.getSystemClassLoader();
      inst.addTransformer(transformer(byClass, system, false));
      log("active: " + String.join(", ", on));
      // PZ Optimization's premain (pzoptagent.Agent.defineModOnly, since its 2026-12-18 build) loads one game class
      // per package it adds classes to, before this agent starts: BaseVehicle, IsoCell, DesignationZoneAnimal,
      // WaveSignalDevice never reached the transformer above, so VehicleSpeedLimit, FastForwardItems' cooking,
      // AnimalPenClientReplay and QuietHotbarRadios' overhead part did nothing on a client with it. Patch such classes
      // by retransforming them once: that starts from the class as loaded (PZ Optimization's), and only method bodies
      // change, which a retransform allows. The retransform-capable transformer goes again at once, so on normal loads
      // this agent stays retransform-incapable (see the class comment).
      List<Class<?>> early = new ArrayList<>();
      for (Class<?> c : inst.getAllLoadedClasses()) {
         if (c.getClassLoader() == system && byClass.containsKey(c.getName().replace('.', '/'))) {
            early.add(c);
         }
      }
      if (!early.isEmpty()) {
         // only the retransforms: a class the retransform makes the JVM load meanwhile (IsoGameCharacter,
         // InventoryItem) gets the first transformer's pass and must not get a second
         ClassFileTransformer again = transformer(byClass, system, true);
         inst.addTransformer(again, true);
         try {
            inst.retransformClasses(early.toArray(Class<?>[]::new));
         } catch (Throwable t) {
            log("loaded before this agent and left as they were: " + early + ": " + t);
         } finally {
            inst.removeTransformer(again);
         }
      }
   }

   private static ClassFileTransformer transformer(Map<String, List<Patch>> byClass, ClassLoader system, boolean retransformsOnly) {
      return new ClassFileTransformer() {
         @Override
         public byte[] transform(ClassLoader loader, String name, Class<?> redefined, ProtectionDomain domain, byte[] bytes) {
            if (loader != system || name == null || retransformsOnly != (redefined != null)) {
               return null;
            }
            List<Patch> patches = byClass.get(name);
            if (patches == null) {
               return null;
            }
            try {
               return Patch.apply(name, bytes, patches);
            } catch (Throwable t) {
               log(name + " left as it was: " + t);
               return null;
            }
         }
      };
   }

   /** The game's cache folder as ZomboidFileSystem picks it: -cachedir=<dir> on the command line, else user.home/Zomboid. */
   private static Path zomboidDir() {
      String cmd = System.getProperty("sun.java.command", "");
      int i = cmd.indexOf("-cachedir=");
      if (i >= 0) {
         int end = cmd.indexOf(" -", i + 10); // the folder may contain spaces; the next argument starts with " -"
         String dir = (end < 0 ? cmd.substring(i + 10) : cmd.substring(i + 10, end)).trim();
         if (!dir.isEmpty()) {
            return Path.of(dir.replace("/", java.io.File.separator)).toAbsolutePath();
         }
      }
      String root = System.getProperty("deployment.user.cachedir");
      if (root == null || System.getProperty("os.name", "").startsWith("Win")) {
         root = System.getProperty("user.home");
      }
      return Path.of(root, "Zomboid");
   }

   /** A fix that is on found other code than it was written for (Patch.apply): shown as skipped on the options page. */
   static synchronized void skipped(String option) {
      if (STATUS.containsKey(option)) {
         STATUS.put(option, "skipped");
         writeStatus();
      }
   }

   private static synchronized void writeStatus() {
      if (statusFile == null) {
         return;
      }
      StringBuilder b = new StringBuilder();
      STATUS.forEach((k, v) -> b.append(k).append('=').append(v).append(System.lineSeparator()));
      try {
         Files.writeString(statusFile, b.toString(), StandardCharsets.UTF_8);
      } catch (Throwable ignored) {
      }
   }

   /** stdout of a premain reaches neither console.txt nor the launcher's output, so every line also goes to agent.log. */
   /**
    * Never throws: it runs inside class loading (the transformer), and an exception there makes the JVM load the class
    * unpatched. The game replaces System.out with its own logger, which can throw while the class being loaded is still
    * needed to set it up (InventoryItem loads inside IsoWorld's static init, which DebugLog's console format triggers:
    * seen 2026-11-29, FastForwardItems' step patch silently missing on every start). So the file first, the console second.
    */
   static synchronized void log(String s) {
      if (logFile != null) {
         try {
            if (Files.isRegularFile(logFile) && Files.size(logFile) > 65536) {
               Files.delete(logFile); // a few lines a launch: start over rather than grow without end
            }
            Files.writeString(logFile, LocalDateTime.now().withNano(0) + " " + s + System.lineSeparator(), StandardCharsets.UTF_8,
               StandardOpenOption.CREATE, StandardOpenOption.APPEND);
         } catch (Throwable ignored) {
         }
      }
      CONSOLE.add("[ZomboidFixesB42] " + s);
   }

   /**
    * Console lines are printed by a thread of their own, never from inside a transform: a class the JVM loads while a
    * transformer runs on that thread is not handed to any transformer (tested 2026-11-30: a class loaded from inside
    * another class's transform never reached it). The game replaces System.out with its logger, whose console format
    * runs IsoWorld's static init, which loads InventoryItem, GameTime, IsoAnimal and more; printing from the transform
    * left all of them unpatched on the dedicated server (FastForwardItems' step and speed patches, AnimalPenCatchUp's
    * updateStatsAway, ServerProfile's IsoWorld.update: NOT SEEN or a silent 0 up to 4.0.2).
    */
   private static final java.util.concurrent.ConcurrentLinkedQueue<String> CONSOLE = new java.util.concurrent.ConcurrentLinkedQueue<>();

   private static void startConsole() {
      Thread t = new Thread(() -> {
         while (true) {
            try {
               for (String line = CONSOLE.poll(); line != null; line = CONSOLE.poll()) {
                  System.out.println(line);
               }
               Thread.sleep(200);
            } catch (Throwable ignored) {
            }
         }
      }, "zfix-console");
      t.setDaemon(true);
      t.start();
   }
}
