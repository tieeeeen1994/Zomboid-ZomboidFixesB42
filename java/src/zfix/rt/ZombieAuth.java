package zfix.rt;

import zombie.characters.IsoZombie;
import zombie.iso.IsoCamera;
import zombie.popman.NetworkZombieManager;

/**
 * ZombieOwnerChecks: the server's per-update owner check of a zombie nobody simulates, taken in turns.
 *
 * NetworkZombiePacker.updateAuth (42.22.2, every server update) calls NetworkZombieManager.updateAuth for every loaded
 * zombie. A zombie with an owner is looked at again at most every 2 s (`lastChangeOwner`), but one without (the far
 * ones at the edge of the loaded area, usually most) skips that limit and searches every player every update, finds
 * none and stays ownerless. With ~6,000 loaded (a horde, 2026-11-30) that was up to 8.4 s of every 10 s of the server's
 * main thread (Zomboid Fixes' server profile, ServerMap.postupdate). Here such a zombie is checked on one update in
 * SPREAD, by its online ID, so each still gets a check every 0.5 s. One with a target, one being grappled or one that
 * has an owner keeps vanilla's every-update call. An ownerless zombie is simulated by no player's game, so waiting
 * up to 0.5 s for an owner changes nothing that can be seen.
 */
public final class ZombieAuth {
   static final int SPREAD = 5;

   private ZombieAuth() {
   }

   public static void update(NetworkZombieManager manager, IsoZombie zombie) {
      if (zombie.getOwner() == null && zombie.getTarget() == null && !zombie.isDead()) {
         boolean grappled = false;
         try {
            grappled = zombie.getWrappedGrappleable().getGrappledBy() != null;
         } catch (Throwable ignored) {
         }
         if (!grappled && Math.floorMod(IsoCamera.frameState.frameCount + zombie.getOnlineID(), SPREAD) != 0) {
            return;
         }
      }
      manager.updateAuth(zombie);
   }
}
