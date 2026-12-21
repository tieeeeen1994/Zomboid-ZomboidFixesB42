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
      if (args.length >= 2 && args[0].equals("--log")) {
         System.exit(checkLog(java.nio.file.Path.of(args[1])) ? 0 : 1);
      }
      if (args.length >= 1 && args[0].equals("--load")) {
         // Run from the game folder with the installed agent: java -javaagent:ZomboidFixesB42/zfix-agent.jar
         // -cp ".;projectzomboid.jar" zfix.Check --load, then --log on agent.log. Loads (without initialising) every
         // patched class, so ones the game only loads in play (AnimEventEmulator) go through the transformer too.
         for (String c : new java.util.LinkedHashSet<>(java.util.Arrays.stream(Agent.PATCHES).map(Patch::className).toList())) {
            try {
               Class.forName(c.replace('/', '.'), false, ClassLoader.getSystemClassLoader());
            } catch (Throwable t) {
               System.out.println("not loaded: " + c + " (" + t + ")");
            }
         }
         System.exit(0);
      }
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
            if (p.fingerprints().contains("fixed:" + fp)) {
               System.out.println(p.option() + " (" + p.method() + "): ok, not needed: the game's code does it (fingerprint " + fp + ")");
               continue;
            }
            if (!p.fingerprints().contains(fp)) {
               System.out.println(p.option() + " (" + p.method() + "): FAIL, fingerprint " + fp + " not in " + p.fingerprints());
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
            byte[] out = Patch.apply(e.getKey(), bytes, e.getValue());
            if (out == null) {
               continue; // none of them applies to this build
            }
            List<VerifyError> errors = ClassFile.of().verify(out);
            System.out.println(e.getKey() + " with " + e.getValue().size() + " patches: " + (errors.isEmpty() ? "ok" : "FAIL, " + errors));
            ok &= errors.isEmpty();
         }
      }
      System.exit(ok ? 0 : 1);
   }

   /**
    * Release check on a real start: the last start in an agent.log (from its "active:" line on) against PATCHES. Every
    * patch of a fix switched on must have logged "on (method)" or a skip naming its method; "not seen" means its class
    * never came through the transformer, which is fine only for a class the game loads later in play (say so), and was
    * how 4.0.0 shipped FastForwardItems half applied. Exit code 1 when anything is not seen.
    */
   private static boolean checkLog(java.nio.file.Path log) throws java.io.IOException {
      List<String> lines = java.nio.file.Files.readAllLines(log);
      int start = -1;
      for (int i = 0; i < lines.size(); i++) {
         if (lines.get(i).contains(" active: ")) {
            start = i;
         }
      }
      if (start < 0) {
         System.out.println("no start in " + log);
         return false;
      }
      String active = lines.get(start).substring(lines.get(start).indexOf(" active: ") + 9);
      java.util.Set<String> on = new java.util.HashSet<>(java.util.Arrays.asList(active.split(",\\s*")));
      List<String> rest = lines.subList(start, lines.size());
      boolean ok = true;
      for (Patch p : Agent.PATCHES) {
         if (!on.contains(p.option())) {
            System.out.println("off      " + p.option() + " (" + p.method() + ")");
            continue;
         }
         String applied = p.option() + ": on (" + p.className() + "." + p.method() + ")";
         String state = "NOT SEEN";
         for (String l : rest) {
            if (l.endsWith(applied)) {
               state = "on";
            } else if (l.contains(p.option() + ": skipped") && l.matches(".*\\Q" + p.className() + "." + p.method() + "\\E\\W.*")) {
               // with the class, and the name's end: ".update" alone also matched another class's skip (IsoWorld.update)
               state = "SKIPPED";
            } else if (l.contains(p.option() + ": not needed, the game's own " + p.className() + "." + p.method() + " ")) {
               state = "fixed"; // a fixed: fingerprint, the build does the edit itself
            }
         }
         if (state.equals("NOT SEEN")) {
            ok = false;
         }
         System.out.println(String.format("%-8s %s (%s.%s)", state, p.option(), p.className(), p.method()));
      }
      return ok;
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
