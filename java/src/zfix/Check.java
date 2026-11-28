package zfix;

import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.MethodModel;
import java.util.List;
import java.util.zip.ZipFile;

/**
 * Offline check of every patch against a game jar, run by build.sh:
 *   java -cp "zfix-agent.jar;projectzomboid.jar" zfix.Check projectzomboid.jar
 * Per patch: the target method's fingerprint (paste it into the patch when writing one), whether it matches, and the
 * JVM verifier's verdict on the edited class. Exit code 1 when any patch would be skipped or fails to verify.
 */
public final class Check {
   public static void main(String[] args) throws Exception {
      boolean ok = true;
      java.nio.file.Path gameDir = java.nio.file.Path.of(args[0]).toAbsolutePath().getParent();
      try (ZipFile jar = new ZipFile(args[0])) {
         for (Patch p : Agent.PATCHES) {
            byte[] bytes = read(jar, gameDir, p.className());
            if (bytes == null) {
               // a class of PZ Optimization (pzopt/...): checked only where it is installed in the game folder
               System.out.println(p.option() + ": not checked, " + p.className() + " is not installed");
               continue;
            }
            ClassModel cm = ClassFile.of().parse(bytes);
            MethodModel m = cm.methods().stream().filter(p::matches).findFirst().orElse(null);
            if (m == null) {
               System.out.println(p.option() + ": FAIL, no " + p.method() + p.desc());
               ok = false;
               continue;
            }
            String fp = Patch.fingerprint(m);
            if (!p.fingerprints().contains(fp)) {
               System.out.println(p.option() + ": FAIL, fingerprint " + fp + " not in " + p.fingerprints());
               ok = false;
               continue;
            }
            byte[] out = Patch.apply(p.className(), bytes, List.of(p));
            List<VerifyError> errors = ClassFile.of().verify(out);
            System.out.println(p.option() + " (" + p.method() + "): " + (errors.isEmpty() ? "ok" : "FAIL, " + errors) + " (fingerprint " + fp + ")");
            ok &= errors.isEmpty();
         }
         // As the agent loads them: every patch of one class applied together.
         java.util.Map<String, List<Patch>> byClass = new java.util.LinkedHashMap<>();
         for (Patch p : Agent.PATCHES) {
            byClass.computeIfAbsent(p.className(), k -> new java.util.ArrayList<>()).add(p);
         }
         for (var e : byClass.entrySet()) {
            if (e.getValue().size() < 2) {
               continue;
            }
            byte[] bytes = read(jar, gameDir, e.getKey());
            if (bytes == null) {
               continue;
            }
            List<VerifyError> errors = ClassFile.of().verify(Patch.apply(e.getKey(), bytes, e.getValue()));
            System.out.println(e.getKey() + " with " + e.getValue().size() + " patches: " + (errors.isEmpty() ? "ok" : "FAIL, " + errors));
            ok &= errors.isEmpty();
         }
      }
      System.exit(ok ? 0 : 1);
   }

   /** The class from the game jar, else from the game folder (PZ Optimization's own classes), else null. */
   private static byte[] read(ZipFile jar, java.nio.file.Path gameDir, String className) throws java.io.IOException {
      var entry = jar.getEntry(className + ".class");
      if (entry != null) {
         return jar.getInputStream(entry).readAllBytes();
      }
      java.nio.file.Path file = gameDir.resolve(className + ".class");
      return java.nio.file.Files.isRegularFile(file) ? java.nio.file.Files.readAllBytes(file) : null;
   }
}
