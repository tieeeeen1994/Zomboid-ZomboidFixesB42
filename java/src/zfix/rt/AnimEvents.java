package zfix.rt;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import zombie.GameTime;
import zombie.characters.IsoPlayer;
import zombie.core.NetTimedAction;

/**
 * patches.FastForwardAnimEvents: the whole of AnimEventEmulator.update, run on a clock that follows the game speed.
 *
 * Each event keeps the game milliseconds since its last firing (since it was asked for, for the first): every update
 * adds the real milliseconds since the last update times the speed (GameTime's multiplier, at least 1). A repeating
 * event fires when that reaches its period; at 1x it then starts again from 0, as vanilla's `time = now` does, so
 * normal speed fires exactly as vanilla. Above 1x it keeps the remainder and fires as many periods as passed (at most
 * MAX_PER_UPDATE), the ones after the first only while the action is still running (getProgress() < 1, the event not
 * removed by an animEvent that stopped it). A once event fires once its delay has passed on that clock. Events due in
 * the same update fire shortest period or delay first (a rack's rackBullet before its rackingFinished). Events are still
 * forgotten after AnimEventEmulator.getDurationMax of real time, as vanilla.
 *
 * The Fast Timed Actions cheat (IsoPlayer.isTimedActionInstant): several actions shrink their event period with the
 * action's length (ISHutchGrabEgg: (eggs + 5) x 20 ms with a 20 ms event), and vanilla fires at most one event per
 * server update (about 10 a second), so the action ends with most of its work undone. A cheating player's events
 * get the catch-up at any speed. Everyone else at normal speed stays exactly vanilla.
 *
 * Fast forward can start, change or stop at any moment, mid-action included: the clock simply runs faster from the
 * next update. The fields of AnimEventEmulator$AnimEvent are private, so they are read by reflection (game classes are
 * in the unnamed module).
 */
public final class AnimEvents {
   private static final int MAX_PER_UPDATE = 60;
   private static final long DURATION_MAX = 1800000L;

   private static final class State {
      long last;
      double sinceFire;
      boolean done;
   }

   private static final IdentityHashMap<Object, State> STATES = new IdentityHashMap<>();
   private static Field fAction, fEvent, fParameter, fStart, fDuration, fOnce, fPlayer;

   private AnimEvents() {
   }

   private static Field field(Class<?> c, String name) throws NoSuchFieldException {
      Field f = c.getDeclaredField(name);
      f.setAccessible(true);
      return f;
   }

   public static void update(ArrayList<Object> events) {
      try {
         if (fAction == null && !events.isEmpty()) {
            Class<?> c = events.get(0).getClass();
            fAction = field(c, "action");
            fEvent = field(c, "event");
            fParameter = field(c, "parameter");
            fStart = field(c, "start");
            fDuration = field(c, "duration");
            fOnce = field(c, "isOnce");
            fPlayer = field(NetTimedAction.class.getSuperclass(), "player"); // zombie.core.Action (package-private)
         }
         long now = GameTime.getServerTimeMills();
         float speed = Math.max(1.0F, GameTime.getInstance().getTrueMultiplier());

         // shortest period or delay first; equal ones in the order asked (List.sort is stable)
         List<Object> due = new ArrayList<>(events);
         due.sort((a, b) -> Long.compare(longOf(fDuration, a), longOf(fDuration, b)));
         for (Object e : due) {
            NetTimedAction action = (NetTimedAction) fAction.get(e);
            if (action == null) {
               continue;
            }
            State s = STATES.computeIfAbsent(e, k -> {
               State n = new State();
               n.last = longOf(fStart, k);
               return n;
            });
            s.sinceFire += (now - s.last) * (double) speed;
            s.last = now;
            if (s.done) {
               continue;
            }
            long duration = longOf(fDuration, e);
            String event = (String) fEvent.get(e);
            String parameter = (String) fParameter.get(e);
            if (fOnce.getBoolean(e)) {
               if (s.sinceFire >= duration) {
                  s.done = true;
                  action.animEvent(event, parameter);
               }
               continue;
            }
            if (s.sinceFire < duration) {
               continue;
            }
            if ((speed <= 1.0F && !instant(action)) || duration <= 0) {
               s.sinceFire = 0; // vanilla: the next period counts from now
               action.animEvent(event, parameter);
               continue;
            }
            int fired = 0;
            while (s.sinceFire >= duration && fired < MAX_PER_UPDATE) {
               if (fired > 0 && (action.getProgress() >= 1.0F || !events.contains(e))) {
                  s.sinceFire = 0;
                  break;
               }
               s.sinceFire -= duration;
               fired++;
               action.animEvent(event, parameter);
            }
         }
         events.removeIf(e -> now >= longOf(fStart, e) + DURATION_MAX);
         IdentityHashMap<Object, Boolean> alive = identity(events);
         STATES.keySet().removeIf(k -> !alive.containsKey(k));
      } catch (ReflectiveOperationException ex) {
         throw new IllegalStateException(ex);
      }
   }

   /** The action's player has the Fast Timed Actions cheat on. */
   private static boolean instant(NetTimedAction action) {
      try {
         Object player = fPlayer.get(action);
         IsoPlayer p = player instanceof zombie.network.fields.character.Player cp ? cp.getPlayer() : null;
         return p != null && p.isTimedActionInstant();
      } catch (IllegalAccessException ex) {
         return false;
      }
   }

   private static IdentityHashMap<Object, Boolean> identity(List<Object> events) {
      IdentityHashMap<Object, Boolean> m = new IdentityHashMap<>();
      for (Object e : events) {
         m.put(e, Boolean.TRUE);
      }
      return m;
   }

   private static long longOf(Field f, Object e) {
      try {
         return f.getLong(e);
      } catch (IllegalAccessException ex) {
         throw new IllegalStateException(ex);
      }
   }
}
