package zfix.rt;

import java.nio.file.Files;
import java.nio.file.Path;
import zombie.Lua.LuaManager;
import zombie.network.GameServer;

/** patches.MainMenu: runs the add-on's menu.lua after the game's own client Lua, on clients only. */
public final class MenuLua {
   private MenuLua() {
   }

   public static void run() {
      if (GameServer.server) {
         return;
      }
      try {
         Path file = Path.of(System.getProperty("zfix.dir", ""), "menu.lua").toAbsolutePath();
         if (Files.isRegularFile(file)) {
            LuaManager.RunLua(file.toString(), false);
         }
      } catch (Throwable t) {
         System.out.println("[ZomboidFixesB42] menu.lua: " + t);
      }
   }
}
