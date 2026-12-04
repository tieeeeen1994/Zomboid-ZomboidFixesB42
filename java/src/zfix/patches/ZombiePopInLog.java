package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * For testing: zombies that appear next to players on a server (42.22.2, traced 2026-11-28 / 29, cause not settled).
 *
 * What the code says. A client knows a zombie only once a packet names it: the server sends a zombie's data to the
 * client it makes the owner (NetworkZombieManager.updateAuth: the target's client, else the nearest player within
 * range / 2 chunks; ZombieList + zombiesRequest), and to every other client only by relaying the owner's own updates
 * (NetworkZombiePacker.getZombieData: zombiesProcessing, within (range / 2) x 10 tiles), which the owner sends every
 * 200 ms with another player within 120 tiles and every 4 s without (ZombieSynchronizationPacket.hasNeighborPlayer).
 * NetworkZombieSimulator.parseZombie builds the zombie on the first packet, at full alpha when its square is in view.
 * A remote zombie with no update for 5 s is removed again (IsoZombie.update, "removing stale zombie 5000", 538 lines in
 * eight of the user's sessions). So a zombie can pop in close by because the server only just made it real, because
 * its owner's updates did not arrive (the owner's client stalled, lost packets), or because it was dropped as stale
 * and came back. Nothing in the logs tells these apart.
 *
 * This patch only reports: the setCurrent call in parseZombie's build branch goes through zfix.rt.PopIn.created, which
 * prints one "[ZomboidFixesB42] pop-in ..." line to console.txt for a zombie built within 25 tiles on a square the
 * player sees, with who owns it and whether this client had it before. Client only, off unless switched on.
 *
 * TELEPORT (2026-12-01): a session with pop-ins seen by everyone logged no pop-in line, so the zombies already existed
 * on the client. NetworkZombieAI.parse (every packet for a zombie the client has) teleports it to the packet's position
 * when the client's copy is more than 3 tiles off (or on another level without stairs): a zombie whose owner's updates
 * came late jumps in one frame. That teleportTo call goes through zfix.rt.PopIn.teleported, which prints a
 * "[ZomboidFixesB42] pop-in teleport ..." line for jumps within 25 tiles of the player, with the jump length and
 * IsoZombie.lastRemoteUpdate (ms since its last packet, game-frame counted, still unreset there).
 *
 * SERVER (2026-12-05): three sessions' client logs (2026-12-01 to 12-04) showed 1,322 teleports of 3-5 tiles with the
 * packets on time (copies drifting, not stalls) and 117 zombies built in view, in clusters of consecutive IDs
 * (up to ~50 at once), nearly all owned by another player and new to this client, while the user saw them appear as
 * another player came into the area. In the code, a zombie targeting player B goes to B's client ahead of a nearer
 * player (NetworkZombieManager.updateAuth), B's client sends only zombies it has built on loaded squares, and the
 * server relays nothing else (NetworkZombiePacker.getZombieData). On the server, NetworkZombiePacker.send's call
 * to getZombieData goes through zfix.rt.PopInServer.zombieData ("pop-in relay" for a zombie's first relay to a player
 * within 25 tiles, "pop-in silent" every 10 s for zombies near a player whose owner has sent nothing for 5 s), and
 * parseZombie's "zombie.lastRemoteUpdate = 0" through PopInServer.ownerUpdate (when each owner update arrived).
 */
public final class ZombiePopInLog {
   private static final ClassDesc ZOMBIE = ClassDesc.ofInternalName("zombie/characters/IsoZombie");
   private static final ClassDesc SQUARE = ClassDesc.ofInternalName("zombie/iso/IsoGridSquare");
   private static final ClassDesc RUNTIME = ClassDesc.ofInternalName("zfix/rt/PopIn");

   public static final Patch PATCH = new Patch(
      "ZombiePopInLog",
      "zombie/popman/NetworkZombieSimulator",
      "parseZombie", "(Lzombie/core/network/ByteBufferReader;Lzombie/network/IConnection;)V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace NetworkZombieSimulator
      Set.of("17858cc2156bb76b"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof InvokeInstruction i && i.owner().asSymbol().equals(ZOMBIE) && i.name().equalsString("setCurrent")) {
               // stack: zombie, square
               b.invokestatic(RUNTIME, "created", MethodTypeDesc.of(ConstantDescs.CD_void, ZOMBIE, SQUARE));
               return;
            }
            b.with(e);
         }
      });

   public static final Patch TELEPORT = new Patch(
      "ZombiePopInLog",
      "zombie/characters/NetworkZombieAI",
      "parse", "(Lzombie/network/packets/character/ZombiePacket;)V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace NetworkZombieAI
      Set.of("df1394880b1b4009"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof InvokeInstruction i && i.name().equalsString("teleportTo")
               && i.typeSymbol().equals(MethodTypeDesc.of(ConstantDescs.CD_void, ConstantDescs.CD_float, ConstantDescs.CD_float, ConstantDescs.CD_float))) {
               // stack: zombie, x, y, z
               b.invokestatic(RUNTIME, "teleported", MethodTypeDesc.of(ConstantDescs.CD_void, ZOMBIE, ConstantDescs.CD_float, ConstantDescs.CD_float, ConstantDescs.CD_float));
               return;
            }
            b.with(e);
         }
      });

   private static final ClassDesc PACKER = ClassDesc.ofInternalName("zombie/popman/NetworkZombiePacker");
   private static final ClassDesc SERVER = ClassDesc.ofInternalName("zfix/rt/PopInServer");

   public static final Patch RELAY = new Patch(
      "ZombiePopInLog",
      "zombie/popman/NetworkZombiePacker",
      "send", "(Lzombie/core/raknet/UdpConnection;)V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace NetworkZombiePacker
      Set.of("cb8a767e324177d1"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof InvokeInstruction i && i.owner().asSymbol().equals(PACKER) && i.name().equalsString("getZombieData")) {
               // stack: packer, connection, packet
               b.invokestatic(SERVER, "zombieData", MethodTypeDesc.of(ConstantDescs.CD_int, PACKER,
                  ClassDesc.ofInternalName("zombie/core/raknet/UdpConnection"),
                  ClassDesc.ofInternalName("zombie/network/packets/character/ZombieSynchronizationPacket")));
               return;
            }
            b.with(e);
         }
      });

   public static final Patch OWNER = new Patch(
      "ZombiePopInLog",
      "zombie/popman/NetworkZombiePacker",
      "parseZombie", "(Lzombie/core/network/ByteBufferReader;Lzombie/network/IConnection;)V",
      // 42.22.2 (3d39148846), the game's code
      Set.of("7c1dbcfa9718af4b"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof FieldInstruction f && f.opcode() == Opcode.PUTFIELD && f.owner().asSymbol().equals(ZOMBIE)
               && f.name().equalsString("lastRemoteUpdate")) {
               // stack: zombie, value
               b.invokestatic(SERVER, "ownerUpdate", MethodTypeDesc.of(ConstantDescs.CD_void, ZOMBIE, ConstantDescs.CD_short));
               return;
            }
            b.with(e);
         }
      });

   private ZombiePopInLog() {
   }
}
