package zfix.rt;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import se.krka.kahlua.vm.JavaFunction;
import zombie.Lua.LuaManager;
import zombie.network.GameServer;

/**
 * patches.MainMenu: runs the add-on's menu.lua after the game's own client Lua, on clients only.
 *
 * menu.lua reads ZomboidFixesB42_java_status.txt and writes ZomboidFixesB42_java.ini in <Zomboid>/Lua through
 * zfixReadFile(name) / zfixWriteFile(name, text), set here. 42.23.0-RC3 on, getFileReader / getFileWriter throw for
 * Lua that is in no mod folder ("getFileWriter is only for mods", LuaManager.legacyModStorage, traced in RC4), and
 * menu.lua is in the game folder; vanilla's own files moved to the GameFile enum, which names only vanilla's.
 */
public final class MenuLua {
   private static final String STATUS = "ZomboidFixesB42_java_status.txt";
   private static final String SWITCHES = "ZomboidFixesB42_java.ini";

   private MenuLua() {
   }

   public static void run() {
      if (GameServer.server) {
         return;
      }
      try {
         Path file = Path.of(System.getProperty("zfix.dir", ""), "menu.lua").toAbsolutePath();
         if (Files.isRegularFile(file)) {
            LuaManager.env.rawset("zfixReadFile", (JavaFunction) MenuLua::read);
            LuaManager.env.rawset("zfixWriteFile", (JavaFunction) MenuLua::write);
            LuaManager.RunLua(file.toString(), false);
         }
      } catch (Throwable t) {
         System.out.println("[ZomboidFixesB42] menu.lua: " + t);
      }
   }

   /** Only the menu's two files, in <Zomboid>/Lua (the folder the agent reads them from). */
   private static Path luaFile(Object name) {
      if (!STATUS.equals(name) && !SWITCHES.equals(name)) {
         throw new IllegalArgumentException("zfix menu: not one of its files: " + name);
      }
      return Path.of(System.getProperty("zfix.zomboid", ""), "Lua", (String) name);
   }

   /** zfixReadFile(name): the file's text, or nil when it is missing or unreadable. */
   private static int read(se.krka.kahlua.vm.LuaCallFrame frame, int nArguments) {
      Path p = luaFile(frame.get(0));
      try {
         return Files.isRegularFile(p) ? frame.push(Files.readString(p, StandardCharsets.UTF_8)) : frame.pushNil();
      } catch (IOException e) {
         System.out.println("[ZomboidFixesB42] menu.lua: " + e);
         return frame.pushNil();
      }
   }

   /** zfixWriteFile(name, text): replaces the file; true when written. */
   private static int write(se.krka.kahlua.vm.LuaCallFrame frame, int nArguments) {
      Path p = luaFile(frame.get(0));
      try {
         Files.createDirectories(p.getParent());
         Files.writeString(p, String.valueOf(frame.get(1)), StandardCharsets.UTF_8);
         return frame.push(Boolean.TRUE);
      } catch (IOException e) {
         System.out.println("[ZomboidFixesB42] menu.lua: " + e);
         return frame.push(Boolean.FALSE);
      }
   }
}
