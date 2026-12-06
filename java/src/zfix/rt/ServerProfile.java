package zfix.rt;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import se.krka.kahlua.integration.LuaCaller;
import se.krka.kahlua.vm.KahluaThread;
import se.krka.kahlua.vm.LuaClosure;
import se.krka.kahlua.vm.Prototype;
import zombie.GameTime;
import zombie.Lua.Event;
import zombie.iso.IsoCell;
import zombie.iso.IsoWorld;
import zombie.network.GameServer;
import zombie.network.PacketTypes;
import zombie.network.ZomboidNetData;

/**
 * The recorder behind the ServerProfile patches (zfix.patches.ServerProfile has the map of the server loop). Writes
 * <Zomboid>/zfix-server-profile.out:
 * - every 10 s one line: frames, frame time avg / max, the longest gap between frame starts (100 ms when healthy),
 *   packets (count, ms), ms per phase (world includes cell and the Lua OnTick; lua = every top-level Lua handler, inside
 *   any phase), counts (players, zombies, moving objects, vehicles, items heating / cooking), heap, GC time;
 * - every minute the Lua handlers and packet types that cost the most;
 * - a SPIKE block for every frame or single packet over SPIKE_MS: its phases, its slowest Lua handler, and up to three
 *   samples of the main thread's stack taken while it ran (watchdog thread, every SAMPLE_MS).
 * All the counting runs on the server's main thread; the watchdog only reads volatile fields and the main thread's stack.
 */
public final class ServerProfile {
   static final String[] PHASES = { "packets", "chunks", "world", "cell", "vehicles", "mapOut", "downloads", "backup",
      "playerSync", "worldMap" };
   private static final int PACKETS = 0, CHUNKS = 1, CELL = 3, WORLD_MAP = 9;
   private static final long SPIKE_MS = 200, SAMPLE_MS = 100, LINE_MS = 10_000, SUMMARY_MS = 60_000;
   private static final long MAX_FILE = 32L << 20;
   private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

   private static final int N = PHASES.length;
   private static final long[] openAt = new long[N];
   private static final int[] depth = new int[N];
   private static final long[] windowNs = new long[N];
   private static final long[] frameNs = new long[N];
   private static final boolean[] seen = new boolean[N];

   private static boolean started;
   private static Path out;
   private static volatile Thread main;

   // frames
   private static volatile long frameStart; // 0 = not in a frame
   private static volatile int frameSeq;
   private static long lastFrameStart, windowStart, summaryStart;
   private static int frames;
   private static long frameSumNs, frameMaxNs, gapMaxNs;

   // packets
   private static volatile long packetStart;
   private static volatile int packetSeq;
   private static PacketTypes.PacketType packetType;
   private static int packets;
   private static final Map<PacketTypes.PacketType, long[]> packetStats = new EnumMap<>(PacketTypes.PacketType.class);

   // Lua
   private static int luaDepth;
   private static long luaWindowNs;
   private static volatile Object luaNow; // the outermost handler running, for the watchdog
   private static final Map<Object, LuaStat> luaStats = new HashMap<>();
   private static LuaStat frameLuaTop;
   private static long frameLuaTopNs;

   private static long gcAt = gcMs();

   // watchdog samples: [seq, ms into the frame / packet, stack text]
   private static final List<Object[]> samples = new ArrayList<>();

   private static final class LuaStat {
      final String event, where;
      long calls, totalNs, maxNs;

      LuaStat(String event, Object closure) {
         this.event = event;
         this.where = where(closure);
      }
   }

   private ServerProfile() {
   }

   public static void enter(int id) {
      if (!GameServer.server) {
         return;
      }
      long now = System.nanoTime();
      if (id == CHUNKS) {
         frameBegin(now);
      }
      if (!seen[id] && started) {
         seen[id] = true; // once per start: which hooks fire at all
         write(stamp() + " phase " + PHASES[id] + " seen\n");
      }
      if (depth[id]++ == 0) {
         openAt[id] = now;
      }
   }

