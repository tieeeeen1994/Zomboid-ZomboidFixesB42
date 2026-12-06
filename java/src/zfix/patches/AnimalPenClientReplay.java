package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.Label;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * Clients replay an animal pen's away hours on their own copies (42.22.2, traced 2026-10-13 and 2026-11-29).
 *
 * DesignationZone.update (IsoWorld.update, every 2.5 s, on clients too) calls doMeta(hours away) when a pen comes back
 * into range, and DesignationZoneAnimal.doMeta runs updateStatsAway on this game's copies of the pen's animals: eggs,
 * feathers and dung laid on the ground, food and trough water eaten, even predator kills, all local to the client (only
 * the server sends world item changes) while the server does the same replay for real and sends its results. So a
 * player coming back sees fake eggs and feathers that cannot be picked up, missing food, and floor indices that no
 * longer match the server's. The Lua fix AnimalZoneResync repairs that afterwards, block by block, with the server.
 *
 * Fix: on a client, doMeta only rebuilds the pen's animal list (check(), its first statement) and returns. The server
 * (and single player, where GameClient.client is false) is unchanged. Client only: a server without the Java add-on
 * sends the same packets either way.
 */
public final class AnimalPenClientReplay {
   private static final ClassDesc ZONE = ClassDesc.ofInternalName("zombie/iso/areas/DesignationZoneAnimal");
   private static final ClassDesc CLIENT = ClassDesc.ofInternalName("zombie/network/GameClient");

   public static final Patch PATCH = new Patch(
      "AnimalPenClientReplay",
      "zombie/iso/areas/DesignationZoneAnimal",
      "doMeta", "(I)V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace DesignationZoneAnimal
      Set.of("67d262b65742e4f7", "b0eb123e64b9b6a1"),
      new CodeTransform() {
         @Override
         public void atStart(CodeBuilder b) {
            Label server = b.newLabel();
            b.getstatic(CLIENT, "client", ConstantDescs.CD_boolean).ifeq(server)
               .aload(0).invokevirtual(ZONE, "check", MethodTypeDesc.of(ConstantDescs.CD_void))
               .return_()
               .labelBinding(server);
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            b.with(e);
         }
      });

   private AnimalPenClientReplay() {
   }
}
