package zfix.rt;

import zombie.GameTime;
import zombie.network.GameServer;

/** patches.FastForwardItems: what a server's item update does over time, at the game speed. */
public final class ItemTime {
   /** ProcessItems runs on the first 100 ms server update past 5000 ms (IsoCell.update). */
   private static final float ENGINE_UPDATE_S = 5.1F;
   /** Speed changes kept: an item's update reaches back at most 6 s (calculateTimeMultiplier's clamp). */
   private static final int HISTORY = 64;

   // Every GameTime.setMultiplier, as (real ms, speed integral in ms x speed up to then, new speed), oldest first.
   private static final long[] changeMs = new long[HISTORY];
   private static final double[] integralAt = new double[HISTORY];
   private static final float[] speedAfter = new float[HISTORY];
   private static int count;
   private static boolean tracked;
   /** The speed that held over the item update running now (serverStep), for cooking in the same Food.update. */
   private static float lastEffective = 1.0F;

   private ItemTime() {
   }

   private static float clampSpeed(float s) {
      return Math.max(1.0F, s);
   }

   /** patches.FastForwardItems.SPEED: the start of GameTime.setMultiplier, the only writer of the game speed. */
   public static synchronized void speedChanged(float multiplier) {
      long now = System.currentTimeMillis();
      double integral = integral(now);
      if (count == HISTORY) {
         System.arraycopy(changeMs, 1, changeMs, 0, HISTORY - 1);
         System.arraycopy(integralAt, 1, integralAt, 0, HISTORY - 1);
         System.arraycopy(speedAfter, 1, speedAfter, 0, HISTORY - 1);
         count--;
      }
      changeMs[count] = now;
      integralAt[count] = integral;
      speedAfter[count] = clampSpeed(multiplier);
      count++;
      tracked = true;
   }

   /** Real ms x speed from the first recorded change to t (1x before it). */
   private static double integral(long t) {
      int i = count - 1;
      while (i >= 0 && changeMs[i] > t) {
         i--;
      }
      if (i < 0) {
         return count == 0 ? t : integralAt[0] - (changeMs[0] - t);
      }
      return integralAt[i] + (t - changeMs[i]) * (double) speedAfter[i];
   }

   /**
    * The speed that held over the last `seconds` real seconds. Without it an item updated every 5 s got the whole gap
    * at the speed of the moment, so starting fast forward paid up to 5 s of 1x time at 40x (food half burnt at once).
    * Falls back to the current speed if setMultiplier was never seen (its patch skipped) or disagrees with it.
    */
   private static synchronized float effectiveSpeed(GameTime gameTime, float seconds) {
      float now = clampSpeed(gameTime.getTrueMultiplier());
      // getTrueMultiplier = multiplier x perObjectMultiplier, which is 1 outside a single object's update (ProcessItems)
      if (!tracked || count == 0 || speedAfter[count - 1] != now || seconds <= 0.0F) {
         return now;
      }
      long end = System.currentTimeMillis();
      long start = end - (long) (seconds * 1000.0F);
      if (end <= start) {
         return now;
      }
      return clampSpeed((float) ((integral(end) - integral(start)) / (end - start)));
   }

   /** InventoryItem.calculateTimeMultiplier (server): the real-time step times the game speed over that time. */
   public static float serverStep(GameTime gameTime, float timeDelta) {
      lastEffective = effectiveSpeed(gameTime, timeDelta);
      return gameTime.getMultiplierFromTimeDelta(timeDelta) * lastEffective;
   }

   /**
    * Food.update: cooking adds one step per item update in which the clock's minute changed, and a server updates items
    * every ENGINE_UPDATE_S real seconds. At normal speed one update spans a game minutes and adds min(1, a) steps; at
    * speed S it should add S x min(1, a) (S updates' worth) but adds min(1, S x a). An increase of cookingTime is scaled
    * by that ratio, S being the speed over this update's gap (serverStep ran first in Food.update): exactly 1 at normal
    * speed. A decrease or reset is left alone.
    */
   public static float cooking(float newValue, float oldValue) {
      // single player and clients update food every frame, so their cooking already keeps up
      if (!GameServer.server || newValue <= oldValue) {
         return newValue;
      }
      GameTime gameTime = GameTime.getInstance();
      float s = lastEffective;
      if (s <= 1.0F) {
         return newValue;
      }
      float a = 1440.0F / (gameTime.getMinutesPerDay() * 60.0F) * ENGINE_UPDATE_S;
      float factor = s * Math.min(1.0F, a) / Math.min(1.0F, s * a);
      return oldValue + (newValue - oldValue) * factor;
   }
}
