package zfix.rt;

import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.util.List;

/** HostedServer: the hosted server's command gets this add-on's -javaagent, as this game was started with it. */
public final class HostAgent {
   private HostAgent() {
   }

   public static List<String> withAgent(List<String> command) {
      try {
         for (String arg : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
            if (arg.startsWith("-javaagent:") && arg.contains("zfix-agent.jar") && !command.contains(arg)) {
               // absolute: the launcher's path is relative to the game folder
               String jar = arg.substring("-javaagent:".length());
               int opts = jar.indexOf('=');
               String path = opts < 0 ? jar : jar.substring(0, opts);
               String abs = Path.of(path).toAbsolutePath().toString() + (opts < 0 ? "" : jar.substring(opts));
               command.add(1, "-javaagent:" + abs);
               System.out.println("[ZomboidFixesB42] hosted server started with the Java add-on: " + abs);
               break;
            }
         }
      } catch (Throwable t) {
         System.out.println("[ZomboidFixesB42] hosted server started without the Java add-on: " + t);
      }
      return command;
   }
}
