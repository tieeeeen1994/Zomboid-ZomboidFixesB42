package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.Label;
import java.lang.classfile.TypeKind;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * Each ingredient a craft adds is checked twice over (42.22.2, pzopt profile 2026-11-28: 25 s of 300-500 ms frames while
 * a batch of queued crafts started, about 54% of it this second check).
 *
 * CraftRecipeData$InputScriptData.addInputItem adds an item when
 *   acceptsInputItem(item) && (!isInputItemsSatisfied() || !isInputItemsSatisifiedToMaximum())
 * and both checks start with the same consumeInputFromItems(inputScript, inputItems, testOnly, null, clearUsed, character)
 * over every item added so far. isInputItemsSatisifiedToMaximum is only reached when isInputItemsSatisfied has just
 * returned true, so its own run of that call gives the same answer and leaves the same state (clearUsed empties
 * usedItems first and refills it with the same items; the variable ratio is a min with the same value; the overfill
 * set is put again, empty in a test run). setManualInputsFor (every queued craft's start, once per manual ingredient
 * line) calls addInputItem per ingredient, so with M ingredients the checks walk M x M / 2 items twice.
 *
 * Fix: in addInputItem the second call is replaced by the rest of isInputItemsSatisifiedToMaximum after its
 * consumeInputFromItems: used items + overfilled items >= min(amount x target ratio, max amount), read from the state the
 * first check left. InputScriptData is a nestmate of CraftRecipeData, so it may read those private fields. With
 * java.ini Verify=true the game's call runs as well and a difference is logged.
 */
public final class CraftAddInputOnce {
   private static final ClassDesc DATA = ClassDesc.ofInternalName("zombie/entity/components/crafting/recipe/CraftRecipeData$InputScriptData");
   private static final ClassDesc RECIPE_DATA = ClassDesc.ofInternalName("zombie/entity/components/crafting/recipe/CraftRecipeData");
   private static final ClassDesc INPUT = ClassDesc.ofInternalName("zombie/scripting/entity/components/crafting/InputScript");
   private static final ClassDesc HASH_SET = ClassDesc.of("java.util.HashSet");
   private static final ClassDesc HASH_MAP = ClassDesc.of("java.util.HashMap");
   private static final ClassDesc RUNTIME = ClassDesc.ofInternalName("zfix/rt/AddInputCheck");
   private static final String TO_MAXIMUM = "isInputItemsSatisifiedToMaximum";

   public static final Patch PATCH = new Patch(
      "CraftAddInputOnce",
      "zombie/entity/components/crafting/recipe/CraftRecipeData$InputScriptData",
      "addInputItem", "(Lzombie/inventory/InventoryItem;)Z",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization's CraftRecipeData leaves this method as it is
      Set.of("c043df7d1758daf6"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (!(e instanceof InvokeInstruction i) || !i.owner().asSymbol().equals(DATA) || !i.name().equalsString(TO_MAXIMUM)) {
               b.with(e);
               return;
            }
            // stack: this (InputScriptData) -> boolean
            int self = b.allocateLocal(TypeKind.REFERENCE);
            Label none = b.newLabel();
            Label over = b.newLabel();
            Label no = b.newLabel();
            Label done = b.newLabel();
            MethodTypeDesc size = MethodTypeDesc.of(ConstantDescs.CD_int);
            MethodTypeDesc objBool = MethodTypeDesc.of(ConstantDescs.CD_boolean, ConstantDescs.CD_Object);
            b.astore(self)
               // used items
               .aload(self).getfield(DATA, "recipeData", RECIPE_DATA).getfield(RECIPE_DATA, "usedItems", HASH_SET).invokevirtual(HASH_SET, "size", size)
               // overfilled items of this input, or 0
               .aload(self).getfield(DATA, "recipeData", RECIPE_DATA).getfield(RECIPE_DATA, "variableInputOverfilledItems", HASH_MAP)
               .aload(self).getfield(DATA, "inputScript", INPUT).invokevirtual(HASH_MAP, "containsKey", objBool).ifeq(none)
               .aload(self).getfield(DATA, "recipeData", RECIPE_DATA).getfield(RECIPE_DATA, "variableInputOverfilledItems", HASH_MAP)
               .aload(self).getfield(DATA, "inputScript", INPUT).invokevirtual(HASH_MAP, "get", MethodTypeDesc.of(ConstantDescs.CD_Object, ConstantDescs.CD_Object))
               .checkcast(HASH_SET).invokevirtual(HASH_SET, "size", size).goto_(over)
               .labelBinding(none).iconst_0()
               .labelBinding(over).iadd()
               // (int) min(amount x target ratio, max amount)
               .aload(self).getfield(DATA, "inputScript", INPUT).invokevirtual(INPUT, "getAmount", MethodTypeDesc.of(ConstantDescs.CD_float))
               .aload(self).getfield(DATA, "recipeData", RECIPE_DATA).getfield(RECIPE_DATA, "targetVariableInputRatio", ConstantDescs.CD_float).fmul()
               .aload(self).getfield(DATA, "inputScript", INPUT).invokevirtual(INPUT, "getIntMaxAmount", size).i2f()
               .invokestatic(ClassDesc.of("java.lang.Math"), "min", MethodTypeDesc.of(ConstantDescs.CD_float, ConstantDescs.CD_float, ConstantDescs.CD_float)).f2i()
               .if_icmplt(no).iconst_1().goto_(done)
               .labelBinding(no).iconst_0()
               .labelBinding(done);
            if (Boolean.getBoolean("zfix.verify")) {
               b.aload(self).invokevirtual(DATA, TO_MAXIMUM, MethodTypeDesc.of(ConstantDescs.CD_boolean))
                  .invokestatic(RUNTIME, "check", MethodTypeDesc.of(ConstantDescs.CD_boolean, ConstantDescs.CD_boolean, ConstantDescs.CD_boolean));
            }
         }
      });

   private CraftAddInputOnce() {
   }
}
