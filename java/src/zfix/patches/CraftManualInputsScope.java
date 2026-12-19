package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.Label;
import java.lang.classfile.instruction.ReturnInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * Second half of CraftQueuedAmount (same java.ini line): CraftRecipeData.setManualInputsFor runs inside
 * zfix.rt.QueuedAmount.enter() / exit(), so each item's queued amount is worked out once per call (see QueuedAmount.Scope).
 * exit() runs before every return and, through a catch-all handler around the whole body, on an exception too, then
 * rethrows it. Nothing else in the method changes.
 */
public final class CraftManualInputsScope {
   private static final ClassDesc RUNTIME = ClassDesc.ofInternalName("zfix/rt/QueuedAmount");
   private static final MethodTypeDesc VOID = MethodTypeDesc.of(ConstantDescs.CD_void);

   public static final Patch PATCH = new Patch(
      "CraftQueuedAmount",
      "zombie/entity/components/crafting/recipe/CraftRecipeData",
      "setManualInputsFor",
      "(Lzombie/scripting/entity/components/crafting/InputScript;Ljava/util/ArrayList;)Z",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization b42.23.0-20261218-1530-4ac50dc2's CraftRecipeData
      // (same code, branches compiled the other way round)
      Set.of("cdc0ea469cf16fdf", "10bd862f7e1d53e6"),
      CodeTransform.ofStateful(() -> new CodeTransform() {
         private Label start;

         @Override
         public void atStart(CodeBuilder b) {
            b.invokestatic(RUNTIME, "enter", VOID);
            start = b.newBoundLabel();
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof ReturnInstruction) {
               b.invokestatic(RUNTIME, "exit", VOID);
            }
            b.with(e);
         }

         @Override
         public void atEnd(CodeBuilder b) {
            Label end = b.newBoundLabel();
            Label handler = b.newBoundLabel();
            b.invokestatic(RUNTIME, "exit", VOID).athrow();
            b.exceptionCatchAll(start, end, handler);
         }
      }));

   private CraftManualInputsScope() {
   }
}
