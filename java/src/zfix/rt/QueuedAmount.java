package zfix.rt;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import se.krka.kahlua.vm.KahluaTable;
import se.krka.kahlua.vm.KahluaTableIterator;
import zombie.Lua.LuaManager;
import zombie.characters.IsoGameCharacter;
import zombie.characters.CharacterTimedActions.LuaTimedActionNew;
import zombie.entity.components.crafting.InputFlag;
import zombie.inventory.InventoryItem;
import zombie.network.GameServer;
import zombie.scripting.entity.components.crafting.CraftRecipe;
import zombie.scripting.entity.components.crafting.InputScript;

/**
 * Runtime half of patches.CraftQueuedAmount: the whole body of CraftRecipeManager.itemGetQueuedAmount.
 *
 * The game's version walks the player's Lua action queue on every call: every queued ISHandcraftAction that is not the
 * current one still waiting to start, and in each every manualInputs entry, to add up what later crafts have reserved of
 * this item (a one-item list naming it). It is called for every item every crafting test touches, and
 * CraftRecipeData.setManualInputsFor tests each manual ingredient against all the ones added before it, so the start of
 * a queued craft with M manual ingredients and Q queued crafts costs about M x M x Q x inputs Kahlua reads (100-600 ms a
 * start with a batch craft queued, pzopt profile 2026-11-28).
 *
 * Here the queue is read once per queue state into item -> the input lines reserving it, in the order the game's walk
 * meets them, and each call adds those up with the game's arithmetic, so the sums are the same floats. The state is the
 * queue table, its size, its first and last action, the current action and its craftStarted: everything the game's walk
 * reads that changes while crafting (actions are only appended, removed from the front, inserted or cleared, and a queued
 * action's manualInputs are set when it is made; the current one rewrites its own in start(), while it is still pending
 * and so not counted). On a server it returns 0, as the game's does.
 */
public final class QueuedAmount {
   private static final class Cache {
      boolean valid;
      KahluaTable actions;
      int size;
      Object first;
      Object last;
      KahluaTable current;
      Object started;
      final IdentityHashMap<Object, ArrayList<InputScript>> byItem = new IdentityHashMap<>();
   }

   private static final ThreadLocal<Cache> CACHE = ThreadLocal.withInitial(Cache::new);

   private QueuedAmount() {
   }

   /** variableInputRatio: the game's cacheData != null && cacheData.getRecipeData() != null ? its ratio : 1, worked out by
    * the patched method (getRecipeData is package-private there). */
   /** java.ini Verify=true (Agent sets zfix.verify): every call also runs the game's own walk and logs a difference. */
   private static final boolean VERIFY = Boolean.getBoolean("zfix.verify");
   private static int mismatches;

   /**
    * Scope: CraftRecipeData.setManualInputsFor (patches.CraftQueuedAmount wraps it in enter / exit, exit also on an
    * exception). Inside it only Java runs (bar a recipe's Lua OnTest, which no recipe uses to change the queue), so the
    * queue cannot change and each item's answer is kept for the rest of the call: setManualInputsFor asks about every
    * ingredient again each time it adds one, M x M calls whose queue checks alone were ~45% of a bullet craft's start.
    */
   private static final class Scope {
      int depth;
      IsoGameCharacter player;
      final IdentityHashMap<InventoryItem, float[]> answers = new IdentityHashMap<>();
   }

   private static final ThreadLocal<Scope> SCOPE = ThreadLocal.withInitial(Scope::new);

   public static void enter() {
      Scope s = SCOPE.get();
      if (s.depth++ == 0) {
         s.answers.clear();
         s.player = null;
      }
   }

   public static void exit() {
      Scope s = SCOPE.get();
      if (s.depth > 0 && --s.depth == 0) {
         s.answers.clear();
         s.player = null;
      }
   }

   /** The input whose amount is queued: 42.23 counts the consume-from-item script's (vanilla's fix), 42.22.2 the input's. */
   private static InputScript counted(InputScript inputScript) {
      return Build.V42_23 ? inputScript.getConsumeFromItemScript() : inputScript;
   }

