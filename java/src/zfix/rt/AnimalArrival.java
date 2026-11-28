package zfix.rt;

import zombie.characters.animals.IsoAnimal;
import zombie.iso.areas.DesignationZone;

/** patches.AnimalPenCatchUp (FROZEN): AnimalManagerMain.fromWorker's `animal.fromMeta = value`. */
public final class AnimalArrival {
   private AnimalArrival() {
   }

   public static void setFromMeta(IsoAnimal animal, boolean value) {
      if (value) {
         // the pen already came back (its doMeta ran, or none is due): nothing would ever clear the flag
         DesignationZone zone = DesignationZone.getZone(animal.getXi(), animal.getYi(), animal.getZi());
         if (zone != null && zone.streamed) {
            value = false;
         }
      }
      animal.fromMeta = value;
   }
}
