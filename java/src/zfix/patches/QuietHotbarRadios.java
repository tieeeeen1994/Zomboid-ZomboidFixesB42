package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * Radios on the hotbar work as in 42.22 again (traced 2026-12-15 in 42.23.0 against 42.22.2).
 *
 * 42.23 changed two things for a switched-on radio in a hotbar slot (belt, holster...):
 * - IsoGameCharacter.radioEquipedCheck also takes getFirstActiveHotbarRadio (the first switched-on Radio with
 *   getAttachedSlot() > -1), so that radio is the "equipped" one, like one in a hand or on the back: Radio.update runs its
 *   DeviceData (the "RadioStatic" loop, "<bzzt>" lines over the head and in chat, broadcasts, battery drain), and in
 *   single player ZomboidRadio sends it broadcasts and what you say goes out over it.
 * - WaveSignalDevice.AddDeviceText (broadcasts a multiplayer client receives on any switched-on radio it carries,
 *   through VoiceManager's radio list) draws the line over the head when item.getEquipWornOrHotbarParent() is the player;
 *   42.22 asked player.isEquipped(item) (worn or in a hand), so a hotbar radio's lines went to the chat window only.
 *
 * Fix, two parts under one option, each restoring 42.22's code:
 * - EQUIP: getFirstActiveHotbarRadio returns null (radioEquipedCheck is its only caller), so only hands and back count.
 * - OVERHEAD: that getEquipWornOrHotbarParent call answers as isEquipped did (zfix.rt.QuietRadios.overheadOwner).
 * Voice chat over a radio is not touched: VoiceManager sends and receives through every switched-on radio in the main
 * inventory, held or not, in both builds. Client side only. The Lua fix "Quiet Radios On The Hotbar" steps aside.
 * PZ Optimization replaces IsoGameCharacter on clients; its 42.22 build is tied to the 42.22 jar, and a 42.23 build needs
 * its own fingerprint here (until then EQUIP skips itself and logs it).
 */
public final class QuietHotbarRadios {
   private static final ClassDesc ITEM = ClassDesc.ofInternalName("zombie/inventory/InventoryItem");
   private static final ClassDesc CHARACTER = ClassDesc.ofInternalName("zombie/characters/IsoGameCharacter");

   public static final Patch EQUIP = new Patch(
      "QuietHotbarRadios",
      "zombie/characters/IsoGameCharacter",
      "getFirstActiveHotbarRadio", "()Lzombie/inventory/InventoryItem;",
      // 42.23.0 (bda9fe80f6), the game's code
      Set.of("28d372cffd51bad1"),
      new CodeTransform() {
         @Override
         public void atStart(CodeBuilder b) {
            b.aconst_null().areturn();
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            // the game's body is dropped
         }
      });

   public static final Patch OVERHEAD = new Patch(
      "QuietHotbarRadios",
      "zombie/radio/devices/WaveSignalDevice",
      "AddDeviceText", "(Lzombie/characters/IsoPlayer;Ljava/lang/String;FFFLjava/lang/String;Ljava/lang/String;I)V",
      // 42.23.0 (bda9fe80f6), the game's code
      Set.of("ea9ef4a0cd836bae"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof InvokeInstruction i && i.owner().asSymbol().equals(ITEM)
               && i.name().equalsString("getEquipWornOrHotbarParent")) {
               // stack: item
               b.invokestatic(ClassDesc.ofInternalName("zfix/rt/QuietRadios"), "overheadOwner", MethodTypeDesc.of(CHARACTER, ITEM));
               return;
            }
            b.with(e);
         }
      });

   private QuietHotbarRadios() {
   }
}
