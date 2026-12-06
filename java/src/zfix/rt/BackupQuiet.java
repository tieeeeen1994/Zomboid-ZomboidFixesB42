package zfix.rt;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

/**
 * patches.ConsistentSaves (BACKUP_QUIET): ZipBackup's locked second pass waits, briefly, for a pending entity save. A
 * chunk unloading writes its objects with MetaTags and sets GameEntityManager.needSave; entity_data.bin follows on the
 * main thread within about a second. A backup locked in between would pair the new chunk with the old entity data.
 * Runs on the backup's own thread, so the wait costs the game nothing; at most MAX_WAIT_MS, then the backup goes on.
 * The flag is GameEntityManager.needSave in 42.22.2 and ServerMap.NEED_SAVE_META (an AtomicBoolean, cleared just before
 * the save) in 42.23, read by reflection since this is compiled against 42.22.2.
 */
public final class BackupQuiet {
   private static final long MAX_WAIT_MS = 5000L;

   private static final BooleanSupplier PENDING = pending();

   private BackupQuiet() {
   }

   public static void await() {
      long until = System.currentTimeMillis() + MAX_WAIT_MS;
      try {
         while (PENDING.getAsBoolean() && System.currentTimeMillis() < until) {
            Thread.sleep(50L);
         }
      } catch (InterruptedException e) {
         Thread.currentThread().interrupt();
      }
   }

   private static BooleanSupplier pending() {
      try {
         Field f = Class.forName("zombie.entity.GameEntityManager").getField("needSave");
         return () -> {
            try {
               return f.getBoolean(null);
            } catch (IllegalAccessException e) {
               return false;
            }
         };
      } catch (ReflectiveOperationException e) {
         // 42.23
      }
      try {
         AtomicBoolean flag = (AtomicBoolean) Class.forName("zombie.network.ServerMap").getField("NEED_SAVE_META").get(null);
         return flag::get;
      } catch (ReflectiveOperationException | ClassCastException e) {
         return () -> false;
      }
   }
}
