package zfix.rt;

import java.util.ArrayList;
import java.util.WeakHashMap;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.core.raknet.UdpConnection;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoUtils;
import zombie.iso.IsoWorld;
import zombie.network.GameServer;
import zombie.network.packets.character.ZombieSynchronizationPacket;
import zombie.popman.NetworkZombiePacker;

/**
 * patches.ZombiePopInLog, server side: which zombies reach a player's game late, and why. Read with
 * grep "pop-in" server-console.txt (or console.txt on a hosted game's server).
 *
 * The server relays a zombie to a player only in a frame where the zombie's owner (the player whose game simulates
 * it) sent an update for it (NetworkZombiePacker.getZombieData, zombiesProcessing). An owner only sends zombies its
 * game has built (NetworkZombieSimulator.send), and builds one only on a loaded square, while the owner rule
 * (NetworkZombieManager.updateAuth) gives a zombie to the client of the player it targets ahead of a nearer player.
 * Two lines test that:
 *   "pop-in relay": the first relay of a zombie to a player within 25 tiles (or the first after 5 s without one, when
 *   that game dropped it as stale), with whose it is, since when, and the gap since its owner's previous update.
 *   "pop-in silent": every 10 s, zombies within 25 tiles of a player whose owner (someone else) has sent nothing for
 *   them for 5 s or more: invisible to that player until the owner starts sending.
 */
public final class PopInServer {
   private static final float NEAR = 25.0F;
   /** An owner with another player close by sends every 200 ms (every 3.8 s at most otherwise); a client drops a remote zombie after 5 s. */
   private static final long SILENT_MS = 5000L;
   private static final long SCAN_MS = 10000L;
   private static final int MAX_SILENT_LINES = 12;
   /** Per online ID: which zombie (identity hash) the next two describe, its owner's last packet (ms), the gap before that one (-1 = first). */
   private static final int[] who = new int[65536];
   private static final long[] ownerPacket = new long[65536];
   private static final long[] ownerGap = new long[65536];
   /** Per online ID: the silence already reported (its start), so one silence gives one line. */
   private static final long[] silentFrom = new long[65536];
   /** Per connection, per online ID: when the zombie was last relayed to it (ms). */
   private static final WeakHashMap<UdpConnection, long[]> relayed = new WeakHashMap<>();
   private static long nextScan;

   private PopInServer() {
   }

   /** Stands in for "zombie.lastRemoteUpdate = 0" in NetworkZombiePacker.parseZombie: an update from the zombie's owner. */
   public static void ownerUpdate(IsoZombie zombie, short value) {
      zombie.lastRemoteUpdate = value;
      int i = zombie.onlineId & 0xFFFF;
      int id = System.identityHashCode(zombie);
      long now = System.currentTimeMillis();
      ownerGap[i] = who[i] == id ? now - ownerPacket[i] : -1L;
      who[i] = id;
      ownerPacket[i] = now;
   }

   /** Stands in for this.getZombieData(connection, packet) in NetworkZombiePacker.send (every connection, every frame). */
   public static int zombieData(NetworkZombiePacker packer, UdpConnection connection, ZombieSynchronizationPacket packet) {
      int count = packer.getZombieData(connection, packet);
      try {
         relays(connection, packet);
         scan();
      } catch (Throwable t) {
         // a log line is never worth an error in the server's zombie sync
      }
      return count;
   }

   private static void relays(UdpConnection connection, ZombieSynchronizationPacket packet) {
      if (packet.sendQueue.isEmpty()) {
         return;
      }
      long now = System.currentTimeMillis();
      long[] last = relayed.computeIfAbsent(connection, k -> new long[65536]);
      for (IsoZombie zombie : packet.sendQueue) {
         if (zombie.getOwner() == connection) {
            continue; // its own zombie's data (zombiesRequest), not a relay
         }
         int i = zombie.onlineId & 0xFFFF;
         long before = last[i];
         last[i] = now;
         if (before != 0L && now - before < SILENT_MS) {
            continue;
         }
         IsoPlayer near = nearest(connection, zombie);
         if (near == null) {
            continue;
         }
         boolean known = who[i] == System.identityHashCode(zombie);
         System.out.println("[ZomboidFixesB42] pop-in relay id=" + zombie.onlineId + " to=" + near.getUsername()
            + " dist=" + Math.round(distance(near, zombie)) + owner(zombie, now)
            + " ownerGap=" + (known && ownerGap[i] >= 0L ? ownerGap[i] + "ms" : "first")
            + " prevRelay=" + (before == 0L ? "never" : (now - before) / 1000L + "s") + place(zombie));
      }
   }