   public static void exit(int id) {
      if (!GameServer.server || depth[id] == 0) {
         return;
      }
      if (--depth[id] > 0) {
         return;
      }
      long now = System.nanoTime(), took = now - openAt[id];
      windowNs[id] += took;
      if (id == PACKETS) {
         packetEnd(now, took);
         return;
      }
      if (frameStart != 0) {
         frameNs[id] += took;
      }
      if (id == WORLD_MAP && frameStart != 0) {
         frameEnd(now);
      }
   }

   public static void packet(ZomboidNetData d) {
      if (!GameServer.server) {
         return;
      }
      depth[PACKETS] = 0; // not re-entrant: a count left by an exception is stale
      packetType = d.type;
      packetSeq++;
      long now = System.nanoTime();
      openAt[PACKETS] = now;
      depth[PACKETS] = 1;
      packetStart = now;
      start();
   }

   public static void lua(LuaCaller caller, KahluaThread thread, Object closure, Object[] params, Event event) {
      if (!GameServer.server) {
         caller.protectedCallVoid(thread, closure, params);
         return;
      }
      boolean top = luaDepth++ == 0;
      if (top) {
         luaNow = closure;
      }
      long s = System.nanoTime();
      try {
         caller.protectedCallVoid(thread, closure, params);
      } finally {
         long took = System.nanoTime() - s;
         luaDepth--;
         LuaStat st = luaStats.get(closure);
         if (st == null) {
            st = new LuaStat(event.name, closure);
            luaStats.put(closure, st);
         }
         st.calls++;
         st.totalNs += took;
         st.maxNs = Math.max(st.maxNs, took);
         if (top) {
            luaNow = null;
            luaWindowNs += took;
            if (frameStart != 0 && took > frameLuaTopNs) {
               frameLuaTopNs = took;
               frameLuaTop = st;
            }
         }
      }
   }

   // frames -------------------------------------------------------------------------------------------------------

   private static void frameBegin(long now) {
      start();
      if (frameStart != 0) {
         frameEnd(now); // the last one never reached worldMap (an exception in the loop)
      }
      java.util.Arrays.fill(depth, 1, N, 0); // nothing of the frame is legitimately open at its start
      if (lastFrameStart != 0) {
         gapMaxNs = Math.max(gapMaxNs, now - lastFrameStart);
      }
      lastFrameStart = now;
      java.util.Arrays.fill(frameNs, 0);
      frameLuaTop = null;
      frameLuaTopNs = 0;
      frameSeq++;
      frameStart = now;
   }

   private static void frameEnd(long now) {
      long took = now - frameStart;
      frameStart = 0;
      frames++;
      frameSumNs += took;
      frameMaxNs = Math.max(frameMaxNs, took);
      if (took >= SPIKE_MS * 1_000_000) {
         StringBuilder b = new StringBuilder();
         b.append(stamp()).append(" SPIKE frame ").append(ms(took)).append(" ms:");
         for (int i = 1; i < N; i++) {
            if (frameNs[i] >= 1_000_000) {
               b.append(' ').append(PHASES[i]).append(' ').append(ms(frameNs[i]));
            }
         }
         if (frameLuaTop != null) {
            b.append(" | slowest Lua ").append(ms(frameLuaTopNs)).append(" ms ").append(frameLuaTop.event).append(' ')
               .append(frameLuaTop.where);
         }
         b.append('\n');
         appendSamples(b, true, frameSeq);
         write(b.toString());
      }
      if (now - windowStart >= LINE_MS * 1_000_000) {
         line(now);
      }
   }

   private static void packetEnd(long now, long took) {
      packetStart = 0;
      packets++;
      if (packetType == null) {
         return; // discarded by the game
      }
      long[] st = packetStats.computeIfAbsent(packetType, k -> new long[3]);
      st[0]++;
      st[1] += took;
      st[2] = Math.max(st[2], took);
      if (took >= SPIKE_MS * 1_000_000) {
         StringBuilder b = new StringBuilder();
         b.append(stamp()).append(" SPIKE packet ").append(packetType).append(' ').append(ms(took)).append(" ms\n");
         appendSamples(b, false, packetSeq);
         write(b.toString());
      }
   }

   // output -------------------------------------------------------------------------------------------------------

