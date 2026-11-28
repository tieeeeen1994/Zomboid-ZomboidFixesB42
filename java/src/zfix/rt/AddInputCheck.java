package zfix.rt;

/** java.ini Verify=true for patches.CraftAddInputOnce: the fix's answer beside the game's, a difference logged. */
public final class AddInputCheck {
   private static int mismatches;

   private AddInputCheck() {
   }

   public static boolean check(boolean fast, boolean game) {
      if (fast != game && mismatches < 20) {
         mismatches++;
         System.out.println("[ZomboidFixesB42] CraftAddInputOnce mismatch: fix " + fast + " game " + game);
      }
      return fast;
   }
}