   private static void scan() {
      long now = System.currentTimeMillis();
      if (now < nextScan) {
         return;
      }
      nextScan = now + SCAN_MS;
      ArrayList<IsoZombie> zombies = IsoWorld.instance.currentCell.getZombieList();
      int lines = 0;
      int more = 0;
      for (int n = 0; n < zombies.size(); n++) {
         IsoZombie zombie = zombies.get(n);
         UdpConnection owner = zombie.getOwner();
         if (owner == null || zombie.isDead() || zombie.onlineId == -1) {
            continue;
         }
         int i = zombie.onlineId & 0xFFFF;
         long sent = who[i] == System.identityHashCode(zombie) ? ownerPacket[i] : 0L;
         long from = Math.max(sent, zombie.lastChangeOwner);
         if (now - from < SILENT_MS || silentFrom[i] == from) {
            continue;
         }
         IsoPlayer near = null;
         float best = NEAR;
         for (UdpConnection c : GameServer.udpEngine.connections) {
            if (c == null || c == owner || !c.isFullyConnected()) {
               continue;
            }
            IsoPlayer p = nearest(c, zombie);
            if (p != null && distance(p, zombie) <= best) {
               near = p;
               best = distance(p, zombie);
            }
         }
         if (near == null) {
            continue;
         }
         silentFrom[i] = from;
         if (lines >= MAX_SILENT_LINES) {
            more++;
            continue;
         }
         lines++;
         System.out.println("[ZomboidFixesB42] pop-in silent id=" + zombie.onlineId + " near=" + near.getUsername()
            + " dist=" + Math.round(best) + owner(zombie, now) + " silentFor=" + (now - from) / 1000L + "s"
            + (sent < zombie.lastChangeOwner ? " never-sent" : "") + place(zombie));
      }
      if (more > 0) {
         System.out.println("[ZomboidFixesB42] pop-in silent +" + more + " more zombies");
      }
   }

   /** " owner=name ownerDist=n ownedFor=ns target=name(owner)|none" */
   private static String owner(IsoZombie zombie, long now) {
      UdpConnection owner = zombie.getOwner();
      IsoPlayer op = zombie.getOwnerPlayer();
      if (op == null && owner != null) {
         op = nearest(owner, zombie, Float.MAX_VALUE);
      }
      String target = "none";
      if (zombie.target instanceof IsoPlayer tp) {
         target = tp.getUsername() + (owner != null && GameServer.getConnectionFromPlayer(tp) == owner ? "(owner)" : "");
      } else if (zombie.target != null) {
         target = zombie.target.getClass().getSimpleName();
      }
      return " owner=" + (op != null ? op.getUsername() : owner != null ? owner.getUserName() : "none")
         + (op != null ? " ownerDist=" + Math.round(distance(op, zombie)) : "")
         + " ownedFor=" + (zombie.lastChangeOwner > 0L ? (now - zombie.lastChangeOwner) / 1000L + "s" : "?")
         + " target=" + target;
   }

   private static String place(IsoZombie zombie) {
      IsoGridSquare square = zombie.getCurrentSquare();
      return (square != null && square.getRoom() != null ? " indoors" : " outdoors")
         + " at " + (int)zombie.getX() + "," + (int)zombie.getY() + "," + (int)Math.floor(zombie.getZ());
   }

   private static IsoPlayer nearest(UdpConnection connection, IsoZombie zombie) {
      return nearest(connection, zombie, NEAR);
   }

   private static IsoPlayer nearest(UdpConnection connection, IsoZombie zombie, float range) {
      IsoPlayer best = null;
      for (IsoPlayer p : connection.players) {
         if (p != null && !p.isDead() && distance(p, zombie) <= range) {
            best = p;
            range = distance(p, zombie);
         }
      }
      return best;
   }

   private static float distance(IsoPlayer p, IsoZombie zombie) {
      return IsoUtils.DistanceTo(p.getX(), p.getY(), zombie.getX(), zombie.getY());
   }
}
