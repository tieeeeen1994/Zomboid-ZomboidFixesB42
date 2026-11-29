package zfix.rt;

import java.util.ArrayList;
import zombie.network.GameServer;
import zombie.network.ServerOptions;

/**
 * patches.VehicleSpeedLimit, the server option part: SpeedLimit up to 200 km/h, sent so that games without the
 * add-on still get a value they accept.
 */
public final class SpeedLimitOption {
   /** The extra entry a server sends behind the vanilla options. Games without the add-on ignore unknown names. */
   public static final String KEY = "ZomboidFixesB42.SpeedLimit";
   /** Vanilla's maximum: a game without the add-on refuses anything above it and keeps its old value (70 at first). */
   private static final double VANILLA_MAX = 150.0;

   private SpeedLimitOption() {
   }

   private static boolean above(ServerOptions options) {
      return GameServer.server && options.speedLimit.getValue() > VANILLA_MAX;
   }

   /** Stands in for getPublicOptions() where the server writes the options to a client: ours appended when above 150. */
   public static ArrayList<String> publicOptions(ServerOptions options) {
      ArrayList<String> list = options.getPublicOptions();
      if (!above(options)) {
         return list;
      }
      ArrayList<String> copy = new ArrayList<>(list);
      copy.add(KEY);
      return copy;
   }

   /** Stands in for getOption(key) there: SpeedLimit itself held to 150 for games without the add-on, ours the real value. */
   public static String value(ServerOptions options, String key) {
      if (KEY.equals(key)) {
         return options.speedLimit.getValueAsString();
      }
      if ("SpeedLimit".equals(key) && above(options)) {
         return String.valueOf(VANILLA_MAX);
      }
      return options.getOption(key);
   }

   /** The start of ServerOptions.putOption (a client receiving the options): true when it was ours, now applied. */
   public static boolean put(String key, String value) {
      if (!KEY.equals(key)) {
         return false;
      }
      ServerOptions.instance.speedLimit.parse(value);
      return true;
   }
}