   public static float get(IsoGameCharacter player, InventoryItem item, float variableInputRatio) {
      Scope scope = SCOPE.get();
      float fast;
      if (scope.depth > 0 && player != null && item != null && (scope.player == null || scope.player == player)) {
         scope.player = player;
         float[] known = scope.answers.get(item);
         if (known != null && Float.compare(known[0], variableInputRatio) == 0) {
            fast = known[1];
         } else {
            fast = cached(player, item, variableInputRatio);
            scope.answers.put(item, new float[] { variableInputRatio, fast });
         }
      } else {
         fast = cached(player, item, variableInputRatio);
      }
      if (VERIFY && mismatches < 20) {
         float slow = walk(player, item, variableInputRatio);
         if (Float.compare(fast, slow) != 0) {
            mismatches++;
            System.out.println("[ZomboidFixesB42] CraftQueuedAmount mismatch: " + item.getFullType() + " cached " + fast + " game " + slow);
         }
      }
      return fast;
   }

   private static float cached(IsoGameCharacter player, InventoryItem item, float variableInputRatio) {
      if (GameServer.server || player == null || item == null) {
         return 0.0F;
      }
      KahluaTable table = (KahluaTable) LuaManager.env.rawget("ISTimedActionQueue");
      KahluaTable queues = (KahluaTable) table.rawget("queues");
      KahluaTable queue = (KahluaTable) queues.rawget(player);
      if (queue == null) {
         return 0.0F;
      }
      KahluaTable actions = (KahluaTable) queue.rawget("queue");
      if (actions == null) {
         return 0.0F;
      }

      KahluaTable current = player.getCharacterActions().isEmpty() ? null : ((LuaTimedActionNew) player.getCharacterActions().get(0)).getTable();
      Object started = current == null ? null : current.rawget("craftStarted");
      int size = actions.size();
      Object first = actions.rawget(1);
      Object last = actions.rawget(size);
      Cache c = CACHE.get();
      if (!c.valid || c.actions != actions || c.size != size || c.first != first || c.last != last || c.current != current
         || !Objects.equals(c.started, started)) {
         rebuild(c, actions, current, started);
         c.actions = actions;
         c.size = size;
         c.first = first;
         c.last = last;
         c.current = current;
         c.started = started;
         c.valid = true;
      }

      ArrayList<InputScript> reserving = c.byItem.get(item);
      if (reserving == null) {
         return 0.0F;
      }
      float amount = 0.0F;
      for (int i = 0; i < reserving.size(); i++) {
         InputScript inputScript = reserving.get(i);
         if (inputScript.hasConsumeFromItem()) {
            switch (inputScript.getConsumeFromItemScript().getResourceType()) {
               case Item:
               case Energy:
                  amount += (int) counted(inputScript).getAmount();
                  break;
               case Fluid:
                  amount += counted(inputScript).getAmount();
                  break;
               default:
                  break;
            }
         } else {
            if (consumesEntireItem(inputScript, item)) {
               return Float.MAX_VALUE;
            }
            if (!inputScript.isKeep()) {
               float variableAmount = inputScript.isVariableAmount() ? inputScript.getIntAmount() * variableInputRatio : inputScript.getIntAmount();
               float amountTruncated = variableAmount > 1.0E-5F ? (float) Math.ceil(variableAmount) : 0.0F;
               float itemScale = inputScript.getRelativeScale(item.getScriptItem().getFullName());
               amount += (int) (amountTruncated * itemScale);
            }
         }
      }
      return amount;
   }

