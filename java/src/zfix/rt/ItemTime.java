package zfix.rt;

import zombie.GameTime;
import zombie.network.GameServer;

/** patches.FastForwardItems: what a server's item update does over time, at the game speed. */
public final class ItemTime {
   /** ProcessItems runs on the first 100 ms server update past 5000 ms (IsoCell.update). */
   private static final float ENGINE_UPDATE_S = 5.1F;

   private ItemTime() {
   }

   private static float speed(GameTime gameTime) {
      return Math.max(1.0F, gameTime.getTrueMultiplier());
   }

   /** InventoryItem.calculateTimeMultiplier (server): the real-time step times the game speed. */
   public static float serverStep(GameTime gameTime, float timeDelta) {
      return gameTime.getMultiplierFromTimeDelta(timeDelta) * speed(gameTime);
   }

   /**
    * Food.update: cooking adds one step per item update in which the clock's minute changed, and a server updates items
    * every ENGINE_UPDATE_S real seconds. At normal speed one update spans a game minutes and adds min(1, a) steps; at
    * speed S it should add S x min(1, a) (S updates' worth) but adds min(1, S x a). An increase of cookingTime is scaled
    * by that ratio: exactly 1 at normal speed. A decrease or reset is left alone.
    */
   public static float cooking(float newValue, float oldValue) {
      // single player and clients update food every frame, so their cooking already keeps up
      if (!GameServer.server || newValue <= oldValue) {
         return newValue;
      }
      GameTime gameTime = GameTime.getInstance();
      float s = speed(gameTime);
      if (s <= 1.0F) {
         return newValue;
      }
      float a = 1440.0F / (gameTime.getMinutesPerDay() * 60.0F) * ENGINE_UPDATE_S;
      float factor = s * Math.min(1.0F, a) / Math.min(1.0F, s * a);
      return oldValue + (newValue - oldValue) * factor;
   }
}
