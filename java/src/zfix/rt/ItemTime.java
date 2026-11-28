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
   /** The speed and real seconds of the item update running now (serverStep), for cooking in the same Food.update. */
   private static float lastEffective = 1.0F;
   private static float lastSeconds = ENGINE_UPDATE_S;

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
      lastSeconds = timeDelta;
      return gameTime.getMultiplierFromTimeDelta(timeDelta) * lastEffective;
   }

   /**
    * patches.FastForwardItems.INTERVAL: IsoCell.updateInternal runs a server's ProcessItems once its real ms since the
    * last run pass this (vanilla 5000). At speed S it is 5000 / S, so each update spans about the game time one spans at
    * 1x and food heats and cooks in small steps (at 40x every 2nd 100 ms tick) instead of 40 game minutes at once.
    */
   public static long serverItemsIntervalMs() {
      float s = clampSpeed(GameTime.getInstance().getTrueMultiplier());
      return s <= 1.0F ? 5000L : (long) (5000.0F / s);
   }

   /**
    * Food.update: cooking adds one step per item update in which the clock's minute changed. At 1x a server update spans
    * a game minutes (5.1 s of clock) and adds one step, so cooking makes min(1, a) / a steps per game minute. This
    * update spans g game minutes (its real gap x the speed that held over it, from serverStep, which ran first in
    * Food.update) and vanilla adds a step with chance min(1, g); an increase of cookingTime is scaled so the steps per
    * game minute stay what 1x gives. Exactly vanilla at 1x. A decrease or reset is left alone.
    */
   public static float cooking(float newValue, float oldValue) {
      // single player and clients update food every frame, so their cooking already keeps up
      if (!GameServer.server || newValue <= oldValue) {
         return newValue;
      }
      float s = lastEffective;
      if (s <= 1.0F) {
         return newValue;
      }
      float perSecond = 1440.0F / (GameTime.getInstance().getMinutesPerDay() * 60.0F);
      float a = perSecond * ENGINE_UPDATE_S;
      float g = perSecond * lastSeconds * s;
      if (g <= 0.0F) {
         return newValue;
      }
      float factor = g * Math.min(1.0F, a) / a / Math.min(1.0F, g);
      return oldValue + (newValue - oldValue) * factor;
   }
}