   /** The game's itemGetQueuedAmount as written (42.22.2), for Verify only. */
   private static float walk(IsoGameCharacter player, InventoryItem item, float variableInputRatio) {
      if (GameServer.server || player == null || item == null) {
         return 0.0F;
      }
      KahluaTable queue = (KahluaTable) ((KahluaTable) ((KahluaTable) LuaManager.env.rawget("ISTimedActionQueue")).rawget("queues")).rawget(player);
      KahluaTable actions = queue == null ? null : (KahluaTable) queue.rawget("queue");
      if (actions == null) {
         return 0.0F;
      }
      KahluaTable current = player.getCharacterActions().isEmpty() ? null : ((LuaTimedActionNew) player.getCharacterActions().get(0)).getTable();
      float amount = 0.0F;
      KahluaTableIterator actionsIt = actions.iterator();
      while (actionsIt.advance()) {
         KahluaTable action = (KahluaTable) actionsIt.getValue();
         Boolean craftStarted = current == null ? null : (Boolean) action.rawget("craftStarted");
         boolean pending = current != null && current == action && (craftStarted == null || !craftStarted);
         if (!"ISHandcraftAction".equals(action.getMetatable().getString("Type")) || pending) {
            continue;
         }
         KahluaTable manualInputs = (KahluaTable) action.rawget("manualInputs");
         if (manualInputs == null) {
            continue;
         }
         CraftRecipe recipe = (CraftRecipe) action.rawget("craftRecipe");
         KahluaTableIterator inputsIt = manualInputs.iterator();
         while (inputsIt.advance()) {
            List<?> manualInputItems = (List<?>) inputsIt.getValue();
            if (manualInputItems != null && manualInputItems.size() == 1 && manualInputItems.contains(item)) {
               Double index = (Double) inputsIt.getKey();
               if (index != null && recipe.getIOForIndex((int) index.doubleValue()) instanceof InputScript inputScript) {
                  if (inputScript.hasConsumeFromItem()) {
                     switch (inputScript.getConsumeFromItemScript().getResourceType()) {
                        case Item:
                        case Energy:
                           amount += (int) counted(inputScript).getAmount();
                           break;
                        case Fluid:
                           amount += counted(inputScript).getAmount();
                           break;
                        default:
                           break;
                     }
                  } else {
                     if (consumesEntireItem(inputScript, item)) {
                        return Float.MAX_VALUE;
                     }
                     if (!inputScript.isKeep()) {
                        float variableAmount = inputScript.isVariableAmount() ? inputScript.getIntAmount() * variableInputRatio : inputScript.getIntAmount();
                        float amountTruncated = variableAmount > 1.0E-5F ? (float) Math.ceil(variableAmount) : 0.0F;
                        float itemScale = inputScript.getRelativeScale(item.getScriptItem().getFullName());
                        amount += (int) (amountTruncated * itemScale);
                     }
                  }
               }
            }
         }
      }
      return amount;
   }

   /** The game's walk, recorded instead of summed: for each one-item manual input list, which input line reserves it. */
   private static void rebuild(Cache c, KahluaTable actions, KahluaTable current, Object started) {
      c.byItem.clear();
      boolean currentPending = current != null && (started == null || !((Boolean) started));
      KahluaTableIterator actionsIt = actions.iterator();
      while (actionsIt.advance()) {
         KahluaTable action = (KahluaTable) actionsIt.getValue();
         if (!"ISHandcraftAction".equals(action.getMetatable().getString("Type")) || (currentPending && action == current)) {
            continue;
         }
         KahluaTable manualInputs = (KahluaTable) action.rawget("manualInputs");
         if (manualInputs == null) {
            continue;
         }
         CraftRecipe recipe = (CraftRecipe) action.rawget("craftRecipe");
         KahluaTableIterator inputsIt = manualInputs.iterator();
         while (inputsIt.advance()) {
            List<?> manualInputItems = (List<?>) inputsIt.getValue();
            if (manualInputItems == null || manualInputItems.size() != 1 || recipe == null) {
               continue;
            }
            Double index = (Double) inputsIt.getKey();
            if (index == null) {
               continue;
            }
            if (recipe.getIOForIndex((int) index.doubleValue()) instanceof InputScript inputScript) {
               c.byItem.computeIfAbsent(manualInputItems.get(0), k -> new ArrayList<>()).add(inputScript);
            }
         }
      }
   }

   /** CraftRecipeManager.consumesEntireItem (private there). */
   private static boolean consumesEntireItem(InputScript inputScript, InventoryItem item) {
      return inputScript.isDestroy()
         || inputScript.hasFlag(InputFlag.DontReplace) && (item.getReplaceOnUse() != null || item.getScriptItem().getReplaceOnDeplete() != null)
         || inputScript.isItemCount();
   }
}
