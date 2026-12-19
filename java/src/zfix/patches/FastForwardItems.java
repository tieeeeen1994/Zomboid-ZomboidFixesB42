package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * Items on a server ignore fast forward (42.22.2, traced 2026-10 / 2026-11-29). Four patches, one java.ini line
 * (FastForwardItems):
 *
 * A server updates items (IsoCell ProcessItems: heat, cooking, wet items drying...) only every 5 real seconds, and
 * InventoryItem.calculateTimeMultiplier measures each update's step in real seconds with no game speed:
 * timeMultiplier = getMultiplierFromTimeDelta(real seconds since the item's last update). So at 40x food still warms,
 * cools and dries as at 1x, and cooking (Food.update: one step per update whose game minute changed) makes one step per
 * 5 s whatever the speed. The Lua fix FastForwardCooking pays the missing heat and cooking itself.
 *
 * STEP: on a server the step is times the game speed (zfix.rt.ItemTime.serverStep). COOKING: every increase of
 * Food.cookingTime in Food.update (the cooking and the tainted-water branches) is scaled to the steps the speed should
 * have made (ItemTime.cooking, exactly 1x at normal speed). Server only: clients and single player update items every
 * frame with the game's own multiplier. Mid-action speed changes are followed from the next item update.
 *
 * COOKING_TICKS: while fast forward runs, food cooking in a hot container also gets its vanilla update every 5000 / S
 * real ms (4.0.2 had only the 5 s batch: 40x paid 40 game minutes in one jump, half cooked to burnt in one update);
 * everything else stays on the 5 s batch, so the cost is a scan of the list and a few stoves' food.
 * SPEED: every GameTime.setMultiplier is recorded, so a gap is paid at the speed that held over it.
 */
public final class FastForwardItems {
   private static final ClassDesc GAME_TIME = ClassDesc.ofInternalName("zombie/GameTime");
   private static final ClassDesc FOOD = ClassDesc.ofInternalName("zombie/inventory/types/Food");
   private static final ClassDesc RUNTIME = ClassDesc.ofInternalName("zfix/rt/ItemTime");

   public static final Patch STEP = new Patch(
      "FastForwardItems",
      "zombie/inventory/InventoryItem",
      "calculateTimeMultiplier", "()V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace InventoryItem
      Set.of("6e0044cd429ee8f5"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof InvokeInstruction i && i.owner().asSymbol().equals(GAME_TIME) && i.name().equalsString("getMultiplierFromTimeDelta")) {
               // stack: gameTime, seconds -> step x speed
               b.invokestatic(RUNTIME, "serverStep", MethodTypeDesc.of(ConstantDescs.CD_float, GAME_TIME, ConstantDescs.CD_float));
               return;
            }
            b.with(e);
         }
      });

   public static final Patch COOKING = new Patch(
      "FastForwardItems",
      "zombie/inventory/types/Food",
      "update", "()V",
      // 42.22.2 (3d39148846), the game's code
      Set.of("6372a17b6929d852", "d845d6b403fde930"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof FieldInstruction f && f.opcode() == Opcode.PUTFIELD && f.owner().asSymbol().equals(FOOD)
               && f.name().equalsString("cookingTime")) {
               // stack: this, new value -> this, the new value scaled against the old one
               b.aload(0).getfield(FOOD, "cookingTime", ConstantDescs.CD_float)
                  .invokestatic(RUNTIME, "cooking", MethodTypeDesc.of(ConstantDescs.CD_float, ConstantDescs.CD_float, ConstantDescs.CD_float));
            }
            b.with(e);
         }
      });

   /**
    * SPEED: GameTime.setMultiplier (every change of the game speed: our fast forward, IsoPlayer's zombie-near reset,
    * SpeedControls) records the change first (ItemTime.speedChanged), so STEP and COOKING use the speed that held over
    * each item's 5 s gap instead of the speed at its end.
    */
   public static final Patch SPEED = new Patch(
      "FastForwardItems",
      "zombie/GameTime",
      "setMultiplier", "(F)V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization's own GameTime (clients) has the same bytes
      Set.of("b42a028dc3edc713"),
      new CodeTransform() {
         @Override
         public void atStart(CodeBuilder b) {
            b.fload(1).invokestatic(RUNTIME, "speedChanged", MethodTypeDesc.of(ConstantDescs.CD_void, ConstantDescs.CD_float));
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            b.with(e);
         }
      });

   public static final Patch COOKING_TICKS = new Patch(
      "FastForwardItems",
      "zombie/iso/IsoCell",
      "updateInternal", "()V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization b42.23.0-20261218-1530-4ac50dc2's IsoCell
      // (same code, rainScroll += compiled as aload_0 aload_0 instead of aload_0 dup)
      Set.of("6d776e1224bcb958", "d53de16259f050ba"),
      new CodeTransform() {
         @Override
         public void atStart(CodeBuilder b) {
            b.aload(0).invokestatic(RUNTIME, "cookingTicks", MethodTypeDesc.of(ConstantDescs.CD_void, ClassDesc.ofInternalName("zombie/iso/IsoCell")));
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            b.with(e);
         }
      });

   private FastForwardItems() {
   }
}
