package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.Label;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * Starting a queued craft stalls with a batch of crafts queued (42.22.2, traced 2026-11-28).
 *
 * CraftRecipeManager.itemGetQueuedAmount (client only: it returns 0 on a server) walks the player's whole Lua action
 * queue and every queued craft's manual inputs each time a crafting test asks how much of one item later crafts have
 * reserved. ISHandcraftAction:start runs setManualInputsFor per input line, and CraftRecipeData.InputScriptData.
 * addInputItem tests every manual ingredient against the ones added before it (acceptsInputItem, isInputItemsSatisfied,
 * isInputItemsSatisifiedToMaximum, each asking per item), so one start costs M x M x Q x inputs Kahlua reads for M
 * ingredients and Q queued crafts: frames of 100-600 ms at each craft of a batch (pzopt profile, 2026-11-28).
 *
 * Fix: the method's body is replaced by zfix.rt.QueuedAmount.get, which reads the queue once per queue state and gives
 * the same sums (see there). Client only, no state anyone else sees: a server or client without it behaves as before.
 */
public final class CraftQueuedAmount {
   private static final ClassDesc CHARACTER = ClassDesc.ofInternalName("zombie/characters/IsoGameCharacter");
   private static final ClassDesc ITEM = ClassDesc.ofInternalName("zombie/inventory/InventoryItem");
   private static final ClassDesc CACHE_DATA = ClassDesc.ofInternalName("zombie/entity/components/crafting/recipe/CraftRecipeData$CacheData");
   private static final ClassDesc RECIPE_DATA = ClassDesc.ofInternalName("zombie/entity/components/crafting/recipe/CraftRecipeData");
   private static final ClassDesc RUNTIME = ClassDesc.ofInternalName("zfix/rt/QueuedAmount");

   public static final Patch PATCH = new Patch(
      "CraftQueuedAmount",
      "zombie/entity/components/crafting/recipe/CraftRecipeManager",
      "itemGetQueuedAmount",
      "(Lzombie/characters/IsoGameCharacter;Lzombie/inventory/InventoryItem;Lzombie/entity/components/crafting/recipe/CraftRecipeData$CacheData;)F",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization b42.23.0-20261218-1530-4ac50dc2's CraftRecipeManager
      // (same code, the early returns compiled as jumps to the tail)
      Set.of("bf8ecaaaf2fa8e57", "dd5e93fedc35b65a", "d566841ad2ce636c"),
      new CodeTransform() {
         @Override
         public void atStart(CodeBuilder b) {
            // static method: 0 player, 1 item, 2 cacheData. The game's ratio expression, here because getRecipeData is
            // protected: cacheData != null && cacheData.getRecipeData() != null ? ...getVariableInputRatio() : 1
            Label one = b.newLabel();
            Label call = b.newLabel();
            b.aload(0).aload(1)
               .aload(2).ifnull(one)
               .aload(2).invokevirtual(CACHE_DATA, "getRecipeData", MethodTypeDesc.of(RECIPE_DATA)).ifnull(one)
               .aload(2).invokevirtual(CACHE_DATA, "getRecipeData", MethodTypeDesc.of(RECIPE_DATA))
               .invokevirtual(RECIPE_DATA, "getVariableInputRatio", MethodTypeDesc.of(ConstantDescs.CD_float))
               .goto_(call)
               .labelBinding(one).fconst_1()
               .labelBinding(call)
               .invokestatic(RUNTIME, "get", MethodTypeDesc.of(ConstantDescs.CD_float, CHARACTER, ITEM, ConstantDescs.CD_float))
               .freturn();
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            // the game's body is dropped: everything it did is in QueuedAmount.get
         }
      });

   private CraftQueuedAmount() {
   }
}
