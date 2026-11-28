package zfix.rt;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import zombie.iso.IsoChunk;

/**
 * patches.ConsistentSaves (ENTITY_SAVE): stands in for GameEntityManager.Save's `new FileOutputStream(entity_data.bin)`.
 * The bytes go to entity_data.bin.tmp, and close() renames it over entity_data.bin in one step while holding
 * IsoChunk.WriteLock, the lock chunk writes and the backup's second pass hold. So nothing (a backup, a copy, a crash
 * mid-write) ever sees the file empty or half written, and the backup's locked pass sees it as one consistent version.
 * A write that failed leaves the old file in place.
 */
public final class AtomicFileOutputStream extends FileOutputStream {
   private final Path target;
   private final Path temp;
   private boolean failed;
   private boolean closed;

   public AtomicFileOutputStream(File target) throws IOException {
      super(new File(target.getPath() + ".tmp"));
      this.target = target.toPath();
      this.temp = Path.of(target.getPath() + ".tmp");
   }

   @Override
   public void write(byte[] b, int off, int len) throws IOException {
      try {
         super.write(b, off, len);
      } catch (IOException | RuntimeException e) {
         failed = true;
         throw e;
      }
   }

   @Override
   public void write(int b) throws IOException {
      try {
         super.write(b);
      } catch (IOException | RuntimeException e) {
         failed = true;
         throw e;
      }
   }

   @Override
   public void close() throws IOException {
      if (closed) {
         return;
      }
      closed = true;
      super.close();
      if (failed) {
         Files.deleteIfExists(temp);
         return;
      }
      synchronized (IsoChunk.WriteLock) {
         try {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
         }
      }
   }
}
