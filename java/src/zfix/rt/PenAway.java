package zfix.rt;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import zombie.GameTime;
import zombie.ZomboidFileSystem;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoWorld;
import zombie.iso.areas.DesignationZone;
import zombie.network.GameClient;

/**
 * patches.AnimalPenCatchUp (SAVE, RESTART): a pen's away time survives a restart.
 *
 * DesignationZone.streamed is not saved and starts true, so the first checkStreamed after a load finds an unloaded pen
 * "just going away" and writes the current hour over the saved hourLastSeen. Every restart (or reload in single player)
 * restarts the pen's away clock: a farm left for months on a server that restarts daily is made up for the hours since
 * the last restart only (no eggs, dung, growth, hunger). And a pen that was live when saved keeps the hour it last went
 * away, which would pay its whole life again if it were trusted.
 *
 * SAVE: the saved hour of a pen that is live (streamed) is the current hour, i.e. "last seen now"; each pen's saved
 * value is also kept in <save>/zomboidfixes_pens.txt. RESTART: on a pen's first check after a load, a saved hour that
 * this side file confirms is kept (an unloaded pen stays away since then; a loaded one is made up for the difference,
 * 0 when it was live at the save, since the world clock stands still while the game is down). A value the file does
 * not confirm (a save from before this fix, or written without it) is handled the vanilla way. Server and single player.
 */
public final class PenAway {
   private static final String FILE = "zomboidfixes_pens.txt";
   /** Pens already checked once since this world was loaded. */
   private static final Set<DesignationZone> seen = Collections.newSetFromMap(new WeakHashMap<>());
   /** Pen id -> hour, as written to the side file of the world named in `world`. */
   private static final Map<Double, Integer> saved = new HashMap<>();
   private static String world;

   private PenAway() {
   }

   private static int now() {
      return (int) GameTime.getInstance().getWorldAgeHours();
   }

   private static File file() {
      try {
         return ZomboidFileSystem.instance.getFileInCurrentSave(FILE);
      } catch (Throwable t) {
         return null;
      }
   }

   /** The side file of the current world, read once per world. */
   private static synchronized void load() {
      File f = file();
      String key = f == null ? null : f.getAbsolutePath();
      if (key == null || key.equals(world)) {
         return;
      }
      world = key;
      saved.clear();
      seen.clear();
      if (!f.isFile()) {
         return;
      }
      try {
         for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
            String[] p = line.trim().split("\\s+");
            if (p.length == 2) {
               saved.put(Double.valueOf(p[0]), Integer.valueOf(p[1]));
            }
         }
      } catch (Exception e) {
         saved.clear();
      }
   }

   /** Stands in for the hourLastSeen written by DesignationZone.save (the world's map_meta.bin, and pens sent to clients). */
   public static int savedHour(DesignationZone zone) {
      if (GameClient.client) {
         return zone.hourLastSeen;
      }
      int hour = zone.streamed ? now() : zone.hourLastSeen;
      try {
         load();
         synchronized (PenAway.class) {
            Integer old = saved.put(zone.id, hour);
            if (old == null || old != hour) {
               write();
            }
         }
      } catch (Throwable t) {
         // without the side file the next load handles this pen the vanilla way
      }
      return hour;
   }

   private static void write() throws Exception {
      File f = file();
      if (f == null || f.getParentFile() == null || !f.getParentFile().isDirectory()) {
         return;
      }
      StringBuilder sb = new StringBuilder();
      for (Map.Entry<Double, Integer> e : saved.entrySet()) {
         sb.append(e.getKey()).append(' ').append(e.getValue()).append('\n');
      }
      File tmp = new File(f.getPath() + ".tmp");
      Files.writeString(tmp.toPath(), sb.toString(), StandardCharsets.UTF_8);
      Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
   }

   /**
    * The start of DesignationZone.checkStreamed: true when this call handled the pen's first check after a load (the
    * game's own check then returns), false to run the game's check.
    */
   public static boolean firstCheck(DesignationZone zone) {
      if (GameClient.client) {
         return false;
      }
      load();
      if (!seen.add(zone)) {
         return false;
      }
      Integer confirmed = saved.get(zone.id);
      if (confirmed == null || confirmed != zone.hourLastSeen) {
         return false; // not ours to trust: vanilla's first check
      }
      IsoGridSquare a = IsoWorld.instance.getCell().getGridSquare(zone.x, zone.y, zone.z);
      IsoGridSquare b = IsoWorld.instance.getCell().getGridSquare(zone.x + zone.w - 1, zone.y + zone.h - 1, zone.z);
      if (a != null && b != null) {
         zone.streamed = true;
         zone.doMeta(Math.max(0, now() - zone.hourLastSeen));
      } else {
         zone.streamed = false; // away since the saved hour; the game's check makes it up when it comes back
      }
      return true;
   }
}
