package zfix;

import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.ClassTransform;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.Instruction;
import java.lang.classfile.MethodModel;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * One fix: an edit of one method of one game class.
 *
 * option       its line in java.ini
 * className    internal name, e.g. zombie/entity/components/crafting/recipe/HandcraftLogic
 * method, desc the method's name and JVM descriptor
 * fingerprints the code the edit was written for (Patch.fingerprint of the method as it arrives: the game's, or PZ
 *              Optimization's when it replaces that class); anything else is left alone. An entry "fixed:<fingerprint>"
 *              is a build whose own code already does what the edit did: left alone and logged, not counted as skipped
 * edit         the change, applied to the method's code
 */
public record Patch(String option, String className, String method, String desc, Set<String> fingerprints, CodeTransform edit) {
   static byte[] apply(String name, byte[] bytes, List<Patch> patches) {
      ClassFile cf = ClassFile.of();
      ClassModel cm = cf.parse(bytes);
      byte[] out = bytes;
      boolean changed = false;
      for (Patch p : patches) {
         MethodModel m = cm.methods().stream().filter(p::matches).findFirst().orElse(null);
         if (m == null) {
            Agent.log(p.option() + ": skipped, " + name + "." + p.method() + p.desc() + " does not exist in this game");
            Agent.skipped(p.option());
            continue;
         }
         String fp = fingerprint(m);
         if (p.fingerprints().contains("fixed:" + fp)) {
            Agent.log(p.option() + ": not needed, the game's own " + name + "." + p.method() + " does it in this build");
            continue;
         }
         if (!p.fingerprints().contains(fp)) {
            Agent.log(p.option() + ": skipped, " + name + "." + p.method() + " is not the code this fix was written for"
               + " (a game update, or another mod changed it; fingerprint " + fp + ")");
            Agent.skipped(p.option());
            continue;
         }
         // One pass per patch, each on the previous pass's bytes. Up to 4.0.2 the passes were one chained transform
         // (ClassTransform.andThen), and with two or more patches on a class the JDK wrote every method back
         // unchanged: no error, the verifier happy, "on" in the log, nothing patched. So each pass is also checked
         // to have changed its method before it is called on.
         ClassModel before = cf.parse(out);
         String was = fingerprint(before.methods().stream().filter(p::matches).findFirst().orElseThrow());
         byte[] next = cf.transformClass(before, ClassTransform.transformingMethodBodies(p::matches, p.edit()));
         String now = fingerprint(cf.parse(next).methods().stream().filter(p::matches).findFirst().orElseThrow());
         if (was.equals(now)) {
            Agent.log(p.option() + ": skipped, the edit of " + name + "." + p.method() + " changed nothing (a fault in this add-on, please report it)");
            Agent.skipped(p.option());
            continue;
         }
         out = next;
         changed = true;
         Agent.log(p.option() + ": on (" + name + "." + p.method() + ")");
      }
      return changed ? out : null;
   }

   boolean matches(MethodModel m) {
      return m.methodName().equalsString(method) && m.methodType().equalsString(desc);
   }

   /** The method's instructions with their symbolic operands, so the same code reads the same whatever the constant pool. */
   static String fingerprint(MethodModel m) {
      String code = m.code().map(c -> c.elementStream().filter(Instruction.class::isInstance).map(Object::toString)
         .collect(Collectors.joining("\n"))).orElse("");
      try {
         byte[] sha = MessageDigest.getInstance("SHA-256").digest(code.getBytes(StandardCharsets.UTF_8));
         return HexFormat.of().formatHex(sha, 0, 8);
      } catch (Exception e) {
         throw new IllegalStateException(e);
      }
   }
}
