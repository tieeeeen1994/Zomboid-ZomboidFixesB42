package zfix.rt;

import zombie.GameTime;
import zombie.network.GameServer;

/** patches.FastForwardTransfers: Transaction.getDuration's result at the game speed, on a server. */
public final class TransferTime {
   private TransferTime() {
   }

   public static float scale(float durationMs) {
      if (!GameServer.server || durationMs <= 0.0F) {
         return durationMs;
      }
      float speed = GameTime.getInstance().getTrueMultiplier();
      return speed > 1.0F ? durationMs / speed : durationMs;
   }
}
