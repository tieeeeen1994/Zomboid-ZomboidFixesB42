# TODO

Open work only. Done items are in git history, and everything learned while doing them is in CLAUDE.md.
For a new fix: check the bug is still there in the installed build (42.22.2; patch notes:
theindiestone.com/forums/topic/102705), then follow the mod conventions in CLAUDE.md (a sandbox option
per fix, default on, README / forum.txt / mod.info lines, Sandbox.json tooltip, `[BETA]` until played in
game).

## Open

- [ ] Release 4.3.7 (changenotes.txt has the entry, mod.info still says 4.3.6): version bump, `java/build.sh`, the
      release check on a real server start, then the upload. Before it, host one game from the main menu with PZ
      Optimization installed and read the hosted server's `agent.log`: `HostAgent.place` (our agent behind pzopt's)
      has only passed its self-check, never a real hosted game.
- [ ] Update PZ Optimization in the game to release 2585ec6a (`java/check-pzopt.sh` passed against it 2026-12-22),
      start once and read `ZomboidFixesB42\agent.log`.
- [ ] Moving the add-on's optimizations into PZ Optimization (issue 160): what is sent, what is left, the order and
      the set-up on another computer are in the fork's `TODO.md` (github.com/tieeeeen1994/PZ_Optimization, branch
      master; read it first). State 2026-12-21: PR 165 (loading freeze) open, PR 166 (craft ingredient tested once) a
      draft whose description still needs the test result, no review yet. After the maintainer merges one: a
      `fixed:` fingerprint on our patch for that build (`PzoptLoadingFreeze`, `CraftAddInputOnce`), `java/check-pzopt.sh`
      against his release, a release of ours.
- [ ] On every other computer after pulling 2d332cf or later: `java/build.sh` and the install into the game
      (`42.23/java` is gitignored, so a pull alone leaves the old jar in the game folder).
- [ ] For every new PZ Optimization release, before installing it: `java/check-pzopt.sh <release classes zip>`.
- [ ] A patch whose class was never handed to our transformer (NOT SEEN) still reads "on" in the status file, so the
      Lua fix steps aside with no Java fix running; only `java/check-pzopt.sh` catches it. Fix: write "on" to the status
      file only once the patch's method really changed, like the log line.
- [ ] `ServerProfile`'s Lua handler timer (`Event.trigger`) is skipped next to PZ Optimization (it calls handlers
      through `pzopt.LuaTick`): time the handlers there, or leave it for servers without pzopt and say so in the menu.
- [ ] `CraftInputItems` counts as "not needed" next to PZ Optimization because its loop item B1097 does the work; a
      player who sets pzopt's `loops` to none gets neither. Decide: accept, or keep ours on when B1097 is off.
- [ ] `CraftAddInputOnce.java`'s comment still says PZ Optimization does not replace `CraftRecipeData`; it does.
- [ ] Play `StatusTextOffRadio` (beta, 2026-12-16) on the server, two players more than 3 tiles apart, both with a
      switched-on walkie on the belt, same frequency: a Gunworks fire mode switch shows on the shooter's screen only; typed
      chat and voice still arrive over the radio. Option off: the other player reads the fire mode line.