   private static void line(long now) {
      StringBuilder b = new StringBuilder(stamp());
      b.append(" frames ").append(frames).append(" avg ").append(frames == 0 ? "0" : ms(frameSumNs / frames))
         .append(" max ").append(ms(frameMaxNs)).append(" gap ").append(ms(gapMaxNs))
         .append(" | packets ").append(packets).append(' ').append(ms(windowNs[PACKETS])).append(" ms |");
      for (int i = 1; i < N; i++) {
         b.append(' ').append(PHASES[i]).append(' ').append(ms(windowNs[i]));
      }
      b.append(" | lua ").append(ms(luaWindowNs));
      try {
         IsoCell cell = IsoWorld.instance.currentCell;
         b.append(" | players ").append(GameServer.Players.size());
         if (cell != null) {
            b.append(" zombies ").append(cell.getZombieList().size()).append(" moving ").append(cell.getObjectList().size())
               .append(" vehicles ").append(cell.getVehicles().size()).append(" items ").append(cell.getProcessItems().size());
         }
         b.append(" speed ").append(String.format(Locale.ROOT, "%.1f", GameTime.getInstance().getTrueMultiplier()));
      } catch (Throwable ignored) {
      }
      Runtime rt = Runtime.getRuntime();
      long gc = gcMs();
      b.append(" | heap ").append((rt.totalMemory() - rt.freeMemory()) >> 20).append('/').append(rt.maxMemory() >> 20)
         .append(" MB gc ").append(gc - gcAt).append(" ms\n");
      gcAt = gc;
      if (now - summaryStart >= SUMMARY_MS * 1_000_000) {
         summary(b);
         summaryStart = now;
      }
      write(b.toString());
      windowStart = now;
      frames = 0;
      packets = 0;
      frameSumNs = frameMaxNs = gapMaxNs = luaWindowNs = 0;
      java.util.Arrays.fill(windowNs, 0);
   }

   private static void summary(StringBuilder b) {
      b.append("  -- last minute, Lua handlers by time (calls, total ms, max ms, event, where):\n");
      List<LuaStat> lua = new ArrayList<>(luaStats.values());
      lua.sort((x, y) -> Long.compare(y.totalNs, x.totalNs));
      for (int i = 0; i < Math.min(20, lua.size()) && lua.get(i).totalNs >= 1_000_000; i++) {
         LuaStat s = lua.get(i);
         b.append(String.format(Locale.ROOT, "  lua %7d %9s %7s  %s  %s%n", s.calls, ms(s.totalNs), ms(s.maxNs), s.event, s.where));
      }
      luaStats.clear();
      b.append("  -- last minute, packet types by time (count, total ms, max ms):\n");
      List<Map.Entry<PacketTypes.PacketType, long[]>> pk = new ArrayList<>(packetStats.entrySet());
      pk.sort((x, y) -> Long.compare(y.getValue()[1], x.getValue()[1]));
      for (int i = 0; i < Math.min(12, pk.size()) && pk.get(i).getValue()[1] >= 1_000_000; i++) {
         long[] v = pk.get(i).getValue();
         b.append(String.format(Locale.ROOT, "  pkt %7d %9s %7s  %s%n", v[0], ms(v[1]), ms(v[2]), pk.get(i).getKey()));
      }
      packetStats.clear();
   }

   private static void appendSamples(StringBuilder b, boolean frame, int seq) {
      synchronized (samples) {
         for (Object[] s : samples) {
            if ((Boolean) s[0] == frame && (Integer) s[1] == seq) {
               b.append("  sample at ").append(s[2]).append(" ms:\n").append(s[3]);
            }
         }
         samples.clear();
      }
   }

