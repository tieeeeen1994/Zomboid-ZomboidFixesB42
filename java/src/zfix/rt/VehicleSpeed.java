package zfix.rt;

import zombie.network.GameClient;
import zombie.network.ServerOptions;

/** patches.VehicleSpeedLimit: the top speed BaseVehicle.updateVelocityMultiplier holds a wheeled car to, in m/s. */
public final class VehicleSpeed {
   /** Vanilla's cap: 34 m/s = 122.4 km/h. */
   private static final float VANILLA = 34.0F;

   private VehicleSpeed() {
   }

   /**
    * Stands in for the constant 34. While the car ploughs through bushes or fences (breakingSlowFactor > 0) vanilla's
    * number stays, so the slow-down is what it was. Otherwise: on a client the server's SpeedLimit (km/h), never under
    * vanilla's 34 (a lower SpeedLimit cuts the engine but never capped coasting); in single player no cap.
    */
   public static float cap(float breakingSlowFactor) {
      if (breakingSlowFactor > 0.0F) {
         return VANILLA;
      }
      if (GameClient.client) {
         return Math.max(VANILLA, (float) ServerOptions.instance.speedLimit.getValue() / 3.6F);
      }
      return 100000.0F;
   }
}
