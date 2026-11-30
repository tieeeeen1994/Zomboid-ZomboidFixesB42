package zfix.rt;

import java.util.HashMap;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoUtils;
import zombie.popman.NetworkZombieSimulator;

/**
 * patches.ZombiePopInLog: one console line for every zombie this client first hears of while it stands on a square
 * the player can see, close by. Read with: grep "pop-in" console.txt.
 */
public final class PopIn {
   /** Tiles: farther than this is the edge of the loaded area, not "next to us". */
   private static final float NEAR = 25.0F;
   /** When this client last built each zombie ID (ms). */
   private static final HashMap<Short, Long> built = new HashMap<>();

   private PopIn() {
   }

   /** Stands in for zombie.setCurrent(square) where NetworkZombieSimulator.parseZombie builds a zombie from a packet. */
   public static void created(IsoZombie zombie, IsoGridSquare square) {
      zombie.setCurrent(square);
      try {
         log(zombie, square);
      } catch (Throwable t) {
         // a log line is never worth an error in the packet handler
      }
   }

   /** Stands in for zombie.teleportTo(x, y, z) in NetworkZombieAI.parse: the client's copy was more than 3 tiles off. */
   public static void teleported(IsoZombie zombie, float x, float y, float z) {
      float fromX = zombie.getX();
      float fromY = zombie.getY();
      float fromZ = zombie.getZ();
      boolean shown = zombie.getAlpha(0) > 0.0F;
      zombie.teleportTo(x, y, z);
      try {
         logTeleport(zombie, fromX, fromY, fromZ, shown);
      } catch (Throwable t) {
         // a log line is never worth an error in the packet handler
      }
   }

   private static void logTeleport(IsoZombie zombie, float fromX, float fromY, float fromZ, boolean shown) {
      IsoGridSquare square = zombie.getCurrentSquare();
      for (int i = 0; i < IsoPlayer.numPlayers; i++) {
         IsoPlayer player = IsoPlayer.players[i];
         if (player == null || player.isDead()) {
            continue;
         }
         float distance = IsoUtils.DistanceTo(player.getX(), player.getY(), zombie.getX(), zombie.getY());
         if (distance > NEAR) {
            continue;
         }
         // gap: ms since this zombie's last packet (IsoZombie.lastRemoteUpdate, counted per game frame); 200 = on time
         System.out.println("[ZomboidFixesB42] pop-in teleport id=" + zombie.onlineId + " dist=" + Math.round(distance)
            + " jump=" + Math.round(IsoUtils.DistanceTo(fromX, fromY, zombie.getX(), zombie.getY()))
            + (Math.floor(fromZ) != Math.floor(zombie.getZ()) ? " levels=" + (int)Math.floor(fromZ) + "->" + (int)Math.floor(zombie.getZ()) : "")
            + " gap=" + zombie.lastRemoteUpdate + "ms" + (shown ? " was-shown" : " was-hidden")
            + (square != null && square.isCanSee(i) ? " in-view" : " out-of-view")
            + " at " + (int)zombie.getX() + "," + (int)zombie.getY());
         return;
      }
   }

   private static void log(IsoZombie zombie, IsoGridSquare square) {
      long now = System.currentTimeMillis();
      if (built.size() > 8192) {
         built.clear();
      }
      Long before = built.put(zombie.onlineId, now);
      for (int i = 0; i < IsoPlayer.numPlayers; i++) {
         IsoPlayer player = IsoPlayer.players[i];
         if (player == null || player.isDead() || square == null || !square.isCanSee(i)) {
            continue;
         }
         float distance = IsoUtils.DistanceTo(player.getX(), player.getY(), zombie.getX(), zombie.getY());
         if (distance > NEAR) {
            continue;
         }
         // mine: the server just made this client its owner (new on the server, or handed over by a player whose
         // updates never reached us). other: another player's zombie whose first relayed update arrives only now.
         // again: this client had it before and dropped it (no update for 5 s, or its chunk unloaded).
         boolean mine = NetworkZombieSimulator.getInstance().isZombieSimulated(zombie.onlineId);
         System.out.println("[ZomboidFixesB42] pop-in id=" + zombie.onlineId + " dist=" + Math.round(distance) + " level=" + square.getZ()
            + " owner=" + (mine ? "mine" : "other") + (before == null ? " first" : " again after " + (now - before) / 1000L + "s")
            + (square.getRoom() != null ? " indoors" : " outdoors") + " at " + square.getX() + "," + square.getY());
         return;
      }
   }
}
