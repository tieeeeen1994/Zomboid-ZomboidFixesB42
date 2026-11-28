package zfix.rt;

import zombie.core.network.ByteBufferReader;
import zombie.network.IConnection;
import zombie.network.PZNetKahluaTableImpl;

/** patches.TimedActionReject: NetTimedAction.parse's actionArgs.load, false when it throws (then the server rejects). */
public final class SafeArgs {
   private SafeArgs() {
   }

   public static boolean load(PZNetKahluaTableImpl args, ByteBufferReader b, IConnection connection) {
      try {
         args.load(b, connection);
         return true;
      } catch (Throwable t) {
         System.out.println("[ZomboidFixesB42] TimedActionReject: an action's arguments could not be read, rejected: " + t);
         return false;
      }
   }
}
