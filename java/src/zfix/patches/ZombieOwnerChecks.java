package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * Server: zombies that no player simulates get their owner check in turns instead of on every update (zfix.rt.ZombieAuth
 * has why). The call NetworkZombiePacker.updateAuth makes for each zombie, NetworkZombieManager.updateAuth(zombie),
 * goes through zfix.rt.ZombieAuth.update(manager, zombie), which calls it unchanged except for an ownerless,
 * targetless, ungrappled zombie on four updates out of five.
 */
public final class ZombieOwnerChecks {
   private static final ClassDesc MANAGER = ClassDesc.ofInternalName("zombie/popman/NetworkZombieManager");
   private static final ClassDesc ZOMBIE = ClassDesc.ofInternalName("zombie/characters/IsoZombie");

   public static final Patch PATCH = new Patch(
      "ZombieOwnerChecks",
      "zombie/popman/NetworkZombiePacker",
      "updateAuth", "()V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace NetworkZombiePacker
      Set.of("9cda8f11ef6a0f89"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof InvokeInstruction i && i.owner().asSymbol().equals(MANAGER) && i.name().equalsString("updateAuth")) {
               // stack: manager, zombie
               b.invokestatic(ClassDesc.ofInternalName("zfix/rt/ZombieAuth"), "update",
                  MethodTypeDesc.of(ConstantDescs.CD_void, MANAGER, ZOMBIE));
               return;
            }
            b.with(e);
         }
      });

   private ZombieOwnerChecks() {
   }
}
