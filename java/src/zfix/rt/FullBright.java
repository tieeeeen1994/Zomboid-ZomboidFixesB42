package zfix.rt;

import zombie.debug.BooleanDebugOption;
import zombie.debug.DebugOptions;
import zombie.iso.IsoCell;
import zombie.iso.IsoChunk;
import zombie.iso.IsoChunkMap;
import zombie.iso.IsoWorld;
import zombie.iso.fboRenderChunk.FBORenderChunk;

/** patches.FullBright: the switch the Lua Full Bright power flips, and what the game's no-lighting option then answers. */
public final class FullBright {
   /** What Lua passes to getDebugOptions():setBoolean. No such option exists, so without the add-on the call does nothing. */
   public static final String SWITCH = "ZomboidFixesB42.FullBright";

   private static volatile boolean on;
   private static volatile BooleanDebugOption noLighting;

   private FullBright() {
   }

   /** The start of DebugOptions.setBoolean: our switch, and a redraw of every chunk so the change shows at once. */
   public static void set(String name, boolean value) {
      if (!SWITCH.equals(name) || value == on) {
         return;
      }
      if (noLighting == null) {
         noLighting = DebugOptions.instance.fboRenderChunk.nolighting;
      }
      on = value;
      try {
         IsoCell cell = IsoWorld.instance == null ? null : IsoWorld.instance.currentCell;
         if (cell == null) {
            return;
         }
         for (int player = 0; player < cell.chunkMap.length; player++) {
            IsoChunkMap map = cell.chunkMap[player];
            if (map == null) {
               continue;
            }
            for (int x = 0; x < IsoChunkMap.chunkGridWidth; x++) {
               for (int y = 0; y < IsoChunkMap.chunkGridWidth; y++) {
                  IsoChunk chunk = map.getChunk(x, y);
                  if (chunk != null && !chunk.lightingNeverDone[player]) {
                     chunk.getRenderLevels(player).invalidateAll(FBORenderChunk.DIRTY_REDRAW);
                  }
               }
            }
         }
      } catch (Throwable t) {
         // the chunks redraw by themselves as the player moves
      }
   }

   /** Before BooleanDebugOption.getValue returns: FBORenderChunk.NoLighting reads true while the switch is on. */
   public static boolean value(BooleanDebugOption option, boolean value) {
      return on && option == noLighting ? true : value;
   }
}