   private static void write(String s) {
      try {
         if (Files.isRegularFile(out) && Files.size(out) > MAX_FILE) {
            Files.move(out, out.resolveSibling(out.getFileName() + ".old"), StandardCopyOption.REPLACE_EXISTING);
         }
         Files.writeString(out, s, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
      } catch (Throwable ignored) {
      }
   }

   // set-up and the watchdog ----------------------------------------------------------------------------------------

   private static void start() {
      if (started) {
         return;
      }
      started = true;
      main = Thread.currentThread();
      String dir = System.getProperty("zfix.zomboid");
      out = (dir != null ? Path.of(dir) : Path.of(System.getProperty("user.home"), "Zomboid")).resolve("zfix-server-profile.out");
      long now = System.nanoTime();
      windowStart = summaryStart = now;
      write(stamp() + " == ServerProfile started: a line every 10 s, Lua and packet tops every minute, SPIKE = a frame or packet over "
         + SPIKE_MS + " ms. Phases in ms per 10 s: " + String.join(", ", PHASES) + "\n");
      Thread w = new Thread(ServerProfile::watch, "zfix-server-profile");
      w.setDaemon(true);
      w.start();
   }

   /** Every SAMPLE_MS: a frame or packet running past SPIKE_MS gets its stack taken, at most three times each. */
   private static void watch() {
      int lastSeq = -1, taken = 0;
      boolean lastFrame = true;
      while (true) {
         try {
            Thread.sleep(SAMPLE_MS);
            long now = System.nanoTime(), f = frameStart, p = packetStart;
            boolean frame = p == 0; // a packet runs between frames, never inside one
            long since = frame ? f : p;
            int seq = frame ? frameSeq : packetSeq;
            if (since == 0 || now - since < SPIKE_MS * 1_000_000) {
               continue;
            }
            if (seq != lastSeq || frame != lastFrame) {
               lastSeq = seq;
               lastFrame = frame;
               taken = 0;
            }
            if (taken++ >= 3) {
               continue;
            }
            StringBuilder b = new StringBuilder();
            Object lua = luaNow;
            if (lua != null) {
               b.append("    Lua handler running: ").append(where(lua)).append('\n');
            }
            StackTraceElement[] st = main.getStackTrace();
            for (int i = 0; i < Math.min(40, st.length); i++) {
               b.append("    ").append(st[i]).append('\n');
            }
            synchronized (samples) {
               if (samples.size() < 30) {
                  samples.add(new Object[] { frame, seq, (now - since) / 1_000_000, b.toString() });
               }
            }
         } catch (Throwable ignored) {
         }
      }
   }

   // helpers --------------------------------------------------------------------------------------------------------

   /** Prototype.file / filename in 42.22.2, Prototype.origin.file() / filename() in 42.23. */
   private static String fileOf(Prototype p, String name) {
      try {
         if (!Build.V42_23) {
            return (String) Prototype.class.getField(name).get(p);
         }
         Object origin = Prototype.class.getField("origin").get(p);
         return origin == null ? null : (String) origin.getClass().getMethod(name).invoke(origin);
      } catch (ReflectiveOperationException | ClassCastException e) {
         return null;
      }
   }

   /** "ModName: server/File.lua:123" from a closure's file, or vanilla's "media/lua/..." path. */
   static String where(Object closure) {
      if (!(closure instanceof LuaClosure c) || c.prototype == null) {
         return String.valueOf(closure);
      }
      Prototype p = c.prototype;
      String file = fileOf(p, "file");
      String filename = fileOf(p, "filename");
      String f = file != null && file.contains("lua") ? file : filename != null ? filename : String.valueOf(file);
      f = f.replace('\\', '/');
      int line = p.lines != null && p.lines.length > 0 ? p.lines[0] : 0;
      int lua = f.lastIndexOf("media/lua/");
      String rest = lua >= 0 ? f.substring(lua + 10) : f;
      int mods = f.lastIndexOf("/mods/");
      if (mods < 0 && lua < 0) {
         return rest + ":" + line; // the game keeps only the file name for mod files: unique enough
      }
      String mod = "vanilla";
      if (mods >= 0) {
         int end = f.indexOf('/', mods + 6);
         mod = end > 0 ? f.substring(mods + 6, end) : f.substring(mods + 6);
      }
      return mod + ": " + rest + ":" + line;
   }

   private static long gcMs() {
      long t = 0;
      for (GarbageCollectorMXBean g : ManagementFactory.getGarbageCollectorMXBeans()) {
         t += Math.max(0, g.getCollectionTime());
      }
      return t;
   }

   private static String ms(long ns) {
      return String.format(Locale.ROOT, "%.1f", ns / 1e6);
   }

   private static String stamp() {
      return LocalDateTime.now().format(TIME);
   }
}
