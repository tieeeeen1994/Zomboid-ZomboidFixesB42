package zfix.rt;

import zombie.entity.GameEntityManager;

/**
 * patches.ConsistentSaves (BACKUP_QUIET): ZipBackup's locked second pass waits, briefly, for a pending entity save. A
 * chunk unloading writes its objects with MetaTags and sets GameEntityManager.needSave; entity_data.bin follows on the
 * main thread within about a second. A backup locked in between would pair the new chunk with the old entity data.
 * Runs on the backup's own thread, so the wait costs the game nothing; at most MAX_WAIT_MS, then the backup goes on.
 */
public final class BackupQuiet {
   private static final long MAX_WAIT_MS = 5000L;

   private BackupQuiet() {
   }

   public static void await() {
      long until = System.currentTimeMillis() + MAX_WAIT_MS;
      try {
         while (GameEntityManager.needSave && System.currentTimeMillis() < until) {
            Thread.sleep(50L);
         }
      } catch (InterruptedException e) {
         Thread.currentThread().interrupt();
      }
   }
}
