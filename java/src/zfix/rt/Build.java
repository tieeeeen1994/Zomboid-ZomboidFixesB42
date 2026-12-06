package zfix.rt;

/**
 * Which game build runs, for helpers whose game code differs between 42.22.2 and 42.23. The patches tell builds apart
 * by fingerprint; a helper the game calls asks here. Compiled against 42.22.2, so 42.23-only members are reached by
 * reflection.
 */
public final class Build {
   /** 42.23 or later: Kahlua prototypes carry a ChunkOrigin (42.23.0-RC2). */
   public static final boolean V42_23 = exists("se.krka.kahlua.vm.ChunkOrigin");

   private Build() {
   }

   private static boolean exists(String name) {
      try {
         Class.forName(name, false, Build.class.getClassLoader());
         return true;
      } catch (ClassNotFoundException e) {
         return false;
      }
   }
}