- [ ] Play `QuietHotbarRadios` (beta, 2026-12-15) on the server, Lua (Java add-on's line off) and Java: a
      switched-on walkie on the belt plays no static, shows no *bzzt*, keeps its battery, comes back when taken in hand;
      voice chat over it works both ways. Lua: "I can't..." lines and the shout key still show text; sneeze text does
      not. Java also (as 42.22): no broadcast lines over the head (in MP they still show in the chat window).
- [ ] Check on 42.23.0-RC4 or later (2026-12-11, built and checked offline: lupa against RC4's ModOptions.lua, a bare
      Kahlua for the menu functions): the main menu's ZOMBOID FIXES screen opens, lists the fixes and a click writes
      `Zomboid/Lua/ZomboidFixesB42_java.ini` (on RC3+ the old `getFileReader` threw there); and mod options of a mod
      not loaded survive Apply and come back when it is loaded again. Also once on 42.22.2 (same jar and menu.lua).
- [ ] Play `GunworksFireRateCatchUp` (beta, 2026-12-11): a 900+ rpm Gunworks gun in RealAuto, frame rate capped at
      30 (and 60), single player and on the server: count rounds over a few seconds of fire against the rpm, ammo
      left matches (client and server), zombies die about as fast as at high FPS, no change in burst or single fire.
      Into a crowd lined up: one shot at low FPS should drop several zombies (extra projectiles); one zombie: it
      takes the rounds' damage. On the server also an animal (server-rolled damage) and, if possible, a second
      player (the server's extra damage lands one shot late: the command arrives after the hit packet). Watch the
      server log for `Anti-cheat="HitWeapon"` lines, with and without the option (high rpm may trip it anyway).
      Then drop `[BETA]` / "(beta)". Decide its home after: Guns of Tien, or a report to the Gunworks author.
- [ ] Next release: redesign the main menu's ZOMBOID FIXES screen (java/menu.lua; the user finds the 4.0.0 one ugly,
      screenshot 2026-11-29). Seen in it: the main menu shows through the dim backdrop (its SCENARIOS button behind the
      list), the rows are a wall of full-length text with no grouping, the list and BACK float with no frame. Ideas: an
      opaque panel like the game's own Options / Load screens, groups (Client / Server / Fast forward / Crafting...),
      one-line rows with the long text as a tooltip or a detail pane beside the list, status badges (on / off / skipped /
      restart to apply), pzopt's own screen as the reference for look and spacing.
- [ ] Before the release: the server profile's `cell` column (`IsoWorld.update`, ServerProfile.CELL) never fires on the
      server ("phase cell seen" never logged, even with a player online), though its patch applies and verifies
      offline and IngameState.updateInternal calls it. Trace why (log class names in Patch.apply's "on" line first).
- [ ] Zombies appearing next to players on the server (reported 2026-11-28, cause not settled; the code paths are in
      java/src/zfix/patches/ZombiePopInLog.java). Next step: the user plays a session with the Java add-on's
      `ZombiePopInLog` on (ZOMBOID FIXES menu), then `grep "pop-in" console.txt`: `owner=mine first` = the server only
      just made it real or handed it over, `owner=other` = the owner's updates came late, `again after Ns` = dropped
      as stale and back. Fix the path the lines point at.
      2026-12-01: a session with pop-ins seen (also by players without PZ Optimization) logged no pop-in line, so the
      zombies already existed on the client. Since then the log also prints `pop-in teleport` lines (NetworkZombieAI
      .parse moving a zombie > 3 tiles off in one frame): `gap` well above 200 ms = the owner's updates came late;
      `was-hidden` + small jump = vanilla's sight / light test, not sync. Next session: grep both.
      2026-12-05: three sessions read (findings in CLAUDE.md "Zombie sync"): teleports are 3-5 tile drift with packets
      on time; the pop-ins are clusters of another player's zombies new to the client. 4.2.2 adds server lines. Next:
      `ZombiePopInLog=true` in the server's `/opt/pzserver/ZomboidFixesB42/java.ini`, restart, play together, then
      `grep "pop-in" server-console.txt`: `pop-in silent ... never-sent` / a `pop-in relay` with a long `ownerGap` or
      `first` and `ownedFor` of many seconds, `target=<owner>(owner)` = the target rule gave it to a client that never
      built it (fix: keep the target rule within the owner client's loaded area, or hand over a silent zombie);
      `ownedFor=0s` = just made real / handed over (look at the population manager instead).
      2026-12-07: **cause settled** (server logs of 12-05 / 12-06, CLAUDE.md "Zombie sync"): a pooled zombie keeps its
      old owner (`resetForReuse` never clears it), so a reused one whose old owner is picked again is never put on
      that player's list: on the server only, sent to nobody, until another player takes it over.
      2026-12-08: fix built (`server/*_ZombiePopIn.lua`, option `ZombiePopIn`, 4.2.4, both version folders; checked
      in lupa only). Played solo on the staged server 2026-12-08 (55 min): horde of 5 all shown, 0 `pop-in silent`,
      0 `moveZombie: There are no zombies in nz.zombies.` (12-06: 2,238), nothing seen popping in. Still to do: one
      session with a second player (a separate connection; split-screen shares one): hordes of 5 beside each where an
      earlier horde was killed, then bring the players together; same three checks. Then drop
      `[BETA]` / "(beta)" (Sandbox.json, README, forum.txt, mod.info) and set `ZombiePopInLog` back off on the server.
- [ ] 42.22 pen catch-up gap without the Java add-on: an animal the worker puts back after its zone's `doMeta` stays
      frozen (`fromMeta`) until the next away and return (~7% of returns in the lupa port). BabyAnimalCatchUp rescues
      babies only; the Java `AnimalPenCatchUp` fixes it for every animal on servers that run the add-on.
- [ ] Deferred: security hardening of unchecked vanilla client commands. Full list in CLAUDE.md ("Vanilla
      client-command handlers with no permission check"). Most serious: `player.onHealthCheatCurrentPlayer`
      lets any client bite / infect any player; `object.clearContainerExplore` re-rolls any container's loot;
      vehicle `fixPart` / `setContainerContentAmount`; farming, campfire, tent and trap commands from anywhere.
      Idea not yet tried: shared Lua loads before server Lua, so a shared file can wrap
      `Events.OnClientCommand.Add` and catch vanilla's handlers as they register, then gate them.

### Confirmed in 42.21, not fixed yet (found 2026-10-13)

- [ ] Debug "Add vehicle" spawns a random vehicle in MP (`addVehicle` ignores its arguments on a client): send
      `/addvehicle Script x,y,z`. Debug entries that only act on the admin's own game in MP: Set Alarm, Randomized
      Building, Spawn Survivor Horde, vehicle Jump / Landmine. Each would also get an admin hotbar entry.
- [ ] The vanilla Player Stats window shows made-up values for other players: fill it from the Body Stats
      editor's server snapshot.

### To check before fixing

- [ ] A queue of right-click Grabs may cancel itself: `ISGrabItemAction:isValid` turns false once the world item
      leaves the square, so a server move landing first stops the grab and the queue behind it. Test on a server.
- [ ] Mod key binds drop Shift/Ctrl/Alt (`PZAPI.ModOptions`): the options screen records and shows them, but only
      the bare key is saved. Keep them, or stop the screen recording them.
- [ ] A stale copy of a mod in `~/Zomboid/Workshop` hides the Steam update (also when joining a server): warn at
      the main menu. Not checked: whether Lua can tell which folder a mod loaded from.
- [ ] Sidebar hover tooltips are off by 10 px and show for hidden buttons (`ISEquippedItem:checkToolTip`); a layout
      fix with no option. TienCustomizableLeftSidebar may already cover it.
- [ ] Tien's Coolers cooler out of a player's hands (car trunk, floor, furniture) shows stale contents, and moving
      eggs in or out with Fast Timed Actions on leaves the progress bar hanging while the eggs still move (reported
      2026-10-19; a cooler the player carries is fine). Not explained yet: the floor and furniture sends reach the
      client in Java (BagContentsSync covers bags in cars and furniture; the floor needs nothing). A visible bar means the move went the vanilla way
      (the fast path has none), and "hangs but the eggs arrive" fits a vanilla batch whose later entry fails on
      the server (`Transaction.update` → Reject, nothing sent, earlier eggs stay moved): the server's cooler lacks
      an egg the client shows, or `updateItem` throws. Server ReworkedIce was off. Get first: the server log around
      the move (`transaction.update() threw`, `Transaction failed`, `Inconsistent`, `Quick transfer declined`,
      `[ZomboidFixesB42]`); the same move with a plain backpack (engine / this mod vs Tien's Coolers); the same
      move with Fast Timed Actions off.

### Ideas (own mod, or a big feature)

- [ ] Auto craft: when a recipe's ingredient is missing but can itself be crafted from what the player has, craft
      the ingredients first, then the recipe. Started researching on 2026-10-13, stopped before any findings. To
      settle first: whether a queued `ISHandcraftAction` captures its input items at queue time (if so, each later
      step must be planned when the queue reaches it, e.g. a client-only 1-tick action that builds a fresh
      `HandcraftLogic` from the current inventory and inserts the real craft after itself, waiting in MP for the
      previous craft's results to arrive); a reverse index item → recipes that output it (tags, output mappers,
      amounts, fluids); loops to avoid (pack / unpack, split / combine, dismantle); surfaces, benches, skills.
      Choices for the user: own mod or Zomboid Fixes, chain depth, confirm the plan first, use nearby containers,
      with or without a reworked crafting window. No existing B42 mod found that does it.
- [ ] Rework the crafting window: test recipes one at a time (visible ones first, the rest time-sliced with
      `Jobs`) instead of `HandcraftLogic.rebuildCachedRecipeInfo` over every recipe at once, keep group states,
      and run crafts through the vanilla action. Big; other mods' hooks into the vanilla window would not see it.

## Decided against, or not fixable from Lua

So they are not investigated again (details in CLAUDE.md):

- Houses that cannot be claimed as safehouses ("non-residential"; forum 96629, 100611): Java room-name whitelist
  in `SafeHouse.canBeSafehouse`, re-run by the server. Author's call; workaround `SafehouseAllowNonResidential`.
- Floor pickups straight into a size-limited bag: not a Java bug in 42.22.2 (re-traced 2026-11-29: the size check in
  `TransactionManager.isConsistent` runs on clients only, per item; floor entries are never summed).
- Barricade preview drawing a second plank on top of the first (visual only).
- Colour picker `mouseUp` typo: no callback reads it.
- FirearmRadialNoBlanks keeps no blanks for joypads either (blanks only make the menu more confusing).
- Engine food weight (very filling food weighs a lot per portion, forum 100315) and vegetable oil / ranch sauce /
  flour hunger turning positive (99705, evolved recipe code; the negative-weight leftovers are deleted).
- `AimingMod` / `IsAimedHandWeapon` do nothing in 42.21; JS-3T recoil pad / choke tubes need model attachments.
- Cooler_Seafood holes (`CanHaveHoles` is clothing only); crafted face shemaghs (maybe deliberate).
- TransferResync answering for any container within 8 tiles: not a leak (chunk data already carries contents).
- A ghost floor item from a wrong-index removal: the Java add-on's `GhostFloorItems` (both sides needed); nothing
  can be done for a client without it. One player's cancelled transfer dropping another's: fixed by vanilla 42.22.
