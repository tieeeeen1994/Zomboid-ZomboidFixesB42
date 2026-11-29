package zfix.rt;

import java.util.Map;
import java.util.WeakHashMap;
import zombie.GameTime;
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

   // animal or hutch -> the world hour its catch-up last reached (weak: forgotten with the object)
   private static final Map<Object, Integer> madeUpTo = new WeakHashMap<>();

   /**
    * patches.AnimalPenCatchUp (OVERLAP, HUTCH): the start of IsoAnimal.updateStatsAway(hours) and IsoHutch.doMeta(hours).
    * Every animal zone that comes back runs its own doMeta, whose check() first takes every animal (and hutch) on its
    * squares, so one standing where zones overlap, or in a pen drawn as several overlapping zones, was made up once per
    * zone. Here a catch-up pays only the hours after the last one it reached: the same away time a second time is 0
    * hours (which still clears fromMeta). A zone that was away longer pays nothing more either: before the
    * first zone's away time the animal stood in that loaded zone and lived those hours.
    */
   public static int hoursToPay(Object animalOrHutch, int hours) {
      int now = (int) GameTime.getInstance().getWorldAgeHours();
      int from = now - Math.max(0, hours);
      Integer done = madeUpTo.get(animalOrHutch);
      if (done != null && done > from) {
         from = Math.min(done, now);
      }
      madeUpTo.put(animalOrHutch, now);
      return Math.max(0, now - from);
   }
}
