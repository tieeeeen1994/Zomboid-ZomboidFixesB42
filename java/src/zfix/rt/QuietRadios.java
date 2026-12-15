package zfix.rt;

import zombie.characters.IsoGameCharacter;
import zombie.inventory.InventoryItem;

/**
 * QuietHotbarRadios: who a received radio line is drawn over, as 42.22 decided it. 42.23's
 * WaveSignalDevice.AddDeviceText draws it over item.getEquipWornOrHotbarParent() (hand, back or hotbar); 42.22 drew it
 * only when the player had the item equipped (worn or in a hand), so a radio on the hotbar showed it in chat only.
 */
public final class QuietRadios {
   private QuietRadios() {
   }

   public static IsoGameCharacter overheadOwner(InventoryItem item) {
      IsoGameCharacter owner = item.getEquipWornOrHotbarParent();
      return owner != null && owner.isEquipped(item) ? owner : null;
   }
}
