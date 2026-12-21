package zfix.rt;

import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.util.ArrayList;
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
               command.add(place(command), "-javaagent:" + abs);
               System.out.println("[ZomboidFixesB42] hosted server started with the Java add-on: " + abs);
               break;
            }
         }
      } catch (Throwable t) {
         System.out.println("[ZomboidFixesB42] hosted server started without the Java add-on: " + t);
      }
      return command;
   }

   /**
    * Where ours goes: behind the agents already in the command, else right after the java path. PZ Optimization puts its
    * own agent at index 1 just before this runs (pzopt.CoopAgent.addAgent in its CoopMaster), and up to 4.3.6 ours went
    * to index 1 too, so the hosted server started ours first. PZ Optimization's transformer returns its own class file
    * whatever bytes it is given: every patch of a class it replaces was lost there while agent.log said "on" (found
    * 2026-12-21 with a probe agent: GameTime, IsoAnimal, Food, ServerMap).
    */
   static int place(List<String> command) {
      int at = 1;
      for (int i = 1; i < command.size(); i++) {
         if (command.get(i).startsWith("-javaagent:")) {
            at = i + 1;
         }
      }
      return Math.min(at, command.size());
   }

   /** Self-check, run by build.sh. */
   public static void main(String[] args) {
      check(List.of("java", "-Xmx1g", "zombie.network.GameServer"), 1);
      check(List.of("java", "-javaagent:C:/game/pzopt/agent/pzopt-agent.jar", "-Xmx1g", "zombie.network.GameServer"), 2);
      check(List.of("java"), 1);
      check(List.of(), 0);
      System.out.println("HostAgent: ok");
   }

   private static void check(List<String> command, int want) {
      int at = place(new ArrayList<>(command));
      if (at != want) {
         throw new AssertionError(command + ": " + at + ", not " + want);
      }
   }
}
