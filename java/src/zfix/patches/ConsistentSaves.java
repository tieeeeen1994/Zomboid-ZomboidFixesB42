package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.LoadInstruction;
import java.lang.classfile.instruction.NewObjectInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * Rain collectors, wells, drying racks and rain-catching items lose their contents after restoring a backup or a crash
 * (42.22.2, traced 2026-11-29). These objects are entities; while their chunk is unloaded their components live in
 * <save>/entity_data.bin and the chunk file holds a MetaTag pointing there. The chunk files and entity_data.bin must
 * therefore match, and four things let them drift apart on a dedicated server:
 *
 * ENTITY_SAVE   GameEntityManager.Save truncates entity_data.bin and writes it in place, under no lock: a copy taken in
 *               the middle (the backup's first pass, a crash) gets it empty or cut short. Now written to a temp file and
 *               renamed over it under IsoChunk.WriteLock (zfix.rt.AtomicFileOutputStream).
 * BACKUP_TOPLEVEL ZipBackup zips the save twice: first without a lock, then under IsoChunk.WriteLock for the files that
 *               changed meanwhile. But a top-level file of the save counts as archived as soon as the first pass has it,
 *               changed or not, so entity_data.bin always comes from the unlocked pass while the chunk files under map/
 *               come from the locked one. The check (lambda$writeBackupArchive$2) now treats top-level files like the
 *               others: re-zipped in the locked pass when they changed since the first.
 * BACKUP_QUIET  before the locked pass, the backup thread waits (at most 5 s) for a pending entity save
 *               (GameEntityManager.needSave) to land (zfix.rt.BackupQuiet).
 * HOT_SAVES     loading a chunk moves its entities' components back from entity_data.bin and flags the chunk for a hot
 *               save, but ServerMap.ServerCell.update skips hot saves on a dedicated server (`!GameServer.server &&`):
 *               the chunk file keeps its MetaTags until the chunk unloads, while the next entity_data.bin no longer has
 *               those entities. Any backup or crash in between loses them. Hot saves now run on the server too, through
 *               vanilla's ServerCell.saveChunk (serialised on the main thread, written on the chunk saver's thread under
 *               WriteLock, so a running backup never stalls the game).
 *
 * The Lua fix RepairLostEntities still repairs saves damaged before. Server only (and single player, where the first
 * two apply as well).
 */
public final class ConsistentSaves {
   private static final ClassDesc FOS = ClassDesc.of("java.io.FileOutputStream");
   private static final ClassDesc ATOMIC = ClassDesc.ofInternalName("zfix/rt/AtomicFileOutputStream");
   private static final ClassDesc CHUNK = ClassDesc.ofInternalName("zombie/iso/IsoChunk");
   private static final ClassDesc SERVER = ClassDesc.ofInternalName("zombie/network/GameServer");

   public static final Patch ENTITY_SAVE = new Patch(
      "ConsistentSaves",
      "zombie/entity/GameEntityManager",
      "Save", "()V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace GameEntityManager
      Set.of("c0e62ec8a734bae4", "0226006a281ab80b"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof NewObjectInstruction n && n.className().asSymbol().equals(FOS)) {
               b.new_(ATOMIC);
               return;
            }
            if (e instanceof InvokeInstruction i && i.opcode() == Opcode.INVOKESPECIAL && i.owner().asSymbol().equals(FOS)
               && i.name().equalsString("<init>")) {
               b.invokespecial(ATOMIC, "<init>", MethodTypeDesc.of(ConstantDescs.CD_void, ClassDesc.of("java.io.File")));
               return;
            }
            b.with(e);
         }
      });

   public static final Patch BACKUP_TOPLEVEL = new Patch(
      "ConsistentSaves",
      "zombie/core/backup/ZipBackup",
      "lambda$writeBackupArchive$2",
      "(Lorg/apache/commons/compress/archivers/zip/ZipFile;Ljava/util/Set;Lorg/apache/commons/compress/archivers/zip/ZipFile;Ljava/util/Set;Ljava/lang/String;ZLjava/nio/file/attribute/BasicFileAttributes;)Z",
      // 42.22.2 (3d39148846), the game's code
      Set.of("85a1c03744205539"),
      CodeTransform.ofStateful(() -> new CodeTransform() {
         private boolean done;

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            // the first read of isTopLevelFile (slot 5) picks between "the first pass has it" and isUnchanged
            if (!done && e instanceof LoadInstruction l && l.slot() == 5) {
               done = true;
               b.iconst_0();
               return;
            }
            b.with(e);
         }
      }));

   public static final Patch BACKUP_QUIET = new Patch(
      "ConsistentSaves",
      "zombie/core/backup/ZipBackup",
      "writeBackupArchive",
      "(Ljava/lang/String;Ljava/lang/String;Lorg/apache/commons/compress/archivers/zip/ZipFile;)Lzombie/core/backup/ZipBackup$ArchiveResult;",
      // 42.22.2 (3d39148846), the game's code
      Set.of("01fb885d4f06b1c7"),
      CodeTransform.ofStateful(() -> new CodeTransform() {
         private boolean done;

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (!done && e instanceof FieldInstruction f && f.opcode() == Opcode.GETSTATIC && f.owner().asSymbol().equals(CHUNK)
               && f.name().equalsString("WriteLock")) {
               done = true;
               b.invokestatic(ClassDesc.ofInternalName("zfix/rt/BackupQuiet"), "await", MethodTypeDesc.of(ConstantDescs.CD_void));
            }
            b.with(e);
         }
      }));

   public static final Patch HOT_SAVES = new Patch(
      "ConsistentSaves",
      "zombie/network/ServerMap$ServerCell",
      "update", "()V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace ServerMap
      Set.of("d8f0a5f723cfcff6", "fixed:e46e92a6e2881533"),
      CodeTransform.ofStateful(() -> new CodeTransform() {
         private boolean done;

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            // `!GameServer.server && hotSaveFrequency.Check()`: the server reads as false here
            if (!done && e instanceof FieldInstruction f && f.opcode() == Opcode.GETSTATIC && f.owner().asSymbol().equals(SERVER)
               && f.name().equalsString("server")) {
               done = true;
               b.iconst_0();
               return;
            }
            b.with(e);
         }
      }));

   private ConsistentSaves() {
   }
}
