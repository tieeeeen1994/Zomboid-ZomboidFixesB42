# Zomboid Fixes B42.20 — working notes

Engine findings for Project Zomboid Build 42, recorded so they never have to be re-derived. The local install is
42.21.0 (revision 4a0e9546ec, Stable since about 2026-09-28; notes: theindiestone.com/forums/topic/101693), first
written against 42.20.4 (revision b0bbce05d5). Line numbers refer to the Vineflower decompile described below and to
the vanilla Lua of **42.21.0** (all re-checked 2026-10-05); they shift between builds. A heading or note marked
(42.20) holds findings first made on 42.20 whose behaviour has not been re-traced in 42.21 (its line numbers have).
Since 2026-11-10 the install is **42.22.2** (Steam build 26486631; 42.22 notes: theindiestone.com/forums/topic/102705,
the forum blocks plain fetches, curl with a browser user agent works). Notes say "42.21" until re-traced; what 42.22
changed for this mod is in "42.22 changes that touch this mod" below, and notes marked (42.22) were traced on it.

## Working rules (the user's; kept here, not in Claude's per-computer memory, since the user switches computers)

Gun-mod rules live in `GoMExtensionGunsOfTien/CLAUDE.md` ("Working rules"), map rules in `NagaCity/CLAUDE.md`
("Phases and the road plan", "Decisions"), Skill Mastery's in its `docs/working-rules.md`. A new rule the user gives
goes into the matching repo's CLAUDE.md at once (memory alone is lost on the other computer).
- **Pull first** (user, 2026-12-21): `git fetch` and bring the branch up to date before any work or audit, in every
  mod's repo. The user works from several computers, so a checkout can be behind (a session that day audited and
  redid 4.3.5 / 4.3.6 on a checkout 5 commits old, with the old add-on in the game folder too).
- **No Claude attribution, in every mod's repo** (user, 2026-12-22): no `Co-Authored-By: Claude` line in commits, no
  "Generated with" line in PRs. Old commits stay as they are.
- **42.23 only from now on** (user, 2026-12-15; 42.23.0 stable since 2026-12-14): forget 42.22. All work, fixes and
  features go into the `42.23` folder only; `42.20` (what 42.22.2 loads) stays frozen as it is, untouched. Don't trace,
  test, compare against or write notes for 42.22 any more; new Java patches need only a 42.23 fingerprint (existing
  patches keep their 42.22 one). Other mods: a mod with a `42.23` folder works there only; a mod with only `42` /
  `42.20` keeps working in that folder until it needs a 42.23-only change, then it gets a `42.23` copy and the old folder
  freezes. Background, from when both were live (2026-12-07): `42.20` and `42.23` are full copies (folders replace each
  other, they never merge); `ZomboidFileSystem.getModVersionDirName` takes the highest folder <= the game version and
  `GameVersion.getInt` = major x 1e6 + minor x 1000 + patch. Zomboid Fixes and Tien's Generator Manager (vanilla's fridge plug,
  2026-12-11) have a `42.23` folder. **Java add-on split per version** (user, 2026-12-15: players still on 42.22 need
  it): `42.20/java` holds the frozen 42.22 add-on, **tracked in git** (jar, installers, java.ini, menu.lua, as built
  2026-12-15 from commit f9f2ede, which passed `zfix.Check` on 42.22.2 and 42.23.0), source tag `java-42.22`; never
  rebuild or edit it (a fix for 42.22 players only by checking out that tag into a worktree and building there).
  `java/build.sh` now writes `42.23/java` (gitignored) and checks the installed game + hub `42.2[3-9]*` only; player
  docs give the `42.23` installer path and tell 42.22 players to swap in `42.20`. `scripts/dev-server.sh` takes
  `ZF_SERVER_FOLDER` (default 42.23) from `local/env.sh`. The server's own `~/bin/zomboid-update-mods` (not in this repo) installs
  from `42.23/java` (staged copy first), falling back to `42.20/java` (switched 2026-12-15). Before the split the one jar served both
  builds: patches written before 2026-12-15 list both builds' fingerprints, `fixed:<fingerprint>` marks a build
  whose own code already does the edit (logged "not needed", not counted as skipped), runtime helpers ask
  `zfix.rt.Build.V42_23` or use reflection for members only one build has; `java/build.sh` also compiles against and
  checks every jar in the hub (`42.2*`).
- **Release check on a real start** (2026-11-29, after 4.0.0 shipped FastForwardItems half applied while every offline
  check passed): before calling a release ready, start the dedicated server (~/bin scripts over SSH) and run
  `zfix.Check --log <agent.log>` (`java -cp "zfix-agent.jar;projectzomboid.jar" zfix.Check --log ...`): every patch of a
  switched-on fix must log "on" or a deliberate skip ("on" is logged only once the method's code really changed,
  since 2026-11-29; before that a class with two patches logged "on" unpatched, see "Java part"); NOT SEEN is only acceptable for a class that loads later in play
  (then force-load it: from the game folder `jre64\bin\java -javaagent:ZomboidFixesB42/zfix-agent.jar -cp
  ".;projectzomboid.jar" zfix.Check --load`, then `--log` again) or a side that does not load it (pzopt's class on a
  server). Also the user's own game log after their next start. Scan server-console.txt for the mod's Lua errors.
- **changenotes.txt** at the repo root (not uploaded), newest first, the Workshop change note wording; with the
  mod.info version bump in every release, for every one of the user's mods. The user pastes it into Steam as is:
  the heading is the bare version ("4.2.0"), never "(not uploaded yet)" or other notes for us (user, 2026-11-30).
- **Limit Workshop uploads** (many subscribers): batch fixes into one release. workshop.txt = short summary; every
  detail in forum.txt (the pinned thread). Never trim feature text to fit Steam's 8000 characters.
- **The server runs the Workshop copy, or a dev copy staged on purpose** (user, 2026-11-29). Releases:
  `~/bin/zomboid-update-mods` (by hand, then restart) downloads only the `WorkshopItems=` items whose manifest changed
  (Steam's GetPublishedFileDetails vs `appworkshop_108600.acf`) and installs Zomboid Fixes' Java part (from the
  version folder of the server's build: the server runs 42.23 since 2026-12-15, so `42.23/java`, falling back to
  `42.20/java` until an upload ships it). Testing without
  an upload: `scripts/dev-server.sh install` (after `java/build.sh`) copies this working copy to the server's
  `~/Zomboid/Workshop/ZomboidFixesB42` (staged folders load before Workshop downloads, `ZomboidFileSystem.getAllModFolders`
  / `SteamWorkshop.getStageFolders`) and installs its Java part; `remove` goes back to the Workshop copy; restart after
  either. While staged, `zomboid-update-mods` installs the staged Java part, and players with only the Workshop copy
  fail the Lua check. Don't edit `zomboid-start` for this. Any of the user's mods can be staged the same way (its
  folder in the server's `~/Zomboid/Workshop/<mod>`). **When preparing a release, delete the server's staged copy of
  every mod in that release** (user, 2026-11-29; Zomboid Fixes: `dev-server.sh remove`; others: remove the folder),
  so the server goes back to the Workshop copy; staged copies of mods not in the release stay.
  **Never force-stop the server** (user, 2026-11-29): stop it only with `zomboid-exit`; if the process does not quit,
  stop and ask the user, never `kill`. A mod with AnimSets / actiongroups cannot be staged in `~/Zomboid/Workshop`
  on the server, because `~/Zomboid` is a symlink (to `/media/jenek/storage/Zomboid`): `AdvancedAnimator.loadModMedia`
  (42.22.2) makes the base URI with Java's `getCanonicalFile()` (follows the symlink, lowercased) but finds the files
  through `ZomboidFileSystem.getCanonicalFile(parent, child)` (case only), so `getRelativeFile`'s `relativize` fails, the
  full lowercased `/home/jenek/zomboid/...` path is kept, `buildChecksum` throws `couldn't find`, `doMinimumInit`
  aborts before any Lua loads and world gen dies on a nil `worldgen`; `GameServer.main` then returns without
  `System.exit`, so the process hangs after "Server Terminated" and the watchdog never restarts it (seen 2026-11-29
  with Animals Attack Zombies). Such mods are tested through a Workshop upload (or a server started with the real
  `-cachedir`, which means editing `zomboid-start`: the user's call). After an upload, don't call the server fine until its
  mirror's `mod.info` shows the new version and it has restarted.
- **MP tests**: the client runs this dev folder, the server the Workshop copy (ID 3800148259, fetched only at server
  start). A server feature that "does nothing" = check the mirror's timestamp against the server's start first.
- **Every fix gets a sandbox toggle**, admin-only ones too (exception: main-menu local file fixes such as
  KeepModOptions). Every plan says how it works on a **dedicated server** (that is where the mods run; test there first).
- **A Java fix still gets a Lua workaround** (user, 2026-11-29): when the cause is only reachable in Java, also build
  the best Lua workaround (its own sandbox option, default on) for games and servers without the add-on, and have it
  step aside through `javaFixOn` where the Java fix runs; the Java fix is the complete one. Say what the Lua version
  cannot do. Only skip the Lua side when Lua truly cannot touch the problem.
- **The Java add-on serves Zomboid Fixes only** (user, 2026-11-29): the other mods (Skill Mastery, the hotbar and bag
  mods, Guns of Tien, Dual Wield...) must never depend on it, so no Java patch exists to unlock another mod's feature;
  those stay Lua-only or shelved.
- **Java**: install into the user's game right after building (`install.ps1 -Dir "<game>"`, game closed: standing
  approval for that step only). Any client / server mix works (section "Java part"); Lua fixes step aside through
  `javaFixOn`. Fixes for pzopt go in our agent, never a pzopt fork (dropped 2026-11-29); the game runs upstream's
  release. Machine settings of this repo in gitignored `local/`; tools, decompiles and game files every mod can
  use in the modding hub `D:\Zomboid` (user, 2026-12-06; see "Decompiling the game"), never scattered on the disk.
- **"How do I ..." = explain the steps, don't run them.** Never touch the game install unasked (beyond the Java install).
- **Sweep every cause** of a symptom class (Java, vanilla Lua, other mods) and fix them all, not the first sure bug;
  then confirm with pzopt profiler runs (`Zomboid/pzopt-*.out`), but don't lead with asking for a profile.
- **Trace, don't guess**: settle engine questions by decompile; "check in game" only for feel, visuals and MP races.
  Docs (ours and other mods') can be wrong: quote the code. Read a "only at fast forward / only in MP" report end to
  end at normal speed before building sync workarounds (2026-09-27: a day of sync fixes for a counting bug).
- **Findings** go in the header of the Lua file that relies on them plus a line in this file. TODO.md lists open work
  only (built features and in-game check lists are removed; shelved data goes to docs/).
- **No halo texts** (`HaloTextHelper`) as feature feedback (exception: a level-up that mirrors vanilla's).
- **No timers that poll sandbox options**, in any mod (" (Requires Restart)" instead; see "Mod conventions").
- Decided, don't re-propose: negative-weight cleanup only deletes (no spilling, no removal from a square's object list:
  clients match those by index); no slowed-time "pause" in MP (the user wants a real pause or none); generator /
  power features go in TienGeneratorManager, never here; gun / magazine fixes go in the gun mods (TienMagazineBag,
  TienInspectWeapon, Guns of Tien), check Gunworks' hooks first; AnimalSyncFix (3678382823) already fixes hutch grabs.
  The dedicated server (NuecaB42) runs `SaveWorldEveryMinutes=0`, which loses unloaded animals on an unclean restart
  (`apop_*.bin` is written only by `ServerMap.QueuedSaveAll`).
- **Clothing models**: keep vanilla shapes, tuck hidden parts under vanilla ones (~5% clipping fine); judge textured,
  arms-down renders beside vanilla. Procedural clothing meshes never met the user's bar: say so before offering again.
- The user's PC: an NVIDIA "Prefer layered on DXGI swapchain" setting fixed borderless Alt+Tab freezes (not a mod bug).

## 42.23 changes that touch this mod

**42.23.0 is stable since 2026-12-14** (revision bda9fe80f6, game build 27379912, server 27379959); the Windows hub's
`42.23` is that jar since 2026-12-15. Every Java patch matches it.

Traced 2026-12-06 / 07 in 42.23.0-RC2 (`pre-release` branch, Steam build 27118802, hub `D:\Zomboid\42.23`; its
`lua-changes.txt`, `lua-hooks.txt`, `java-names-gone.txt` list the diff against 42.22.2).
- **Mod file storage**: a mod's `getFileWriter` / `getFileReader` / `getFileOutput` / `getFileInput` go to
  `Zomboid/mod_storage/<modid lowercase>/` (`LuaManager.getCallingModId` = the nearest Lua frame's
  `prototype.origin.modId()`); reads fall back to renamed-from ids, then `Zomboid/Lua/<name>` (`ModStorage.existingFile`),
  writes never do. Code outside a mod folder (vanilla, the game-folder `java/menu.lua`) keeps `Zomboid/Lua`. So a mod
  wrapper of the global writer redirects vanilla's file: `*_KeepModOptions.lua` (42.23 folder) wraps the
  `LuaFileWriter` class's write / writeln / close instead. `disallowModCallers` blocks 19 save / file globals for
  mod callers (none used).
- **RC3 / RC4 storage changes** (re-traced 2026-12-11 in 42.23.0-RC4, Steam build 27293642, on the second Windows PC's
  hub `C:\Users\jenek\ZomboidHub`): the legacy globals (`getFileWriter`, `getFileReader`, `getFileOutput`,
  `getFileInput`, `cacheFileExists`, `listFilesInZomboidLuaDirectory`) go through `LuaManager.legacyModStorage`: the
  nearest Lua frame with an origin, and **throw** `IllegalStateException` ("only for mods") when it belongs to no mod
  (game folder files: `ZomboidFileSystem.getModIdForFile` = null). Vanilla no longer calls them: its own files are the
  `GameFile` enum (`GameFile.MOD_OPTIONS`, `KEYS_B42`, `LAYOUT`, `CHEAT_PANEL`... `:lines()` = Java list for `iter`,
  `:writer()` = `LuaFileWriter`, `:exists()`, always `Zomboid/Lua`), looked up as a global at each call in
  ModOptions.lua and MainOptions.lua. New for mods: `getModStorage([modId])` (`ModStorage`: `writer`, `appender`,
  `reader`, `dataOutput`, `dataInput`, `exists`, `delete`, `list`; another mod's id only while that mod is on the call
  stack), `getCallingModId()`, mod.info `renamedFromId`; a mod id outside A-Z a-z 0-9 with single `_ . -` separators
  gets no storage (all of ours pass). `disallowModCallers` and `getModFileWriter` are gone. So `java/menu.lua` reads and
  writes its two files through `zfixReadFile` / `zfixWriteFile`, Java functions `zfix.rt.MenuLua` sets before running
  it (both builds), and `*_KeepModOptions.lua` (42.23 folder) reads and writes both files only through `GameFile`
  (splits glued lines in the file itself before vanilla's load). Cheats: `ExtraInfoPacket` is now server -> client only; `sendPlayerExtraInfo` sends a
  `CheatsPacket` (a `PlayerCheats` set; the server refuses each flag the role lacks on its own, echoes to everyone,
  `RefreshCheats`). Events `OnDoTileBuilding2/3` renamed `_Keyboard` / `_Joypad` (unused). Manual chambering:
  `ISChamberRound` (key, radial, inventory menu; queued after a reload at Reloading >= 5 for `isRackAfterShoot` guns).
  `ISMoveableSpriteProps:getScrapItemsList` takes a second argument (Skill Mastery's wrapper passes `...`).
  `Commands.player.setWeight` now needs `CanModifyPlayerStatsInThePlayerStatsUI`. Every Java patch still matches RC4.
- **Workspace audit against RC4 (2026-12-14)**, every mod's live folder (42.23 where it has one, else 42): hooked
  vanilla Lua functions, global Lua functions, Java names, events, requires, packets, file storage, scripts, anims.
  Findings beyond this file's own: `sendRemoveItemFromContainer` sends nothing from a client (`LuaManager` ~12311,
  server branch only; vanilla's debug delete uses the new `sendDebugRemoveItemFromContainer` = `DebugRemoveItem`
  packet, Edit Item only, still one per item and capped by `PacketsCache.validateRate`), so `*_DeleteItems.lua`
  (42.23 folder) collects both globals and Tien's Coolers clears carried spent ice by command. A server-run timed
  action must now be a global class whose `SuperType` chain reaches `ISBaseTimedAction`
  (`NetTimedAction` -> `LuaManager.getLuaClassDerivedFrom`; `BuildAction` the same with `ISBuildingObject`): every
  mod's passes. A failed firearm hit roll on a zombie does full damage again (`CombatManager.getHitData` ~689 sets
  `HitData.isMiss` instead of `ignoreDamage`; isMiss only stops XP, and server-rolled player / animal hits); Guns of
  Tien's `FirearmMinimumDamage` was reworked for it. Gun crits roll per target again (`processHit` ~2928, local
  wielder only, so not on a server): Guns of Tien's `FirearmCritRule` was reworked the same way. Sound `DesertEagleUnequip` was renamed `DesertEagleUnEquip`
  (Guns of Tien renames it in item scripts on 42.23). `ISFixVehiclePartAction`'s old require path only warns:
  `*_GasTankWelding.lua` (42.23) uses the new one. The audit scripts were throwaway; the method: function-level diff
  of vanilla Lua, `@LuaMethod` global bodies, public method overloads, `@PacketSetting`, identifiers gone, each
  matched against the mods' text.
- Admin tag: `IsoPlayer.calculateShowAdminTag` is gone, `isShowAdminTag()` is computed live (ghost mode no longer
  counts), `setShowAdminTag` is empty. The 42.23 `*_AdminTag.lua` still gives both modes: Every Cheat raises the
  farming cheat (health without UseFarmingCheat) on a player with an uncounted cheat from OnTick (last Lua before the
  world render, where `updateUserName` asks) to OnPostRender / OnPreUIDraw, a span in which nothing else reads it;
  Never gives each player a client-side copy of its role without `ToggleWriteRoleNameAbove`, which only the tag
  reads (`Role.new` + `player:setRole`; the shared `getRoles()` ones, which the roles editor saves, stay untouched).
  Lua only, no Java patch (the user's call, 2026-12-07; don't re-propose).
- Fixed by vanilla: `DesignationZoneAnimal.doMeta`'s baby loop runs once (BabyAnimalCatchUp dropped from the 42.23
  folder, `AnimalPenCatchUp`'s BABIES patch removed 2026-12-16); `ServerCell.update` hot-saves on a dedicated server too
  (`ConsistentSaves`' HOT_SAVES removed 2026-12-16; both stay in the frozen 42.22 add-on); `itemGetQueuedAmount` counts the consume-from-item script's amount
  (`zfix.rt.QueuedAmount` follows per build); `ISApplyMakeUp` sends the make-up (but still removes the replaced one only when the server's inventory holds what
  is worn there, the preview copy by then, and removal stays client only: `*_MakeUp.lua` still needed; its 42.23 server
  file also sweeps unworn make-up out of each player's inventory once per join, 2026-12-16), debug delete has its own packet.
- Java names gone: `GameEntityManager.needSave` (now `ServerMap.NEED_SAVE_META`, an AtomicBoolean cleared just
  before `GameEntityManager.Save`), `Prototype.file` / `filename` (now `Prototype.origin`, a `ChunkOrigin` record).
  `NetworkPlayerAI.checkDebugInput` now wants a connection and Right Ctrl (157).
- Lua: `ISFixVehiclePartAction` moved to `shared/Vehicles/TimedActions` (its old `require` path only warns; the gas
  tank `complete` bug is still there); `ISCraftAnimAction`, `ISStartCraftProcessorAction`, `ISCleanBandage` are gone
  (none hooked). Every hooked vanilla function that changed was read: all still fit.

## 42.22 changes that touch this mod

Reviewed 2026-11-10 by diffing a full Vineflower decompile of the 42.22.2 jar against the 42.21 one (486 changed
classes) and reading every changed vanilla Lua file a fix wraps. Now vanilla (cleaned up 2026-11-29: MapSymbols is a
one-time restore, UserPanel keeps only its own two tick boxes, PrintMedia lost its paper map half; the FastTransfers
cheat path went too, and came back off by default on 2026-11-30, see "Time speed and timed actions"):
- Map item markings sync: `ISWorldMapSymbolTool:syncMapItem` → `syncItemFields` after every edit, and
  `SyncItemFieldsPacket` carries a `MapItem`'s symbols (`MapItem.saveData/loadData`, `clearUserAnnotations` before
  loading). Maps whose markings only live in `*_MapSymbols.lua`'s modData still need one restore.
- `Transaction.getDuration` returns 0 when the player `isTimedActionInstant()`, so Fast Timed Actions transfers and
  grabs are instant on a server. `TransactionManager.removeItemTransaction(id, connection)` now removes only that
  connection's transaction (a Reject no longer cancels another player's with the same id).
- `NetworkAIParams.setShowConnectionInfo/ServerInfo` save to `Core` options and `Init` reads them back on a client.
- Reading a paper map is `ISReadMapItem` (shared), whose server `complete` calls `addReadMap`.
Still broken in 42.22.2 (checked): every other fix's bug, including the refill-container command chain, nest box
hand-back (`removeAnimalFromNestBox` ignores `addAnimalInside`'s result; only loading now falls back to any free
position), `BodyDamageSync` restoring the patient's stats, `PZNetKahluaTableImpl.loadComponent` on a missing entity,
battery double drain, both remove-bush bugs (vanilla added a `FIXME` on the loop), pickaxe wear, the farming
`currentPlant` typo, plank barricade 1 nail, `BuildAction` Handy going negative, the reload timers, the zombie attack
wear path. New in 42.22: `ThrownItemManager` (the server throws on `PlayerDropHeldItems` with flag
`throwPrimaryItem`, sent by `CombatManager` after `OnWeaponSwingHitPoint` only while the weapon still has a physics
object, so `*_Throwables.lua` clearing it keeps vanilla's throw off), climbable ladders (`ClimbState` and friends),
medical check and trading accept / reject packets, and the pen catch-up changes under "Pen catch-up".
A recipe is walkable only through its `CanBeDoneWhileWalking` tag (`ISHandcraftAction:new`; vanilla's recipes moved
to it). The old `canWalk = true` key still loads (`CraftRecipe:isCanWalk()`), but only the crafting window reads it.
So mod recipes that only say `canWalk` (Guns of Marz's ammo boxes) now stop on walk, and the walk clears the whole
queue. Guns of Tien's `GoMFixes.lua` adds the tag to every `isCanWalk()` recipe at `OnLoadMapZones` (`getModTags()`
is the live list behind `getTags()`).
Renamed for Lua: `GameEntity.isAddedToEngine()` is now `isAddedOrScheduledForEngine()` (also true while the
engine add is deferred, and the net ID map entry is written at that point too); `*_LostEntities.lua` and
`*_EntityNetIDs.lua` errored on 42.22 until switched. A scan of every public Java method name present in 42.21 and
gone in 42.22 (63) against all the mods' Lua found no other call.

## Java part (java/, started 2026-11-28)

Fixes Lua cannot reach, as a Java agent that edits single methods as their classes load (`java.lang.classfile`, in
the game's JRE 25: no library). Optional: the Lua mod works without it. Rule (the user's, 2026-11-28): every Java fix must work on a client whose server has no Java part, and a server with the Java part must still serve clients without it: same results either way, no new packets or state the other side must understand; installing it on a dedicated server is never required. Docs (the user's call, 2026-11-28) treat it as a mod of its own beside the Lua one: each Java fix is listed in README's "Java add-on" section (a bullet per fix, like the Lua list) and in forum.txt's last section, "Java add-on" (one `[b]` entry per fix with its java.ini line, like the Lua entries), both beside their requirements and install steps; mod.info lists none. Player docs (README, forum, workshop.txt) list PZ Optimization as a prerequisite on the game (the user's call, 2026-11-28: the agent itself runs without it, but has only been played with it); servers need neither. Launch order `-javaagent:pzopt/...` (PZ
Optimization, optional) → `-javaagent:ZomboidFixesB42/zfix-agent.jar` → any other agent (ZombieBuddy): each agent gets
the previous one's bytes, so a class pzopt replaces reaches us as pzopt's; pzopt's installers only prepend / remove
their own argument. Each patch (`java/src/zfix/patches/`) names one method and the fingerprints of the code it was
written for (instructions with symbolic operands, SHA-256, first 8 bytes); other code there is skipped and logged.
premain loads no game class. Toggles: `<Zomboid>/Lua/ZomboidFixesB42_java.ini` (written by the main menu's ZOMBOID FIXES screen,
`java/menu.lua`, shipped beside the jar and run by the `MainMenu` patch at the end of `LuaManager.LoadDirBase()`
(clients only) through `RunLua`, so it is in no Lua load list and never in the MP file check `NetChecksum`; loose Lua
in `media/lua` would be, the game's `SandboxVars.lua` exemption compares a lowercased path and never matches; its lines win; `<Zomboid>` = `-cachedir=` from
`sun.java.command` else user.home/Zomboid), then `<game>/ZomboidFixesB42/java.ini` (servers); the agent writes
`<Zomboid>/Lua/ZomboidFixesB42_java_status.txt` (`Option=on|off|skipped`, rewritten when a patch skips), from which the
screen builds its rows (deleted by a shutdown hook and by both uninstallers since 4.3.1: a leftover one, after an uninstall or a game update resetting the launcher JSON, kept the Lua fixes stepped aside through `javaFixOn` with no Java fix running, found 2026-12-15), so a new fix needs only its name and text in menu.lua's `FIXES` (English: no mod
translations at the main menu). `java.ini`: `Option=true` (missing = off; the shipped
file has every fix on). `java/build.sh` (JDK 25 + PZ_DIR from the modding hub `D:\Zomboid\env.sh`, which the repo's gitignored `local/env.sh` sources; build.sh sources that) compiles into the
gitignored `Contents/.../42.23/java/` (the frozen 42.22 one sits, tracked, in `42.20/java/`) and runs `zfix.Check` (fingerprint + JVM verifier) against the installed jar;
`java/install.sh install|uninstall` copies into the game folder and edits `ProjectZomboid64.json`. On Windows the
agent needs a launch wrapper (`java/launch.cmd` = pzopt's `pzopt-launch.cmd`, jre64\bin on PATH); a Windows server's
bat runs `jre64\bin\java.exe` itself and needs none. Players: `java/install.ps1` (shipped in the Workshop folder by
build.sh; finds the game from the Workshop path's `steamapps`, edits the JSON and `StartServer64*.bat` /
`ProjectZomboidServer.bat`, `-Uninstall`; tested on a fake library 2026-11-28), Linux servers `install.sh` with PZ_DIR (shipped as `install.bash`: the in-game upload refuses `.sh`, `.bat`, `.exe`, `.dll`, `.so`, `.dylib`, `.app`, `.zip` anywhere under Contents, `SteamWorkshopItem.validateFileTypes`)
(untested). The jar is gitignored but must exist in the working folder when uploading to the Workshop: build first.
Patches: `HandcraftRecipeCacheLeak` (HandcraftLogic's shadowed recipe cache, see "What costs time with many items");
`CraftInputItems` (removed 2026-12-22, the user's call; still in the frozen 42.22 add-on:
`CraftRecipeData.consumeInputFromItems` compares every possible type of an input against every item by full name, and PZ
Optimization indexes the items itself since its 2026-12-18 build, `loops` item B1097, on by default, test calls only; so
a game without PZ Optimization and a dedicated server run vanilla's loop, on a server once per craft, not per recipe
list); `CraftQueuedAmount`
(`CraftRecipeManager.itemGetQueuedAmount`, client only in vanilla: walks the whole Lua action queue and every queued
craft's manualInputs per call, and `setManualInputsFor` tests each manual ingredient against the ones before it, so a
queued craft's start cost M x M x Q x inputs Kahlua reads, 100-600 ms with a batch queued; `zfix.rt.QueuedAmount`
indexes the queue once per state: table, size, first / last action, current action + `craftStarted`; a second patch
under the same line wraps `CraftRecipeData.setManualInputsFor` in `QueuedAmount.enter/exit` (exit before each return and
in a catch-all handler) so each item's answer is kept for that call). `zfix.Check` also verifies each class with all its
patches applied together. `CraftAddInputOnce` (`CraftRecipeData$InputScriptData.addInputItem` ran `consumeInputFromItems` twice per added
ingredient: `isInputItemsSatisifiedToMaximum` repeats `isInputItemsSatisfied`'s call, idempotent with `clearUsed`; its
tail is inlined, private fields read as a nestmate; ~54% of a queued batch's start in the 2026-11-28 profile).
`NoDebugShortcuts` (`NetworkPlayerAI.checkDebugInput` returns). `PzoptLoadingFreeze` patches PZ Optimization's own
`pzopt.LuaZombie.frameStart` (loaded from the game folder by the system loader, so our transformer sees it; `Check`
reads such classes from the game folder): it took `LuaEventManager`'s `EventMap` monitor every main-thread step, which
the loader thread holds while it fires Lua events, so the loading screen froze ~24 s per join; it now returns while
`GameLoadingState.loader` is alive. Rule (the user's, 2026-11-29): the pzopt fork carries no game edits; fixes go in
this Java add-on (the fork's `noDebugShortcuts` override was reverted there and moved here).
`AnimalPenClientReplay` (client `DesignationZoneAnimal.doMeta` = `check()` only), `AnimalPenCatchUp` (server/SP: the
baby loop's `Set.size()` -> 1; `AnimalManagerMain.fromWorker` sets `fromMeta` only while the zone is not `streamed`, so
late arrivals no longer freeze; `IsoAnimal.updateStatsAway` / `IsoHutch.doMeta` start with `AnimalArrival.hoursToPay`, the hours
after the object's last catch-up, because each zone's `doMeta` runs its own `check()` and makes up everything on its
squares, so overlapping zones paid an animal or hutch once per zone; a repeat pays 0, which still clears `fromMeta`), `TimedActionReject` (`NetTimedAction.parse`: a throwing `actionArgs.load` -> action
null -> the existing Reject). `FastForwardAnimEvents` (`AnimEventEmulator.update` -> `zfix.rt.AnimEvents`: per-event game clock = real ms x
`getTrueMultiplier`, exactly vanilla at 1x, catch-up above; tested against the real emulator: 1x identical, 40x
141 vs 3 firings of an 800 ms event in 3 s), `FastForwardItems` (server item step x speed in
`InventoryItem.calculateTimeMultiplier`; `Food.update`'s cookingTime increases x the Lua fix's S*min(1,a)/min(1,S*a);
S = the speed that held over the item's 5 s gap, from every `GameTime.setMultiplier` recorded by a third patch: 4.0.1
used the speed at the gap's end, so starting fast forward paid up to 5 s at 1x as 40x and half burnt food at once;
and at the start of `IsoCell.updateInternal` (every tick), while fast forward runs, food cooking in a hot container
gets vanilla's own `update()` every 5000 / speed ms: with only the 5 s ProcessItems batch 40x paid 40 game minutes
per update, half cooked to burnt in one; the rest stays on the batch, so the cost is one list scan per run; the cooking
factor works from each update's real gap),
`FastForwardTransfers` (`Transaction.getDuration` / speed on a server; the server's fast forward state carries
`javaTransfers`, clients then skip the CMD_TRANSFER_TIMED path and stretch `getItemTransactionDuration` back by the
speed; `ZomboidFixesB42.realTransactionDuration` is the unstretched one). Washers / dryers (ProcessIsoObject every
update, game-clock minutes) and nutrition already follow fast forward (checked 2026-11-29).
`BagContentsSync` (GameServer's five container sends wrapped in `zfix.rt.BagSends` enter / exit: vehicle as parent for a
bag in a vehicle part, whole outer bag resent from `ServerMap.preupdate` otherwise; covers Java callers too).
`ConsistentSaves` (lost entities after crashes / restored backups, traced 2026-11-29): `GameEntityManager.Save` truncated
`entity_data.bin` in place under no lock (now temp file + atomic rename under `IsoChunk.WriteLock`,
`zfix.rt.AtomicFileOutputStream`); `ZipBackup`'s locked second pass took a top-level save file from the unlocked first pass
whenever that pass had it, changed or not (`lambda$writeBackupArchive$2`: top-level files now re-zipped when changed),
so `entity_data.bin` never matched the chunk files; the locked pass now waits up to 5 s for `GameEntityManager.needSave`;
and `ServerMap.ServerCell.update` skipped hot saves on a dedicated server (`!GameServer.server &&`), so a loaded chunk's
file kept MetaTags the next `entity_data.bin` no longer had (hot saves now run, via `saveChunk` -> the saver thread).
**Nothing may load a class inside a transform** (found 2026-11-30): a class the JVM loads while a transformer runs on that thread is never handed to any transformer (tested: `Bar` loaded from inside `Foo`'s transform never reached it). Up to 4.0.2 `Agent.log` printed to System.out inside the transform; on a server that is the game's logger, whose console format runs IsoWorld's static init (InventoryItem, GameTime, IsoAnimal...), so on the dedicated server `FastForwardItems`' step and speed patches, `AnimalPenCatchUp`'s `updateStatsAway` and `ServerProfile`'s `IsoWorld.update` never applied (NOT SEEN, or the "cell" column at 0). Console lines now go through a queue printed by the `zfix-console` daemon thread; transforms only write agent.log. The "on" line names the class (`Option: on (pkg/Class.method)`), and `Check --log` matches it with the class.
**Classes loaded before premain** (found 2026-12-19): PZ Optimization's premain (`pzoptagent.Agent.defineModOnly`, its
b42.23.0-20261218 build) defines its new classes in game packages through `privateLookupIn(anchor)`, `Class.forName`ing
one game class per package (BaseVehicle, IsoCell, DesignationZoneAnimal, WaveSignalDevice) before our agent registers,
so in 4.3.5 those patches never ran on a client with pzopt (race cars stuck at 122 km/h) while status said "on";
`Check --load` with both agents showed them NOT SEEN (`-XX:LogClassLoadingCauseFor=<class> -Xlog:class+load+cause`
names the loader). Since 4.3.6 premain retransforms every already-loaded patched class once (manifest
`Can-Retransform-Classes: true`; a second, retransform-only transformer added and removed around the call, so normal
loads stay retransform-incapable and a class loaded during the retransform is not patched twice); the retransform
starts from the class as loaded (pzopt's). Release check: `Check --load` with `-javaagent:pzopt/agent/pzopt-agent.jar`
first, as the game launches. **`java/check-pzopt.sh [release classes zip]`** (2026-12-21; default: the installed
game's `pzopt/`) does that in a scratch copy under `java/build/pzopt-check`, game and Zomboid folders untouched
(`-Duser.home` and `-cachedir=` point there): run it for every new pzopt release before installing it. Release
3111ad8e (2026-12-20, 964 override classes, 92 game classes loaded in its premain), 2585ec6a (2026-12-21, render
passes only since 3111ad8e; checked and installed 2026-12-22, two real starts with every patch on), c6429016, 31f2f4c0 (2026-12-22: liquid blood and rain, off by default; checked and installed 2026-12-23), 05e195ed and b111dddc (2026-12-23, newest: fog and snow track fixes; checked and installed 2026-12-23): every
patch on, only ServerProfile's `Event.trigger` skipped (pzopt calls handlers through
`pzopt.LuaTick`; the three timers pzopt's classes skipped got its fingerprints).
**Agent order** (found 2026-12-21): pzopt's transformer ignores the bytes it is given and returns its own class file,
so an agent registered before it loses every patch of a class pzopt replaces while its own log says "on" (probe agent
registered last, ours first: `GameTime`, `IsoAnimal`, `Food`, `ServerMap`, `CoopMaster` reached the JVM without our
code). That was every hosted server up to 4.3.6: pzopt's CoopMaster calls `pzopt.CoopAgent.addAgent(command)`
(`command.add(1, ...)`) right before `new ProcessBuilder`, our call sits at the constructor and also added at index 1,
so the server's command named ours first. Since 4.3.7 `HostAgent.place` puts ours behind the agents already there.
pzopt's `ModCompat` scan does not see our agent (it reads string constants only in classes that are transformers;
ours are in the patch classes): `Zomboid/pzopt/mod-compat.txt` says no Java mod patches its classes, so it switches
nothing off for us. Its Lua (`media/lua/*/pzopt/`) hooks `MainScreen`, `MainOptions`, `keyBinding`, `collectgarbage`
and, only while still vanilla, `ISInventoryPage:update` / `ISInventoryPane:renderdetails`. `Check --log` matched a
skip line by method name alone (`.update`), so one class's skip showed on another's patch; it wants the class too now.
**Several patches on one class** (found 2026-11-29): up to 4.0.2 `Patch.apply` chained them with
`ClassTransform.andThen`, and `transformingMethodBodies(a).andThen(transformingMethodBodies(b))` writes **every method
back unchanged** on the game's JDK 25.0.5 (reproduced alone: one transform, or one + a plain pass-through, works). No
error, the verifier passes, the log said "on". So in 4.0.0 - 4.0.2 these did nothing: `CraftInputItems` and
`CraftQueuedAmount`'s `setManualInputsFor` scope (CraftRecipeData), `AnimalPenClientReplay` and `AnimalPenCatchUp`'s
baby loop (DesignationZoneAnimal.doMeta), `BagContentsSync`'s five GameServer sends, `ConsistentSaves`' two ZipBackup
patches, while the Lua fixes they replace (AnimalZoneResync, BabyAnimalCatchUp, BagContentsSync) stepped aside. Now
each patch is its own `transformClass` pass on the previous pass's bytes, and a pass that leaves its method's
fingerprint unchanged is logged and counted as skipped, so "on" means the method really changed. Those six had
never run before 2026-11-29: play them before a release.
Added 2026-11-29 (built and verified by `zfix.Check`, not yet played): `VehicleSpeedLimit` (driver's client / SP: the
constant 34 in `BaseVehicle.updateVelocityMultiplier` -> `zfix.rt.VehicleSpeed.cap`: the server's `SpeedLimit` / 3.6 on
a client, never under 34; no cap in SP; still 34 while `breakingSlowFactor` > 0, see "Vehicle top speed"; plus
`SpeedLimit` max 150 -> 200 (where the engine force reaches 0) in the `ServerOptions` constructor, and while it is above 150 the server's two option
writers (`ConnectionDetails.writeServerOptions`, `ReloadOptionsPacket.write`) send `SpeedLimit` = 150 and an extra
`ZomboidFixesB42.SpeedLimit` entry last, which only a client's patched `putOption` applies: a vanilla client's
`DoubleConfigOption.setValue` refuses > max and keeps its old value, 70 on first join).
`GhostFloorItems` (`RemoveItemFromSquarePacket`: the server's `set` / `write` add a marker byte 0x5A + the floor item's
ID behind the vanilla fields, the client's `parse` reads them when exactly 5 bytes remain and `processClient` starts
with `index = FloorRemoval.index(...)` = where that client has the item, or -1; a received packet's buffer limit is
the packet's end (`ZomboidNetData.read` flips it) and nothing checks for unread bytes, so a game without the add-on
ignores them: needs both sides to help, vanilla with one). `ItemSyncReach` (server: `SyncItemFieldsPacket.parse`
right after `ContainerID.parse`: `zfix.rt.ItemSyncGuard.check` empties the ContainerID (`copy(new ContainerID())`)
unless the role has Edit Item, the container is in one of the sender's own characters' inventories, or a world
container's `getSquare()` is within 10 tiles of one; the game then drops the packet as not consistent, a log warning
only). `FullBright` (client: `DebugOptions.setBoolean` hands its arguments to `zfix.rt.FullBright.set`, and
`BooleanDebugOption.getValue` answers true for `FBORenderChunk.NoLighting` while the switch
"ZomboidFixesB42.FullBright" is on; flipping it redraws every chunk (`getRenderLevels(p).invalidateAll(DIRTY_REDRAW)`);
`*_AdminFullBright.lua` calls `getDebugOptions():setBoolean` instead of placing lamps when `javaFixOn("FullBright")` (drawing only: the game's light level stays dark, no help for reading; the user's choice, 2026-11-30);
pzopt's replaced render classes still read the option, **except under its `pixelLight`** (default off, read at launch):
chunk textures bake white and `pzopt.PixelLight` lights them per pixel from the native light, never asking for
`NoLighting`, so the world stayed dark with no lamps; since 4.3.7 the Lua side keeps its lamps when
`getPerformance():getPzoptOption("pixelLight") == "true"`, 2026-12-22, from the code, not yet seen in game). `ZombiePopInLog` (testing, shipped off: the `setCurrent` in
`NetworkZombieSimulator.parseZombie`'s build branch goes through `zfix.rt.PopIn.created`, one console line per zombie
built within 25 tiles on a visible square, plus a `pop-in teleport` line when `NetworkZombieAI.parse` teleports an existing zombie > 3 tiles off;
since 4.2.2 also on the server (`zfix.rt.PopInServer`): `NetworkZombiePacker.send`'s `getZombieData` call logs `pop-in relay`
(first relay of a zombie to a player within 25 tiles, or the first after 5 s) and, every 10 s, `pop-in silent` (zombies
within 25 tiles of a player whose owner sent nothing for 5 s); `parseZombie`'s `lastRemoteUpdate = 0` records each owner
update's time; see "Zombie sync").
`ZombieOwnerChecks` (2026-11-30): `NetworkZombiePacker.updateAuth` (every server update, from `postupdate`) calls
`NetworkZombieManager.updateAuth(z)` for every loaded zombie; an owned one returns unless 2 s passed
(`lastChangeOwner`), an ownerless one (`getOwner() == null`, the far ones) always runs the full search over every
connection's players (`getRelevantAndDistance`) and `moveZombie(z, null)`. With ~6,000 loaded that was up to 8.4 s of
every 10 s (profile, `mapOut`). `zfix.rt.ZombieAuth.update` skips an ownerless, targetless, ungrappled, live zombie
unless `(frameCount + onlineId) % 5 == 0` (a check every 0.5 s). No Lua side: Lua cannot reach it.
`QuietHotbarRadios` (2026-12-15, client, 42.23 only): see the feature line under "Features built on these findings".
`InstantTransfers` (2026-11-30, server): `ItemTransactionPacket.processServer` ends with `TransactionManager.update()`,
so a Fast Timed Actions (0-length) transfer or grab moves as its Request arrives instead of at the next server frame;
Lua side `FastTransfers` (off by default), see "Time speed and timed actions in multiplayer".
`HostedServer` (2026-11-29): Host on the main menu starts the server as a child JVM (`CoopMaster.launchServer`:
java.home's java, memory, library / class path, user.dir, a few -D, the GC flag, `zombie.network.GameServer -coop ...
-cachedir=<client's>`) with **no -javaagent**, so before this no Java fix (and no pzopt) ran in a hosted game's server.
The patch hands the command to `zfix.rt.HostAgent.withAgent` before `new ProcessBuilder`, adding our own -javaagent
(absolute path) only; the child reads the same java.ini and, through the same -cachedir, the menu's
`Lua/ZomboidFixesB42_java.ini`, and writes no status file (a server never does, so the menu keeps the client's).
pzopt replaces CoopMaster on clients (own fingerprint) and passes its own agent on too (`pzopt.CoopAgent`), so the
hosted server runs pzopt's classes as well (wrong here until 2026-12-21; see "Agent order" above).
`ServerProfile` (testing, shipped off; in the menu for hosts, nothing in single player or on a joined game; added 2026-11-29): the dedicated server's counterpart of
pzopt's profiler (pzopt is not installed on the server). Entry / exit timers on `GameServer.mainLoopDealWithNetData`
(per packet type), `ServerMap.preupdate` (frame start), `IngameState.update`, `IsoWorld.update`,
`VehicleManager.serverUpdate`, `ServerMap.postupdate`, `PlayerDownloadServer.update`, `ZipBackup.onPeriod`,
`NetworkPlayerManager.update`, `WorldMapVisitedServer.update` (frame end, last call of the frame, `GameServer.main`
~1233), and `Event.trigger`'s `protectedCallVoid` per Lua handler (event, mod, file, first line); a watchdog thread
samples the main thread's stack in a frame or packet past 200 ms. Writes `<Zomboid>/zfix-server-profile.out` (a line /
10 s, Lua and packet tops / minute, SPIKE blocks; `zfix.rt.ServerProfile`). To use: `ServerProfile=true` in the
server's `<game>/ZomboidFixesB42/java.ini`, restart, read the file over SSH.
A Lua fix a Java fix replaces steps aside through `ZomboidFixesB42.javaFixOn(option)`
(shared, reads the status file once) and its sandbox tooltip says so (the user's rule, 2026-11-29; the menu's text
names the Lua fix): AnimalZoneResync (client), BabyAnimalCatchUp; StuckActions stays as a backstop, CraftingPerformance
mostly stops waiting by itself.
`fixMovedItems` (Lua, CraftingPerformance) finds 12+ moved ingredients in one tree walk. java.ini
`Verify=true` makes runtime helpers run the game's code beside theirs and print `CraftQueuedAmount mismatch` lines
to console.txt. The installers append java.ini lines a player's copy lacks (missing = off), keeping the rest. Runtime helpers live in
`zfix.rt` (compiled against the game jar, loaded by the game on first call; premain never touches them).
Checked and left (2026-11-28): the item tooltip's recipe flags (`getUsedInRecipes` / `isFavouriteRecipeInput` /
`getResearchableRecipes`, twice a frame) are map lookups per recipe, not item scans; `hasRecipeAtHand` (skill-gated
recipes) is one item pass that any exact cache would repeat; `getInventoryWeight` is steady per-frame work.

## Paths

- Game Lua: `~/Library/Application Support/Steam/steamapps/common/ProjectZomboid/Project Zomboid.app/Contents/Java/media/lua`
- Game jar: `.../Project Zomboid.app/Contents/Java/projectzomboid.jar` (classes are Java 25, major version 69)
- Bundled JRE (no system Java on this Mac): `.../Project Zomboid.app/Contents/PlugIns/jre-aarch64/Contents/Home/bin/java`
- Mod root: `Contents/mods/ZomboidFixesB42/42.20/media/` (lua/client, lua/server, lua/shared, sandbox-options.txt, lua/shared/Translate/EN)

## Decompiling the game

**On the Windows PC: the modding hub `D:\Zomboid`** (shared by every mod, not in any repo; its `README.md` says the
rest; set up 2026-12-06). `D:\Zomboid\<version>\` = `projectzomboid.jar`, `classes/`, `src/` (Vineflower), vanilla
`media/lua` and `media/scripts`; `decompile.sh <version> [game folder]` makes one from the installed game (default)
or any game / server folder; `fetch.sh <branch> <version>` downloads a Steam branch of the dedicated server (app
380870, anonymous, steamcmd in Docker; `pre-release` = the 42.23 RC as of 2026-12-06) and decompiles it; `env.sh`
puts the hub's JDK 25 and python3 shim on PATH and sets `PZ_DIR`, `ZOMBOID`, `VINEFLOWER`. Rule (the user's,
2026-12-06): decompiles, game file copies and shared tools go in the hub, never in a mod repo's `local/`; a repo's
`local/env.sh` holds only its own machine settings and sources the hub's. steamcmd answers "Missing configuration"
on a fresh login for any branch unless `+app_info_update 1` comes first. `unzip 'zombie/*'` extracts only the top
package on Windows (134 of ~5100 classes): use `jar xf <jar> zombie`.

**On the second Windows PC (no D: drive): the hub is `C:\Users\jenek\ZomboidHub`** (set up 2026-12-11; `env.sh`, the
repo's `local/env.sh` sources it). `42.22` = the installed 42.22.2 (its `media/lua` also holds pzopt's own `pzopt/`
files), `42.23` = the dedicated server's `pre-release` branch (42.23.0-RC4, build 27293642, `servers/pre-release/`);
`tools/` holds Vineflower, Temurin JDK 25 and the native Windows steamcmd (exits with code 7 after updating itself on
its first run: run it again). No `decompile.sh` / `fetch.sh` there yet: the steps are the plain commands below with
Python's `zipfile` for extracting (no `unzip` in Git Bash).
**PZ Optimization's source on that PC** (2026-12-21, for pull requests to xD3I/PZ_Optimization, issue 160): the
user's fork cloned at `C:\Users\jenek\PZ_Optimization` (`origin` = the fork, `upstream` = xD3I; branch from
`upstream/master`; the fork's own master lags). Its scripts are Linux ones: in Git Bash `scripts/build.sh` stops at
the first javac ("Argument list too long", ~1,500 sources as arguments), so it is built in **WSL** (`Ubuntu-24.04`,
no sudo there: a Linux Temurin JDK 25 sits in `~/ZomboidHub/tools/jdk-25` inside WSL, python3 is the distro's).
The clone has `core.autocrlf=false` (LF working tree, or bash fails on the scripts). In WSL: `export
PATH="$HOME/ZomboidHub/tools/jdk-25/bin:$PATH" PZ_DIR="/mnt/c/Program Files (x86)/Steam/steamapps/common/
ProjectZomboid" ZOMBOID=/tmp/pzopt-zomboid`, then `bash scripts/build.sh` (13 min on /mnt/c; ends with its bytecode
audit, 0 mismatches on the untouched tree) and `bash scripts/test.sh` (~250 test mains, well over half an hour there).
Call wsl from PowerShell, or Git Bash rewrites `/mnt/c/...` arguments. The build rewrites the tracked
`src/lua/client/pzopt/pzopt_optimizations_dates.lua` from git tags (`git checkout --` it before committing), and
`GcChoiceTest` fails in WSL (it clamps the heap to half the VM's RAM): neither is ours. For a change in `src/pzopt`
only, recompiling that file into `build/classes` and running the tests is enough (the audit covers `src/overrides`).
The fork's `master` = upstream's master + one commit holding `TODO.md` (what is left to send, the per-PR steps; user,
2026-12-21): keep it up to date, and never branch a PR from it.
Commits there carry no `Co-Authored-By: Claude` line and PR bodies no "Generated with" line (user, 2026-12-21, after
PR 165 listed Claude as contributor; the commit was rewritten and force-pushed).
Their rules for a change: root `CLAUDE.md` there (a `// pzopt:` marker on every edited line of an override, each
edit in prose in `docs/override-edits.md`, a test in `tests/pzopt`).

**On the Mac: the hub is `~/ZomboidHub`** (set up 2026-12-07, same layout and script names; `~/Zomboid` is the
game's cache folder there). `42.22` = the installed 42.22.2 (Steam build 26486631), `42.23` = the dedicated server's
`pre-release` branch (build 27118802, 42.23.0-RC2, downloaded to `servers/pre-release/`, 6.8 GB); `tools/` holds
Vineflower, Temurin JDK 25 (aarch64) and the native macOS steamcmd. `fetch.sh` uses that steamcmd with
`+@sSteamCmdForcePlatformType linux` (the jar is the same on every platform): steamcmd in Docker (amd64 image) segfaults
at "Loading Steam API" under emulation on Apple Silicon. On the Linux server the jar is in `java/` and `media/` one
level up (`decompile.sh` looks in both). This repo's `local/env.sh` sources the hub's `env.sh`, so `java/build.sh`
builds and checks against both jars here too. Vineflower fails one method of 42.23's `RequestDataPacket` (the file
carries a "Couldn't be decompiled" comment; use CFR for it).

The plain commands behind `decompile.sh`, should the hub be missing (CFR 0.152 also works for single classes):

```sh
JAVA=".../Project Zomboid.app/Contents/PlugIns/jre-aarch64/Contents/Home/bin/java"
JAR=".../Project Zomboid.app/Contents/Java/projectzomboid.jar"
curl -sSLo vineflower.jar https://repo1.maven.org/maven2/org/vineflower/vineflower/1.11.1/vineflower-1.11.1.jar
mkdir classes src && (cd classes && unzip -q "$JAR" 'zombie/*')
"$JAVA" -Xmx6g -jar vineflower.jar -dgs=1 -rsy=1 -log=WARN -thr=8 classes src   # ~5080 classes -> ~3078 .java, a few minutes
```

Decompiling only a few classes takes seconds: `unzip -q -o "$JAR" 'zombie/Lua/LuaManager*.class'` (any glob) into an
empty folder and point Vineflower at it. `strings` fails on `.class` files on macOS ("fat file"); read constant-pool
names with Python instead (`re.findall(rb'[A-Za-z_][A-Za-z0-9_]{3,}', data)`), e.g. to check which enum constants
or methods exist.

## Tooling on this Mac

- Local MP test without Steam: `TienGiveItemMP/scripts/mptest.sh` (server + two clients, separate `-cachedir`s under
  `~/ZomboidTest`). Launch = the bundled JRE from `Contents/Java` with `-Dzomboid.steam=0 -Djava.library.path=.
  -classpath .:projectzomboid.jar`, main class `zombie.network.GameServer` (`-nosteam -cachedir= -servername
  -adminpassword`) or `zombie.gameStates.MainScreenState` (client, also needs `-XstartOnFirstThread`; `-nosteam` and
  `-cachedir=` work there too). Without Steam, mods are only searched in `<cachedir>/mods` (`ZomboidFileSystem`: the
  `~/Zomboid/Workshop` staging folders are scanned only in Steam mode), so symlink `<mod>/Contents/mods/<id>` there.
  With Steam, mod ids resolve in `ZomboidFileSystem` order `workshop,steam,mods` (`-modfolders` changes it),
  first folder wins (`setModIdToDir` = `putIfAbsent`): a stale `~/Zomboid/Workshop` copy of someone else's mod
  hides the subscribed update, on joining a server too. A server's first run writes the full `Server/<name>.ini` around a partial one (`Mods=` accepts `id;id`, backslashes
  are stripped) plus `<name>_SandboxVars.lua`.

- No Lua interpreter. Syntax-check with luaparser: `pip3 install --target <scratch>/py luaparser`, then
  `PYTHONPATH=<scratch>/py python3 -c "from luaparser import ast; ast.parse(open(f).read())"`. It only checks syntax;
  walking its AST for free names is a cheap way to spot typos in globals.
- Python 3 with Pillow and `sips` are available (image sizes, generating lists of game files).
  On the second Mac (2026-12-07) `/usr/bin/python3` (3.9) has neither Pillow nor numpy: they are in the hub,
  `~/ZomboidHub/tools/py` (`python3 -m pip install --target ~/ZomboidHub/tools/py Pillow numpy`). `python3 -I`
  ignores PYTHONPATH, so a script run that way appends the folder to `sys.path` itself (Guns of Tien's
  `image_search.py`, `ref_hunt.py`, `photo_grid.py` do). Blender 5.2.2 is `/opt/homebrew/bin/blender`.
- Steam can list Workshop items as installed with nothing on disk (2026-12-07): `appworkshop_108600.acf` had 211
  items and 23.6 GB, `steamapps/workshop/content/108600` was empty. `logs/workshop_log.txt` showed all 214 items
  "Set ... to disabled locally" (Properties > Workshop), after which the files were gone; enabling single items
  again ran a download job with an empty list ("last update installed nothing"), because the manifests still
  matched. Verify integrity of game files, or unsubscribe and resubscribe, makes Steam fetch them. steamcmd on
  macOS writes its logs into the Steam client's own `~/Library/Application Support/Steam/logs`: the two share
  that folder, so the hub's steamcmd was not used to fetch Workshop items into it while Steam ran.
- On the Windows machine Python is the `py` launcher (`python3` is a Store stub). A real Lua (5.5) for running a mod
  file against mocked Java objects: `py -m pip install --target <scratch>/lupa lupa`, then
  `lupa.LuaRuntime().execute('loadfile([[harness.lua]])([[mod.lua]])')`. Mocks are plain Lua tables with methods
  (Python objects do not take `obj:method()` calls). An earlier server-side `ZombieAttacksWearClothing` was checked that
  way, against a Lua port of vanilla's attack code.
- Line endings on Windows: most files in these repos are CRLF in the working tree (git autocrlf), and two common edits
  silently rewrite a whole file to LF: Git Bash's `sed -i`, and Python reading in text mode then writing with
  `newline=''`. Git hides it (`git diff` shows only the real lines, plus an "LF will be replaced by CRLF" warning).
  Use the Edit tool, or Python in binary mode (`open(p, 'rb')`, edit, write back with `\r\n`), and check with
  `b.count(b'\r\n')`.
- A mod folder in `~/Zomboid/Workshop/<mod>` takes precedence over the same mod id subscribed on Steam, so a stale
  local copy hides the subscribed version (Nick's Inventory Selection Fix 1.0.0 vs 1.0.1, which ships
  `NISF_ShiftRange.lua`; this mod's own copy of that fix was dropped).
- The shell is zsh: `$var[...]` is array subscripting, so `"$f[:.]"` inside a grep pattern breaks; use Python for
  such loops.

## Lua environment (Kahlua) and load order

- Files load alphabetically per folder, shared, then client, then server; `.` sorts before `_`, so
  `ZomboidFixesB42.lua` loads before `ZomboidFixesB42_X.lua`, and `ZomboidFixesB42_AdminHotbar.lua` before
  `ZomboidFixesB42_AdminHotbarActions.lua`. `require "ZomboidFixesB42_AdminHotbar"` (path relative to the lua/client,
  shared or server folder) forces an order.
- Client Lua already loads at the main menu (`isClient()` false there) and reloads with the server's mods when joining
  multiplayer. `media/lua/server` also loads on clients and in single player (hence the `if isClient() then return end`
  guards); a dedicated server does not load `media/lua/client`. At the main menu only shared + client are loaded
  (`LuaManager.LoadDirBase()`), and `media/lua/server` joins the require paths only when the game loads it, so a
  client file must not touch a server-folder class at file level (`ISBuildIsoEntity`, `ISBuildingObject`: nil there,
  and `require "BuildingObjects/..."` finds nothing); wrap such methods at `OnGameStart` (`*_Barricade.lua`).
  Within one folder, all vanilla files load first (sorted), then each mod's in mod order.
  Same relative path in two mods (or a mod and vanilla): `LuaManager.LoadDirBase` lists every file by its lowercase
  path under `media/lua/<folder>`, runs each path once, at its first place in the list, from
  `ZomboidFileSystem.getAbsolutePath` = the last mod loaded that has it (`activeFileMap`, logged as `mod "X"
  overrides <path>`). So a later mod's file, even an empty one, replaces another mod's Lua file; scripts
  (`media/scripts/...`) are replaced the same way. Script files at **different** paths load in one list sorted by
  lowercase path under media/scripts (42.21 `ScriptManager.Load`: vanilla's files first, then every mod's file
  together, `template_*` names first; mod order plays no part), and a later `model` block of the same name resets
  the earlier one, so a mod re-declaring another mod's model must put the file where it sorts after that mod's
  (`GunsOfTien/` sorts before Guns of Marz's `MarzWeapons/`, so its re-declared MP5 models silently lost). Translations are not: `Translator.tryFillMapFromMods` reads every
  mod's `Translate/<LANG>/<File>.json` in mod order and merges by key (a later non-empty value wins). Every
  mod's sandbox-options.txt is read too (not traced in Java: many mods log "overrides media/sandbox-options.txt"
  and all their options exist).
- Pitfalls: `cond and nil or x` always gives `x` (write an if); a `string.gsub` replacement string treats `%` as special
  (escape user text with `gsub(s, "%%", "%%%%")`); `string.gsub` returns two values, so wrap it in parentheses when
  returning or concatenating at the end of a list; there is no `next()`; `gsub` with a function replacement works;
  vanilla never uses `string.byte/char`, so avoid them. `%` truncates toward zero (KahluaThread OP_MOD: `a - (int)(a / b) * b`), so `-45 % 360` is -45, not Lua's 315: shift a negative value up before taking `%`. `coroutine` (create/resume/yield/status/running) **is**
  available (`J2SEPlatform.newEnvironment` registers CoroutineLib; vanilla never uses it); there are no threads for Lua
  (one `KahluaThread` on the main thread), so long work is time-sliced with coroutines resumed from `OnTick`. A coroutine
  cannot yield from inside a Lua function that Java called (a `table.sort` comparator, an event handler it calls).
  A Java `BufferedReader` / `LuaFileWriter` stays usable across yields. Kahlua is slow at string work: one
  `string.match` with 10 captures per line parses about twice as fast as splitting with `gmatch` into a table
  (~2000 lines/s of a 10-field record at 8 ms per 100 ms tick on this Mac).
  A dedicated server with `PauseEmpty=true` (default) does not tick while nobody is online, so `OnTick` work waits.
  `tostring` of an integer-valued number gives "5", but
  `getText(key, n)` gives "5.0" — pass `string.format("%d", n)`. A literal `%` in a translation string must be
  written `%%` even when the key takes no arguments (vanilla: `"%% full"`): the Translator runs every string through
  Java's formatter at load and a lone `%` logs `UnknownFormatConversionException ... ERROR: Formatting "<key>"`. Escaped double quotes (`\"`) inside a
  translation string do not work in game; quote with single quotes instead.
  A **dedicated server has no mod translations** (42.21 `GameServer.main` runs `Translator.loadFiles` once, before
  `doMinimumInit` loads the mods): `getText` of a mod key returns the key, `getTextOrNull` nil, and item scripts keep
  their `DisplayName`. A name the server writes into an item (`setName`) must not come from a mod translation.
  Java setters typed with game classes (`HandWeapon:setMuzzleFlashModelKey(ModelKey)`) throw when passed a string.
- Server load from Lua: `getServerFPS()` is a constant 10; `getAverageFPS` / `getCPUTime` read `GameWindow` (client
  loop). `getPerformanceLocal()` (`PerformanceStatistic`) has `avg-update-period`, `max-update-period`, `min-update-period`
  (ms per server update), `fps`, memory counters, but the table is refilled only every `MultiplayerStatisticsPeriod`
  seconds (server option, default 1, 0 = never; `StatisticManager.update` from `GameServer` ~1176). Timing `OnTick` intervals with
  `getTimestampMs()` yourself always works (~100 ms per server update when healthy).
- Files: `getFileWriter(name, createIfNull, append)` / `getFileReader(name, createIfNull)` (nil if missing) read and
  write `Zomboid/Lua/<name>`. Server identity on a client: `getServerIP()`, `getServerPort()` ("" in single player);
  save name: `getWorld():getWorld()` (`getCurrentSaveName()` is the full save folder path).
- Keys: `Events.OnKeyPressed(key)`, `getKeyName(key)`; mod key binds via `PZAPI.ModOptions` (see below).
  `OnKeyPressed` fires when a key is **released** (`GameKeyboard.update`); `OnKeyStartPressed` when it goes down,
  `OnKeyKeepPressed` every frame while held (none of them while a text box has focus or a UI element takes the key).
  `isKeyDown(key)` and `isMouseButtonDown(0)` poll the current state.

## Mod conventions

- One feature = `client/ZomboidFixesB42_<Feature>.lua` + `server/ZomboidFixesB42_<Feature>.lua` (+ `shared/` if both need it).
  Each file opens with a long block comment explaining the vanilla bug and the Java behind it, then guards with
  `if isClient() then return end` (server files) / `if not isClient() then return end` (client-only MP files).
- Client/server commands go through `sendClientCommand(player, ZomboidFixesB42.MODULE, ZomboidFixesB42.CMD_*, args)`;
  command names are constants in `shared/ZomboidFixesB42.lua`. Each server file registers its own `Events.OnClientCommand`
  handler and ignores other commands.
- Server handlers always check the sender's capability (`player:getRole():hasCapability(Capability.X)`), clamp and
  validate every argument, and log admin actions with `print("[ZomboidFixesB42] ...")`.
- **Every** feature can be switched off by a sandbox option (`page = ZomboidFixesB42`) with a name and a long `_tooltip` in
  `Translate/EN/Sandbox.json`, read at run time as `SandboxVars.ZomboidFixesB42.<Option>` through a file-local `isEnabled()`
  (`vars ~= nil and vars.<Option> == true`: off until the option is known to be on, never `~= false`).
  Only REALLY closely related fixes share one option, where anyone who wants one wants them all: `ItemDataFixes` (item
  property fixes), `RecipeFixes` (recipe and repair edits), `AdminTag` (enum 1 vanilla / 2 every cheat / 3 never,
  `Sandbox_<translation>_option<n>` labels), `BodyStatsEditor` (also the hotbar's body part toggles). Merged tooltips
  list each fix on its own line (`\\n` in the JSON, as vanilla writes it).
  Exception: a plain correction of a vanilla UI's layout (columns, staying on screen; `*_AdminPowersLayout.lua`)
  gets no option and no README / forum / mod.info line: it is how the window should have been.
  Client overrides fall back to vanilla when off; server handlers ignore (or refuse with a reply, if the client waits)
  commands when off. Every option defaults to **on** (opt out, not opt in); numeric ones default to a working value,
  not their "off" value. The few that default off (AdminSpawnProtection = 0) are marked
  "(off by default)" on their line in README/forum/mod.info; non-obvious numeric defaults are stated there too. Beta =
  **not yet played in game**, so it may not work properly: titled `[BETA] ...`; README/forum/mod.info mark `(beta)` at the
  end of the feature's line (forum: in its `[b]` heading), never "optional". Drop the label once it has been played.
- Renaming or merging an option resets it on existing servers (checked in the 42.21 jar): `GameServer.doMinimumInit`
  runs `SandboxOptions.loadServerLuaFile` (`readLuaFile`: each known option's `fromTable`, an absent key keeps the
  default) then `saveServerLuaFile`, which rewrites `<name>_SandboxVars.lua` from the known options only, so old keys
  vanish and new ones are written at their default; `IsoWorld.init` (not on clients) then reads the save's
  `map_sand.bin` (`SandboxOptions.load(ByteBuffer)`: name/value pairs through `upgradeOptionName` + `optionByName`),
  where an unknown name is only logged and skipped. No error, but the old values are gone before any mod Lua runs
  (`SandboxVars` is rebuilt by `toLua`), so there is no Lua migration; tell server admins in the forum post.
- `type = string` sandbox options work (text box in the sandbox screens, `CustomStringSandboxOption`, no length limit),
  but their `default` cannot contain a comma: `ScriptParser.readBlock` ends a value at every comma. Lists default to
  semicolons and the code accepts commas too (the value set in game is a quoted Lua string).
- A client with a newer copy of the mod than its server (seen 2026-11-28): options the server does not know keep the
  client's own default in `SandboxVars` (the new `BetterWalkieTalkiesScan`, default true, ran on a client whose server
  had the older Zomboid Fixes). So a client-only fix can be tested before the server is updated; not traced in Java.
- Sandbox vars do not exist yet when a mod file loads. `IsoWorld.init` calls `SandboxOptions.load` (server/SP; a client
  already has the server's) before `GlobalModData.init`, which fires `OnInitGlobalModData` — so load-time work that depends
  on an option (e.g. item script `DoParam`) goes there. There is no Lua event for sandbox options changing mid-game,
  and **no timer may poll for it** (user's rule, 2026-10-25, all mods: a performance cost for something admins rarely
  do): load-time work reads the option once at world load, its name ends in " (Requires Restart)" (forum.txt
  quotes it the same way) and its tooltip says a change takes effect after a restart. Code that already runs anyway
  may read an option live. In-game sandbox changes (42.22, traced 2026-11-20): in MP the admin window's Apply sends
  the options to the server, whose `receiveSandboxOptions` runs `load` + `applySettings` + `toLua` and relays them to
  every client, which runs the same, so `SandboxVars` is live everywhere. In single player (debug menu)
  `ISServerSandboxOptionsUI:settingsFromUI` only `getSandboxOptions():set`s the Java options, so `SandboxVars` stays
  stale until a reload unless something calls `getSandboxOptions():toLua()` (TienSkillMastery's
  `*_SandboxRefresh.lua` wraps `settingsFromUI`). Recipe edits must wait for
  `OnLoadMapZones` (see "Item and recipe scripts at run time"). Leaving a game runs `ScriptManager.Reset` + `Load`
  without always reloading Lua, so a file-level "already applied" flag must be cleared at world load.
  UI strings go in `Translate/EN/IG_UI.json` as `IGUI_ZomboidFixesB42_*`.
- Every feature is listed in README.md, forum.txt (one post, the pinned Discussions thread: what it does + its sandbox
  option) and mod.info (`description=- ...`); keep all three in step. workshop.txt lists no features, only the intro and
  a pointer to that thread: Steam caps the Workshop description at 8000 characters, and a longer one fails the in-game
  upload with `Failed to update workshop item, result=8` (every upload from 2026-09-29 to 10-04 failed that way, so
  the server kept an old copy).

## Networking (Java)

- Packets are `INetworkPacket` classes annotated `@PacketSetting(requiredCapability=..., handlingType=...)`.
  `handlingType` bits: 1 = server handles, 2 = client handles, 4 = client while loading.
  `PacketTypes.PacketType.onServerPacket` drops a packet unless `PacketAuthorization.isAuthorized(connection, type)`
  (the sender's role must hold `requiredCapability`), then `parseServer` -> `isConsistent` -> anticheats -> `processServer`.
- A client moving its own player (Lua `setX/Y/Z`) is checked by the server's anti-cheats on the next PlayerPacket
  (Power, Speed, NoClip, + Player for the reliable one; any option but 4 = on, "log" included). `AntiCheatNoClip`
  (42.21) compares with `connection.releventPos` and refuses a move **up** a level without stairs, a sheet rope or a
  burnt-out square (straight up is 3D length exactly 1.0, under the "basement" branch's > 1.0; down always passes).
  `react` runs whatever the policy: `GameServer.sendTeleport` back to `releventPos`, packet dropped. Admins
  (`CantBeKickedByAnticheat`) are bounced without any log line. Only `sendTeleport` sets the 500 ms exemption, and
  no Lua path reaches it; `AntiCheat.isEnabled` reads the option live (`getServerOptions():getOptionByName(...)`
  `:setValue(4)`). So Sewers Under Every Town's climb up a ladder (client `setZ` one level up) is bounced back into
  the sewer unless `AntiCheatNoClip` is disabled; a fix holding the option off per climb was dropped (2026-10-05) in
  favour of disabling it. 42.22's climbable map ladders (`ClimbState`) get the same bounce: `checkUnreachablePath` still
  knows no ladder (re-traced 2026-12-05, after the option was set back to 3 and ladders on Raven Creek dropped the
  admin back down, silently). Speed is skipped for teleport-capable roles. `AntiCheatSpeed` (42.22) compares
  `NetworkCharacterAI.SpeedChecker` speed, which is **tiles per second** (distance x 1000 / ms, sampled at most once a
  second), with 20 on foot and with the `SpeedLimit` number in a vehicle, so a vehicle's real limit is 3.6 x
  SpeedLimit km/h.
- `INetworkPacket.send(IsoPlayer, type, ...)` on the server goes to that player's own connection only;
  `INetworkPacket.send(type, ...)` on a client goes to the server.
- `GameServer.sendAddItemToContainer` / `sendAddItemsToContainer` / `sendRemoveItem(s)FromContainer` /
  `sendReplaceItemInContainer` (~2476): a container whose `getCharacter()` is a player (the main inventory, or any bag
  nested in it) goes to **that player only**; otherwise to clients near the container's parent object or world item.
  So the server can move an item from one player's inventory into another's with `DoRemoveItem` +
  `sendRemoveItemFromContainer` and `AddItem` + `sendAddItemToContainer` (TienGiveItemMP does).
  A bag lying in a vehicle part or a crate has neither (42.21): its container's parent is only set by
  `IsoObject.setContainer` (an object's own containers; a dropped bag's world object, which stays its parent after
  pick-up until recycled), so those sends reach **nobody** (or the bag's old floor spot). The packet's address is
  fine for a bag directly in a vehicle part (`ContainerID.set` → `ObjectInVehicle` from the outermost container:
  vehicle ID, part index, bag ID, looked up in the part's container only); a bag in a crate gets `ObjectContainer`
  with `getContainerIndex` = -1 (`getContainerByIndex(-1)` = nil on both ends, so even vanilla transactions into it
  fail on the server). Java transactions send with `sendToRelative` at the ContainerID's x, y and are fine.
  `*_BagContentsSync.lua` wraps the five globals (parent = the vehicle during the call; else re-send the outermost bag).
- Sounds (42.21): on a client `character:playSound(name)` (`CharacterSoundEmitter.playSound` -> `FMODSoundEmitter.playSound`,
  same in pzopt's copy) plays locally **and sends a `PlaySoundPacket`** for that character (none for an invisible player),
  and `stopSound` / `stopOrTriggerSound` send a `StopSoundPacket` by sound name; the server relays both to the other
  connections near the character (70 tiles or the clip distance, never back to the sender), which play it with
  `playSoundImpl` / stop it with `stopOrTriggerSoundByName`. This holds for **any** character, a remote one included:
  a client calling `playSound` on another player's character makes every other nearby client, that player too, play it.
  Local only: `getEmitter():playSoundImpl(name, nil)` (0 for a remote invisible player), `stopSoundLocal(h)`,
  `stopOrTriggerSoundLocal(h)`. So `ISHandcraftAction` (craft and completion sounds via `playSound`) is heard by
  everyone, while `ISAddItemInRecipe` (`playSoundImpl`) is not; `*_CraftSounds.lua` relays only the ingredient sound
  and replays it with the local calls. Other clients also hear anim XML `PlaySound` events (every client animating the
  character runs them). Lua's `sendPlaySound(sound, loop, object)` is server only and goes to every relevant client,
  the owner included, with no handle to stop it. A remote player's action animation
  does sync: `BaseAction.setActionAnim` enters `PlayerActionsState` on a client, whose state params carry the action's
  anim variables captured at that moment (a variable set after `setActionAnim` is missed) and hand models;
  `IsPerformingAnAction` reaches remote copies through the `NetworkPlayerVariables` flag.

### Player stats are server-authoritative

`zombie/network/NetworkPlayerManager.java` runs on the server for every online player and pushes to the
**owning client only**:

| every | packets | contents |
|---|---|---|
| 0.5 s | PlayerHealth | health |
| 1 s | PlayerStats, PlayerEffects, PlayerXp | PlayerStats = `Stats.save` (all CharacterStats) + `Nutrition.save` + TimeSinceLastSmoke + `BodyDamage.saveMainFields` |
| 2 s | PlayerDamage, PlayerInjuries | body damage / wounds |

`BodyDamage.saveMainFields` = CatchACold, HasACold, ColdStrength, TimeToSneezeOrCough, ReduceFakeInfection,
HealthFromFoodTimer, painReduction, coldReduction, infectionTime, infectionMortalityDuration, ColdDamageStage.

Consequence: anything a client sets only on its own copy of a stat is overwritten by the server within a second.
Anything the **server** sets reaches the owning client by itself within a second.

Other packet contents: PlayerDamage = MaxWeight + CorpseSicknessRate + full `BodyDamage.save` (every body part incl.
infected/fake-infected flags, wetness, health, then main fields + thermoregulator). PlayerHealth = each body part's health.
PlayerEffects = sleeping-tablet/beta/depress/pain effects. PlayerXp (`XP.save`) = **traits**, total XP, per-perk XP
**and perk levels** — so trait and skill-level changes made on the server reach the owner within a second too.
NOT carried by anything: `BodyDamage.isInfected` (general flag), `isIsFakeInfected`, `isIsOnFire` — server-only state.

The client does not simulate its own body: `BodyDamage.Update` (~2101) returns immediately on a client for the local
alive player, and for **remote** players it calls `RestoreToFullHealth()` every update. So another player's
stats/body/nutrition on an admin's client are fake (full health, default stats). **The vanilla Player Stats
("Check Stats") window is therefore not accurate for other players** (weight etc. are stale/default). Anything that
shows another player's live values must ask the server.

Zombie attacks on players and clothing wear (42.21): `BodyDamage.AddRandomDamageFromZombie` (~1252) runs on the client
that owns the zombie (`AttackState` "AttackCollisionCheck"; remote zombies run `AttackNetworkState`). Its outcomes:
thump (`Rand.Next(100) <= baseChance`, no wound) and blocked (`Rand.Next(100) < getBodyPartClothingDefense`) call
`addHoleFromZombieAttacks` and send nothing; only a wound that gets through sends `ZombieHitPlayerPacket`, and the server
rolls the whole attack again (`Bite.process`). Condition loss (`BloodClothingType.setConditionAndSync`: hole =
`getCondLossPerHole`, `CanHaveHoles = false` armor 1 in `ConditionLowerChanceOneIn`) does nothing on a client, so in
MP blocked hits never wear clothing (100-defense armor never breaks). Defense stays full until condition 0. Lua sees
each hole attempt as a synchronous `OnClothingUpdated` (from `IsoGameCharacter.addHole`), with no part; the zombie's
`AttackDidDamage` is true for a thump too; `setAttackedBy(zombie)` runs right before the roll, so inside that
`OnClothingUpdated` `player:getAttackedBy()` is the zombie. The server's `Bite.process` re-roll wears the server's copy
(blocked: `addHoleFromZombieAttacks`; through: `addHole(part, true)`, every layer) and sends ItemStats. In
`BloodClothingType.addHole` the hit item is the outermost (`getItemVisuals` = worn list order, walked backwards)
**unbroken** item whose `getBloodClothingType` covers the part with no hole there; a patched part has no hole, and
hitting it calls `Clothing.removePatch`, which (patch `hasHole`) re-adds the hole and subtracts `conditionGain` with
`setCondition(c, false)` **on a client too**. `ItemVisual:removeHole(index)` exists; `HumanVisual` has no remove.
`Clothing.ClothingPatch` fields (tailorLvl, fabricType) have no getters, so a removed patch cannot be rebuilt from Lua.
`Clothing.setCondition(int)` unwears (and drops) at 0 when `isRemoveOnBroken`; the inherited
`setCondition(int, boolean doSound)` never does. `Rand.NextBool(n)` = `Next(n) == 0`.
Spiked armor (42.21): `bodyPartIsSpiked` / `bodyPartIsSpikedBehind(part)` = a worn Clothing with tag `base:spiked` /
`base:spikedbehind` covering the part with no hole. A player shoving or knifing a spiked target gets
`spikePart(hand or foot)` = an ice pick `DamageFromWeapon` (`CombatManager.resolveSpikedArmorDamage`). A zombie's
scratch / laceration on a spiked part (before the defense roll) and a blocked bite call `zombie.spikePart`, which for a
character without BodyDamage is `Hit(IcePick, cell.getFakeZombieForHit(), 0, false, 0)`: blood and sound, **0 damage**
(only a bite that gets through also `Kill`s it; on an MP client that branch returns at `sendZombieHit` first, so only the
server's re-roll can). Lua sees it as `OnHitZombie` with that wielder (`getFakeAttacker()`; trap explosions use it too,
with the trap as weapon) and a `Base.IcePick` (`*_SpikedArmor.lua` adds the ice pick's damage on the owner).
`SyncVisualsPacket` (client `player:syncVisuals()` sends SyncClothing, SyncVisuals and HumanVisual, all reliability 3,
ordering 0, as is ItemStats) carries every worn item's holes, patches, dirt, blood **and condition** by position in
the worn list; the server applies them (`setConditionNoSound`, no unwear) and relays to the other clients, but parses
nothing if its worn count differs. After each hit it rolls, the server sends its own copy back the same way
(`GameServer.syncVisuals`), overwriting the owner's.
Worn lists: `setWornItem` / `removeWornItem` send `SyncClothing` themselves (server: to everyone, with SyncVisuals;
client: to the server). `SyncClothingPacket.process` (both sides) unwears every worn item not listed and, for a listed one
neither worn nor in the inventory, `CreateItem(type)` + `setID` and wears it outside any container, copying tint and
texture **only for remote players**: the owner's copy has the script's default look (a white scarf for a green one) and
is never saved. A client's `ItemContainer.Remove` (RemoveInventoryItemFromContainer) does not unwear. So a SyncClothing
from the client crossing the server's Unwear of an item it broke (a hit rolled on the server) leaves such a copy on both
sides with the real item's ID while the real item lies on the floor. `ItemContainer.AddItem` refuses an ID the
container already has (`Error, container already has id`), as does the client's AddInventoryItemToContainer (`Dupe item ID`).
Make-up (42.21): hidden `Clothing` items (`hidden = true`; `ISInventoryPane` skips `isHidden`) worn at locations whose
`getTranslationName()` starts with "MakeUp" (`ItemBodyLocation` are registry singletons, `tostring` = "base:makeup_lips").
`ISMakeUpUI` previews by wearing a client `instanceItem` (each change sends SyncClothing, so the server wears a copy
of it); single player applies in the window, MP queues `ISApplyMakeUp`, whose `complete` sends the tool
(`self.item`) instead of the make-up, so the owner wears a SyncClothing copy, and removes the replaced make-up only if
the server's inventory holds what is worn there (by then the preview copy). Removing is client only: its
`removeWornItem` unwears on the server through SyncClothing but the item stays in the server's inventory. The server
saves players (`ServerPlayerDB.serverUpdateNetworkCharacter` → `IsoPlayer.save`), so leftovers persist.
`*_MakeUp.lua` fixes both; ClothingWear's ghost check never takes make-up off.
Player saves with no data (42.22, traced 2026-11-13): `ServerPlayerDB.NetworkCharacterData` serialises the player into
a buffer grown from 32 KB to at most 1 MB; past that (`BufferOverflowException` logged) or on an IOException `buffer`
stays null and the UPDATE writes `data = NULL` over the good copy. On the next join `LoadPlayerProfilePacket.processServer`
finds the row and its `write` throws an NPE at `this.buffer.length` (~66), so no reply is sent and the client hangs at login.
Fix by hand in the save's `players.db`: restore that `networkPlayers` row's `data` from a backup, or delete the row.
One way inventories balloon: debug Delete > Selection (`ISRemoveItemTool.removeItems`) sends one
RemoveInventoryItemFromContainer per item, so past MaxPacketsPerSecond the server keeps the rest. The Lua global
`sendRemoveItemsFromContainer` (plural) **does nothing on a client** (42.22 `LuaManager.GlobalObject` ~9985 sends only
when `GameServer.server`; the singular one sends from both), so it cannot batch from a client: 3.4.0 tried and deleted
nothing on the server (reported 2026-11-20). `*_DeleteItems.lua` sends item IDs in its own `deleteItems` command
instead (own inventory / square / vehicle; the server needs Edit Item + Add Item, like vanilla's packet).
The area Remove Item Tool (`ISRemoveItemTool` window, 42.22, traced 2026-11-22): Items = `object.removeWorldItemsInArea`
(server Lua, UseDebugContextMenu, index-relayed `transmitRemoveItemFromSquare`); Corpses = client
`square:removeCorpse(body, false)` per body, local first, then one `RemoveCorpseFromMap` each, which the server allows
for ManipulateZombie (zombie) / AnimalCheats (animal) / ConnectWithDebug (`isPlayer()` = a private `player` field set
only at death, never saved, so a reloaded player corpse is refused for everyone); a refusal is only a log warning.
`*_RemoveItemTool.lua` removes both on the server (`removeCorpse(body, false)` there relays by object ID and frees it).
`ContainerID.set` (42.22) for a bag whose outermost container belongs to a world object, a corpse or a floor bag
calls `setObject`, whose `containerIndex = o.getContainerIndex(bag's container)` is -1, so packets into or out of it
resolve to nil on the server (a bag in your own inventory: `InventoryContainer` by ID; directly in a vehicle part:
`ObjectInVehicle`, both fine). `*_DeleteItems.lua`'s command addresses by square / vehicle and finds items by ID.
Knocked-off hats (42.21): `IsoGameCharacter.helmetFall` (server only; `AddRandomDamageFromZombie` ~1433 on any
non-thump roll, +40 for head / neck, before that roll's holes; falls; weapon hits on zombies) drops a `ChanceToFall`
item with `AddWorldInventoryItem(..., false)` and sends `ZombieHelmetFalling`; every client throws an
`IsoFallingClothing` that adds its own copy up to 60 frames later and fires `OnContainerUpdate(square)` (corpse removal
is the only other square caller). Items dropped there meanwhile (a scarf the same hit broke) sit in another order than
on the server, so index-addressed pickups remove the wrong one (`*_FallenClothing.lua` reorders with `objects:set`).
Mechanics XP once per part per day (42.21): `IsoPlayer.addMechanicsItem(key, part, time)` gives XP when `key` is not in
its saved `mechanicsItem` map (entries expire after 24 game h); keys are `itemID .. vehicle:getMechanicalID() .. digit`
(0 uninstall, 1 install, 2 repair, 3 engine parts). `mechanicalId` is saved, but `BaseVehicle.createPhysics` (every
time a vehicle enters the world) ends with `mechanicalId = Rand.Next(100000)` right before `OnSpawnVehicleEnd`;
`OnSpawnVehicleStart` fires at its start (not for spawn swaps or a vehicle that already has physics). Crafting:
`ISHandcraftAction:performRecipe` sends results with `Actions.addOrDropItem` before `luaCallOnCreate`, so Java OnCreate
changes (`RecipeCodeOnCreate.cutFish` fillet values) and the modData record miss the owner
(`*_MechanicsXP.lua`, `*_CraftResultSync.lua`). `RecipeCodeHelper.addItemToCharacterInventory` sends at once.
A handcraft keeps the containers it was queued with (`getContainers(player)`, sent with the action; the floor as a
`ContainerID` Floor at its old square), and `HandcraftLogic.performCurrentRecipe` (42.22 ~139) first runs
`isContainersAccessible` over all of them (> 2.5 tiles, an unreachable vehicle part, a padlock = false): one stale
container makes the craft do nothing while `complete` still returns true, so walkable crafts (ammo boxes) "finish"
unopened after a short walk (`*_CraftOutOfReach.lua`). `getContainers()` is the live list; a context-menu craft is
manual-input mode, its item sent by ID and re-pointed at the main inventory copy by `fixMovedItems` before the request.
Map items (42.21): `MapItem.save/load` write its `WorldMapSymbols`; `getSymbols` is @HiddenFromLua and the symbols
API comes from a map UI (`ISMap.mapAPI` is `getAPIv1()`, which has only `getSymbolsAPI()`; the V2 symbols, same
data, are `javaObject:getAPIv2():getSymbolsAPIv2()`, V2 symbols: `isUserDefined`, `isText/isTexture`,
`getSymbolID`, `getUntranslatedText` (nil for plain text) / `getTranslatedText`, `getLayerID`, position, RGBA,
anchor, scale, rotation, zoom range); nothing syncs a map item's symbols (`WorldMapClient` only shares the world map
singleton's), so the server saves them blank (`*_MapSymbols.lua` keeps them in modData). Print media:
`IsoGameCharacter.readPrintMedia` (saved set, the world map's print media icons) is added by `ISReadABook:complete`
(server, not synced) and `addReadMap` in `onCheckMap` (client only) (`*_PrintMedia.lua`).
Safehouse claims (42.21): `SafeHouse.canBeSafehouse(square, player)` (client menu and again in
`SafehouseClaimPacket.processServer`) calls a building non-residential when any room name is outside bathroom,
bedroom, closet, fishingstorage, garage, hall, kidsbedroom, kitchen, laundry, livingroom, diningroom, sewingroom,
office, emptyoutside, empty, or it has no bedroom/livingroom; many B42 houses fail (attic, sunroom...). Server option
`SafehouseAllowNonResidential` skips the test. Left unfixed by choice.
Bag max item size (42.21): `Item.maxItemSize` (script `MaxItemSize`, `DoParam`-able, read live by
`InventoryContainer.getMaxItemSize`) is checked only in `ItemContainer.hasRoomFor(chr, weight, floor)` against the
weight passed; `hasRoomFor(chr, item)` passes the item's. Lua's drag (`ISInventoryPaneDraggedItems:update` ~1439) and
`TransferSameTypeMultiContainer:consumeItems` pass running totals (`*_MaxItemSize.lua`, `*_RemoveMaxItemSize.lua`).
Java `TransactionManager.isConsistent` (42.22.2, re-traced 2026-11-29; an earlier note said it summed floor pickups,
wrong) calls `hasRoomFor(item + pending)` only on a client (the server's `ItemTransactionPacket.processServer` passes
no item, so it checks no size); pending = non-floor entries (item ID not -1) of that client's other listed
transactions into the same container whose items are still at their source, 0 in normal play.
Container filters (42.22): `ItemContainer.isItemAllowed` runs the script's `AcceptItemFunction` (a Lua function name,
looked up with `LuaManager.getFunctionObject`, cached on first use) for every check on both sides; vanilla's live in
`server/Items/AcceptItemFunction.lua`. The shoulder holster's (`HolsterShoulder`) allows pistol magazines only, two at
most (Capacity 1); `*_ShoulderHolster.lua` replaces it at file load and swaps the script `Tooltip` (`DoParam`).
Bag capacity / weight reduction (42.21): both persist per instance and travel in the item bytes (`ItemContainer.save`
writes `capacity`, `InventoryContainer.save` writes `weightReduction`, so saves, chunk data and every item send carry a
`setCapacity` / `setWeightReduction` made on the server), but `SyncItemFieldsPacket` carries neither (only modData),
so a live change reaches the owner's copy only by re-sending the item or by the client applying it itself. Clamps:
`ItemContainer.getCapacity` caps an item's container at 50 (vehicle part 1000, else 100), `InventoryContainer.getCapacity`
/ `getEffectiveCapacity` at 50 - the bag's script weight (`actualWeight`, not contents), but only the inner
container's is enforced (`ItemContainer.hasRoomFor`, the loot window's weight bar); the item's lower number shows
only in vanilla's tooltip Capacity row, and `InventoryContainer.setCapacity` stores past it with a logged warning;
WR is clamped 0..100 on set. `ISClothingExtraAction.createItemNew` (fanny pack front / back, the only
vanilla containers with `ClothingItemExtra`) copies contents, name, condition and modData onto a fresh item but
not capacity or WR (TienBagUpgrades re-applies them). Dynamic Backpack Upgrades (workshop
2996978365, 42.20 folder) assumes capacity is not saved and re-applies it from modData every game minute, on every
tooltip frame and every context menu.
Craft inputs that consume an `InventoryContainer` delete its contents; `flags[IsEmpty]` refuses a non-empty one
(`InputScript.doesItemPassIsOrNotEmptyAndFullTests`), `IsEmptyContainer` only logs (`CraftRecipeManager` ~800, no
return). A recipe-wide `OnTest = Fn` (`CraftRecipe.OnTestItem(item, character)`, every candidate input item,
tools included) can refuse items instead (`*_KeepContainerContents.lua`). Barricading (42.21) is the build entity
`BarricadePlanks` / metal ones (`ISWorldObjectContextMenu.onBarricade` → `ISBuildIsoEntity` cursor,
`dragNilAfterPlace = false`, never re-checks materials: `ISBuildingObject:haveMaterial` reads only modData
`need:` keys); its recipe is `ScriptManager:getGameEntityScript("Base.BarricadePlanks"):getComponentScriptFor(
ComponentType.CraftRecipe):getCraftRecipe()`. `CraftRecipe:Load` appends an inputs block; the new input is
resolved only by the recipe's public `OnPostWorldDictionaryInit` (InputScript's is protected), which re-adds the
recipe name to every input item's `getUsedInRecipes` and logs a sealed-fluid-filter line per input; `Load` also
resets `translationName` (`overrideTranslationName` to restore). `ISBuildAction` (client) checks `isValid` every
tick; a 42.21 `ISBarricadeAction` remains but only the unit tests use it.
Notebooks (42.21): `ISWriteSomething` (-1 duration) opens `ISUIWriteJournal`; OK/Cancel →
`onWriteSomethingClick` writes pages + name, `ISTimedActionQueue.clear(getPlayer())` (player 1) → `stop` →
`syncItemFields` (SyncItemFieldsPacket carries custom name + pages, **not** `Literature.lockedBy`, which the item
bytes do save). Padlocks: the Java menu offers Put Padlock for `playerInv:FindAndReturn("Padlock")` (main inventory)
only with `getNumberOfKey() > 0`, Remove Padlock when `haveThisKeyId(thump:getKeyId())` (also searches key rings);
`ISPadlockAction:complete` sent the new padlock before setting its keys (`*_Padlock.lua`). Faction invites:
`Events.ReceiveFactionInvite(faction, host, username)`, `faction` a Faction object.

Client commands: `ClientCommand` packet is priority 1, reliability 2 = RakNet RELIABLE (**not ordered**), capability
LoginOnServer. `PacketsCache.isLimitExceeded`: a client silently drops (cancels) packets of one type beyond
`MaxPacketsPerSecond` (server option, default 300) per second. `TableNetworkUtils` serialises string, double, boolean,
nested table (plus item, direction, dead body) keys/values; anything else is skipped.
Packet ordering: `SyncItemFieldsPacket` and `SyncHandWeaponFieldsPacket` are reliability 2 (RELIABLE, **unordered**),
`NetTimedActionPacket` is 3 (RELIABLE_ORDERED), so a server-run timed action's Done can reach the client before the item
and weapon syncs the server sent just before it. Vanilla firearm actions change items only when `not isClient()`
(`ISInsertMagazine:loadAmmo`, `ISEjectMagazine:unloadAmmo`, `ISLoadBulletsInMagazine` InsertBullet), and the next
queued action begins in the same call that handles the Done, so client code planning from the inventory right after
such an action can see the state from before it (TienMagazineBag's `ContinueReload` waits for it). A synced HandWeapon
is updated in place (`getItemWithID` then setters: count, chambered, containsClip, spent rounds, jammed, parts, modData).
`SyncHandWeaponFieldsPacket` is server → owner only (42.22, traced 2026-11-24): handlingType 2, and the Lua global
`syncHandWeaponFields` sends only when `GameServer.server` (LuaManager ~9883), so a client's call does nothing;
`processClient` clears and refills the weapon's parts and, when both copies have mod data, wipes the client's mod
data and copies the server's in. So anything a client writes only on its own gun (Gunworks' `gunworksBoltOpen`, the
bolt part it swaps on rackStart / rackEnd) lasts until the server's next weapon sync. A client's `ISRackFirearm`
ends itself on its clip's `rackingFinished` (`forceComplete`), while `ISInsertMagazine` / `ISEjectMagazine` wait for
the server's Done; a new Request makes the server stop the player's unfinished action without telling the client.
`ISInsertMagazine:perform` on an MP client queues an `ISRackFirearm` whenever the client's copy shows no chambered
round and at least `getAmmoPerShoot()` rounds; for a gun with `HaveChamber = false` (revolvers) `canRack` is true, and
`rackBullet` gives one round back. Whether it is queued depends on that sync having arrived.
`sendClientCommand(player, ...)` in single player goes to `SinglePlayerClient` (OnClientCommand fires), but
`sendServerCommand` does nothing outside a server — so a request/reply feature needs its own single-player path.
On a client `sendClientCommand(player, ...)` sends nothing unless `player:isLocalPlayer()` (`LuaManager` ~9023); the
packet carries only `player.playerIndex`, and the server resolves it against the sender's own connection.
Server-side Lua has no `getPlayerFromUsername` (it is client-only, `GameClient.instance`); walk `getOnlinePlayers()`.
`getPlayerByOnlineID` works on both. `writeLog(loggerName, text)` writes to the server's `<date>_<logger>.txt`
(`/addxp` etc. use the "admin" logger).

### Stat sync functions available to Lua (`zombie/Lua/LuaManager.java` ~11965)

- `syncBodyPart(bodyPart, mask)` — server only, sends BodyPartSync to the part's owner.
- `syncPlayerStats(player, mask)` — server only, sends SyncPlayerStatsPacket to that player (requires `isExistInTheWorld()`).
  `mask` = bits over `CharacterStat.ORDERED_STATS`; `-1` means "the whole Nutrition instead".
- `sendPlayerStat(player, CharacterStat)` / `sendPlayerNutrition(player)` — client only, silently do nothing unless the
  local role has `Capability.CanModifyBodyStats`. Send SyncPlayerStatsPacket to the server.
- `SyncPlayerStatsPacket` (`requiredCapability = CanModifyBodyStats`, handlingType 3): on the server it just loads the
  values into the addressed player (the PlayerID in the packet — not necessarily the sender) and does nothing else:
  no reply, no relay.

### CharacterStat (`zombie/characters/CharacterStat.java`), id / min / max / default

ORDERED_STATS order (bit index for SyncPlayerStatsPacket): Anger 0–1 (0), Boredom 0–100 (0), Discomfort 0–100 (0),
Endurance 0–1 (1), Fatigue 0–1 (0), Fitness -1–1 (0), FoodSickness 0–100 (0), Hunger 0–1 (0), Idleness 0–1 (0),
Intoxication 0–100 (0), Morale 0–1 (1), NicotineWithdrawal 0–0.51 (0), Pain 0–100 (0), Panic 0–100 (0),
Poison 0–100 (0), Sanity 0–1 (1), Sickness 0–1 (0), Stress 0–1 (0), Temperature 20–40 (37), Thirst 0–1 (0),
Unhappiness 0–100 (0), Wetness 0–100 (0), ZombieFever 0–100 (0), ZombieInfection 0–100 (0).
Lua: `player:getStats():get(CharacterStat.X)` / `:set(CharacterStat.X, v)` (`set` clamps to min/max).

### What overrides each stat on the server (so a plain `set` may not stick)

- **Fitness**: `IsoGameCharacter.calculateStats -> updateFitness` sets it from the Fitness skill level every tick
  (`level / 5 - 1`). Change the level instead: `setPerkLevelDebug(Perks.Fitness, l)` + `getXp():setXPToLevel(Perks.Fitness, l)`,
  then fire `LevelPerk` so `XpUpdate.levelPerk` swaps Unfit/Out of Shape/Fit/Athletic. `XP.AddXP` is unreliable for
  admins: it does nothing while asleep, and for Fitness when `Nutrition.canAddFitnessXp()` is false (weight trouble).
- **Pain**: `BodyDamage.Update` (~2350) sets it to the body parts' pain minus painReduction whenever it is above that
  (it only creeps up slowly when below). Vanilla's panel says "pain and sickness cannot be adjusted manually".
- **Sickness**: nothing writes it any more (only read by the thermoregulator and moodles) — a set sticks.
- **Temperature**: `Thermoregulator.updateHeatDeltas` (~844) lerps the core temperature halfway to the stat each update,
  then writes the stat back — a set converges and then drifts naturally.
- **Wetness**: `BodyDamage.UpdateWetness` (~787) sets stat and every body part to `avg(parts) + (stat - avg) * 0.1`,
  so setting only the stat loses 90% immediately. Set every body part's wetness too.
- **Discomfort**: lerped slowly towards a target from clothing/bed/moodles (~3221); a set sticks and drifts.
- **ZombieInfection**: while `BodyDamage.isInfected()`, recomputed as
  `(hoursSurvived - infectionTime) / infectionMortalityDuration * 100` (mortality 1 = instant 100, 7 = never).
  Move `infectionTime` to change it; it must stay >= 0 (`GameTime.checkHours` treats negative as "now").
  `BodyDamage.Update` also re-sets `isInfected` from any infected body part every tick.
- **Morale** only moves while stressed (vanilla panel note). **Fatigue** is reset on the server when sleep is not
  allowed/needed (`calculateStats`).

### Other body setters

- `BodyDamage.setIsOnFire` is only a flag used to decide "burnt to death"; really setting someone on fire is
  `IsoGameCharacter.SetOnFire()` / `StopBurning()`.
- `setIsFakeInfected(b)` sets the flag and only body part 0's fake infection.
- `RestoreToFullHealth` clears infection with setInfected(false), setIsFakeInfected(false), setInfectionTime(-1),
  setInfectionMortalityDuration(-1), plus every body part.
- `AddGeneralHealth(v)` spreads v over damaged parts only; `ReduceGeneralHealth(v)` over all parts; then
  `calculateOverallHealth()`.
- `Nutrition.setWeight(w)` with w < 35 clamps to 35 **and damages the character** every call. Weight traits
  (Emaciated/Very Underweight/Underweight/Overweight/Obese) are only re-applied by `applyTraitFromWeight` every 2000
  nutrition updates, server side. Nutrition setters clamp: carbs/lipids/proteins -500..1000, calories -2200..3700.
- `setTimeSinceLastSmoke` clamps 0..10. `BodyPart.setWetness` clamps 0..100.
- `IsoPlayer.setGhostMode` just calls `setInvisible` in this build. God mode / invisibility for another player only
  replicate through `GameServer.sendPlayerExtraInfo` (not Lua-callable on the server; the Lua global
  `sendPlayerExtraInfo` is client-only), i.e. the chat commands `/godmodplayer "user" -true|-false` and
  `/invisibleplayer "user" -true|-false` (the latter also sets ghost mode).
- Setting another player's skill level from a client, vanilla style: `/addxp "user" Perk=amount -false`
  (`AddXPCommand`, needs Capability.AddXP; negative amounts lower the level).

### Time speed and timed actions in multiplayer

- **Paramount: fast forward starting mid-action must keep working.** The speed buttons and keys vote the moment they
  are pressed, so fast forward can start, change speed or stop in the middle of any action, and other players' votes
  can start it in the middle of yours. Every path that follows the speed has to keep handling an action already under
  way (running actions retimed with `netAction:setDuration`, anim events and cooking catching up, transfers speeding up
  from their next batch). Auto fast forward holds its vote back only during `AutoFastForwardFinishFirstActions`
  (item moves by default, cast when the item on its way arrives); that is never a reason to drop or weaken mid-action
  support.
- `ISBaseTimedAction.begin` = `create()` + `character:StartAction`, and Java then calls the table's `waitToStart`
  (`rawget`, so a field on the instance wins over the class) every update until it returns false, then `start()`. An
  action not started yet never `hasStalled`, so holding it is safe. Many vanilla `waitToStart`s turn the character to
  the target (`faceThisObject` / `shouldBeTurning`). `ISTimedActionQueue:onCompleted` begins the next action in the
  same call, so a queue of actions has no idle tick between them; a walk (`ISWalkToTimedAction`) ends in the
  character's update with `isPlayerMoving()` still set for that frame. `isItemTransactionDone(0)` is true (id 0 = no
  transaction), so a transfer batch held back from opening must keep vanilla's `update` from polling it.
- `GameTime.getMultiplier()` = `multiplier` (what `setMultiplier` sets) × fpsMultiplier (server: 60 / FPS, it runs at
  10) × bias × perObjectMultiplier × 0.8; the server's clock advances by it and reaches clients by `SyncClockPacket`
  every 10 s. Only `IsoPlayer`'s zombie-within-4-tiles check (runs on the server too) and `SpeedControls` reset it.
  The dedicated server runs `IngameState.update`, so `Events.OnTick` fires there.
- Timed actions run **on the server** (`zombie/core/NetTimedAction`, `ActionManager`): at start
  `endTime = serverTimeMs + adjustMaxTime(getDuration()) * 20`, real milliseconds, **no multiplier**; completed when
  `getServerTimeMills()` passes it, then a Done packet ends the client's copy. The server calls `adjustMaxTime` only
  there (the table is built with `Type.new(args)` and gets `netAction` = the Java action; `create()` is client side),
  except where Lua calls it itself: `ISWashClothing:getDuration` returns `self:adjustMaxTime(...)` (~215; the only
  vanilla action that does), and its `new` sets `maxTime = getDuration()`, so washing is adjusted twice on **both**
  sides (client `create`, single player too, and the server's `NetTimedAction`): client and server agree, but the
  moodle / hand pain / temperature factors are squared (`*_WashingTime.lua`). Some `new`s compute `animSpeed` with
  it (no `netAction` yet).
  PZ's `KahluaTableImpl.rawget` falls back to the metatable, so class methods are found. `netAction:setDuration(ms)`
  moves a running action's end (`endTime = startTime + ms`).
- Body needs follow the multiplier by themselves (42.21, traced 2026-11-07): on the server, hunger, thirst and
  fatigue (`IsoGameCharacter.calculateStats`, sleeping in `IsoPlayer`) use `GameTime.getMultiplier()`. So do the
  food timer that drives the Food Eaten moodle and health from food (`BodyDamage.Update` ~2190). `Nutrition.update`
  (from `IsoPlayer.updateInternal2` ~2171) scales carbs, lipids, proteins, calories and weight by
  `getGameWorldSecondsSinceLastUpdate()` (= `getTimeDelta()`, built from the multiplier). So `setMultiplier`
  speeds them all up and fast forward needs no catch-up for them. Only `applyTraitFromWeight` counts updates
  (every 2000, so about every 200 real seconds on a server).
- Items on a server update only every 5 real s (`IsoCell` ProcessItems) with a real-time step
  (`InventoryItem.calculateTimeMultiplier`), so heat and cooking ignore the multiplier; `getCell():getProcessItems()` is
  public, and `*_FastForwardCooking.lua` pays the missing heat and cooking steps. Item transfers are timed by Java
  `Transaction.getDuration` (real ms, `TransactionManager` not exposed to Lua), so during fast forward each batch is
  sent as a server-timed move instead (`createItemTransaction` wrapped in `*_Transfer.lua`, `*_FastForwardTransfer.lua`).
- A transfer action is a queue of batches (`checkQueueList`: same full type and weight <= 0.1 up to 20 per batch, else one
  item), each its own transaction opened in `start`/`perform`, so fast forward applies from the next batch. The batch
  already running when it starts ends at normal speed; its bar advances by the client's `GameTime.getMultiplier()`
  (`BaseAction.update`), so it fills early and waits on `setWaitForFinished`. Transaction ids are numbered by each client
  (`Transaction.lastId`, a byte), and the server handles a cancel (Reject) with `removeIf(id == id)` over every player's
  transactions, so one player's cancelled transfer can drop another's with the same id.
- Vanilla's server reach checks for item transactions (42.21 `TransactionManager.isConsistent`): none for ordinary
  world containers, 5 tiles flat for a vehicle part, and a `Floor`-type source must be within 1.1 tiles when the
  move completes (`Transaction.update` ~338). Only the
  client's loot window (3x3, same level) limits what a player is offered.
- How a transaction fails (42.21, `zombie/core/TransactionManager`, `Transaction`, `ItemTransactionPacket`): the server
  checks `isConsistent` only on Request (Reject packet if it fails), then at `endTime` runs `Transaction.update` →
  `updateItem` per entry. If that returns false or throws (`"transaction.update() threw. Rejecting transaction"` in the
  server log), the state becomes Reject **and nothing is sent**; entries already moved stay moved. The client's copy is
  dropped by its own timeout (reported duration + 10 s, or 20 s with none), after which `isItemTransactionDone(id)` is true
  (`allMatch` on an empty stream), so `ISInventoryTransferAction` "completes" having changed nothing. A floor item is
  addressed by **item ID** (`ContainerID` WorldObject, `findObject` walks the square's world objects); if the server has
  no such item, `isConsistent` still accepts (source null, itemId -1 skips every check), the server logs
  `ERROR: sendItemsToContainer: can't find world item with id=N` and `updateItem` returns false later. So a ghost floor
  item (on the client only) gives a bar that hangs ~10-20 s, then nothing; it stays on the client's floor until the chunk
  reloads. On success the server sends `RemoveItemFromSquare` (`GameServer.RemoveItemFromMap`, to clients relevant to the
  square) addressed by **object index** on the square, not item ID (`RemoveItemFromSquarePacket.processClient` removes
  whatever the client has at that index, or nothing if out of range), then `AddInventoryItemToContainer` to the owner
  (skipped with `Error: Dupe item ID` if the client already has that ID there; a bag destination is found by the bag's ID,
  `can't find inventory container` if not), then Done. A client whose object list on that square differs from the
  server's removes the wrong object or none, which is one way ghost floor items are born.
- Transaction globals from Lua (`LuaManager$GlobalObject` ~12240): `isItemTransactionDone(id)` / `isItemTransactionRejected(id)`
  are `allMatch` over the client's entries with that id, so **both are true for an id no longer in the list** (timed out,
  or removed): both = gone, rejected only = Reject packet, done only = Done packet, neither = waiting. Id 0 reads done and
  rejected. `getItemTransactionDuration(id)` = ms / 20 in integer division, so it is 0 both before the Accept and for an
  absent id (Java's -1 / 20). `removeItemTransaction(id, false)` drops the client's entry without telling the server.
  The client entry's clock starts at `createItemTransaction`; the Accept sets its duration (`setStateFromPacket`).
- `ISGrabItemAction` (right-click Grab, forage icons) never waits on the server: no `setWaitForFinished`, `maxTime`
  becomes the server's duration, and perform -> `transferItem` drops the transaction and ends, whatever the server did.
  Its transaction is created with `nil` items and an `"object"` source container whose parent is the world item.
  It batches like a transfer (`checkQueueList`: same full type, up to 20; a new grab joins the **last** queued grab
  action and sets `ignoreAction`), but only that one world item is addressed per transaction. Its `isValid` turns false
  as soon as the world item leaves the square, which stops the action (and the queue behind it) when a server move
  lands first. Callers: world Grab menu, `ISBuildingObject` picking up materials, search mode icons. Java's
  `Transaction.getDuration` read no cheat in 42.21; since 42.22 it is 0 for `isTimedActionInstant()`, so the old
  `FastTransfers` cheat path (`CMD_TRANSFER`) was removed 2026-11-29. It came back 2026-11-30 (off by default, the
  user's call: still faster): a 0-length transaction is accepted as its packet arrives but moved only by
  `TransactionManager.update` (`IngameState.updateManagers`, once per server frame, 10 a second), and the client opens
  the next batch only after the Done, so every batch paid a round trip + 0-100 ms; `OnClientCommand` runs during packet
  handling, so `CMD_TRANSFER` costs only the round trip. A grab with duration 0 never sets `maxTime` (vanilla only sets
  it for > 0), so it waits for the Done too. The Java `InstantTransfers` ends `ItemTransactionPacket.processServer`
  with `TransactionManager.update()` (Accept and Done on the same ordered channel), announced as fast forward state
  `javaInstantTransfers` (sent only with MultiplayerFastForward on; a client that never hears keeps the Lua path,
  which such a server still answers). The Java `FastForwardAnimEvents` also gives a
  cheating player's emulated events the catch-up (shrunk periods such as `ISHutchGrabEgg`'s 20 ms).
- The fast transfer path (`*_Transfer.lua` / `*_Server.lua`, Fast Timed Actions cheat and fast forward's timed
  batches) used to decline floor items outside the 3x3 around the **server's** position of the player (trails the
  client's while walking) and to check the main inventory's weight, which vanilla's server never does; a declined item
  was dropped from the batch, so the transfer silently did nothing while vanilla (cheat off) worked. Its `start` also
  opened a vanilla transaction and cancelled it at once, i.e. sent a Reject per batch (see the removeIf note above).
- 37 vanilla actions work on `emulateAnimEvent(netAction, periodMs, event)` (Java `AnimEventEmulator`, real-time period,
  not exposed): milking, shearing, reading, fitness, drinking, fluids, reloading... `AnimEventEmulator.update` runs once
  per server update (`IngameState.update` ~865, before OnTick and `ActionManager.update`) and fires each event at most
  once per call, timer reset to now, so a period under ~100 ms is capped at 10 a second (Timed Action Instant shrinks
  some periods to 20 ms: `ISHutchGrabEgg` then ends with most eggs left). `*_FastForwardAnimEvents.lua` fires
  (speed - 1) extra `netAction:animEvent` per period, stopping on the table's `complete`/`serverStop` or `getProgress() >= 1`.
  `emulateAnimEventOnce` (magazine eject/insert, racking, petting) is fired early on the game clock and the action's own
  `animEvent` wrapper swallows Java's later copy. Every reloading action has `getDuration() -1`: it ends on its events only.
- Reload timing (42.21): the reload actions' `serverStart` fire their events every `getReloadTime(chr, BASE) = BASE /
  ReloadSpeed` ms; the client clip plays at the same `ReloadSpeed` (`m_SpeedScale`), but BASE is hand-written: shell 833 vs
  `Bob_Reload_Shotgun_Load` 700, revolver 950 vs 767, lever 1000 vs 700, bolt no mag 590 vs 700, double barrel 2500 / sawn
  1000 vs 2133, rifle mag insert 1500 vs 1733, eject 1200 vs 1500 / 1733 (load clip reversed), shotgun rack 600 vs 1400
  (aimed 767), other racks 1200 vs 1333 handgun / 1767 bolt (aimed 1667) / 1133 lever (aimed 1200). Finishing events are at
  `End` (Rack*/Unload* nodes `x_extends` the Load* node and override its event by `x_name`). Clip length = (last key -
  first key) / AnimTicksPerSecond (4800) in `media/anims_X/Bob/<clip>.X`. `*_ReloadTiming.lua` answers `getReloadTime`
  with the clip length while a reload `serverStart` runs. Gunworks (mod id SWMG) times its profiled guns with
  `ReloadAnim.getActionDurationMs` (`require "WeaponSystems/Utils/ReloadAnim"`, `GetHandlerForGun(gun)`).
  Filling a magazine (`ISLoadBulletsInMagazine`): the InsertBullets node is `m_TrackTimeToVariable`
  UpdateLoadBulletsTime, advanced by `getAnimationTimeDelta()` (s) × ReloadSpeed and wrapped at 1.0, so a loop is
  1000 / ReloadSpeed ms; its events (InsertBullet, InsertBulletSound) arrive **every frame**, kept to one per loop
  by `loadedThisLoop` (the click is lost for a loop when InsertBullet comes first). The server fires InsertBullet
  every `getReloadTime(500)` with no guard: two rounds per client loop (logged 2026-10-11). `*_ReloadTiming.lua`
  makes that 1000 (server) and gives the click its own per-loop mark (client); `ISUnloadBulletsFromMagazine`
  (RemoveBullets node, RemoveBullet / RemoveBulletSound, unloadedThisLoop) is built the same way and gets the same.
  Repeating emulated events drift: the emulator restarts an event's timer when it fires and runs once per server
  update, so a period is rounded up to the next update (555 ms ≈ 600), and its first firing is one period after
  the start. `*_ReloadTiming.lua` swaps `emulateAnimEvent` during those `serverStart`s, keeps the per-round event
  and pays it from OnTick by elapsed ms × `fastForwardSpeed` / period (a magazine owes one at start).
  Re-checked against the 2026-11-22 Gunworks (2026-11-23): no change needed. The skip rule (`timesFor`, a gun with
  a `ReloadAnim.GetHandlerForGun` profile) is the same test as Gunworks' `getHandlerForAction`; its
  `CustomSystemHooks` InsertBullet / RemoveBullet now guard with `loadedThisLoop`, but only when `self:isLocal()`
  (vanilla: SP or a client), false on a dedicated server, so the server's per-loop pacing is still ours; the new
  `ISStackedMagazine` (jungle pack flip) calls `getReloadTime(1200 / 1500)` only as its fallback, outside any
  `serverStart` this file wraps.

### Vehicle parts and batteries

- `VehicleParts.update()` runs the parts' Lua `update` functions only where the vehicle is simulated (nothing on a
  client); `updatePart` calls one only once a whole game minute has passed since its `lastUpdated`, with
  `elapsedMinutes` = game minutes since (so ~1.0x while loaded). A vehicle whose parts need no update still runs
  `drainBatteryUpdateHack` (engine off: lit lights, turned-on radios, active lightbar/siren).
- `DrainableComboItem` stores whole uses: `setUsedDelta(v)` = `setCurrentUsesFloat` clamps 0..1 and rounds
  `v / useDelta`; `getCurrentUsesFloat() = uses * useDelta`. Car batteries have `UseDelta = 0.00001`, so a 2.5-use
  change rounds to 2 or 3 — carry the remainder when drains are small.
- Every battery drain goes through `VehicleUtils.chargeBattery(vehicle, delta)` (`server/Vehicles/Vehicles.lua`
  ~1306): headlights (each lit headlight part) / radio / lightbar / siren -0.000025 a minute with the engine
  off, heater -0.000035 while running. Vanilla adds `delta` twice (fixed by `*_VehicleBattery.lua`). Engine charging
  (+0.001 a minute) is in `Vehicles.Update.Battery` and does not use it. Charge reaches clients through
  `vehicle:transmitPartUsedDelta(part)`, sent when `VehicleUtils.compareFloats(old, new, 2)` (2 decimals, or
  crossing 0 / 1).
- `VehiclePart.setCondition` (42.21) sends nothing (it sets the item's condition and the damage overlay); a server
  change reaches clients with `vehicle:transmitPartItem(part)` / `transmitPartCondition`. `setContainerContentAmount(v)`
  clamps to the item's (or script's) max capacity, not the condition-reduced `getContainerCapacity()`, and writes
  `modData.contentAmount` + the item's capacity. Repairing an installed part = `ISFixVehiclePartAction` (shared, server
  `complete`); its 42.21 `complete` errors on gas tanks (`*_GasTankWelding.lua`).

### Vehicle top speed (42.21)

Traced 2026-10-25 (faster race cars, not built). **Hard cap**: `BaseVehicle.updateVelocityMultiplier` (private,
every update) scales any wheeled car's horizontal velocity above 34 down to 34 (`Bullet.setVehicleVelocityMultiplier`;
`Bullet` is not exposed to Lua), and PZBullet64.dll computes km/h as 3.6 × |linear velocity| (Bullet's stock
formula, seen in the disassembly), so **no car passes ~122 km/h on the flat** whatever its script; a higher
`maxSpeed` / `engineForce` only reaches it sooner. `CarController.control_ForwardNew`: engine force =
power × (0.3 + rpm / 30000) × (1 - km/h / 200) (zero at 200 whatever the script says), fading to zero from the
car's `maxSpeed` to `maxSpeed + 20` (Speed Demon from × 1.15; Sunday Driver × 0.75, fading from 60%); gears spread
over `maxSpeed`; an MP client cuts the engine at server option `SpeedLimit` (default 70, 10-150; below 120 it also
scales the speed the engine sees, `getFakeSpeedModifier`). The 34 becomes 34 - `breakingSlowFactor` while the car
breaks through bushes / fences. The Java add-on's `VehicleSpeedLimit` lifts the 34. Vanilla tops: race cars
and Cossette 120, Mercia Lang 105, police interceptors 100. `BaseVehicle.maxSpeed` is copied from the script in
`createPhysics`; engine power is set per car at spawn (`Vehicles.Create.Engine`), saved, and reaches clients with
the engine state (`transmitEngine`, server only, VehicleUpdatePacket flag 4); `setEngineFeature(q, loudness, p)`
stores loudness × 0.37, so follow it with `updatePartStats()` (recomputes loudness from the muffler). `VehicleScript:Load(name,
"vehicle X { key = v, }")` on a loaded script sets only those keys (`Loaded()`, which scales sizes and appends the
`mechanicType` digit to part items, is not re-run). Nor is `toBullet()` (called only from `Loaded()`, never on a
dedicated server), the native physics' copy of the script (`Bullet.defineVehicleScript`: scale, mass, rollInfluence,
suspension stiffness / compression / damping / travel / rest length, wheelFriction, stoppingMovementForce, wheels,
chassis shape): call `script:toBullet()` after `Load` on clients / SP. Mass alone also reaches the engine per car
(`setInitialMass` from the script → `Bullet.setVehicleMass` when its physics are built), so a tuned mass without
`toBullet` ran on stock roll and springs (race cars scraped the road in turns, 2026-11-29). Per-wheel damping and
compression come every update from the installed suspension parts (by condition, `updateBulletStatsWheel`).
`mechanicType` 3 = the `…3` performance-grade part items
(race cars, Cossette, Mercia Lang, Dash Elite, Primani, police Dash Elites, their wrecks).
**Every car is rear-wheel drive and brakes with its rear wheels only** (traced 2026-12-06 in PZBullet64.dll 42.22.2:
`Java_zombie_core_physics_Bullet_controlVehicle` -> the vehicle's control at 0x1800126b0; capstone + pefile from pip
read it): a wheel with script `front = true` gets steering and only `setBrake(stoppingMovementForce` while coasting +
flat-tire drag), every other wheel `applyEngineForce(engineForce)` and `setBrake(brakingForce + the same)`. Bullet's
raycast vehicle scales a wheel's side grip down with its forward impulse past the tire's grip (`m_skidInfo`), so more
brake force locks the unloaded rears and spins the car. Extra stopping without yaw: `vehicle:addImpulse(Vector3f,
relPos)` (public; each client update = `applyCentralForceToVehicle` + torque relPos x impulse, so relPos 0 = none;
a second, bigger call before the update cancels both). `WorldSimulation` steps 0.01 s fixed (`stepSimulation(0.01, 0,
0)` each, Bullet clears forces after each), so a once-a-frame force acts for 0.01 s: scale by frame time / 0.01.

### Where a vehicle wears down (42.21)

Traced 2026-10-08 for God Vehicle (`*_AdminGodVehicle.lua`).
- Part updates (`VehicleParts.updatePart`, server / SP, once a game minute) call the part script's `update` by
  name through `LuaManager.getFunctionObject`, which **caches** the function in `luaFunctionMap` on first lookup
  (cleared on Lua reload), so wrap `Vehicles.Update.*` at file load. Wear in them: `GasTank` (fuel, plus a leak
  under 70 condition), `Brakes`, `Vehicles.LowerCondition` (suspension, muffler, tires), `Tire` (air loss, blowout
  = `VehicleUtils.RemoveTire` at 0 air / under 15 condition), every battery drain through
  `VehicleUtils.chargeBattery`; `Update.Battery` charges +0.001 a minute (and reads an undefined global
  `engineStarted`). `Update.Engine` only moves modData temperature.
- Crashes: a client's `BaseVehicle.crash` only plays the sound and sends `vehicle.crash`; the server's
  `VehicleCommands` calls `vehicle:crash(amount, front)` → `addDamageFront/Rear` (skipped when the **driver** is
  in god mode, `isDriverGodMode`), `damagePlayers`, towed trailer's `crash`. Running down zombies: the driver's
  client sends `vehicle.damageFromHitChr` → `vehicle:damageFromHitChr`. `VehicleCommands` and its `Commands` are
  `local`, but those Lua calls go through `__classmetatables[BaseVehicle.class].__index` and can be wrapped.
- Windows: `VehicleWindow.damage` on a client sends `vehicle.damageWindow`; on the server it lowers the part's
  condition (window health = part condition) and at 0 drops the glass (`setInventoryItem(null)`), adds broken glass.
  `hit` (ISSmashVehicleWindow `complete`) = damage(all) + condition 0.
- Java only: `applyDamageToPart` (weapons / bullets, server, `transmitPart*`), `Thump` (lightbar + the thumper's
  part), `tryStartEngine` (-0.025 battery per start). `AttackVehicleState` (zombie at a car) runs **only on the
  zombie's owner** (re-checked 2026-10-13): other clients take the actiongroup's `attackvehicle-network` node
  (`bClient` = `GameClient.client && isRemoteZombie()`), registered as `GenericDefaultState`, which has no anim
  events. Its `ThumpFrame` (at `End` of `Zombie_DoorBang` / `Zombie_DoorShoulder`) hits the seat's window (one
  damageWindow command, fine) or, with no hittable window, the closed passenger door or `getNearestBodyworkPart`
  (category `door` / `bodywork`, condition > 0): `setCondition(c - zombie.strength)` (public field, no getter: 5 / 3
  / 1 by sandbox Strength, random 1-4) on the owner only, never synced (`*_ZombieCarDamage.lua` reports it). Lua sees
  the state as `zombie:getCurrentActionContextStateName()` = "attackvehicle" (owner) / "attackvehicle-network".
- `transmitPartCondition/Item/ModData/UsedDelta/Window` only set update flags on the server. A part's
  `getContainerContentAmount` is fuel / tire air for parts without an item container, but the item weight for
  trunks, seats and the glove box (set by the container packets and `ItemUser`).
- `VehiclePart.setInventoryItem(item, skill)` = `doInventoryItemStats` (condition taken from the item) +
  `updatePartStats`; `setCondition` also sets the item's condition and the damage overlay.

### Item condition, sharpness and holes (42.21)

Traced 2026-10-08 for No Wear (`*_AdminNoWear.lua`).
- `InventoryItem.setCondition(c, doSound)` clamps to 0..`getConditionMax()` and sets `broken = c <= 0`; with
  `-debug` and the `cheat.player.unlimitedCondition` debug option it refuses any lowering (vanilla's own "no wear").
  Head condition (`hasHeadCondition`, an item attribute, max `HeadConditionMax` or condition max; at 0 it sets
  condition 0) and sharpness (`hasSharpness`, attribute, 0..`getMaxSharpness()` = head condition (or condition) /
  max, so fill it last) have setters.
- Wear: `damageCheck(skill, mult, maintenance, equipped)` = `sharpnessCheck` (sharpness down by 1 / conditionMax,
  at 0 head or condition instead) + `headConditionCheck` + condition roll, then `reduceCondition` (=
  `syncItemFields`). Callers: `CombatManager` (attacker's client, `checkSyncItemFields`), `IsoTree` chopping,
  `CraftRecipeData` tool wear (server, no sync of its own), `RecipeCodeOnCreate`, `BuildAction` hammer,
  `FixingManager`, `IsoAnimal` shears, plus Lua timed actions.
- `SyncItemFieldsPacket` (both ways: client → server, or server → the owner when the item's outermost container
  belongs to a player) carries condition, head condition, haveBeenRepaired, sharpness and for clothing the whole
  `ItemVisual` (holes) and patches.
- Holes: `ItemVisual:getHole(part)` (0 or 1), `removeHole(index)`, `getHolesNumber()`. `Clothing.addPatch` removes
  the hole under a patch (the patch remembers `hasHole`); `removePatch` puts it back and subtracts `conditionGain`,
  sending SyncClothing + SyncVisuals itself on the server. So a visual hole is always an open one.

### Rerolling a container's loot (42.21)

- First look: `RequestItemsForContainerPacket.processServer` fills only a container that is not explored:
  `setExplored(true)`, `ItemPickerJava.fillContainer(container, player)`, then every item to the clients near it
  (AddInventoryItemToContainer). Lua's `ItemPicker` is `ItemPickerJava` (`server/Items/ItemPicker.lua`).
  `fillContainer` returns at once on a client; corpses (`inventorymale/female`) take the outfit branch.
  Procedural items are tracked per room (`RoomDef:getProceduralSpawnedContainer()`, nil-safe only with a room).
  `ItemPickerJava.updateOverlaySprite(obj)` redraws item-showing shelves and syncs from the server.
- Vanilla "Refill container" (container button right-click, `ISLootZed.cheat or isAdmin()`): in MP a client
  sequence of unordered commands (`ISRemoveItemTool.removeItem` per item, `object.clearContainerExplore`, which
  errors outside a room, then `requestServerItemsForContainer`), so it can fill nothing (`*_RerollContainer.lua`
  points the option at a server-side reroll; the admin hotbar's `items.reroll` sends `{ x, y, z, all = true }` to
  reroll every container on a picked square). Buttons get `ISInventoryPage.onBackpackRightMouseDown` on every
  `addContainerButton`, so replacing the global reaches them.
- Loot window buttons (42.21): `ISLootWindowContainerControls.AddHandler(handlerClass, displayToRight)`; a handler
  derives `ISLootWindowObjectControlHandler` (`shouldBeVisible`, `getControl` = `getButtonControl(title)`,
  `perform`, `handleJoypadContextMenu`; fields `lootWindow`, `playerObj`, `object`, `container`).
  `arrange()` runs from `ISInventoryPage:update` every update; left handlers in list order, right ones from the
  right edge. The old title-bar `lootAll` button is created hidden.

### Hotbar attachments and carry weight (42.21)

Traced 2026-10-09 for a planned "attached to a bag weighs like inside it" mod.
- Load = `ItemContainer.getCapacityWeight()` → `IsoGameCharacter.getInventoryWeight()` (~11038), Java only, summing
  the **main inventory's** items: attached (`getAttachedSlot() > -1`, not in hand) = `getHotbarEquippedWeight()`
  (InventoryItem ~3423: (actual + contents) × 0.7, or × `EquippedOrWornEncumbranceMultiplier` 0.3 for script tag
  `LightWhenAttached`, 21 items; `hasTag` reads the script, never the instance), worn / in hand = × 0.3, else full. A
  worn bag counts `actual × 0.3 + contents × (1 - WR/100)` (`InventoryContainer.getEquippedWeight` ~278). Heavy-load
  speed (`IsoPlayer` ~1068) and fall damage (`IsoGameCharacter` ~2330) read it. Lua wrappers cannot reach these calls.
- Per-instance weight: `setActualWeight` + `setCustomWeight(true)` (saved, clamped >= 0) works for base items and
  Food without extra items, but `HandWeapon.getActualWeight` (~225) is script weight + weapon parts only, so it cannot
  lower a weapon. `getMaxWeight()` is an **int** (`maxWeight`, from `maxWeightBase × maxWeightDelta` traits).
- Slots: `ISHotbar:refresh` (~433) adds a slot per entry of a worn item's `getAttachmentsProvided()` (bags in hand
  skipped) plus the always-present `Back`; the slot keeps only the type, not which item gave it. The item keeps
  `getAttachedSlotType()` (= that provided name), so the providing bag is the worn item whose list contains it. A worn
  item's `getAttachmentReplacement()` only moves models (e.g. Back over a backpack). Vanilla bags that provide slots
  (16): ALICE belt suspenders (WR 80: SmallBeltLeft/Right, WebbingLeft/Right = knives, tools, walkies), hiking / ALICE
  / survivor / frame packs (WR 70-85: BedrollBottom*, bedrolls only), HolsterShoulder (WR 85, pistols).
- `ISHotbar:update` (~244) drops any attached item that `getInventory():contains` (main inventory only) no longer
  finds, `reloadIcons` scans the main inventory only, and the client `ISInventoryTransferAction` clears the slot of an
  item it moves, so an attached item cannot live inside a bag without rewiring the hotbar. Attaching = shared
  `ISAttachItemHotbar` (server `complete`: `setAttachedItem` + slot fields + `syncItemFields`).

### Attached item models and attachment points (42.21)

Traced 2026-10-11 for per-player Plysken Attachments Reborn positions (`~/Zomboid/Workshop/TienAttachmentPositions`,
its CLAUDE.md has the design).
- An attached item's model hangs from a point chosen by name: `chr:getAttachedItems()` entry location →
  `AttachedLocations.getGroup("Human"):getLocation(loc):getAttachmentName()` → `ModelManager.addStatic(parent, model,
  name, name)` (~614) stores the name, and `ModelInstanceRenderData` (~196) looks the point up by id in the
  **body** ModelScript (`Base.FemaleBody` / `Base.MaleBody`, one per gender for the whole process; the item model's own
  attachment of the same name is applied too) every frame, so moving a point's `getOffset()/getRotate()` moves it on
  every character of that gender at once (Plysken's Adjust Attachment does that, saved per computer in
  `Zomboid/Lua/PAR_CalibrateOverrides.cfg`). `makeAttachmentTransform` (~105) applies offset, rotate **and scale**; rotate is JOML `rotateXYZ` (degrees → radians,
  Rx · Ry · Rz, so a point with Y at ±90 has X and Z on one axis: adding degrees to them is not a usable "turn").
- Body model choice: `HumanVisual.getModelScript()` = `forceModelScript` or FemaleBody / MaleBody by sex.
- Mods add body points by declaring `model FemaleBody { attachment ... }` again in their own scripts; the blocks merge
  into one ModelScript (`ScriptBucket.LoadScripts`), but model scripts carry the default `ScriptType` flags with
  `ResetExisting`, so each block after the first calls `ModelScript.reset()` before `Load`: `isStatic` back to true,
  **`name` null** (`getName()` nil; only `InitLoadPP` at parse time sets it, the bucket finds the script by its own
  map key), mesh / texture / shader null, scale 1 (attachments kept). With such a mod loaded (Plysken Attachments
  Reborn) `getModelScript("FemaleBody")` works but its `isStatic()` is **true** and `getName()` nil; recognise bodies
  as objects (`getModelScript("FemaleBody")`, `chr:getHumanVisual():getModelScript()`), never by flag or name.
- New points and locations at run time: `ModelAttachment` is exposed (`ModelAttachment.new(id)`, `setBone`,
  `getOffset():set`, `getRotate():set`, `setScale`, `setZOffset`), `ModelScript:addAttachment(a)` /
  `removeAttachment(a)` update the id map, `getScriptManager():getAllModelScripts()` lists them;
  `group:getOrCreateLocation(id):setAttachmentName(name)` (Plysken registers its locations this way). Names go
  through `ResourceLocation.of` (lowercased, `:` splits a namespace, no other check) for `shouldHideModel`, which hides
  an item when that name is a body location a worn item hides (vanilla `ShoulderHolster`, `AnkleHolster`); avoid `:`.
  A new point can hide the same way (TienAttachmentPositions 0.1.11): name it `mod:Name`, `ItemBodyLocation.register`
  it (base namespace refused), `BodyLocations.getGroup("Human"):getOrCreateLocation(loc)` and `setHideModel(loc)` on
  every `BodyLocation` that `isHideModel` the original. `RegistryReset.resetAll` (leaving a game) drops non-base
  registrations; the group has no remove.
- `setAttachedItem(loc, item)` → `AttachedItems.setItem` → `checkValid` **throws** `no such location` for an unknown
  location. On a client, a local player's call sends `GameCharacterAttachedItemPacket` (location string + item, not
  for `bowtie` / `head_hat`); the server runs `setAttachedItem` and relays it to every other connection, whose
  `processClient` calls `setAttachedItem` on the remote character (throws there if that client lacks the location).
  Loading (`IsoGameCharacter.readInventory` ~14225, `IsoDeadBody` ~812 / ~2211) **skips** unknown locations
  instead (the item stays in the inventory, unattached). `ConnectedPacket.parse` (how a client builds another player,
  on joining and whenever that player is re-sent) does **not** skip: it runs `new IsoPlayer(cell, desc, x, y, z)`
  (the constructor already adds it to the square's moving objects), sets name and role, then calls `setAttachedItem`
  for the server's attached list, and only then `IDToPlayerMap.put`. An unknown location throws there and leaves a
  ghost: nametag and collision where the player stood, no animated body (never in the cell's update list), while the
  next player packet's `PlayerDataRequest` builds the real one. So the server's copy of a player must only hold
  locations every client knows from the start (TienAttachmentPositions 0.1.10 keeps base names there).
  Client remote players: `GameClient.timeoutRemotePlayers` drops one after 5 s without a PlayerPacket
  (`receivePlayerTimeout`: removeFromWorld + removeFromSquare + map), and the next packet rebuilds it the same way.
- All attaches come from Lua (`chr:setAttachedItem`: vanilla `ISHotbar:attachItem` ~376, Plysken's
  `PAR_ISHotbar` ~380 / `PAR_ISAttachItemHotbar`), with `item:setAttachedToModel(loc)` beside it; vanilla Lua reads
  locations back through `getAttachedItem(slot)` (`ISHotbar:update` re-attaches every frame an item for which
  `getAttachedItem(item:getAttachedToModel())` is nil, `ISAttachItemHotbar:stop`, `OnBreak.lua` knife locations).
  Kahlua: a class's `__index` table chains to its superclass's by metatable, so a key set on `IsoPlayer`'s shadows
  the `IsoGameCharacter` method for players only.

### 3D gizmos from Lua (42.21)

Traced 2026-10-12 for a drag-handle editor in TienAttachmentPositions.
- World gizmos (Extended 3D Placement, `ISExtendedPlacementUI`): `Gizmos.getInstance():getTranslateGizmo(playerNum)` /
  `getRotateGizmo`, then `setWorldPosition(x, y, z)` (world tiles), `setRotation(rx, ry, rz)`, `setVisible(true)`,
  `setTable(luaTable)`, `Gizmos.getInstance():setGizmo(playerNum, gizmo)` every `prerender` (nil to remove). Nothing
  ties them to world items: `IsoWorld.render` draws the player's gizmo after the cell, and
  `UIManager.updateMouseButtons` gives the left button to `Gizmos.hitTest` first (it consumes the click while
  dragging). Java calls `table.onTranslateGizmo(table, Vector3f)` (the new **world** position) and
  `onRotateGizmo(table, Vector3f)` (absolute Euler degrees, x/z/y order swapped back). Axes are world axes
  (`TransformMode` Global; local = the rotation set).
- Lua cannot place one on a bone: `AnimationPlayer`, `Model.boneToWorldCoords`, `CombatManager.getBoneWorldPos` are not
  exposed (`IsoGameCharacter:getAnimationPlayer()` returns an object with no callable methods), so an attachment
  point's world position and the bone's axes are unknown to Lua. The only workaround is a fixed pose computed
  offline (tried for TienAttachmentPositions on 2026-10-12, then dropped because the real body keeps moving): the JRE
  has no javac, but ECJ (`org.eclipse.jdt:ecj:3.45.0` from Maven, `-25`) compiles a harness against
  `projectzomboid.jar`, and the game's JRE run from `Contents/Java` (`-Djava.library.path=.` for `libjassimp.dylib`)
  imports `models_X/Skinned/MaleBody.x` + `anims_X/Bob/Bob_Idle.X` through `JAssImpImporter` / `ProcessedAiScene`
  (package-private fields read by reflection) and multiplies keyframes as `AnimationPlayer.updateModelTransformsInternal`
  does (`Matrix4f.mul(local, parent)`). Male and female share the pose; idle torso bones move < 1 cm / 3 degrees.
  Model to world = `Model.vectorToWorldCoords`: x' = -x, `Vector3.rotatey(getRenderedAngle())` (= `getAnimAngle
  Radians() + pi/2`), world x/y += 1.5 x'/z', height += 1.5 y / 2.44949 levels.
- An attached item's model (`AnimatedModelInstanceRenderData.transformToParent`) = parent xfrm · bone model
  transform · parent attachment (the body point) · the item model's own attachment of the same name (inverted only
  with the static `ModelInstanceRenderData.invertAttachmentSelfTransform`) · mesh transform · instance scale; the
  mesh bounds are not readable from Lua, so a handle can sit on the item's origin but not on its visual centre.
- `UI3DScene` (exposed; `ISUI3DScene` in `Vehicles/ISUI` wraps it as a UI element: drag = `dragView`, wheel = `zoom`)
  is the vanilla Attachment Editor's viewport: `fromLua1("createCharacter", id)` (a naked, bald, 0.5-alpha mannequin,
  `setCharacterFemale`, `setCharacterState` + `setCharacterAnimationClip`, `setCharacterAlpha`), `createModel(id,
  modelScript)`, `setObjectParent(child, childAttach, parent, parentAttach)` (character attachments are looked up by
  name in `FemaleBody` / `MaleBody`, so a run-time point copy works), `setGizmoOrigin("bone", charId, bone)`,
  `setGizmoPos(offset)`, `setGizmoRotate(rotate)`, `setGizmoVisible("translate" | "rotate" | "scale" | "none")`,
  `setTransformMode`; it calls the Lua table's `onGizmoStart`, `onGizmoChanged(delta)` (bone space: the editor adds a
  translate delta to the offset and feeds a rotate delta to `fromLua2("applyDeltaRotation", rotate, delta)`),
  `onGizmoAccept`, `onGizmoCancel`. No `Core.debug` gate in `fromLua*`; vanilla only uses it in separate game states
  (AttachmentEditorState, AnimationViewerState...), so it has not been seen inside an in-game window.

- Character preview in a window: `UI3DModel` (`ISUI3DModel`; vanilla's Character screen and make-up mirror use it).
  `setCharacter(chr)` copies the human visual, worn items **and attached items** (`AttachedModelNames.initFrom`, a
  snapshot: call it again after an item moves to another location; point offsets themselves are read from the body
  script every frame). Camera: `setDirection(IsoDirections)` only (8 yaw steps; `AnimatedModel.setAngle` is not
  reachable), `setIsometric(true|false)` = the game's downward view or eye level (no other pitch), `setZoom(z)`
  (view size 22 / 25 minus z), `setXOffset` / `setYOffset` pan; `setState("idle")`, `setAnimate`. The camera
  (`AnimatedModel$UIModelCamera.Begin`) is an ortho view: isometric = tilt 30 degrees about X then yaw angle + 45, else
  yaw only; the yaw is the model's own angle, forced to the `IsoDirections` vector on every update (`SetForceDir`), so
  there is no free orbit or pitch. The only free-orbit 3D view is `UI3DScene` (`setViewRotation`, `dragView`, `zoom`),
  whose character is a bare mannequin with no command to dress it; item models can be added there (`createModel` +
  `setObjectParent` to a body point by name).

### Item charges (42.21)

`DrainableComboItem` keeps whole uses, 0..`getMaxUses()` = floor(1 / useDelta) (`getCurrentUses`,
`setCurrentUses` updates the weight; `setCurrentUsesFloat` / `setUsedDelta` round). `Use()` takes one; at 0 the item
becomes its ReplaceOnDeplete item (`sendReplaceItemInContainer`), stays (KeepOnDeplete) or is removed. A base
`InventoryItem`'s uses are whole items (`getMaxUses()` = 1). `SyncItemFieldsPacket` carries `uses` and the whole
FluidContainer.

Item names (42.21): `InventoryItem.getName` (= `getDisplayName`) for an item with a FluidContainer is
`FluidContainer.getUiName()`: `Fluid_HoldingOneType` "%2 (%1)" = liquid (translated `Fluid_Container_<ContainerName>`),
e.g. "Cow's Milk (Carton)", plus " (Sealed)" / " (Tainted)", "Empty %1" (just the container with tag
`OmitEmptyFromName`), two liquids "%2 and %3 (%1)", more = "Mixed Beverages" / "Cocktail" / "Mixed Liquids". `Food.getName`
prefixes "Fresh, " / "Stale, " / "Rotten, " / "Burnt, " / "Cooked, " / "Frozen"... So a display name is no stable key;
compare liquids with `getFluidContainer():getPrimaryFluid():getFluidTypeString()` (vanilla FireFighting.lua does;
`isPrimaryFluidType` is overloaded String / FluidType, so avoid it from Lua), `Fluid.Get(str)`, `getTranslatedName()`.
Renaming one item (traced 2026-10-29): `setName(s)` (max 256) sets the `name` field that `getName` / `getDisplayName`
return, with the "Worn, " / "Broken, " / "Bloody, " prefixes still added. `InventoryItem.save` writes the name as a
plain string whenever it differs from `originalName` (the script's display name in the saving machine's language),
so saves and every item send carry it; `customName` only sets flag 64 and modData `customName`, and
`SyncItemFieldsPacket` carries the name only for a custom-named item. A name set on an MP server is the server's
language in every copy it sends; a per-language name has to be set again on each client.
Per-item icon: `InventoryItem.getTexture` (= `getIcon`, what the inventory and tooltips draw) returns
`Texture.getSharedTexture(modData.customInventoryIcon)` when that modData key is a string naming a texture, else the
item's own `texture` (no vanilla Lua sets it). modData is saved and sent with the item, so a server can set it.
`setTexture(tex)` also works (vanilla's opened unlabeled cans) and is saved as the texture's name when it differs from
`Item_<script Icon>`, but `Texture.trygetTexture` returns nil on a dedicated server, so only clients can set one.

### Admin powers kept by the server

`shared/ZomboidFixesB42_ServerPowers.lua`: Admin Powers this mod adds that the server acts on (God Vehicle, No
Wear) are defs with an id, sandbox option and capability; state per username in global mod data
`ZomboidFixesB42_AdminPowers[id]`, protocol `serverPower` / `serverPowerState`, single player answered with
`triggerEvent("OnServerCommand", ...)`. A new one = `ServerPowers.define` in its shared file,
`ServerPowers.addOption` in a client file (any name: `*_AdminHotbarActions.lua` wraps `ISAdminPowerUI.AddOption`, so
powers added after it load become hotbar toggles too),
`ServerPowers.activePlayers` / `isOn` on the server. Users: God Vehicle, No Wear, Endless Supplies, Endless Liquids (`FluidContainer.adjustAmount(capacity)`: scales the mix, no-op when empty), Fast Reload (wraps `ISReloadWeaponAction.setReloadSpeed`: ReloadSpeed x 4, read by client anims, server events and Gunworks).
The corner cheat list (`WaterMarkUI:render`) only lists `CheatType` flags (every vanilla Admin Powers option sets one),
so `client/*_AdminPowersWatermark.lua` draws a line per server power that is on above the highest line drawn (it
notes it through the panel's `drawTextRight`); Full Bright's own wrapper inside it renames Always Day, and both put
back whatever `drawTextRight` they found.
`ServerPowers.eachCarriedItem(player, fn)` walks the main inventory and bags (5 deep).
Login order (42.21, `IngameState.enter` ~1082): a client fires `OnGameStart` **before** `sendPlayerConnect`, then
busy-waits for the online ID; a client command sent from `OnGameStart` reaches a server with no player on that
connection and is dropped (`receiveClientCommand: player is null`), so the powers' state is asked once
`getOnlineID() >= 0`. That gate alone is not enough: TienAttachmentPositions 0.1.6 (2026-10-12) saw the ID already
set at `OnGameStart`, and its first command (frame 0) still got no answer while a retry 3.5 s later was answered at
once, so repeat such a request until the reply comes. Vanilla cheats survive relogs: the server loads them from its own save (`PlayerCheats`), then
forces god mode / invisible / noclip / admin tag / hear all from the flags byte the client's PlayerConnect carries
(the client's copy, loaded from the server's bytes), and echoes ExtraInfo to everyone. A rejected capability in
`ExtraInfoPacket.processServer` stops at that flag: every flag after it is left unapplied.

### Animals, hutches and animal zones in multiplayer

- Hutch state runs on the server only (`IsoHutch.isOwner()` = `!GameClient.client`). `IsoHutch.update` syncs the whole
  hutch (doors, dirt, every nest box's eggs) every 3.5 s (`sendUpdate`), so a client's nest box eggs are overwritten
  within seconds. Animals in a hutch travel in AnimalPacket (`location` 1, `hutchNestBox`, `hutchPosition`).
  Nest box eggs: `hutch:getNestBox(i)` (0..`getMaxNestBox()` inclusive, a HashMap, nil outside), `NestBox.removeEgg(i)`
  = `ArrayList.remove` (throws on an empty box), max 10 eggs. The normal grab (`ISHutchGrabEgg:animEvent`, server) sends
  the egg with `sendAddItemToContainer`; only the hutch window's debug Remove Egg (`animal.removeEggFromNestBox`,
  ClientCommands ~802) forgets to (`*_HutchRemoveEgg.lua`). The grab's server run is looped (-1) and ends by the
  client's `isValid` cancelling once the box syncs empty; with Timed Action Instant it is (eggs + 5) × 20 ms with a
  20 ms event, and single player takes one egg per update however far fast forward moved `timer`
  (`*_HutchGrabEgg.lua` takes the rest in `complete`).
- `DesignationZone.update()` (from `IsoWorld.update`, every 2.5 s real time) runs **on clients too**: `checkStreamed`
  flips `streamed` from the zone's two corner squares and, on coming back, calls `doMeta(hours away)`. On a client
  `DesignationZoneAnimal.doMeta` replays those hours on its own copy of the loose animals (`updateStatsAway`): hens lay
  ground eggs, feathers drop, ground food is eaten, all local and never sent. `streamed`/`hourLastSeen` have no setter
  (`getClassFieldVal` reads them only with `-debug`), so Lua can only repair afterwards. Hutched hens are not in
  the zone's animal list and are not affected. Detail (42.21, traced 2026-10-13): `IsoGridSquare.AddWorldInventoryItem`
  transmits only on the server and appends to `getObjects()`; `checkPoop` (daily `growUp`), `dropFeather` (1% an
  hour), `addEgg(true)` drop on `getRandomSquareInZone` (any connected zone); `eatAndDrinkAfterMeta` → `eatItem`
  removes ground food (`removeWorldObject`), lowers a part-eaten Food's `setHungChange`, `Use()`s drainable feed,
  takes trough items out (adding ReplaceOnUse leftovers locally) and `removeWater`s the trough's FluidContainer;
  `checkKilledByMetaPredator` can kill the client's copy (sandbox AnimalMetaPredator). A `SyncZonePacket` sets the
  client's `hourLastSeen` to the server's. `AddItemToMapPacket.processClient` does **not** dedupe by ID (a broadcast
  re-send duplicates the item on clients that have it), `ReplaceInventoryItemInContainerPacket` removes by ID then adds
  (safe to broadcast), the client's `ItemContainer.DoRemoveItem` is local. `*_AnimalZoneResync.lua`.
  Milking a stressed animal (42.22.2, traced 2026-11-20): `ISMilkAnimal:stress` (once per litre: SP `update`, server
  emulated "update" event every timePerLiter x 20 ms) computes stress - 5 x Animal Care - 5 x acceptance level for an
  animal above 40 stress and a milker at Animal Care <= 7, then overwrites it with `chance = 120`, so it always
  flees, spills the bucket and drops it; `ISShearAnimal:stress` has no override. `*_MilkingStress.lua` (option
  `MilkingStressFix`, off by default at the user's request); Tien's Skill Mastery carries the same fix always on
  (either loading order gives the fixed roll).
  Milking containers (42.22.2, traced 2026-11-24): every milk entry point picks containers with
  `getAvailableFluidContainer` / `getFirstAvailableFluidContainer` = `InventoryItem.isAvailableFluidContainer`
  (empty, or primary fluid = the milk), which passes **full** containers and ones whose whitelist refuses milk
  (`FluidContainer.canAddFluid`; `addFluid` then adds nothing and the action loops). `ISMilkAnimal:milk` moves on
  only to "All"'s first available (can be full) and then the same full type, so milking stops when the picked kind
  is full; its stress roll runs before that check. The Milk submenu concatenates `getCapacity()` (a float) raw:
  "0.20000000298023224L". `*_MilkingContainers.lua` (option `MilkingContainers`).
  Raking (42.21, `ISPickDungCursor` → shared `ISPickupDung`, 250 ticks, 1 with `isTimedActionInstant`): server
  `complete` runs `square:removeAllDung()` (world items whose script `isDung`; feathers and eggs are not) on each
  square of the radius, local removals, adds the items to the raker with `sendAddItemsToContainer`, then
  `sendServerCommand("animal", "removeDung", {x, y, z, radius})` to every client, whose `ServerCommands.lua`
  handler runs `removeAllDung` on its own copy. So each side removes the dung it has, by type, not by ID. Only the
  dung items carry `IsDung = true` (food.txt): a rake never takes feathers or eggs, by design. The menu is Java
  (`ISWorldObjectContextMenuLogic` ~1111: submenu `ContextMenu_Rake` with `ContextMenu_RakeDung` → Lua
  `ISWorldObjectContextMenu.onRakeDung`, offered for any unbroken item tagged TakeDung, no square test); the cursor's
  `isValidArea` wants a square with `checkHaveDung()`. Animal drops: `AnimalDefinitions.animals[a].eggType`,
  `AnimalDefinitions.breeds[a].breeds[b].featherItem`.
- A client world item keeps the server's item ID (chunk data and AddItemToMap serialise it), and
  `IsoGridSquare.removeWorldObject` is local only, so a client can drop an item the server does not have by ID.
- Carried animals (42.21, traced 2026-10-16): `AnimalInventoryItem` ("Base.Animal"), weight
  `adef.baseEncumbrance × getAnimalSize()` (hen ~20, cow ~130; Lua: `AnimalDefinitions.animals[t].baseEncumbrance`);
  `ItemContainer.isItemAllowed` lets it into "floor" only (no bags), the main inventory takes any number, and only
  held ones are force-dropped (`isForceDropHeavyItem`). `sendPickupAnimal` goes to clients near the **player** and
  each acts only if its `AnimalInstanceManager` knows the ID (a far animal's item never shows); send the item with
  `sendAddItemToContainer` instead (vanilla `ISHutchGrabAnimal`). Carried, the server keeps updating the animal
  (ProcessItems every 5 s: hunger, eggs into the inventory unsynced, births at the old spot). Put down:
  `square:AddWorldInventoryItem(item, x, y, h, true)` builds a new IsoAnimal on the square (`copyFrom`, same online
  ID, `addToWorld`, DropAnimal to nearby clients). Zone lists hold loaded loose animals only (hutched ones are in
  `hutch:getAnimalInside()`); `zone:getAnimalsConnected()` returns a new list; animals in unloaded chunks are
  `VirtualAnimal`s Lua cannot reach. Vanilla pick-up: `canBePicked` (chick, hen, cockerel, calves, piglet, lamb,
  poult, mice, rats, raccoons) or any animal with Unlimited Carry / god mode. Every loose animal costs a client a full
  update and blended animation each frame (`IsoPlayer.getMinimumSimulationLevel` = FULL, no invisible skips, no
  blending cap in `IsoWorld.sceneCullAnimals`); a hutched one is out of the world.
- Pen catch-up (42.21, traced 2026-10-20): `DesignationZone.update` (every 2.5 s, server and clients) runs
  `checkStreamed` then `check` per zone. `checkStreamed` marks a zone away (`streamed = false`, `hourLastSeen` =
  world age hours) as soon as **either** corner square (x, y / x + w - 1, y + h - 1) is unloaded, and the first run
  with both loaded calls `doMeta(now - hourLastSeen)` → `updateStatsAway(hours)` on every animal in its list (age +
  hours / 24 × grow modifier, then per hour `hourGrow(true)`: hunger, thirst, health loss above 0.8, feathers, eggs,
  milk, meta eating). Neither field is readable from Lua; `zone:isFullyStreamed()` (both corners) is, plus
  `getX/getY/getW/getH`, static `DesignationZoneAnimal.getZone(x, y, z)`. `check` rebuilds the lists only while
  fully loaded. So in a huge zone, animals that stay loaded near one corner while the far one comes and goes get the
  away hours replayed on top of living them, and animals put down there before the far corner loads age days and
  starve at once (reported 2026-10-20 after a Carry All drop). `AnimalManagerMain` (virtual → real) also calls
  `updateStatsAway(now - zone.hourLastSeen)` with the animal's zone at load.
  (42.22, traced 2026-11-10) The load-time call is gone: `AnimalManagerMain.fromWorker` sets `fromMeta = true` on an
  animal coming back into any animal zone (not while `IngameState.loading`), `IsoAnimal.updateInternal` does nothing
  while it is set, and only `updateStatsAway` clears it; an animal that arrives after its zone's `doMeta` stays frozen
  until the next away and return (in a lupa port, ~7% of returns when the worker lags 0-3 updates). Such an animal is
  also **invisible to every client** (traced 2026-11-23, an empty barn on clients): `updateInternal` skips
  `super.update()`, so `IsoPlayer.updateInternal1` never calls `AnimalInstanceManager.update` →
  `AnimalSynchronizationManager.setSendToClients`, the server never sends an AnimalPacket for it, and a client never
  learns its online ID to request it. `updateStatsAway(hours)` is public and clears the flag. The zone's set is
  now a `HashSet` (`getAnimals()` renamed `getAnimalsInZone()`, a copy), and `doMeta`'s baby loop runs once per
  animal in the zone (`for i < size: for each animal: if baby updateStatsAway(hours)`), so every baby is made up N
  times (`*_BabyAnimalCatchUp.lua`). `check()` rebuilds the set from `IsoGridSquare.getAnimals(list)`, which skips
  `isOnHook()` animals, and sets `setDZone(this)` on each; `setDZone` is the only writer of `dZone` (also
  `checkZone` from the animal's own update), so a baby with no zone has not been counted. `IsoAnimal.setOnHook` is a
  plain flag (saved only with a real hook, in no packet). `DesignationZone` has `loading()` / `unloading()` (public,
  no Java caller), `isFullyStreamed()`, `getId()`; `streamed` / `hourLastSeen` have no getters and only
  `hourLastSeen` is saved (vanilla starts every zone streamed and overwrites it at its first away sample).
  Update order: server `ServerMap.preupdate` (chunks in) → `IngameState.updateInternal`: `OnTickEvenPaused` → single
  player chunk map `ProcessChunkPos` → `IsoWorld.update` (cell objects, whose `IsoMovingObject.postupdate` re-adds
  each object to its square with `setMovingSquare`, then `CollisionManager.ResolveContacts` = animals from the
  worker, then `DesignationZone.update`) → `OnTick`.

### Zombie sync (42.22)

Traced 2026-11-28 / 29 and 2026-12-05 for zombies appearing next to players on the server (cause not settled; `ZombiePopInLog`).
- Range: `receivePlayerConnect` clamps the client's chunk grid width to 12..20 (`range`); `relevantRange` = range / 2
  + 2 chunks. The population manager makes zombies real inside each player's range x range chunks (`LoadedAreas`).
- Owner (`NetworkZombieManager.updateAuth`, every server tick, at most one change per zombie per 2 s unless it has
  none): the grappler's client, else the target's, else the nearest player within (relevantRange - 2) x 8 tiles, kept
  unless another is 1.618 x closer; none when out of (relevantRange - 2) x 10 tiles. A new owner gets `ZombieList`
  (its IDs) and the zombies' data (`zombiesRequest`, 300 a tick).
- Everyone else hears of a zombie only through its owner: the owner's client sends all its zombies in turn, 300 per
  send (`NetworkZombieSimulator.send`), every 200 ms while the server says another player is within 120 tiles
  (`hasNeighborPlayer`, recomputed every 2 s, carried by each `ZombieSynchronization` packet) and every 4 s otherwise;
  the server relays each update it received that tick to the connections within (relevantRange - 2) x 10 tiles
  (`NetworkZombiePacker.getZombieData`), mostly as unreliable packets. No update, no relay: a stalled owner freezes
  its zombies for everyone, and the server never re-assigns for that.
- An existing remote zombie whose copy is more than 3 tiles from a packet's position (or on another level without
  stairs) is teleported there in one frame (`NetworkZombieAI.parse` ~269); `IsoZombie.lastRemoteUpdate` = ms since its
  last packet (per game frame). A client draws a zombie it has only while `TestIfSeen` passes (line of sight or
  detection range, square light, view cone; `IsoGameCharacter` ~2355), else target alpha 0: a zombie can exist unseen.
- A client builds a zombie on the first packet naming it (`parseZombie`: needs the square loaded; full alpha at once
  when the square is in view), and removes a remote one after 5 s without an update ("Zombie: removing stale zombie
  5000" in console.txt, the only sync message printed without debug; 538 lines in eight sessions of 2026-11).
- `lastRemoteUpdate` is a **short** (wraps at 32767) counted 1000 / lockFPS per frame; the server zeroes it on every owner
  packet too (`NetworkZombiePacker.parseZombie`). `lastChangeOwner` is set only when the owner really changes
  (`moveZombie`). An owner sends only zombies its client has built (`NetworkZombieSimulator.send`:
  `GameClient.getZombie(id) != null`), and a client builds one only on a loaded square, while the target rule hands a
  zombie to the target's client whenever that player is within (relevantRange - 2) x 8 tiles per axis
  (`IsoPlayer.getRelevantAndDistance`), ahead of a nearer player. `getZombieData` relays nothing for an ownerless zombie.
- Client logs of 2026-12-01 to 12-04 (`ZombiePopInLog`, three sessions): 1,322 `pop-in teleport` lines, jumps 3-5 tiles
  with the gap about one frame (packets on time, the copy drifted: jitter, not pop-in); 117 zombies built in view, in
  clusters of consecutive IDs (up to ~50 at once on one tile), nearly all `owner=other` and new to the client; none had
  been removed as stale before. The user saw them appear as another player came into the area. Fits (not proven) a
  zombie owned by a player's client that has not built it, so never sent or relayed until that player comes close;
  4.2.2's server lines (`pop-in silent` before, `pop-in relay` with `ownerGap` / `ownedFor` / `target=...(owner)` at the
  pop-in) settle it.
- **Cause (settled 2026-12-07, 42.22.2; same code in 42.23.0-RC2; fixed by `server/*_ZombiePopIn.lua`, option
  `ZombiePopIn`, built 2026-12-08, beta until played on the server, see TODO.md)**: zombies are
  pooled (`VirtualZombieManager.reusableZombies`). `IsoZombie.removeFromWorld` sets `onlineId = -1` and calls
  `moveZombie(this, null, null)`, whose branch for a dead zombie clears the owner only when `realState` is OnGround,
  and `resetForReuse` never clears it (`NetworkZombieComponent.authOwner`), nor `lastChangeOwner`: a killed zombie
  goes into the pool still owned. `getZombieAuth` (every `postupdate`, every fully connected connection) drops an ID
  -1 zombie from its owner's list. Made real again (new ID), `updateAuth` keeps the old owner unless another player is
  1.618 x closer or targeted, and `moveZombie` does nothing when `getOwner() == to`: the zombie is never put back on
  that connection's list, so it is in no `ZombieList`, its owner's client never hears of it and never sends it, and
  nothing is relayed. It stands on the server only, unseen by everyone, until the owner changes (another player
  closer, the owner out of range and back, a disconnect); then it appears at once and vanilla logs `moveZombie: There
  are no zombies in nz.zombies.` (2,238 lines in the 2026-12-06 session, present in 248 of the server's 469 log
  folders). Seen 2026-12-07 00:20: three hordes of 5 spawned beside three players, 6 shown, the other 9 logged
  `pop-in silent ... owner=jenek ownedFor=1254..1576s never-sent` 6 s after they were made, 2-6 tiles from everyone.
  `Events.OnZombieCreate(zombie)` fires in `createRealZombieAlways` (server too) right before the new ID is given, so
  server Lua clears the owner there (`setOwner(nil)`, `setOwnerPlayer(nil)`; `updateAuth` then treats it as new and
  `moveZombie` puts it on a list). A zombie pooled and reused within one server update is still on the old list and
  gets a second entry; vanilla heals that: a packet from a connection that does not own the zombie runs
  `NetworkZombieManager.recheck` (`NetworkZombiePacker.parseZombie`), which drops every entry of that connection's
  list it does not own. `NetworkZombieManager` is not exposed to Lua.
  Reading the logs: a relay line is only printed for the first relay to a connection or one after 5 s, and the
  connection's own zombies are skipped, so nearly every `pop-in relay` is a plain hand-over between players standing
  together (`ownedFor=0s`); and 719 of the 769 client `pop-in id=` lines of 12-01 to 12-07 were the user's own admin
  horde spawns (the server's `*_admin.txt` "created a horde" lines, same place, same seconds), most of the rest the
  arrival after an admin teleport. The 12-05 reading of "clusters of another player's zombies" was those spawns.
- `ZombieCountOptimiser` (sandbox `ZombieConfig.ZombiesCountBeforeDelete`, default 300): above that many zombies sent
  to one connection, deletes target-less outdoor zombies farther than (relevantRange - 2) x 10 tiles from every
  player. Indoor zombies are added when a server cell (8 x 8 chunks) loads (`ServerMap.ServerCell`), not when a room
  is seen.

### Animal AI, animal sync and animals vs zombies (42.21)

Traced 2026-10-08 while reviewing Animals Attack Zombies (`~/Zomboid/Workshop/AnimalsAttackZombies`).

- Animal AI runs on the server / single player only: `IsoAnimal.updateInternal` (~418) only moves a client copy, and
  `AnimalIdleState.execute` runs `wanderIdle` only for `isLocalPlayer()` animals (true off-client).
- `AnimalPacket` (`NetworkPlayerAI.set` ~151 / `parse` ~328) carries position + prediction, facing
  (`forwardDirection`), **`idleAction`** (flag 2; the client sets it, or clears it when absent, on every packet),
  onFloor / dead / `animalRunning` / attacking flags, stress (byte), health ×100, hunger, thirst, acceptance, milk,
  wool, location. `AnimalSynchronizationManager` sends it per connection every 800 ms (on screen) / 1000 ms, at once
  when the animal changes square on screen (`isAnimalNeedExtraUpdate` ~739), or after `animal:sendExtraUpdateToClients()`
  (IsoAnimal ~1187, public, Lua-callable on the server only: it walks `GameServer.udpEngine.connections`, null in
  single player). `animal:setDebugStress(v)` sets stress outright (Java `changeStress` has no hook, so holding an
  animal calm means resetting it). A remote animal takes the packet's facing only while not
  moving (`IsoPlayer.updateRemotePlayer` ~6952), so a server `faceThisObject` shows up to ~1 s late.
  Re-read in 42.21 (2026-11-01): it also carries, to receivers with `AnimalCheats` or within 20 tiles (Manhattan),
  age (days), weight, pregnant + `pregnantTime` (flag 16) and fertilized + `fertilizedTime` (2048) (both only for
  `AnimalCheats` or Husbandry > 2; the client sets pregnant / fertilized false whenever the flag is absent), milk +
  last milked (32), `maxMilkActual` (1024, cheats only), male `lastImpregnateTime` (4096), custom name, mother;
  hutched animals too (`location` 1). Not carried: invincible, genome, `canHaveMilk` beyond the milk flag.
- Breeding (42.21, `AnimalData`): `growUp` (each new day of age) adds 1 to `pregnantTime` while pregnant;
  `checkPregnancy` (every `AnimalData.update`) births `Rand(minBaby, maxBaby)` once `pregnantTime >=
  getPregnantPeriod()` (definition days × sandbox `AnimalPregnancyTime`, at least 8), only while `pregnantTime > 0`,
  and above 80 stress loses the baby 1 in 50 per update. Natural mating (`IsoAnimal.fertilize(male, force)`): egg
  layers get `fertilized` + `fertilizedTime = 1` (counts up daily, cleared past `fertilizedTimeMax`; eggs laid
  meanwhile are fertile), others `pregnant` + `pregnantTime = 0`, `maleGenome` = the male's (null: the baby takes
  the mother's, `AnimalGene.initGenesFromParents`). Vanilla's debug Impregnate / Fertilize just flip the flag.
  `setCanHaveMilk(true)` refuses geriatric (> 0.8) and `nomilk` animals; `setMilkQuantity` clamps to
  `maxMilkActual`. Hutch contents: `getAnimal(i)` (roosts 0 .. `getMaxAnimals() - 1`), `getAnimalInNestBox(i)`
  (0 .. `getMaxNestBox()`); every square of a hutch has an `IsoHutch` whose `getHutch()` is the master;
  `zone:getHutchsConnected()`.
- Invincible animals (42.22.2, traced 2026-12-06): `setIsInvincible` (debug Make Invincible) makes `setHealth` refuse
  lower values; every health loss goes through it (hits, loose meta predator = `hitConsequences(666)`, vehicles,
  hunger / thirst, `IsoHutch.updateAnimalHealthInside`), slaughter too (`ISKillAnimal:kill` = `setHealth(0)`).
  Not saved, not in AnimalPacket; babies inherit it. Bugs: `changeStress` drops every **decrease** while set (never
  calms; vanilla calm decay is multiplier / 5500 an update, held 3000), and `IsoHutch.killAnimal` (predator through an
  open hutch door, for any animal with `getHutch()`, loose too; debug kill in hutch) adds a corpse whatever
  `setHealth` did, so an invincible animal lives on beside its corpse (an Invulnerable Animals power was built on this and dropped, 2026-12-06).
- Animal voices: `playBreedSound(id)` (missing id = silent) → `AnimalSoundState.start` → the emitter (nothing on a
  server) plus, with sandbox `AnimalSoundAttractZombies` (default off), a world sound of the definition's
  `idleSoundRadius/Volume` (cattle 50/30), which every MP client playing it sends to the server.
- `fleeZombies` (definition, default true) gates zombies in `BaseAnimalBehavior.spotted` (~1517) and `fleeFromChr`
  (~1401); off = zombies ignored entirely. Zombies never hurt animals (`AttackState.triggerPlayerReaction` ~196 drops
  an IsoAnimal target). `goAttack(chr)` (~237) does nothing while `blockMovement` or FIGHTANIMAL is set, else sets
  FIGHTANIMAL + `isDoingBehavior`, `stopAllMovementNow`, `pathToCharacter`; the path's exit runs `doBehaviorAction` →
  `fightAnimal` (needs `fightingOpponent`, which `resetBehaviorAction` clears). `setBlockMovement(true)` calls
  `stopAllMovementNow`, which also clears `idleAction` (`AnimalData.resetEatingCheck`); `wanderIdle` (~73) drops
  `blockMovement` after 8000 multiplier units (~2.8 min at 1x). Between behaviors (`isDoingBehavior` false, no block)
  `wanderIdle` / `checkBehavior` may start a wander or eat/drink path at any update.
- Stress: `changeStress` (~2373) multiplies rises by 1 + the stress gene and falls by the gene; `updateStress` (~684)
  decays −multiplier/5500 per update only when calm and not wild (≈0.1-0.3 a real minute at 1x). At ≥ 80:
  `animalShouldThump` (~2761) lets `canThump` animals (default true; false for chickens, turkeys and babies) thump
  fences and doors whenever they move, `checkPregnancy` loses the baby 1 in 50 per check, `tryLure` fails,
  `attackIfStressed` animals go for players with acceptance < 30; milk / wool rates × 40/stress above 40.
- `IsoCell.getAnimals()` (~4578) builds a new LinkedList from the whole object list on every call.
  `isInMatingSeason` (~2861): end month exclusive (sheep/pig 9..2 = Sep-Jan, turkey 4..5 = April only), always true
  with sandbox AnimalMatingSeason off.
- Zombie hit sync: `ZombiePacket` (owner → server → others) carries health (server `NetworkZombiePacker.applyZombie`
  ~225 sets it; other clients ignore it for a zombie they already have) but no stagger / knockdown / hit reaction
  (`NetworkZombieVariables`). Vanilla hits reach observers through the relayed HitCharacter packet, whose
  `fields/hit/Character.process` (~97) + `Zombie.process` (~62) set the flags on every client; a knockdown applied only
  on the owner is never seen by others. Owner health ≤ 0 → server `parseZombie` (~65) calls `die()` →
  `sendCharacterDeath` → `DeadZombiePacket` (server → clients only), whose `postpone` sets the observer copy's health to
  0 so it falls; the corpse waits for that local death or 5 s (`NetworkCharacterAI.setCorpse`). On the server
  `zombie:getOwnerPlayer()` is the simulating player; on a client `isRemoteZombie()` = not owned by this connection.
- Dragging a corpse (`IsoDeadBody.Grappled` → `reanimateZombieForGrapple` ~1928) makes a live, on-floor IsoZombie with
  `isReanimatedForGrappleOnly()`; anything scanning `getZombieList()` must skip it (vanilla `IsoAnimal.updateLOS` does).
- Zombie stagger transitions (actiongroups/zombie): `bStaggerBack` → staggerback (node by playerAttackPosition
  FRONT / BEHIND / LEFT / RIGHT and hitforce); `bKnockedDown` + not on floor + no hit reaction + playerAttackPosition
  "FRONT" → staggerback-knockeddown, "BACK" → staggerback-knockeddown-fromBehind (`Zombie_PushedFwdOver_FromBehind`;
  nothing in vanilla sets "BACK", `knockDown(true)` writes "BEHIND"). The `wasHit` event matters only inside
  hitreaction. `sitting` has no stagger transitions, `eatbody` no knockdown.
- Server `getTimeDelta()`: `fpsMultiplier = 60 / averageFPS` (GameServer ~1118), so per update ≈ real seconds ×
  multiplier; the client's `FPSTracking` caps `fpsMultiplier` at 5 (below 12 FPS the game clock runs slow).

### Entities, meta storage and chunk saves (42.21)

- Components (`zombie/entity/ComponentType.java`) with flag 2 "run in meta": FluidContainer, CraftLogic, FurnaceLogic,
  MashingLogic, DryingLogic, DryingCraftLogic, Resources. On chunk unload `IsoChunk.removeFromWorld` calls
  `removeFromWorldToMeta` on every square object (world items included) and `GameEntityManager.UnregisterEntity` moves
  **all** of an IsoObject's components into a `MetaEntity` if one of them qualifies (FluidContainer only while
  `getRainCatcher() > 0`, the others always), leaving a `MetaTagComponent(storedID)`. MetaEntities are saved only in
  `<save>/entity_data.bin` (`GameEntityManager.Save`, truncate-then-write, not under `IsoChunk.WriteLock`). Vanilla
  entities that go to meta: RainCollector(_Tarp), RainCollectorRound(_Tarp), Amphora, Well, every drying rack; plus
  every world item whose item script's FluidContainer has `RainFactor` (buckets, pots, bowls, mugs...).
- `RegisterEntity` (on `addToWorld`) removes the MetaTag and moves the MetaEntity's components back; if the ID is not
  found it returns and the object has **no components** (saved like that for good). It sets `requiresHotSave` on the
  chunk, but `ServerMap.ServerCell.update` only hot-saves when `!GameServer.server`: a dedicated server writes a loaded
  chunk only on unload or a full save (`SaveWorldEveryMinutes` default 0), while any unload of another chunk with a
  MetaTag object rewrites entity_data.bin (`IsoGridSquare.save` sets `needSave`, saved within 1 s by
  `ServerMap.preupdate`). Crash/kill/backup copy in between = lost entity. A chunk written with the components while
  entity_data.bin still holds its MetaEntity makes `RegisterEntity` find the stale one and return early: the object is
  never added to the engine, the stale MetaEntity lives forever. Giving the object a MetaTag with its own
  `getEntityNetID()` and calling `addToWorld` again adopts and drops the stale one.
- IsoObject entity net ID = x + y<<16 + z<<32 + objectIndex<<40 (floors index 0). `isAddedToEngine()` is set
  synchronously. Lua: `GameEntityFactory.CreateIsoObjectEntity(obj, script, true)` (throws if it already has
  components), `AddComponent(e, true, c)`, `TransferComponent`, `RemoveComponentType`;
  `ComponentType.X:CreateComponent()` / `:CreateComponentFromScript(script)`; entity script of a sprite:
  `SpriteConfigManager.GetObjectInfoList()` → `info:getScript()` (`getAllTileNames()`, `getParent()` = GameEntityScript;
  `getObjectInfoFromSprite` is a linear search).
- Client sync: `obj:sendSyncEntity(nil)` (server, all components) only reaches client copies **registered** by entity
  net ID, i.e. that had components when added (a MetaTag copy from a disk-served chunk counts, and requests a sync
  itself); `obj:sync()` (SyncIsoObject, by square + index) creates a missing FluidContainer on the client. Loaded
  chunks are served to clients from server memory (`PlayerDownloadServer`, `chunk.loaded`), others from disk.
- `IsoChunk:Save(true)` from Lua writes a loaded chunk on the main thread under `IsoChunk.WriteLock`, which
  `ZipBackup` holds for a whole backup (periodic backups run on a thread; startup/version ones before the world loads);
  vanilla never saves on the main thread during a backup (`QueuedSaveAll` waits for `!ZipBackup.isRunning()`).
- `MapObjects.OnLoadWithSprite(names, fn, priority)` runs per object after `addToWorld`, dispatched in Java by sprite
  name; one callback per sprite **and priority** (same priority replaces), higher first; vanilla uses 5.
  `SpriteConfigManager` is filled by `ScriptManager.PostTileDefinitions` in `IsoWorld.init`, right before
  `OnLoadedTileDefinitions`; server Lua loads earlier (`GameServer.doMinimumInit`). `LoadChunk(chunk)` fires at the end
  of `doLoadGridsquare` (server too); `chunk:getGridSquare(x, y, z)` takes chunk-local x, y and a world z.
- `getCell():getVehicles()` is a **Set** in 42.21 (vanilla `ISVehicleBloodUI` still calls `:get`); copy it with
  `ArrayList.new()` + `addAll`. `sendReplaceItemInContainer(container, item, item)` re-sends an item (same ID) to the
  owner or players near the container; the client removes by ID and adds the parsed copy (hand/hotbar keep the old one).
- Saved tiles (42.22, traced 2026-11-22): `IsoObject.save` writes the main sprite as its numeric id and `load`
  resolves it with `IsoSprite.getSprite(manager, id)`; attached anim sprites are ids too. The id comes from the
  tiledef file number, the sheet's position in the .tiles file and the tile index (`IsoWorld.getSpriteID`), not
  from names. `spriteName` and overlay sprites are saved by name (WorldDictionary or a string). So a tile pack
  that renames its sheets but keeps the file number and sheet order (Arcadia's `arcadia_raven` 783 = Raven Creek
  B42's `RCBucho` 783 with an `arcadia_raven__` prefix) still draws chunks already saved; only name-saved
  references (overlays, Moveables items carrying a sprite name) miss.
- Dead bodies have a persistent ID: `IsoDeadBody:getObjectIDAsLong()` (`zombie/network/id/ObjectID`, type DeadBody,
  a short, "permanent": written in `IsoDeadBody.save`, so in the chunk data clients get, and the type's last ID is
  saved by `ObjectIDManager`). Allocated only on the server / single player (`addObject` returns early on a client
  for -1), so a client copy can read -1 until the server's ID arrives (vanilla `ISButcherAnimal` checks for it).
  Wraps at 65536, skipping IDs of loaded bodies only. Better than the index in `square:getDeadBodys()`, which shifts.
- IsoObject/IsoThumpable/IsoWorldInventoryObject `addToWorld` can run twice on a server (process lists are sets or
  checked); the classes in `zombie/iso/objects` with their own override (stoves, doors, generators...) may not.

### Weather periods, storms and thunder clouds (42.21)

Traced 2026-10-24 for `*_Storm.lua`.
- Admin triggers (Weather tab, packet type 7 → `serverReceiveClientChangeWeather`) run
  `triggerCustomWeatherStage(stage, hours)`: a fresh `AirFront` (strength 0.95, warm, angle **0** from `reset`),
  then `createSingleStage` = START 1 h + stage + CLEARING 1 h. So every admin storm travels west to east.
  `WeatherPeriod:startCreateModdedPeriod(warmFront, strength, angle)` (fails while running, on a client, or
  strength < 0.1) + `createAndAddStage(id, hours)` (min 1 h) + `endCreateModdedPeriod()` builds any sequence with
  any angle; `endInit` sends the period (type 1), climate values follow with the 10-minute type 0. Lua can call
  `transmitServerStopWeather()` (stop + type 0); `transmitClimatePacket` / `updateOnTick` are not reachable.
- Front type only flips the temperature: warm (1) = internal - up to 7 C at full strength, cold = + 7 C.
- Clouds (`ThunderStorm`, server only, max 3, **not saved**; `hasStartedCloud` is, so a restart mid-stage leaves a
  storm with no thunder): STORM / TROPICAL stages start them once in `updateCurrentStage`: `Rand.Next(1, 3)` clouds,
  radius 8000 x strength, thunder ratio 0.6 x strength, first one over a random player only above 0.7 strength;
  tropical 1 cloud, 15000, 0.8, strength 1; blizzard none. `startThunderCloud` (use the 8-argument one: the
  7-argument overload calls itself) adds ±10° and returns the cloud; `ThunderCloud:setCenter(x, y, angle)` puts the
  path through (x, y), from centre - d (cos a, sin a) to centre + d, d = half map diagonal + 1500..7500 each, crossed
  over the cloud's duration. Events every `Rand(3.5 - 3s, 24 - 20s)` real seconds at 1x (s = cloud strength; the
  `eventFreq` argument is unused), within half the radius; thunder ratio = share with flash and thunder.
  `getClouds()` lists all three (`isRunning`). Every class here is exposed, `ThunderCloud` included.
- `Events.OnClimateTick(climate)` fires right after `weatherPeriod.update` (climate minute ticks, server and SP;
  clients too, but they do not run the period) and before the floats are calculated and `ThunderStorm.update`, so
  clouds a stage just started can be replaced before they make an event, and stage overrides retargeted.
  `ClimateFloat.calculate` order: admin value (not on clients) wins; else modded lerps `internalValue`, then the
  override lerps over that, so a storm's overrides beat modded values. `setOverride(v, getOverrideInterpolate())`
  keeps the stage's blend. Storm wind: speed 0.2 + 0.5 noise (tropical 0.4 + 0.6, blizzard 0.75 + 0.25), angle value
  0.7 x noise x (+1 when the front angle is 90..270, else -1). `getWindAngleDegrees`: v > 0 → 45 + 180 v,
  -0.25 < v <= 0 → 45 + 45 v, v <= -0.25 → 360 - 180 (|v| - 0.25) (0..33.75° unreachable). The forecaster and radio
  call the front angle the wind direction (`getWindAngleString`, whose names are screen directions: 0 = "SE").

### Map files (42.20)

B42 map formats (lotheader, lotpack, chunkdata with its undocumented type 5 / bit 32, biome PNGs, worldmap.xml), where
they differ from the game's own converter `zombie/pot/POT*`, and how worldgen fills squares a lot leaves empty: see
`~/Zomboid/Workshop/NagaCity/CLAUDE.md`, whose `tools/pzmap` reads and writes them byte-identical to vanilla.
A mod's map folder must be in `common/media/maps/`: `MapGroups.createGroups` only looks in the version folder's
`media/maps/` when `common/media/maps/` exists, so a map only under `42/` is silently ignored.
Street names: each lot directory's `media/maps/<dir>/streets.xml` (`zombie/worldMap/streets/WorldMapStreetsXML`:
`<streets version="1"><street name="..." width="n"><points><point x="" y=""/>`, float world coordinates, name required)
is drawn as street labels on the world map (`ISMapDefinitions` `MapUtils.initDefaultStreetData`) and registered as
"Nav" zones (`IsoWorld.registerNavZones` from `metazoneHandler` on `OnLoadMapZones`; rects for straight pieces,
polyline zones for diagonal runs, `width` wide; names containing a railroad word are skipped), which randomized
vehicle stories and road foraging use. Vanilla, Raven Creek and NagaCity ship one.
Zombie density (42.22, traced 2026-11-22): the last 1024 bytes of each lotheader, read in `IsoMetaGrid` and scaled
by the world seed's `ZombieVoronoi` cutoffs, handed to the native population library at every start
(`MapCollisionData` `n_initMetaChunk`). B42 maps use a small scale: vanilla Muldraugh max 10, a town cell averages
~0.5 a chunk (B41 maps used up to 255); the Arcadia maps follow vanilla's scale. The population itself is native
state saved per cell in `<save>/zpop/zpop_X_Y.bin`, written only for cells that have been loaded. Not traced
(native code): a cell with no file is seeded from the current density when first needed, while an existing file
keeps its zombies. So a map added to a running save fills cells nobody visited, but cells already loaded keep the
old map's population (wilderness = almost none) until their zpop file is moved away with the server stopped.

### Item and recipe scripts at run time (42.21)

- Order in `IsoWorld.init`: `SandboxOptions.load` → `OnInitGlobalModData` → `WorldDictionary.init` +
  `ScriptManager.PostWorldDictionaryInit` (every craftRecipe resolves its inputs and output mappers here) →
  `OnLoadMapZones` (fires on client, server and SP) → `OnLoadedMapZones`. `ItemTags.Init` (tag → items map, not exposed)
  runs when the item scripts load, before any Lua. Scripts are reset and reloaded on leaving a game.
- `Item.DoParam(param, value)` (two-arg form is public; empty value clears a string property). Replaces: Weight,
  ReplaceOnUse, ClothingItemExtra, BloodLocation, MountOn, CombatSpeedModifier, sounds, SpawnWith. Appends: Tags. Read
  live from the script: ClothingItemExtra, SpawnWith (`ItemPickerJava`), BloodLocation (covered parts), HandWeapon
  sounds, Food weight (scaled). Copied into the instance at `InstanceItem` and **not saved**: clothing combat speed /
  condition chance / chance to fall, container sounds, WeaponPart MountOn, food ReplaceOnUse, item weight (saved only
  when custom). Saved per instance: food nutrition (calories, carbs, lipids, proteins, base hunger).
- Item kind (42.22, traced 2026-11-22): only `ItemType = base:x` is read (`ItemType.get(ResourceLocation.of(v))`);
  the B41 key `Type = Normal` is silently ignored, leaving `getItemType()` nil. `InstanceItem` then has no class
  to build and NPEs (every spawn fails), and the admin Item List (`ISItemsListTable:initList` ~244,
  `getItemType():toString()`) errors and never opens. Slocan Lake (3840538932) ships five such maps;
  `*_UntypedItems.lua` (option `UntypedModItems`) gives any untyped item `base:normal` at OnLoadMapZones.
- Tag caches: `ItemTags.tagItemMap` (read only by `InputScript.OnPostWorldDictionaryInit`); each tags[...] input's
  `itemScriptCache` = `input:getPossibleInputItems()` (mutable ArrayList; `CraftRecipeManager` matches with
  `input.containsItem`); `ScriptManager.getItemsTag(tag)` (lazy, mutable list); `Item.getUsedInRecipes()`. Per-item input
  amounts (`25:Base.X`) live in private `items`/`amounts` lists: no Lua way to change them. `ItemTag.get(ResourceLocation.of("base:x"))`.
- `OutputMapper.getOutputItem` takes the first entry whose pattern items each match the most recent item of a distinct
  registered input (inputs written `mappers[name]`); `registerInputScript` and `getEntrees()` (mutable) are public;
  `OutputEntree` fields are not readable from Lua. Build a resolved entry in `OutputMapper.new(name)` +
  `addOutputEntree(result, ArrayList)` + `OnPostWorldDictionaryInit()` (no recipe name = no side effects) and move it.
  Mapper syntax `Result = A;B` (every item must match). Get a recipe's mapper from `output:getOutputMapper()`.
- Script errors that break other mods' recipes (traced 2026-10-24 for Guns of Tien's optional Ammo Maker): a
  craftRecipe whose `timedAction` does not exist throws in `CraftRecipe.OnScriptsLoaded`, an `itemMapper` naming a
  missing item throws in `OutputMapper.OnPostWorldDictionaryInit`, and `ScriptManager` catches either around the
  whole pass, so every recipe after it is left half-built; an unknown item in an `inputs` line is only skipped
  (logged in `-debug`). A recipe that needs an optional mod: an empty placeholder filled by `recipe:Load` from Lua,
  hidden without the mod with `{ OnAddToMenu = False, NeedToBeLearn = True, }` (the crafting lists call OnAddToMenu
  through `callLuaBool`; a missing function is false, so the recipe is skipped; Ammo Maker's own trick).
  `callLuaBool(name, params)` looks the name up with `env.rawget(name)`: an OnAddToMenu must be a plain global name
  (a dotted `Mod.Fn` is never found = hidden from everyone; the right-click craft menu does not ask it), while
  OnTest / OnCreate go through `LuaManager.getFunctionObject`, which follows dots (42.21, traced 2026-11-08).
- AnimSet `x_extends` on Linux (42.21, traced 2026-10-24 from a Linux server log): `PZXmlUtil.parseXml` resolves
  the target with `ZomboidFileSystem.resolveRelativePath` → `getRelativeFile`, which lower-cases the whole absolute
  path and relativizes it against the lower-cased game folder; for a mod under the game folder (Steam workshop
  content of an install or a dedicated server) that gives an all-lowercase relative path, `resolveFileOrGUID` finds
  no `activeFileMap` entry for it (keys are `media/...` paths) and opens it as is, so a case-sensitive file system
  throws `PZXmlParserException` (Windows hides it). Write extending nodes out in full (merge rules: `resolve` matches
  children by tag + `x_name`, else by tag + position; a text-only child replaces, any other merges recursively, so an
  empty `<m_Conditions />` keeps the parent's n-th; unmatched children are appended). "Marz Mods Animsets for
  Linux" (3774316897) instead ships lowercase copies under an all-lowercase mod folder, for GoM's files only.
- `CraftRecipe:Load(name, "craftRecipe X { OnCreate = Fn, }")` on a loaded recipe sets that key (blocks would be
  appended). OnCreate is looked up by name at every craft (`CraftRecipeData.initLuaFunctions`), called with
  `(craftRecipeData, character)` from `ISHandcraftAction:performRecipe` (server / SP only) after the outputs were added
  with `Actions.addOrDropItem`; performRecipe then stores, for a single result, `modData[consumedFullType] = count`
  of every consumed (non-keep) item — e.g. `modData["Base.ClayBowl"]`, `modData["Base.PumpkinSeed"] = 25` on a
  packed seed packet. It is written on the server's copy after `addOrDropItem` has already sent the item, so the
  owner's client copy lacks it; the record also tells a crafted item from the same item found as loot.
- `Fixing` (repairs): `ScriptManager.instance:getFixing("Base.Fix X")`, `getRequiredItem()` (mutable list of full types,
  what `FixingManager.getFixes` matches), `getFixers()` (mutable LinkedList); a Fixer comes from
  `Fixing.new():Load(name, "fixing n { Fixer = Base.X; Aiming=2, }")`.
- Food weight: `Food.getActualWeight` = script weight × (hunger / script HungerChange) (with ReplaceOnUse: the empty
  item's weight plus the rest scaled), so portions from very filling food get heavy — engine, not data. A hunger
  value past 0 (sign flipped against the script's) gives a negative weight: that is a condiment (oil, flour, ranch
  sauce) the MP cooking/crafting desync left behind after using it up, which should have been deleted. Such items
  lower a container's load, even below zero (capacity abuse); `*_NegativeWeight.lua`
  (`DeleteNegativeWeightItems`) deleting them is intended, not a false positive.
- Item data left alone (42.21): the JS-3T's model (`JS3T_Shotgun`, models_weapons.txt) has no `recoilpad` /
  `choketube` attachment, so those parts would be drawn at the gun's origin; `CanHaveHoles` is only read for Clothing
  (Cooler_Seafood); nothing makes `HotDrinkRed`; crafted face shemaghs may be deliberate. Armor families follow a
  pattern (thigh / shin run speed: spiked -0.05, articulated +0.05 from plain); fix only the pieces that break it.
- World / static meshes (42.21, `FileTask_LoadMesh`, `jassimp/ProcessedAiScene`, `ImportedStaticMesh`): loaded through
  Assimp with FIND_INSTANCES, MAKE_LEFT_HANDED, LIMIT_BONE_WEIGHTS, TRIANGULATE, OPTIMIZE_MESHES,
  REMOVE_REDUNDANT_MATERIALS, JOIN_IDENTICAL_VERTICES; the mesh node's world transform is kept as the mesh transform;
  UV v is flipped (1 - v); faces are reversed (2, 1, 0). Vanilla world items are 3ds Max FBX 7.3 (Z-up raw vertices,
  ground at z = 0, PreRotation -90 X, Lcl Rotation +90 X, Lcl Scaling 1/36, UnitScaleFactor 91.44), referenced by
  `model X { mesh = WorldItems/..., texture = WorldItems/..., scale = ... }` (mesh without extension, from
  `media/models_X`; texture from `media/textures`). A new mesh written into a copy of a vanilla file with only the
  Geometry replaced loads like the vanilla one: TienBagUpgrades `scripts/fbx_bin.py` / `make_models.py`.
- In 42.21 `HandWeapon.getAimingMod()` returns 1.0 and `IsoPlayer.IsUsingAimHandWeapon` is never called: the item script
  `AimingMod` / `IsAimedHandWeapon` do nothing. `AimingTime` (default 0; script keys match case-insensitively,
  GoM writes `Aimingtime`) is the aim-in delay: raising the gun sets the character's aiming delay to it (×0.8
  Dextrous, ×1.2 All Thumbs, ×1.5 in a vehicle; `IsoGameCharacter.resetAimingDelay` ~10840), which drops 0.625 ×
  `GameTime.getMultiplier()` × (1 + 0.05 × Aiming, + 0.1 Marksman) per update while aiming with the recoil settled
  (`updateAimingDelay`); each shot adds RecoilDelay × 0.25 + AimingTime × 0.05, capped at AimingTime
  (`CombatManager.setAimingDelay` ~4044, from `SwipeStatePlayer.doAttack`), and the hit chance loses what remains,
  scaled by distance (`CombatManager` ~2731). Higher is worse. Gunworks fires through vanilla's attack hook (its RPM
  gate and RecoilDelay 1 in auto / burst sit in front), so this holds for GoM guns too (GoMExtensionGunsOfTien
  CLAUDE.md, "Sawn-off stocks").
  Per gun and saved: `HandWeapon.weaponSprite` (the model; written when it differs from the script); per item but
  **not** saved: `InventoryItem.attachmentType` (from the script at `InstanceItem`), so a per-gun holster type must be
  answered by wrapping `getAttachmentType` (GoMExtensionGunsOfTien `SawnStock.lua`). A weapon part on a model with no matching attachment point is drawn at the
  gun's origin (`AnimatedModel.transformToParent`).

### Throwing pipe bombs and Molotovs (42.21)

Traced 2026-10-18 for `*_Throwables.lua`.
- `CombatManager.attackCollisionCheck` fires `OnWeaponSwingHitPoint(owner, weapon)`, then `owner.Throw(weapon)` when
  `weapon.getPhysicsObject() != null`, then `weapon.Use()`. `HandWeapon.setPhysicsObject` is public and the field is
  not saved, so clearing it in that event for one frame skips the throw (Gunworks does it every `OnPlayerUpdate`).
- `IsoGameCharacter.Throw` (~7932) aims at `attackTargetSquare` (set when the swing starts from `UIManager.getPicked()`:
  the picked tile's square or character; joypad = MaxRange ahead), clamps dx and dy each to MaxRange, spawns an
  `IsoMolotovCocktail` (or `IsoBall` for physics object "Ball", unused in vanilla) at +0.6 height with velocity
  0.4 x distance, + a random -0.2..0.2 per axis; ends with `setAttackAnimThrowTimer(0)`. `IsoPhysicsObject.update`:
  velZ starts at 0, 10% drag a frame, steps scaled by 30 / `PerformanceSettings.getLockFPS()` (server 10).
  `triggerExplosionTimer` (30 fps ticks) explodes after the timer, 0 on first wall / floor / character contact.
- `Explode` on a client: only for a local thrower, `square:syncIsoTrap(weapon, player)` = `AddExplosiveTrapPacket`
  with the item's bytes (LoginOnServer). Server: `IsoTrap(attacker, weapon, ...)`, `AddTileObject`, map log line,
  instant → AddExplosiveTrap to everyone + `triggerExplosion`, else `transmitCompleteItemToClients`. `IsoTrap:place()`
  does the same from Lua (always sends AddExplosiveTrap). `HandWeapon.isInstantExplosion` = no explosion timer, no
  sensor range, no remote ID, not CanBeRemote. The trap copies remote ID, timer, sensor range from the weapon.
- The client's `Use()` is local; the server's copy keeps the thrown item until something removes it (Gunworks'
  server `RemoveOneOf`, `*_Throwables.lua`'s `DoRemoveItem` by ID).
- Gunworks' `ExplosivesSystems` (client/server/shared, `OrdnanceFactory.Register(fullType, params)`) is what Guns of
  Marz grenades use: arc from `computeLaunchVelocity`, one Euler step scaled by frame time (tunnels through walls at
  a server's 10 Hz; since 2026-11-22 drag is `math.pow(DRAG, scale)`), game-time based, aim = `screenToIsoX/Y` +
  the item's `aimOffset` (default 1.5 thrown, 0 launched ammo), detonation = `instanceItem(type)` forced
  instant (would break remote / sensor items).

### Body locations and alternative clothing models (42.21)

Traced 2026-11-01 for Tien's Chest Rig Over Suspenders (a modelled mod, dropped 2026-11-02; the slot part is
`*_WebbingSlots.lua` here).
- Chest Rig, Tarp Chest Rig and the three ALICE belts with suspenders all use `base:webbing`; the shoulder holster
  is a separate location exclusive with it. Mod locations: `ItemBodyLocation.register("ns:name")` in
  `media/registries.lua`, then `BodyLocations.getGroup("Human"):getOrCreateLocation(...)`; `moveLocationToIndex`
  sets the render order. `BodyLocation` has no getters for its rule lists; ask `group:isExclusive / isHideModel /
  isAltModel(a, b)` per pair (`getAllLocations()`).
- `media/registries.lua` (version folder, else common) is run by `ModRegistries.init` for every active mod, after
  `RegistryReset.resetAll` (drops every non-base registration) and before `ScriptManager.Load`, at start-up
  (`GameWindow`), on every Lua reset (`Core` / `IngameState`, which also run `BodyLocations.reset` before the shared
  Lua rebuilds the groups) and in `GameServer.doMinimumInit`. `Registry.register` throws on a duplicate; an unknown
  name in a script or `DoParam("BodyLocation" | "CanBeEquipped")` resolves to null. Worn items sit in the group's
  order (`WornItems.setItem`), which is the hit-layer order too.
- A worn item draws its clothing XML's `m_AltMaleModel` / `m_AltFemaleModel` when another worn item's location
  lists its location (`PopTemplateManager.isItemModelAlt`: `isAltModel(other, own)`, by the script items'
  `BodyLocation`); vanilla links jacket, sweater, hoodie up, cuirass and bulletproof vest to webbing (the rig's
  jacket model). One alt model per item.
- `InventoryItem.getBodyLocation` reads the script live; `InventoryContainer.canBeEquipped` (what `ISWearClothing`
  wears a bag at) is copied from the script at `InstanceItem` and not saved; `Item:DoParam("BodyLocation" |
  "CanBeEquipped", "ns:name")` changes both for items created later. `IsoGameCharacter.readInventory` wears saved
  items at the saved location string (skipped when unknown); `SyncClothingPacket` carries each item's location and
  re-seats by it on the server (`process`, which casts to `Clothing`, so bags always take the re-seat path).
- Text `.x` skinned meshes: a mesh frame's translation (the ALICE files: 0, -0.0012, 0.0037) is folded into the
  SkinWeights offset matrices, so the game draws vertices at raw + translation.

### Hands, hand models and attacks (42.20)

- Primary = **right** hand: `getPrimaryHandItem()` returns a field named `leftHandItem` (`IsoGameCharacter` ~3205), but its
  model goes on `Bip01_Prop1`, which `IsoPlayer.onAnimPlayerCreated` reparents to `Bip01_R_Hand`; secondary =
  `rightHandItem` field, `Bip01_Prop2`, left hand.
- Attacks only use the primary item: `SwipeStatePlayer.doAttack` (~130) sets `useHandWeapon` to `getPrimaryHandItem()` or
  `bareHands`; a weapon in the secondary hand alone never swings.
- `WeaponType.getWeaponType`: a one-handed melee weapon stays `1handed` (or `knife` / `heavy` / `throwing` by SwingAnim)
  even when it is in both hands; only `inv1 == inv2 && isTwoHandWeapon()` gives `2handed`.
- Hand models (`ModelManager` ~640): `isHideWeaponModel` hides both, `isHideEquippedHandR` drops the primary,
  `isHideEquippedHandL` the secondary (both are animation variables `hideEquippedHandR/L` too, so anim events may reset
  them; Lua setters exist). The secondary is drawn only when it is not the primary item, so the same item in both hands
  with `setHideEquippedHandR(true)` is drawn **in the left hand** while Java attacks with it as primary. A timed action's
  `overrideHandModels` replaces both; `chr.overridePrimary/SecondaryHandModel` are public fields with no setter (not
  reachable from Lua).

## Roles and capabilities

`zombie/characters/Capability.java` is the full list. Default roles (`zombie/characters/Roles.java` ~356–485):
`admin` has every capability; `moderator` has every one except UseMovablesCheat, SaveWorld, QuitWorld,
ChangeAndReloadServerOptions, ReloadLuaFiles, BypassLuaChecksum, RolesWrite, ConnectWithDebug; `gm` and `observer`
have hand-picked lists (observer: god/invisible/noclip himself, CanSeePlayersStats, UseDebugContextMenu, ...).
Body-stat editing belongs to `Capability.CanModifyBodyStats` (admin and moderator by default); its vanilla tooltip says
"Use the Body section of General Debuggers in the Debug Menu panel."

## Debug menu and admin UI (Lua)

- `client/DebugUIs/DebugMenu/ISDebugMenu.lua`: `ISDebugMenu.OnOpenPanel` only opens with `getCore():getDebug()`
  (the `-debug` launch flag) or `ISDebugMenu.forceEnable`. So without `-debug` an admin never sees General Debuggers.
- Hidden Ctrl hotkeys on a `-debug` MP client (42.22, Java `NetworkPlayerAI.checkDebugInput`, every update while Ctrl
  is held, no role check on the client; nothing in the key bindings or Lua): Ctrl+A sends `animal.add` for an Angus
  bull in front of the player (a real server animal, age 0 = "juvenile"), Ctrl+D `setHealth(0)` (kills the local
  player), Ctrl+R repairs the current / near vehicle, Ctrl+S `resetState`, Ctrl+V `/addvehicle Base.SportsCar`,
  Ctrl+Z `/createhorde2` of one zombie in front. Ctrl+A is also the inventory's select-all
  (`ISInventoryPane` ~1986), so selecting all items spawns a bull (reported 2026-11-10). Lua cannot block it, and
  the Lua console needs `-debug` (Java `UIDebugConsole`), so admins keep the flag (a sidebar Debug button without
  it was built and dropped 2026-11-10 for that reason). The Java add-on's `NoDebugShortcuts` makes
  `checkDebugInput` return at once (moved from the user's pzopt fork, 2026-11-29).
- `client/DebugUIs/DebugMenu/General/ISStatsAndBody.lua` is the Body panel. It edits `getPlayer()` only, sliders
  write the local copy and then call `sendPlayerStat` / `sendPlayerNutrition`. Everything else it edits
  (HealthFromFoodTimer, TimeSinceLastSmoke, ColdDamageStage, OverallBodyHealth, ColdStrength, the Fitness perk level,
  the IsInfected / IsFakeInfected / IsOnFire / Ghost / GodMod / Invisible tick boxes) is local only and is reverted
  by the server's 1 s sync, or never reaches the server at all.
- `client/ISUI/AdminPanel/ISAdminPanelUI.lua`: the admin panel. Buttons are created in `create()` then sorted.
- `client/ISUI/PlayerStats/ISPlayerStatsUI.lua`: "Player Stats" window, `ISPlayerStatsUI:new(x, y, w, h, playerChecked, admin)`.
  Opened from the admin panel (self), from the scoreboard "Check Stats" (`ISMiniScoreboardUI`, needs CanSeePlayersStats,
  target from `getPlayerFromUsername`, nil if the client has never seen that player) and from the world context menu
  (`ISWorldObjectContextMenu.onCheckStats`). Edit buttons need `CanModifyPlayerStatsInThePlayerStatsUI`.
- Vanilla `server/ClientCommands.lua` `Commands.player.setWeight` sets another player's weight by online ID with **no
  access check at all** (any client can call it).
- A dedicated server can `require` a client file (`GameServer` adds `media/lua/client` to `LuaManager.paths`, loading
  it with `onlyChecksum`), but has no fonts (`TextManager.Init` only from the client window, `IngameState` or
  `ServerGUI`): `getTextManager():getFontHeight` throws, so most UI files error at their top-level `FONT_HGT_*` line.
- All of `media/lua/client` loads without `-debug`, including `DebugUIs/` (ISDebugUtils, ISDebugSubPanelBase,
  ISSliderPanel in `RadioCom/ISUIRadio/`), so debug UI building blocks can be reused in normal windows.
- `ISSliderPanel:setCurrentValue(v, ignoreOnChange)` rounds to the step, clamps, and fires `onValueChange(target, v, slider)`
  unless ignored; it does nothing while `slider.disabled`. It fires on every mouse move while dragging (`dragInside`).
  Vanilla's panel writes `slider.currentValue` directly in prerender to display without firing.
- `ISTickBox` callback: `method(target, index, selected, arg1, arg2, tickBox)`, called after `selected[index]` flips;
  clicks are ignored while `tickBox.enable` is false. Add it to its parent before `addOption`.
- `ISAdminPanelUI:create()` lays out every child it has at the end, sorted by title into two columns, then adds Close.
  A child added before calling the original `create` is laid out with the rest.
- `ISMiniScoreboardUI:doPlayerListContextMenu(player, x, y)` builds its menu from `ISContextMenu.get` and does not return it;
  `player` is a plain table with `username`.
- `ISPlayerStatsUI:render()` positions every button every frame (Manage Inventory at the bottom of the right column);
  `updateButtons()` is called from render.
- World map (42.21): the right-click admin menu (`ISWorldMap:onRightMouseUp` ~911: Teleport Here = `/teleportto`, grids,
  virtual animals) and the full option lists (`WorldMapOptions:createChildren/synchUI`, `ISMiniMapOptionsPanel:synchUI`)
  test `getAccessLevel() == "admin"`; `*_WorldMapAdmin.lua` swaps the global `getAccessLevel` for the duration of those
  calls. Which remote players the map draws is Java (`UIWorldMap` ~433: `CanSeeAll` with at least the target's number
  of capabilities sees everyone, else server option `MapRemotePlayerVisibility` with faction / safehouse / visibility).
- Admin Powers window (`ISAdminPowerUI`, 42.21): `addAdminPowerOptionsLeft/Right` add every `OptionList` entry
  of that `side` the role may use (`isDebugEnabled()` or `hasCapability`) through `addOptionLeft/Right`, which
  index `optionsLeft/Right` by tick box row; Save walks those rows, so which column an option sits in does not
  matter. Created once at `new` (centred 480 x 350), then `updateAdminPower` (every `OnOpenPanel`) refills both
  columns and grows the height downwards, which can push Save and Close off the screen
  (`*_AdminPowersLayout.lua` balances the columns and moves it back; a plain UI correction, so no sandbox option
  and no README / forum / mod.info line).
- User Panel (`ISUserPanelUI`, MP only, 42.21): Show connection / server info = `setShowConnectionInfo` /
  `setShowServerInfo`, static fields of `NetworkAIParams` (false at launch, never saved; `Init` resets them only
  with `-debug`). The corner (`WaterMarkUI:render`) draws, bottom up: version (`revButton`), the `x: .. , y: ..,
  z: .. ; WxH@fps` line (debug or server option `ShowCoordinates`), server time/ping, `"name" (ip:port)`, cheats
  (`*_UserPanel.lua` saves the choices and hides version / coordinates, outermost of the three render wrappers).
- Chat / Lua console start state (42.21): `ISChat.createChat` restores layout.ini (visibility included) and then
  forces `setVisible(true)`. The Lua console is Java `UIDebugConsole` (`UIManager.getDebugConsole()`, -debug only),
  rebuilt by `UIManager.init` each game start with debug option `UI.DebugConsole.StartVisible` (debug-options.ini);
  its key and close button only hide it. Every hide-all (Toggle UI, Esc menu, joypad setup) is
  `ISUIHandler.setVisibleAllUI`, which keeps what it hid in `ISUIHandler.visibleUI` until it shows them again
  (Java `UIManager.visibleAllUi` has no getter). `*_ClosedWindows.lua`.
- Health panel (`client/XpSystem/ISUI/ISHealthPanel.lua`, 42.21): `self.character` is the **patient**, `self.otherPlayer`
  the doctor (nil when looking at yourself). The Cheat submenu (~1830-1860) calls `ISHealthPanel.onCheat(bodyPart, action,
  patient, doctor)`; for another player `onCheatOtherPlayer` (~329) sends `player.onHealthCheat {id = patient}` from the
  doctor, the server (`ClientCommands.lua` ~474, `UseHealthCheat`) forwards it to the patient's client
  (`ISHealthPanel.onHealthCheat` server command, ~1964), which runs `onCheatCurrentPlayer` on `getPlayer()` and sends
  `player.onHealthCheatCurrentPlayer {id = own}` itself (~481, unchecked).
  Another player's health window streams their body through `doctor:startReceivingBodyDamageUpdates(patient)`
  (IsoPlayer ~6665: `resetBodyDamageRemote` + BodyDamageUpdatePacket START, reliability 2 unordered, LoginOnServer;
  stop = STOP). Server `BodyDamageSync.startSendingUpdates`: a new Updater (`bdSent = new BodyDamage(patient)`, diffs
  every 0.5 s into the client's `getBodyDamageRemote()`), or for an existing pair `bdSent.RestoreToFullHealth()`,
  which with parentChar = the patient runs `stats.resetStats()` on the **real** patient (every CharacterStat to default)
  and `setCorpseSicknessRate(0)`: a second Medical Check while the window is open wipes their moodles
  (`*_MedicalCheck.lua`). Java methods can be wrapped from Lua through `__classmetatables[Class.class].__index`. So the patient's own client must be online and
  do the last hop, and in that handler `player` and the target are always the same player when it comes from the UI
  (`healthFull` / `healthFullBody` / `fatique` read `player`). It ends with `syncBodyPart` of the clicked part only;
  `healthFullBody`'s other parts reach the owner with the next PlayerDamage (2 s).
  Another player's real body on a client: `doctor:startReceivingBodyDamageUpdates(patient)` (BodyDamageUpdatePacket,
  LoginOnServer only, no consent check) makes the server's `BodyDamageSync` stream deltas every 0.5 s into the
  client's `patient:getBodyDamageRemote()`; the client resolves the patient by PlayerID, so only for a player it has
  loaded. The Medical Check yes/no dialog is Lua only (`requestMedicalCheck` → `ReceiveMedicalCheckRequest`).
  `BodyPart.RestoreToFullHealth` (Full Health) also clears the bandage, poultices, splint and stitches; stitches never
  come out by themselves (stitchTime stops at 50) and `setStitched(false)` below 40 reopens the deep wound.
  `alcoholicBandage` has no getter. Context menu tooltips are placed by `ISToolTip:adjustPositionToAvoidOverlap`,
  right of the menu first (where the submenu opens); `*_MenuTooltips.lua` moves this mod's to the left, behind.

## The whole admin surface (inventory for the admin hotbar)

Where every admin tool lives, and how it runs, so a feature touching "all admin tools" starts here.

- **Admin Powers**: `ISAdminPowerUI.OptionList` (public registry, 24 entries: Invisible, GodMod, NoClip, FastMove,
  TimedActionInstant, UnlimitedCarry/Endurance/Ammo, KnowAllRecipes, Build/Farming/Fishing/Health/Mechanics/Moveable
  cheats, CanSeeAll, CanHearAll, ZombiesDontAttack, BrushTool, LootZed, LootLog, AnimalCheat, AnimalExtraValues,
  AlwaysDay). Each option: `id, text, tooltip, capability, getValue(self), setValue(self, v)` reading `self.player`.
  Save = `option.player = p; option:setValue(v)` for each, then `sendPlayerExtraInfo(p)`; gated by
  `role:hasAdminPower()` + the option's capability.
- **Admin panel windows**: `ISAdminPanelUI:onOptionMouseDown(button)` opens each by `button.internal` (CHECKSTATS,
  ADMINPOWER, ITEMLIST, SEEOPTIONS, NONPVPZONE, SEEFACTIONS, SEEROLES, SEEUSERS, SEESAFEHOUSES, SAFEZONE, SEETICKETS,
  MINISCOREBOARD, SANDBOX, CLIMATE, STATISTICS, PVPLOGTOOL, ZONE_EDITOR) and only calls `self:updateButtons()` on the
  panel afterwards, so it can be called with a stub `{ updateButtons = function() end }`. Capabilities: see its
  `updateButtons`. The sidebar Admin button shows for `role:hasAdminTool()`.
- **Tools menu** (`client/DebugUIs/AdminContextMenu.lua`, `OnFillWorldObjectContextMenu`, gate `isClient() and (isAdmin()
  or getAccessLevel() == "moderator")`, added with `addDebugOption("Tools")`): Teleport (`ISTeleportDebugUI`), Remove item
  tool, Spawn Vehicle (`ISSpawnVehicleUI`), Horde Manager (`ISSpawnHordeUI:new(0, 0, player, square)`), Trigger Thunder
  (`ISTriggerThunderUI`), Make noise (`addSound(player, x, y, z, radius, volume)`; a client's world sound is sent to the
  server by `WorldSoundManager`), Remove All Zombies, plus Vehicle and Door submenus for the clicked object.
- **Debug menu** (`client/DebugUIs/DebugContextMenu.lua`): built by **Java** (`ISWorldObjectContextMenuLogic` calls
  `DebugContextMenu.doDebugMenu`), shown in MP to any role with `UseDebugContextMenu` (no `-debug` needed). Main (teleport,
  remove item tool, spawn vehicle, horde manager, spawn points, player model / cursor show-hide), UIs (tile picker, filming
  tools...), Brush Tool, Ramps, Make Noise, Objects (door/window/fence/generator/campfire/mannequin/compost debug), DeadBody,
  Zombies (remove all, add zombie, select + per-zombie actions), Animals (remove all, cheat toggle, add enclosure, add
  animal by type/breed: `animal.add {type, breed, x, y, z, skeleton}`), Players (teleport players here =
  `teleportPlayers(player)`, TeleportUserAction needs TeleportPlayerToAnotherPlayer), Vehicles (add = `addVehicle`, remove =
  `removeVehicle(player, vehicle)`, remove all = `removeAllVehicles` → `/remove vehicles`), Randomized Road/Zone/Building
  stories (`sendDebugStory(square, 0|1, name)`, DebugStory packet needs CreateStory; zone stories refused next to a fence,
  `square:hasFenceInVicinity()`; building stories run client side only).
- `addVehicle(script, x, y, z)` on a client **ignores its arguments** and sends `/addvehicle <random script>`.
- `ISSelectCursor:new(character, ui, nil)` + `getCell():setDrag(cursor, playerNum)` picks a square; it calls
  `ui:onSquareSelected(square)` (method call on `ui`, the third argument is ignored) and is only valid while `ui.cursor ~= nil`.
  It is an `ISBuildingObject`, so `tryBuild` first **walks the player to the square** (`walkTo`) unless
  `cursor.skipWalk2 = true` or the build cheat is on; set `skipWalk2` for a pure picker. Its `create` removes the cursor
  before reporting the square (replace `create` on the instance to keep picking); Java calls the cursor's `deactivate`
  whenever `setDrag` removes or replaces it (Esc = `ToggleEscapeMenu`). **Nothing ends a pick cursor on right-click**: the
  right-click opens the world context menu (`ISObjectClickHandler.doRClick` on `OnObjectRightMouseButtonUp`), whose
  `createMenu` clears the cursor, so the menu opens too. `OnRightMouseDown` (not fired over UI) then `OnRightMouseUp` and
  `OnObjectRightMouseButtonUp` fire from one `UIManager.updateMouseButtons` call; the hotbar's pickers end on the
  down and wrap `doRClick` to eat that release's menu. Vanilla's Horde Manager
  (`ISSpawnHordeUI:onSelectNewSquare`) and Tile Picker do not, so picking a square there makes the character walk to it.
- Removing tiles (42.21): vanilla's Brush Tool right-click "Destroy tile" = `sledgeDestroy(obj)` on a client
  (`SledgehammerDestroyPacket`: UseDebugContextMenu, refused while server option AllowDestructionBySledgehammer is
  off, addressed by square + object index only). Server / SP: `square:transmitRemoveItemFromSquare(obj)` (server:
  `GameServer.RemoveItemFromMap` for every part of a multi-tile object; SP: `RemoveTileObject`; on a client it only
  removes locally). Attached sprites: `obj:RemoveAttachedAnim(i)` + `transmitUpdatedSpriteToClients()`
  (UpdateItemSprite carries the attached list); overlay: `setOverlaySprite(nil, true)`. Any `ISBuildingObject`
  cursor gets the Rotate key through its global `OnKeyPressed` → `getCell():getDrag(0):rotateKey(key)`; the
  Moveables pick-up cursor cycles `objectIndex` there. `*_RemoveTile.lua` + the hotbar's `painting.removeTile`.
- Brush Tool painting: `ISBrushToolTileCursor:new(sprite, northSprite, character)` + `setDrag` (what "Choose tile" does)
  never removes itself, so each click places again. In MP its `tryBuild` sends `sendAddObjectToMap(square, sprite)` =
  `AddObjectToMapPacket`, `requiredCapability = AddItem` (not the Brush Tool power); the server runs
  `CellLoader.DoTileObjectCreation` and relays it, clients get `OnTileObjectAdded`. `BrushToolChooseTileUI.OnKeyPressed`
  swaps any drag with `isTileCursor` for the next tile on '[' / ']' (keys 26/27). The hotbar's "Paint a tile" holds
  one (`Hotbar.holdCursor`: right-click / Esc / second click end it, no context menu).
- Every account, offline ones too (42.21, vanilla Users window): `requestUsers()` (`RequestNetworkUsersPacket`,
  `Capability.SeeNetworkUsers`, checked again on the server) → the server answers with the whitelist and userlog of
  its own database (`ServerWorldDatabase.getWhitelistUsers` + `getUserlogUsers`, the `db/<server>.db`, not the
  save's players.db) plus everyone online, and the client fires `OnNetworkUsersReceived`; then `getUsers()` (ArrayList
  of `NetworkUser`: `getUsername`, `getDisplayName`, `isOnline`, `getLastConnection`, `getRole`). Accounts outlive
  world wipes, so the list can hold people who never played the current save. Lua has no SQLite access.
- Online players for a picker: `scoreboardUpdate()` → `Events.OnScoreboardUpdate(usernames, displayNames, steamIDs)`
  (everyone online); `getOnlinePlayers()` on a client only holds the players it has loaded.
- Climate Control (`ISAdmPanelClimate`): `getClimateManager():getClimateFloat(i)` (0..12: desaturation, global light,
  night, precipitation, temperature, fog, wind, wind angle, clouds, ambient, view distance, daylight, humidity),
  `getClimateBool(0)` (snow), `getClimateColor(0)` (global light) each with `isEnableAdmin/setEnableAdmin`,
  `getAdminValue/setAdminValue` (colour: `setAdminValueExterior/Interior(r, g, b, a)`), then
  `transmitClientChangeAdminVars()`; `transmitRequestAdminVars()` refreshes the client's copy. Weather tab:
  `transmitTriggerStorm/Tropical/Blizzard(hours)`, `transmitGenerateWeather(strength, 0 warm | 1 cold)`,
  `transmitStopWeather()`. `isRaining()` exists.
- Server options: `ServerOptions.getInstance():getPublicOptions()` (names), `getOptionByName(n)` (ConfigOption;
  `instanceof(o, "BooleanConfigOption")`); the window sends `/changeoption Name "value"` then `/reloadoptions` and updates
  its local copy with `option:asConfigOption():setValueFromObject(v)`.

### Chat commands (`zombie/commands/serverCommands`, exact syntax and capability)

`/additem ["user"] "M.Type" [count]` AddItem · `/addkey "user" id ["name"]` AddItem · `/addvehicle Script [x,y,z | "user"]`
ManipulateVehicle (z must be 0) · `/addxp "user" Perk=n [-true|-false]` AddXP · `/alarm` (executor must be in a room)
MakeEventsAlarmGunshot · `/gunshot` (meta gunshot) MakeEventsAlarmGunshot · `/chopper [start|stop]` MakeEventsAlarmGunshot ·
`/lightning ["user"]` MakeEventsAlarmGunshot · `/thunder ["user"]` StartStopRain · `/startrain [0-100]`, `/stoprain`,
`/startstorm [hours]`, `/stopweather` StartStopRain · `/createhorde n ["user"]` and
`/createhorde2 -x -y -z -count -radius -outfit -crawler -isFallOnFront -isFakeDead -knockedDown -isInvulnerable -isSitting
-health -isRecordingAnims -heightOffset -isRagdolling -onFire` (count ≤ 500) CreateHorde ·
`/removezombies -x -y -z -radius [-reanimated]` or `-remove true` ManipulateZombie · `/remove animals|zombies|corpses|vehicles`
**AnimalCheats for every subsystem** · `/godmod(e) [-true|-false]`, `/godmodplayer "user" [-true|-false]`,
`/invisible`, `/invisibleplayer`, `/noclip "user" [-true|-false]` (others need ToggleNoclipEveryone) ·
`/teleport "user"` TeleportToPlayer · `/teleportplayer "a" "b"` TeleportPlayerToAnotherPlayer ·
`/teleportto ["user"] x,y,z` TeleportToCoordinates · `/kick "user" [-r "reason"]` KickUser ·
`/banuser "user" [-ip] [-r "reason"]`, `/voiceban "user" -true|-false` BanUnbanUser · `/servermsg "text"`
DisplayServerMessage · `/save` SaveWorld · `/changeoption`, `/reloadoptions` ChangeAndReloadServerOptions ·
`/checkModsNeedUpdate` ManipulateMods · `/setaccesslevel`, `/grantadmin`, `/removeadmin` ChangeAccessLevel ·
`/unbanuser "user"` BanUnbanUser · `/removeitem "M.Type" n` EditItem (the **executor's own** inventory, 0 = all) ·
`/removemapsymbolsforuser "user"` EditMapSymbols · `/releasesafehouse "title"`, `/addtosafehouse "title" "user"`,
`/kickfromsafehouse "title" "user"` CanSetupSafehouses (found by title) · `/setTimeSpeed n` (`/sts`) ConnectWithDebug.
Debug menu entries that only act on the client in MP: Set Alarm (`def:setAlarmed`), Randomized Building,
Spawn Survivor Horde, vehicle Jump / Landmine. Without the
`-true/-false` flag, the god mode / invisible / noclip commands flip the current state.

### Vanilla client-command handlers with **no permission check** (any client can call them)

`server/ClientCommands.lua`: `object.addFireOnSquare`, `object.addSmokeOnSquare`, `object.addExplosionOnSquare`
(the Brush Tool's fire control), `event.thunder` (Trigger Thunder window), `player.setWeight`, `object.addFluidDebug`,
`deadBody.addBody`, and most other `object.*`, `fireplace/bbq.setFuel`, `hutch.dirt/nestBoxDirt`, `animal.rename`.
Worst: `player.onHealthCheatCurrentPlayer` (~481) toggles bite/infection/fractures/burns on **any** player by
`args.id` (remote kill); `player.onVehicleSleep` / `onDropHeavyItem` act on any player by id;
`object.clearContainerExplore` re-rolls any container's loot; `object.setWaterAmount` (no max, no vanilla caller),
`addWaterContainer` / `removeFluidContainer`; `stove.setOvenParamsAndToggle` (any stove, any temperature);
`object.emptyTrash`; `map.setKnownInSquares` (no clamp, reveals the whole map). `server/Vehicles/VehicleCommands.lua`:
`fixPart`, `setContainerContentAmount`, `crash`, `setHSV/setSkinIndex`, door/window/tire/key/trailer commands all act on
any vehicle anywhere. `vehicle.remove` **is** guarded, in Java: `GameServer.receiveClientCommand` (~2379) only passes it
to Lua for `Core.debug`, `Capability.GeneralCheats` or `isDismantleAllowed()`; every other command is only logged.
Global object systems (farming, campfire, traps, feeding troughs) reach Lua through
`SGlobalObjectNetwork.receiveClientCommand` with no Java check: `farmingCommands` `cheat`/`kill`/`destroy`/`harvest`
from anywhere, campfire `setFuel`/`removeCampfire` (gives 3 stones every time), `camping_tent.removeTent`, traps
`remove`/`removeAnimal`/`addAnimalDebug`, trough `addFeed`/`addWater` (any amount). `forageServer.OnClientCommand`
calls any `forageServer` function a client names (`clearData` wipes the server's forage mod data).
`ISLogSystem.writeLog` writes any text to any server logger. Farming `water` (`farmingCommands.lua`) waters any
plant by coordinates with any `uses` (only `ISWaterPlantAction`'s client `update` sends it; not sent while `*_WaterPlant.lua` is on). Only their callers' UIs are gated. Candidates for a
hardening fix. Not fixable from Lua: `SyncItemFieldsPacket` (LoginOnServer only) trusts the client's condition, ammo,
name, pages, modData and clothing holes for any item whose container resolves.

What `new`'s arguments can be (`PZNetKahluaTableImpl.save/load`, 42.20): string, double, boolean, Lua table, InventoryItem
(sent as ContainerID + item ID, resolved in the server's copy of that container, nil if absent), IsoPlayer (PlayerID, so
**another player** works: `ISApplyBandage` otherPlayer), IsoObject, ItemContainer, BodyPart, VehiclePart, BaseVehicle,
IsoGridSquare, dead body, animal, recipes, FluidContainer, and a Java **`ArrayList` of one value type** (type of element 0;
elements that load as nil are left out, so a list of items arrives with the missing ones dropped). A client-side
`LuaTimedActionNew` only becomes a server action when the class has a `complete` method (else
`useCustomRemoteTimedActionSync`); every Request makes the server `ActionManager.stopPlayerActions` for that player first.
Server duration ms = the table's `getDuration()` (through `adjustMaxTime` on the server only) × 20.
Vanilla inventory → floor timing: Java `Transaction.getDuration` = max over the entries of `maxTime` × 20 ms, where
`maxTime` = 120 (50 from the main inventory to outside the character or from outside into it; bag capacity factor
`capacityWeight / maxWeight` >= 0.4 for packing) × min(actualWeight, 3), × 0.1 main inventory → floor, × 0.2 world
container → floor, × 0.5 Dexterous, × 2 All Thumbs or awkward gloves; no moodle/hand-pain `adjustMaxTime`. So a drop from
the main inventory takes 100 ms per weight unit, capped at 300 ms. Items <= 0.1 weight of one type batch 20 per
transaction (`checkQueueList`); a separate Java hack zeroes the time of up to 19 same-type light grabs from the floor
within 2 s. `ISDropWorldItemAction:getDuration` uses the same main-inventory → floor formula.
Vanilla Trade (`ISWorldObjectContextMenuLogic`, Java-built): offered for a clicked player who is not asleep, not an
animal, not invisible unless the role has `SeesInvisiblePlayers`; greyed out ("get closer") when `|dx| > 2 or |dy| > 2`;
named with `getDisguisedDisplayName()`. `ISTradingUI` shows "too far away" on the same 2-tile rule.
Builds in MP (42.21): `ISBuildAction:start` calls `createBuildAction` → Java `BuildAction` (not a Lua action).
`BuildActionPacket.parse` on the server rebuilds the building object with `<Type>.new(...)` from the client table's
`new` parameter names (every vanilla building object's `new` calls `ISBuildingObject.init`), then `ActionManager.start`
→ `Action.setTimeData` with `BuildAction.getDuration` = (200 - Woodwork × 5, graves 150; 1 with
`isTimedActionInstant`; then -50 for Handy) × 20 ms, with no Lua in between; `perform` fires
`OnProcessAction("build", player, {x, y, z, north, spriteName, item})`. Any negative `Action` duration means looped:
end = start + `AnimEventEmulator.getDurationMax()` (30 min), which is also the client's timeout for `isUsingTimeout`
actions. GameServer main loop order: packets (every ~5 ms), then on each update tick `IngameState.update` (OnTick)
and later `NetworkPlayerManager.update` (stat/trait syncs), so a server change made while handling a packet and
undone in the next OnTick is never synced. `CharacterTraits.set/add/remove` only flip the trait map.
Stuck at 100% (42.21): `NetTimedAction.parse` runs `PZNetKahluaTableImpl.load` on the arguments before the Lua
`new`; `loadComponent` / `loadResource` (entity net ID → `GameEntityManager.GetEntity`, null → NPE) and a vehicle
window part of a missing vehicle throw out of parse, `GameServer.mainLoopDealWithNetData` swallows it, and neither
Accept nor Reject is sent (`loadInventoryItem` returns nil instead). A Lua error in `new` is caught
(`KahluaThread.pcall` catches Throwable) → action nil → Reject, and `NetTimedActionPacket.processServer` writes the
right state (both 42.20 bugs, fixed). Client: `LuaTimedActionNew.start` sets waitForFinished, so only Done / Reject
end it; `hasStalled` needs a negative time; the client ActionManager drops entries after 30 min and `isDone` /
`isRejected` start with `!actions.isEmpty()`. Lua has `isActionDone` / `isActionRejected` / `getActionDuration(player,
id)` but cannot read a LuaTimedActionNew's `transactionId`. Server entity net IDs are re-keyed lazily
(`getEntityNetID` → `checkEntityIDChange` only when called), so an index shift on the square leaves
`GetEntity(newId)` null until something calls it (`*_EntityNetIDs.lua`, `*_StuckActions.lua`).
Server-side timed actions: `NetTimedAction` only calls `new`, `getDuration`, `adjustMaxTime`, `serverStart`,
`serverStop`, `animEvent`, `complete`, `isUsingTimeout` — never `isValid`, `update` or `perform`. A Lua error in
`complete()` makes `ActionManager` send Reject (the changes made before the error stay); so does `complete()`
returning false (`NetTimedAction.perform` = `protectedCallBoolean`), the clean way for a server re-check to refuse.
`ItemContainer.Remove(item)` / `contains(item)` look at that one container only (`containsRecursive` for the
tree), so `character:getInventory():Remove(item)` silently keeps an item that is in a bag. Client-only globals
called from a shared action's `complete`/`animEvent` error on a server (42.20's `ISWorldObjectContextMenu.checkWeapon`;
42.21 moved it to the shared `ItemUtils.checkWeapon`). The server's table is `Type.new(...)` called with the client
table's values of `new`'s **parameter names** (`NetTimedAction.set` reads the prototype's locvars), so anything the
client sets in `new` under another name or in `start()` (`ISRemoveBush.weapon`) is missing there; set it in `serverStart`
(`ISChopTreeAction.axe` does). So a wrapper of a timed action's `new` must name every vanilla parameter: with
`function(self, a, ...)` everything after `a` arrives nil on the server (GoMExtensionGunsOfTien's `SawnStock.lua`
broke every server handcraft that way, `setContainers(nil)` NPE in `ISHandcraftAction:serverStart`). Single player runs `start`, the real anim events and `complete` (Java
`LuaTimedActionNew.complete` when not a client), so overriding a shared action's `complete` on an MP client does
nothing; vanilla `ISForageAction:complete` grants forage items on the server (`forageServer.onPickup`, icons in
`forageServer.byId[user]` only). Anim events with no `m_EventName` (the RemoveBushAxe/Knife/LongBlade
xmls) never reach `animEvent`.
Server hand changes sync themselves: `setPrimaryHandItem`/`setSecondaryHandItem` set `handItemShouldSendToClients` and
`IsoGameCharacter.preupdate` sends `EquipPacket` to the owner, whose client sends it back for the server to relay to
everyone. A server action's `serverStop` runs only when the action is cancelled (client Reject, or `stopPlayerActions` on
disconnect: `ActionManager.remove` → `NetTimedAction.stop`), never after `complete`; `netAction:getProgress()` =
(now - start) / (end - start), not clamped (above 1 once past the end). On a client `InventoryItem:UseAndSync()` is
`Use(false, false, GameServer.server)`, i.e. a plain local `Use` with no sync; `SyncItemFieldsPacket` carries the whole
FluidContainer, so a client-side `adjustAmount` + `syncItemFields` sets the server's fluid amount.
Actions whose client `update` does the work (`ISWaterPlantAction`: per-use `water` command + can use) and whose server
`complete` does it again from `new`'s full arguments double it in MP (`*_WaterPlant.lua`).
`sendServerCommand(p, 'ui', 'dirtyUI')` (ItemUtils, ISBuildUtil, ISMultiStageBuild, GraveHelper) never
matches the client's `Commands.ui.DirtyUI` (exact-name lookup); `*_RemoveBush.lua` answers it.
`ISAddFuel:getDuration` (42.21) = 70 + the whole can × 50 while `complete` pours only `min(can, maxFuel - fuel)`;
`*_GeneratorFuel.lua` times it from what fits.
`ISRemoveBurntVehicle:new` (42.22, 800 - 20 x Welding ticks) sets `stopOnWalk` / `stopOnRun` false, and Java reads
both only in the `LuaTimedActionNew` constructor (`ISBaseTimedAction:create`, client / SP), so walking away never
cancelled it. `ISWashVehicle` (looped -1, ends when the side is clean or the water is out; `isValid` = still in that
side's area) has them off too. `*_VehicleWorkCancel.lua` sets both true in `create` for the two. Other vanilla vehicle
actions with them off are done from a seat or are short; installs, uninstalls and engine repair stop on walk. `IsoGenerator.getGeneratorItemType` = generator-tagged item by sprite,
else `Base.Generator`, so `ISTakeGenerator` always has an item type in 42.21.
`ISRemoveBush:complete` (42.21) removes `canBeCut` objects in a forward loop: removal is immediate
(`transmitRemoveItemFromSquare`), so it skips the next object and `get(i)` throws past the end unless the bush was last
(`*_RemoveBushSquare.lua`). Kahlua accepts `i = i - 1` on a for variable (no effect); Lua 5.4+ refuses to compile it.
Put-backs (`ISCraftingUI.ReturnItemToContainer`, `setAllowMissingItems(true)`) after eating/crafting from a bag: with
the item gone, SP `update` still `forceStop`s (src lacks it) and MP gets a Reject → `forceStop`; `ISBaseTimedAction.stop`
= `resetQueue`, so the whole queue goes (`*_ReturnTransfer.lua`). `ISTimedActionQueue:onCompleted` also resets the
queue when the next action's `isValidStart` fails (eating: Stuffed moodle level >= 3).
The crafting window's `startHandcraft` returns while `logic:isCraftActionInProgress()` (true from a craft's start,
`startCraftAction`, to `stopCraftAction`, which fires `onStopCraft` → the panel's `logic:refresh()`): clicks after the
first craft starts are dropped (`*_CraftQueue.lua` keeps and replays them).
`ISPickAxeGroundCoverItem` (rocks, ore, boulders, stumps) keeps its tool in `self.pickAxe` but `complete` wears
`self.pickaxe` (never set, 42.21 ~146); `*_PickAxeWear.lua` does the wear under the same `RemoveBushToolWear` option.
`ISAddTakeDispenserBottle:isValid` (42.21 ~6) compares with an undefined global `bottle` (always true) and `complete`
re-checks nothing, so a second queued take/put duplicates the bottle and the dispenser object; the bottle put on is
removed with `getInventory():Remove` (main inventory only) (`*_WaterDispenser.lua`). Fixed by vanilla in 42.21, no
longer needs a mod: the composter's "Get compost" submenu (moved to `ISWorldObjectContextMenu.handleCompost` ~355,
where its predicates are in scope). Known and left: `ISColorPicker` / `ISColorPickerHSB:picked` pass a nil global
`mouseUp` (~151 / ~275), but every callback ignores it except `ISModalEditRole:onPickedTagColor` (`== false`, set while
hovering), so nothing changes; `ISHealthPanel` cheats on another player are not misdirected (see Health panel).
`server/*_ItemEdit.lua` requires a client-folder file that cannot load on a dedicated server (no fonts); the setter
whitelist then falls back to any `set*` method, still behind the Edit Item capability.

### Single player vs a server (what breaks, what to call instead)

- A single player character's role is `Roles.getDefaultForNewUser()` (`IsoPlayer.role` default): **no admin
  capability**, so `hasCapability`, `hasAdminTool`, `hasAdminPower` are all false. Vanilla gates its single player admin
  tools on `isDebugEnabled()` instead (Admin Powers, DebugContextMenu, Player Stats edit buttons); the admin panel's
  buttons all follow the role, so it closes itself in single player.
- `getAccessLevel()` reads `GameClient.connection` → **NullPointerException in single player**. `isAdmin()` is safe
  (false). `getPlayerFromUsername` only searches a server's players; single player names are forename+surname
  (`IsoPlayer.updateUsername`), search `getSpecificPlayer(0..getNumActivePlayers()-1)`. `getOnlinePlayers()` is empty.
- Chat commands (`SendCommandToServer`), `sendPlayerExtraInfo`, `sendDebugStory`, `scoreboardUpdate`,
  `teleportPlayers` are network only. `transmitClimatePacket` (every `transmit*` of ClimateManager) does nothing outside
  a client or server; `transmitServer*` (start/stop rain, storm, stop weather, lightning) only work on the server.
- `sendClientCommand` in single player reaches the server Lua (`ClientCommands.lua`, `VehicleCommands.lua` load with
  `if isClient() then return end`), but handlers that check `player:getRole():hasCapability(...)` refuse (the role).
  `checkPermissions(player, cap)` (vehicle commands) returns true outside a server. Unchecked handlers (fire, smoke,
  explosion) work.
- Single player equivalents: `player:teleportTo(x, y, z)`; `instanceItem(type)` + `getInventory():AddItem` (Item List);
  `addZombiesInOutfit(x, y, z, 1, outfit, femaleChance, crawler, fallOnFront, fakeDead, knockedDown, invulnerable,
  sitting, health, recordingAnims, heightOffset, ragdoll, onFire)` (Horde Manager); `addVehicle(script, x, y, z)` uses
  its coordinates (empty script = random); `getClimateManager():triggerCustomWeatherStage(WeatherPeriod.STAGE_STORM |
  STAGE_TROPICAL_STORM | STAGE_BLIZZARD, hours)`, `triggerCustomWeather(strength, warmFront)`, `stopWeatherAndThunder()`,
  rain = precipitation float 3 `setAdminValue` + `setEnableAdmin` (what /startrain does); `getThunderStorm():
  triggerThunderEvent(x, y, strike, light, rumble)` runs locally outside a server; `getAmbientStreamManager():doGunEvent()`,
  `:doAlarm(roomDef)` + `buildingDef:setAlarmed(true)` (/alarm); `testHelicopter()` / `endHelicopter()` (both modes).
- Vanilla functions that already branch on `isClient()`, safe to call in both: `DebugContextMenu.AddAnimal`,
  `OnGetBuildingKey(nil, playerNum)`, `doRandomizedVehicleStory(square, rvs)`, `doRandomizedZoneStory(square, rzs)`,
  `onAddEnclosure(player)`, `onTeleportValid`, `removeAllVehicles(player)`, `removeVehicle(player, vehicle)`,
  `AdminContextMenu.onHordeManager/onSpawnVehicle/onTeleportUI`. Single player only: `DebugContextMenu.OnRemoveAllZombies()`,
  `OnRemoveAllAnimals()`.

### UI building blocks learned for the hotbar

- `ISEquippedItem:initialise()` stacks sidebar buttons at `prev:getBottom() + 15`, sized to the sidebar texture
  (read `adminBtn:getWidth()`); `adminBtn`/`warManagerBtn` exist only when `isClient()`. `prerender()` re-places
  `warManagerBtn` under `adminBtn` every frame; `shrinkWrap()` sizes the panel to its ISButtons.
  The buttons exist only for player 0's sidebar; the gap is a file-local `UI_BORDER_SPACING` (10) + 5. Icons are
  `media/ui/Sidebar/<w>/<Name>_Off|On_<w>.png`, w = 48/64/80/96/128 from `getOptionSidebarSize()` (6 = font size - 1),
  height w * 0.75; changing the option rebuilds the sidebar (`checkSidebarSizeOption` → `launchEquippedItem`), so
  wrappers of `initialise` run again. Hover tooltips (`addMouseOverToolTipItem`) read the element's live bounds. To put
  a button in the middle of the stack, wrap `initialise` and move every child at or below the anchor's bottom down
  (TienLastSeenWhere does it under Inventory). Tutorial mode hides most buttons in `prerender`.
- More sidebar internals (TienCustomizableLeftSidebar relies on them): the Furniture and Map hover popups are top-level
  panels placed only at creation (`10 + btn:getX/Y()` = the sidebar's absolute position + the button's) and shown while
  the button `isMouseOver()`; `movableTooltip` (child, at the Furniture button's y) and `radialIcon` (safety countdown,
  at the safety button's y) are separate children; vanilla's safety background and countdown text are drawn in
  `prerender` at the safety button's position. Every frame `prerender` sets the visibility of Admin (role), Safety
  (server option `SafetySystem`, which leaves a gap when off), War (`getWarNearest()`) and Furniture, and the War button's
  y. `shrinkWrap` counts invisible buttons too. `checkToolTip` compares the absolute mouse position with the buttons'
  relative bounds (off by the sidebar's 10 px offset) and ignores visibility. The Building button sits at x = 5. Button
  `onclick`s are bound at creation to the then `ISEquippedItem.onOptionMouseDown`, so wrapping it after the sidebar
  exists changes nothing for its buttons.
- Java UI dispatch (`zombie/ui/UIElement`): `render` = Lua `prerender`, children, Lua `render`, so positions set in a
  `prerender` apply the same frame; a child lying entirely above or below its parent is not drawn unless the parent has
  `renderClippedChildren`. `isMouseOver()` only tests bounds, not visibility. Right-click goes to the children first
  (topmost first), then to the parent's Lua `onRightMouseUp`; a Lua handler returning nil counts as consumed, and
  `ISUIElement` defines an empty one, so every Lua panel swallows right-clicks unless it returns false.
- `ISButton` draws everything in its own `prerender`/`render`; a subclass can replace both (call `self:updateTooltip()`).
  `onRightMouseUp(x, y)` is not handled by ISButton, so a subclass can take it.
- `ISScrollingListBox:prerender` calls `doDrawItem(y, item, alt)` for **every** row every frame (skip off-screen rows:
  visible while `y + h >= -getYScroll()` and `y <= -getYScroll() + height`); `onMouseDown(x, y)` gets `y` in content
  coordinates, so `rowAt(x, y)` works directly.
- `PZAPI.ModOptions:create(id, name)` / `addKeyBind(id, name, key, tooltip)` / `getOption(id):getValue()`. Saved values are
  only read back by `PZAPI.ModOptions:load()`, which vanilla calls when it builds the options screen — call it at
  `OnGameStart` to have saved key binds in game. (The in-game options screen is built by vanilla's own `OnGameStart`
  handler `LoadMainScreenPanelIngame` → `MainOptions:create` → `addModOptionsPanel` → `load()`, so values read later
  than that, e.g. when a context menu opens, are the saved ones without calling it.) A mod key bind **drops Shift/Ctrl/Alt**: the options screen records
  and shows them (`MainOptions.keyPressHandler` sets `keyCode, shift, ctrl, alt` on `option.element`), but
  `getValue()` is the bare key and ModOptions.ini saves only it; the screen copies `option.shift/ctrl` (not `alt`)
  back into its entry. Vanilla's own rule is `Core.invalidBindingShiftCtrl` (raw keys 42/54 Shift, 29/157 Ctrl,
  56/184 Alt). So mod keys belong in the **vanilla key bindings** instead: append `{ value = "[Section]" }` and
  `{ value = "Name", key = 0 }` to the global `keyBinding` table (shared/keyBinding.lua) at load;
  `MainOptions.loadKeys` (run when the options screen is built) calls `getCore():addKeyBinding(name, key, altKey,
  shift, ctrl, alt)` and restores/saves them in `keysB42.ini`; test with `getCore():isKey(name, key)`. Labels:
  `UI_optionscreen_binding_<name>` (section: name without brackets) in `Translate/EN/UI.json`; no tooltips. The label
  column is sized by the widest internal name, so keep names short. `MainOptions.keys` holds each bind's
  `key/shift/ctrl/alt`; `MainOptions.saveKeys` writes from the screen's `MainOptions.keyText` and clears Core's keys
  (follow it with `loadKeys`). The admin hotbar's keys are there ("ZF Admin Hotbar ...").
  keysB42.ini is rewritten from scratch with only the binds known right now (`saveKeys` on Apply, `create` after a
  key version upgrade, pzopt's copy of it), so vanilla drops the keys of mods that are not loaded; `*_KeepModOptions.lua`
  wraps the global `getFileWriter` for that file and appends the old lines nobody wrote.
  A name declared twice in `keyBinding` (42.21; Plysken Attachments Reborn re-adds vanilla's Hotbar 6-8 under
  `[PARKeys]`) gets two rows: `loadKeys` reads the file into the last row only (`knownKeys`), `keyPressHandler` edits
  the last, `ISSetKeybindDialog:onClear` the first, so the first row is stuck at its default; Core keeps one binding
  per name (`keyMaps`, last `addKeyBinding` wins). That mod's `ISHotbar:getSlotForKey` compares `getKey` (ignores
  modifiers); vanilla's uses `isKey` for 1-8. `*_HotbarKeys.lua` dedupes before `loadKeys` and re-does it with `isKey`.
- Textures: `tryGetTexture(name)` = `getSharedTexture` (loose files and pack entries) then `media/textures/`, nil if
  missing. Map symbols (`MapSymbolDefinitions.getInstance():getSymbolCount()/getSymbolByIndex(i)`, `getId()`,
  `getTexturePath()`, 91 in 42.20) are white, so they tint. Item icons: script item `getIcon()` (or
  `getIconsForTexture():get(0)`) as `Item_<icon>`; `ISUIElement:drawScriptItemIcon(scriptItem, x, y, a, w, h)`.
  Traits/professions: `CharacterTraitDefinition.getTraits()` / `CharacterProfessionDefinition.getProfessions()` →
  `getTexture()`. Tiles: `getWorld():getAllTilesName()` → `"<set>_<n>"`, n < 256. Lua cannot list folders.
- `getText(key, arg)` formats a Lua number as a Java Double ("1.0"); pass `string.format("%d", n)`.
- Stacking under the item tooltip (`ISToolTipInv:render`, 42.21): vanilla measures the ObjectTooltip (`DoTooltip`
  with `setMeasureOnly`), then `self:setHeight(th)`, `drawRect`, `drawRectBorder`, `DoTooltip` again. Mods add rows
  either by swapping the panel's `setHeight` / `drawRectBorder` for one render (Dynamic Backpack Upgrades: the first
  `setHeight` call is taken for vanilla's, so another mod calling `self:setHeight` earlier in the chain breaks it) or,
  like Plysken Attachments Reborn (`zPAR_Tooltip.lua`), by drawing a box of their own **before** calling the rest, at
  `self.tooltip:getHeight()`, which is the previous frame's ObjectTooltip height. Rows added to the panel do not move
  that, so the two overlap; setting `self.tooltip:setHeight(self.height)` after the whole chain makes the next
  frame's box start under them (`*_TooltipStacking.lua`; Tien's Bag Upgrades draws its rows after the chain and does
  the same, which works in either load order).
- Item tooltips (`ObjectTooltip.Layout` / `LayoutItem`) keep every row's text in public fields: Lua can add rows, never
  read or remove them. Size extra tooltip lines from the tooltip itself (42.21 `ObjectTooltip.checkFont`, static):
  `tooltip:getFont()` (tooltip font option), `tooltip:getLineSpacing()` = that font's line height (scaled by the
  `fontSize` option, 1x-4x), padding = `MeasureStringX(font, "0")` left/right, half that top/bottom. Fixed pixel
  heights break past 1x: Plysken's attachment slot box did (`*_TooltipStacking.lua` redraws it). `getNumClassFields` / `getClassField` / `getClassFieldVal` throw "Not in debug" without `-debug`
  (`LuaManager.validateReflectionAccess`). `item:DoTooltipEmbedded(tooltip, layout, 0)` fills a layout without drawing
  it; the caller renders it at the y worked out again by hand (`*_GoMTooltips.lua`). Guns of Marz's Information block
  (`MarzWeapons/CustomItemTooltips.lua`) is a second layout of plain labels from `tooltipsPergun[fullType]` (Guns of
  Tien adds to that table) appended after `item:DoTooltip` at `tooltip:getHeight() - padBottom`, one label per line,
  so a long line widens the whole tooltip; its render also installs, lazily on its first such item, the same block on
  the crafting slot tooltip `ISToolTipItemSlot` (flag `ISToolTipItemSlot._TooltipHooked`). `*_GoMTooltips.lua` (2026-10-19)
  draws every item with such lines itself, wraps each line to the width the game's rows gave the tooltip (taken in
  the measure-only pass), and installs the slot hook in GoM's place. A gun's ammo row (`HandWeapon.DoTooltip`)
  is shown only while `getMaxAmmo() > 0` and is labelled with `getMagazineType()`'s display name, cached per item in a private
  `bulletName`. Gunworks' insert (its `ISInsertMagazine:loadAmmo`, on the server) sets the gun's MagazineType/MaxAmmo and saves
  `modData.MagazineType`, and its `complete` attaches the magazine as a `Clip` (or `Magazine`) weapon part;
  `SyncHandWeaponFieldsPacket` carries the parts and modData but neither of those, so the client keeps the previous pair
  until `Magazine.RestoreMagazineType` (game start, OnCreatePlayer, OnEquipPrimary/Secondary), and the cached name can
  stay wrong after that. Stacked packs (Gunworks `WeaponSystems/Utils/StackedMagazines`, 2026-11-22; GoM registers
  the 2x30 jungle STANAG and MP5 packs, each side an item with MaxAmmo 60): the insert seats one side (gun MagazineType
  = that side's item, MaxAmmo = `GetSideCapacity` = 60 / 2), keeps the other side in the gun's modData `GW_Stacked`
  `{ group, side, rounds, lists }` and attaches the seated side's item as the part; a reload flips sides
  (`ISStackedMagazine`). Its `GetGunState` / `GetReserveRounds` test `Sides[gun:getMagazineType()]`, stale on a
  client, so `*_GoMTooltips.lua` reads `GW_Stacked` itself (line "30 / 30 (+30)"). Gunworks'
  `client/WeaponSystems/CanShootMessage.lua` appends `IGUI_ChamberOpen` (modData `gunworksBoltOpen`) from a
  `HandWeapon.DoTooltip` metatable wrapper called with the tooltip alone; `DoTooltipEmbedded` never reaches it, so
  `*_GoMTooltips.lua` adds the row to guns it redraws (2026-11-23).
- Item bytes (`InventoryItem.save` / `HandWeapon.save`, used for saves and every network copy) carry `currentAmmoCount`
  but not `ammoType`, `maxAmmo` or `magazineType`, and `SyncItemFieldsPacket` carries only the count: a rebuilt item has
  its script values again, and a client/server difference in them never heals. Gunworks uses a magazine's `ammoType` as
  the round type picked for it (`Ammo.MagazineAmmoProfileSetter`, mirrored by its `magazineAmmoProfile` command) and a
  gun's `magazineType` as the last magazine inserted. Vanilla's radial "Load Bullets into Spare Magazine"
  (`CLoadBulletsInMagazine`, local to `ISFirearmRadialMenu.lua`) only looks for magazines of the gun's one
  `getMagazineType()` and rounds of the magazine's one `getAmmoType()`, so with Gunworks profiles and ammo families it
  is often missing or loads the magazine's default round.
- Radial menus (`ISRadialMenu`): each slice is `{ text, texture, command = { fn, arg1..arg6 } }` in `menu.slices`;
  there is no remove, so rebuild with `clear()` + `addSlice`. Java `RadialMenu.render` draws nothing with 0 slices and
  sizes slices by `360 / max(count, 2)`. `ISFirearmRadialMenu:fillMenu` adds `addSlice(nil, nil, nil)` for every
  command that offered nothing (fixed spots); every vanilla caller runs `display()` right after, which is where
  `*_FirearmRadialBlanks.lua` drops them (after other mods' `fillMenu` wrappers). `ISBackButtonWheel` uses blanks on
  purpose for its joypad layout.
- `UIManager.AddUI` / `RemoveElement` only queue; `UIManager.getUI()` (top-level Java elements, `ui:getTable()` →
  the Lua table) changes at the next `UIManager.update`. Base `close()` of ISPanel / ISPanelJoypad /
  ISCollapsableWindow only hides; vanilla reopens windows with `instance:close()` or `closeModal()`. Every forage,
  stash and world item icon is an `ISBaseIcon` (ISPanel) in the UIManager, appearing as the player moves.
- A top-level `ISToolTip` a window makes should get it as owner (`setOwner`): `ISToolTip:prerender` removes a tooltip
  whose owner is no longer `isReallyVisible()` (hidden, or for a top-level element gone from `UIManager.getUI()`).
  `ISRolesList` and `ISAdminPowerUI` do; the admin Server Options window (`ISServerOptions`) does not and has no
  `onMouseMoveOutside`, so its option tooltip outlived the window and followed the mouse (`*_ServerOptionsTooltip.lua`).
- Foraging debug (`ISSearchManager.createDebugContextMenu`): `ISSearchManager.getManager(player)`,
  `getAndActivateZoneAtXY(x, y)` (nil outside a forage zone), `createSpecificIcon(square, fullType, zoneData, nil, nil, n)`,
  `createAllIconsOnSquare(square, catName|nil)`, `refreshZoneIcons(square)`, `moveAllZoneIconsToSquare(square)`, all
  local only; overlays `ISSearchManager.showDebug` / `showDebugLocations` (drawn only with showDebug, in search mode).
  `forageSystem.itemDefs` is keyed by full type, `catDefs` by name (`IGUI_SearchMode_Categories_<name>`).
- `media/ui/circle.png` is a white disc, handy for tinted status dots. `media/ui` holds ~1540 loose PNGs (moodles in
  32/48/64/80/96/128 folders, sidebar icons in 48/64/80/96/128 with `_<size>` suffixes, emotes, speed controls,
  `LootableMaps/map_*.png` = the map symbols). The sidebar Admin icon is grey (Off) / reddish (On), so it tints.
  `Moodles/<size>/_Moodles_BGsolid.png` is a white shaded disc (the game tints it good / bad), `_Moodles_BGoutline.png`
  a dark disc with a white ring; moodle glyphs (`Status_Thirst`, `Mood_Pained`...) are full colour on transparent.
  `Sidebar/<w>/HandMain_Off` / `HandSecondary_Off` are plain dark discs, no hand drawn.
- Item icon names differ from item names (`Base.Pistol` → `Item_HandGun3`, `Base.NoiseTrap` → `Item_NoiseMaker`), and some
  items have no `Icon` in their script at all (`Base.Key1`, `Base.Screwdriver`, `Base.Hammer`), so resolve through the
  script item, never by guessing `Item_<name>`. Item icons for poster art live in `media/texturepacks/UI2.pack` (B42
  icons, e.g. `Item_Whiskey`) and `UI.pack` (older ones only there: `Item_BaseballBat`, `Item_PillsPainkiller`); both
  use the same entry format (TienInspectWeapon / TienActionableHotbar `scripts/make_art.py` read them).
- The vanilla equipment hotbar (`client/Hotbar/ISHotbar.lua`, 42.20): slot click (`onMouseUp`) and number key
  (`onKeyPressed`, ignored while the action queue is busy, attacking, paused or on a joypad) both call
  `ISHotbar:activateSlot(slotIndex)` (~548): `canBeActivated` non-HandWeapons toggle, else `equipItem` (~575): unequip
  if held, else `ISEquipWeaponAction(both_hands = isTwoHandWeapon(), primary = both_hands or IsWeapon())` (a bat always
  goes two-handed, a non-weapon to the off hand). Right-click on a filled slot (`doMenu` ~82) =
  `ISInventoryPaneContextMenu.createMenu(playerNum, true, {item}, x, y)` + an Attach submenu. Only items whose script
  `AttachmentType` is a key of a slot's `attachments` (`ISHotbarAttachDefinition`) can be slotted: 353 vanilla items,
  ~320 of them weapons (no drinks or pills). Plysken Attachments Reborn replaces `activateSlot` outright (equips only
  HandWeapon / InventoryContainer / Radio, wears clothing) and adds ~110 attachable items. TienActionableHotbar wraps
  `activateSlot` at `OnGameStart` to run a context menu option instead.
  `ISHotbar:onMouseUp` (~631) uses the slot under a release without asking where the press went, so a release
  reaching it after a context menu over it closed between press and release uses a slot (what closes the menu
  was not traced: Java dispatch and vanilla Lua look clean); `*_HotbarStrayClicks.lua` needs the press too.
  Look and placement (42.21): an ISPanelJoypad (background 0.5 black, `borderColor` 0.8 grey a 0.8), 60 px slots,
  `margins` = `slotPad` = 10, height 82; `render` draws each slot's border, its number top left, a 0.2 white tint on
  hover (red while dragging an item that cannot go there), the slot name in a dark box **above** the bar (outside its
  bounds), `item:getTexture()` at its own size, `media/ui/icon.png` bottom right when equipped, an empty slot's
  provider texture at 0.25; `update` shows an `ISToolTipInv` for the hovered item. `update` calls
  `setSizeAndPosition()` **every update** (centred at the bottom of the player's screen), so moving it means wrapping
  that. `getSlotIndexAt` maps any point inside the bar, margins included, to the nearest slot (never -1 inside).
  The whole geometry is the instance fields `slotWidth` / `slotHeight` (60), `slotPad` / `margins` (10), read by
  `render`, `getSlotIndexAt` and `setSizeAndPosition`, but the height is set only in `new`, and item icons are drawn
  at native size at `slotX + w / 2` (centred only by chance at 60 px), so scaling it means setting the fields, the
  height, and redrawing icons scaled (TienCustomizableHotbar; Item Condition Overlay 3641048285 has its own scale). It
  has no `onMouseDown`; ISPanelJoypad's does nothing while `moveWithMouse` is off. TienCustomizableHotbar makes it
  draggable.
  Slot order (42.21): `availableSlot[i]` (attachment points, `slotType`) is saved in player modData `hotbar` (slot
  types in order; `savePosition` + `transmitModData`, read back by `loadPosition`). Each attached item keeps its index
  (`setAttachedSlot`) beside `attachedSlotType` and `attachedToModel` (the model location), all saved in the item bytes;
  `reloadIcons` rebuilds `attachedItems` from the main inventory by that index. `SyncItemFieldsPacket` carries all
  three both ways (`syncItemFields(chr, item)`), which is how `ISAttachItemHotbar:perform` (client) tells the server.
  `refresh` pairs `attachedItems[i]` with `availableSlot[i]` and re-attaches with that slot's definition, so an index
  that disagrees with the saved order (Reorder The Hotbar after a reconnect) drops or misplaces items.
  `ISAttachItemHotbar` keeps the index taken when it was queued. `render` hard-codes x from `margins`.
  TienCustomizableHotbar reorders it and adds side columns by shifting vanilla's draw calls (see its CLAUDE.md).
- Taking items out and putting them back (42.21, traced for TienCustomizableHotbar): `transferIfNeeded(player, item)`
  queues the bag → main inventory transfer when `luautils.haveToBeTransfered`; `ISEquipWeaponAction:new(chr, item,
  maxTime, primary, twoHands)` requires the item in the **main** inventory (`isValid` = `getItemWithID`), and its
  `complete` decides what leaves the hands (primary clears a both-hands secondary, a handgun clears a secondary
  HandWeapon...); `ISUnequipAction:new(chr, item, maxTime, reason)` (vanilla hotbar 20, context menu `unequipItem` 50,
  which also puts out lit candles / lanterns); `onWearItems({item}, playerNum)` transfers then `ISWearClothing`.
  Put-back = `ISCraftingUI.ReturnItemToContainer` (skipped for Disorganized): main inventory → container transfer with
  `setAllowMissingItems(true)`. The client `ISInventoryTransferAction` does not unequip a held item itself. A client
  timed action class without `complete` stays client-only in MP (a 1-tick one is a clean "then do this" step in a queue).
- Inventory drag and drop (42.21): `ISInventoryPane:onMouseDown` on an item sets `ISMouseDrag.dragging` (list of items /
  stack groups, flatten with `ISInventoryPane.getActualItems`) and `draggingFocus = pane` at once, before any move. The
  element under the mouse gets `onMouseUp` first; a drop target (vanilla hotbar, container buttons) acts and ends the
  drag with `draggingFocus:onMouseUp(0, 0)` + both fields nil. Otherwise the pane's `update` (after mouse handling) clears
  it on release and drops the items on the floor only when released over no UI element.
- Context menu internals (`ISUI/ISContextMenu.lua`): an option is a pooled table `{ name, target, onSelect,
  param1..param10, subOption, notAvailable, isDisabled, checkMark, iconTexture, itemForTexture, toolTip }` (pool reused
  with `table.wipe`, so copy what you keep); a click runs `ISContextMenu.globalPlayerContext = player`, `closeAll()`,
  then `onSelect(target, param1..param10)` (~70). Submenus are numbered instances of the player's root menu
  (`getNew` → `instanceMap`, `addSubMenu` stores the number in `option.subOption`, `menu:getSubMenu(n)`). The tick of
  `setOptionChecked` is drawn where the option's icon goes. Building a menu and calling `closeAll()` in the same frame
  should never show it (UI draws later in the frame; not yet confirmed in game), so an item's menu can be built just to
  read or run its options; `createMenu` returns early (nil)
  while paused or in the tutorial, and returns nil with the menu hidden when no item applies.

### What costs time with many items (42.21, traced 2026-10-13)

- Inventory windows: `ISInventoryPage.OnContainerUpdate` only sets `ISInventoryPage.renderDirty`; Java's
  `setInvPageDirty` does the same through `IsoPlayer`; `ISInventoryPage:prerender` (~688) then runs `dirtyUI` =
  `refreshBackpacks` on both pages of every local player (buttons, the floor container rebuilt with `AddItem` per
  world item of the 3x3, `refreshContainer`, `updateItemCount`) and sets `ISHandCraftPanel.drawDirty` /
  `ISBuildPanel.drawDirty`. Java fires OnContainerUpdate for world items added / removed (MP packets, any square
  loaded), doors, windows, curtains, trees, vehicle parts, food freshness (`Food.updateAge` ~773), drying, item field
  syncs; MP `ISInventoryTransferAction` perform after every batch. The loot page's `update` (~501) runs
  `refreshBackpacks` on every direction or square change. `renderdetails` runs `refreshContainer` whenever the
  container's `isDrawDirty()` (any add / remove). `refreshContainer` = `getName(player)` (+ hidden, herbalist,
  weight) per item, sort, `table.insert(items, 1, dummy)` per stack. `renderdetails` (prerender and render) calls
  `updateAge` on every item of a collapsed **food** stack every frame (~2567). `Food.updateAge` (~742, any side) runs
  `getCell():getProcessItems().contains(this)` (a linear scan of every item the cell is heating, cooling or drying)
  whenever the food's heat differs from its outermost container's temperature and under 20 game minutes have passed
  since `lastAged`, so a mod that sets food heat (a cooler's chill) pays that scan on every call; it fires
  `OnContainerUpdate` only when the food turns stale or rotten. Stack rows show `v.count`, not `#v.items`.
  Expanded stacks draw at most `MAX_ITEMS_IN_STACK_TO_RENDER` (50) rows.
- Right-click (`ISInventoryPaneContextMenu.createMenu`): a collapsed stack arrives as `{ group }` and the big test loop
  sees one item; per-item work is in `getActualItems` (about six flattenings), `doPlace3DItemOption`
  (`getWorldStaticItem` creates empty modData; with a script world model it is never nil), `canUnpack` (two
  `contains` per item; line 739's `#moveItems and` is always true), `doReloadMenuForBullets` (the whole inventory,
  `getItems()` twice per item), the inline eat / pills loops, joypad `canMoveTo` / `hasRoomForAny`.
  `ISContextMenu:addOption` calls `setWidth(calcWidth())` and `calcWidth` measures every option: K options =
  K^2/2 `MeasureStringX` (Consolidate lists every partly used drainable of the type: seconds for 1000).
  `CraftRecipeManager.getUniqueRecipeItems` + `addNewCraftingDynamicalContextMenu` (a `HandcraftLogic` per craftable
  recipe) scale with every nearby item.
- Crafting window: `HandcraftLogic.rebuildCachedRecipeInfo` = every handcraft recipe (~670) x `canPerform` over every
  item of `getContainers` (accepted types x items, recipe `OnTest` and an `ISTimedActionQueue` walk per match), on
  every `setContainers` that sees a different item set, `setRecipes`, and each craft's `onStopCraft`
  (`updateContainers`, `sortRecipeList`, `refresh`). `ISHandCraftPanel:update` refreshes on `drawDirty` after a
  frame counter (1 or 10 updates); `updateContainers` also feeds two tooltip logics this window never shows
  (`recipesPanel.noTooltip`); `ISCraftInventoryPanel:populate` runs twice per change; `FindCraftSurface` (~35
  squares) and `ISCraftRecipePanel:updateTitleWidget` (layout, plus an O(items) recipe-at-hand scan) every update.
  Panels bind `onStopCraft` at `new` (`logic:addEventListener`). `ISHandcraftAction:stop` calls onCancel and
  onComplete after `resetQueue`. `HandcraftLogic` shadows the base class's `cachedRecipeInfos` fields, so every
  rebuild appends ~670 entries to a base list that is never cleared (Java leak; the Java part's `HandcraftRecipeCacheLeak` clears it). Never refresh the window logic
  while `isCraftActionInProgress()`; the action uses its own logic. `ISBuildPanel:update` runs `updateContainers`
  the same frame on `drawDirty` or a square change. `*_InventoryPerformance.lua`, `*_CraftingPerformance.lua`.

- Floor highlights (42.22, traced 2026-11-28): hovering or selecting a loot stack highlights each of its world items
  every frame (`ISInventoryPane:updateWorldObjectHighlight` clears and re-sets them); `FBORenderObjectHighlight.render`
  then runs `renderObject` per highlighted object, which walks the square's objects from that object's index to the end
  (`isRenderedEveryFrame` + two set lookups each, redrawing the later ones on top), so n highlighted items on one tile
  cost ~n^2 / 2 a frame (a few thousand: ~20 fps). `*_FloorHighlight.lua` highlights each stack's top 8 per square.
- Profiled 2026-11-28 (pzopt `luaProfile`, the user's MP save with thousands of items): Better Containers' Smart Deposit
  (13-22 s frames, dragged x nearby items per plan, run every drag frame: `*_BetterContainersDeposit.lua`), Better
  Walkie Talkies' per-tick main inventory walk (12%, `*_WalkieTalkieScan.lua`), TienCustomizableHotbar's per-slot
  inventory walk every 250 ms (13%, fixed there: `Mod.ResolveAll`), this mod's `clearGhostsOf` (per item walks).

### UI API cheat sheet (vanilla signatures, 42.20)

- Any `addChild` instantiates the child (and the parent) if needed; `getChildren()` is a table keyed by id; a child's
  class name is `child.Type` (from `derive`). `ISLabel:new(x, y, height, text, r, g, b, a, font, bLeft)`.
- `ISComboBox:new(x, y, w, h, target, onChange)` (onChange may be nil), `addOptionWithData(text, data)`,
  `getOptionData(i)`, `selected` (index), `selectData(data)`, `setEditable(true)` for a typed filter.
- `ISTextEntryBox:new(text, x, y, w, h)` → `initialise()`, `instantiate()` before `setOnlyNumbers`,
  `setPlaceholderText`, `setClearButton(true)`; `getText()` / `getInternalText()`; change callback
  `entry.onTextChangeFunction(entry.target, entry)`.
- `ISTickBox:new(x, y, w, h, name, target, method)` (method may be nil); `selected[i]`.
- `ISScrollingListBox`: `addItem(text, item)`, `clear()`, `items[i].item`, `selected`, `itemheight`, `font`,
  `setOnMouseDownFunction(target, fn)` / `setOnMouseDoubleClick(target, fn)` → `fn(target, items[selected].item)`;
  replace `doDrawItem(y, item, alt)` (called as `list:doDrawItem`) and return the next y.
- Grab menus (42.21): loot windows `ISInventoryPaneContextMenu.doGrabMenu(context, items, player)` (~4206, called at
  ~626) adds Grab one / half / all to the root menu when a stack has >= 2 items (`#k.items > 2`, first is a dummy);
  handlers take `(items, player)` and flatten with `ISInventoryPane.getActualItems`, `onGrabItems` walks once and queues
  one transfer per item (corpses → `ISGrabCorpseItem`). Search mode icons: `ISBaseIcon:doGrabSubMenu(context,
  plInvOption, inventory)` (Foraging/ISBaseIcon.lua ~68) builds a submenu from `itemObjTable` (keyed by item, `pairs`)
  and calls `self:onClickContext(0, 0, contextMenu, inventory, items)`; only `ISWorldItemIcon` (`doPickup`) takes the
  item list. `context:insertOptionAfter(name, text, target, fn, ...)` inserts next to an option by its text
  (appends if not found). `*_GrabAmount.lua` adds "Grab amount..." to both.
- Resizable column headers: `ISResizableButton` (file `ISUI/ISResizeableButton.lua`, note the spelling) drags its right
  edge, or its left edge with `resizeLeft = true` (vanilla inventory: Type header right, Category header left), clamps
  to `minimumWidth` / `maximumWidth` and calls `onresize = { fn, target, arg }`. Its `new` writes `minimumWidth` (and
  `resizing`) on the **class**, so set `minimumWidth` on the instance after `new`. It grabs only the 4 px inside its own
  resizing edge and adds up each move's `dx` (no anchor), so an `onresize` that recomputes widths from a layout which
  differs from the header's width by even 1 px creeps a pixel per move event; TienLastSeenWhere replaced it with an
  absolute drag (grab offset + mouse position, either side of the line). `ISButton:setVisible(true)` re-reads
  `mouseOver`, so calling it every frame undoes a `mouseOver = false` set to hide the hover highlight. Window geometry that survives
  restarts: `ISLayoutManager.RegisterWindow(name, Class, window)` (restores at once from `layout.ini`, per screen
  resolution) calls `Class.RestoreLayout(window, name, layout)` / `SaveLayout` (on `OnPostSave`); `DefaultSaveWindow`
  / `DefaultRestoreWindow` handle x, y, size and **visibility** (`layout.visible == "true"` shows the window), extra
  string keys can be added to `layout`. Setting a mod option from Lua: `PZAPI.ModOptions:getOptions(id):getOption(o)`
  `:setValue(v)` (combo: 1-based index, also updates its options-screen element), then `PZAPI.ModOptions:save()`
  rewrites ModOptions.ini from every mod's in-memory values.
- `ISTextEntryBox:onCommandEntered()` is called by Java on Enter (`UITextBox2.onKeyEnter` → `onCommandEntered` →
  `UIManager.tableget(table, "onCommandEntered")`, single-line boxes only; multi-line ones insert a newline). `ISTextBox`
  does not wire it, so Enter does nothing in vanilla text dialogs unless an instance field `entry.onCommandEntered` is
  set. Closing the dialog from it is safe in game: the only default bind on Enter, `ALT_TOGGLE_CHAT`, is defined in
  `KeybindId` and keyBinding.lua but read by nothing (chat opens on `TOGGLE_CHAT` = T).
- `ISModalDialog:new(x, y, w, h, text, yesno, target, onclick)` → `onclick(target, button)`, `button.internal == "YES"`.
- `ISTextBox:new(x, y, w, h, title, default, target, onclick)` → `onclick(target, button)`, `button.internal == "OK"`,
  text in `button.parent.entry:getText()`; `setOnlyNumbers(true)` after `initialise()`.
- `ISColorPicker:new(x, y)`, `pickedTarget`, `setInitialColor(ColorInfo.new(r, g, b, 1))`,
  `setPickedFunc(fn)` → `fn(pickedTarget, { r, g, b }, mouseUp)`; it removes itself once picked.
- `ISContextMenu.get(playerNum, x, y)`; `addOption(text, target, fn, args...)` → `fn(target, args...)`;
  `ISContextMenu:getNew(parent)` + `addSubMenu(option, sub)`; find a vanilla submenu with
  `getOptionFromName(name)` + `getSubMenu(option.subOption)`; `option.notAvailable = true` greys it; tooltip:
  `option.toolTip = ISWorldObjectContextMenu.addToolTip()` then set `.description`; `setOptionChecked(option, bool)`.
  To add to a menu a vanilla function builds without returning it, wrap `ISContextMenu.get` for the duration of the call
  (nested wrappers from several files work).
- `ISButton:new(x, y, w, h, title, target, onclick)` → `onclick(target, button)`; `tooltip` string (with `\n`);
  `setImage`, `textureColor = { r, g, b, a }`, `enableAcceptColor/enableCancelColor`, `setEnable`.
- Feedback over a player's head: `HaloTextHelper.addText(player, text)` / `addBadText`.
- World markers (`zombie/iso/WorldMarkers.java`, `getWorldMarkers()`, client only, each returns an object with `:remove()`;
  textures in `media/textures/highlights/`): `addDirectionArrow(chr, x, y, z, texName|nil, r, g, b, a)` (Horde Manager /
  Tile Picker `addMarker`) is a **screen-space** marker, not drawn on the ground: target on screen (< 300 tiles) =
  `dir_arrow_down` hovering over the square (`dir_arrow_stairs_up` when the target is on a higher floor; for a lower floor
  the code picks `texStairsUp` again, a vanilla typo, so `dir_arrow_stairs_down` never shows), off screen = `texName`
  (default `dir_arrow_up`, 48x48) rotated toward it where the line from screen centre crosses the inner screen border.
  `addPlayerHomingPoint(chr, x, y, r, g, b, a)` (search mode icons, tutorial) = `arrow_triangle` (32x32) near the player,
  turning (lerped) to point at the target. `addGridSquareMarker(square, r, g, b, doAlpha, radius)` = `circle_center` +
  `circle_only_highlight` ellipse on the floor (+ `setScaleCircleTexture`); the 10-argument form takes the two texture
  names first. A grid square marker is a floor sprite (`IsoSpriteInstance.render` in `IsoCell` ~1059, before shadows and
  characters), drawn only while its z equals the player's; its texture is fixed at creation
  (`media/textures/highlights/<name>.png`, width scaled to 64 × tileScale per tile size unit, so mods can add their own
  there) and `setPos(x, y, z)` takes **ints** (snaps per tile).
- Drawing on the floor from Lua: **not possible with the B42 renderer.** Only the legacy `IsoCell` render path (~1086)
  fires `Events.OnPostFloorLayerDraw(z)` (and OnPostFloorSquareDraw / OnPostTileDraw / OnPostWallSquareDraw /
  OnPostCharactersSquareDraw); the default 42.x renderer, `zombie/iso/fboRenderChunk/FBORenderCell`, fires no Lua
  event of those (confirmed in game: an arrow drawn from OnPostFloorLayerDraw never showed); its only Lua event is
  `RenderOpaqueObjectsInWorld(playerIndex, x, y, z, square)` (`renderOpaqueObjectsEvent`, skipped while a mouse
  player's `UIManager.getPickedTile()` is nil), where `Render3DItem` draws 3D items (ISPlace3DItemCursor, Gunworks'
  and `*_Throwables.lua`'s flying items). FBORenderCell does render
  `WorldMarkers` grid square markers. So a mod draws world-anchored things in the UI pass: `Events.OnPreUIDraw`
  (UIManager, before the UI, after the world) with `isoToScreenX/Y(playerNum, x, y, z)` (forage icons use it) and
  `getRenderer():renderPoly(tex, x1, y1, ..., y4, r, g, b, a)` (screen coordinates; textured, u0/v0 at vertex 1, then
  TL, TR, BR, BL), drawn over characters and walls. `getRenderer()` = `SpriteRenderer` (exposed); `IsoUtils` and
  `IsoCamera` are exposed too. To mark an object instead: `obj:setHighlighted(playerNum, true, false)` (third arg
  renderOnce) + `obj:setHighlightColor(playerNum, r, g, b, a)` tints its sprite (world items too, `IsoWorldInventoryObject`);
  vanilla's loot window turns highlights off when the mouse leaves a container button, so re-apply every frame to keep
  one. The loot and inventory pages highlight the parent of their shown container themselves
  (`ISInventoryPage:updateContainerHighlight`: `setHighlighted` + `getCore():getObjectHighlitedColor()`, outline too when
  the container-outline option is on; parent = `page:getContainerParent(c)`: the IsoObject, or a bag's world item) and
  outline a hovered button's container; a mod writing another colour on the same object every frame makes it flicker,
  so step aside while it is shown. `ISInventoryPage.OnObjectHighlighted(playerNum, object, true|false)` registers an
  object in `ObjectsHighlightedElsewhere`, which the page then never un-highlights. Characters also have `setOutlineHighlight(playerNum, b)` / `setOutlineHighlightCol(playerNum, r, g, b, a)`.
- Stairs (IsoGridSquare ~2532-2677, ~10232): a staircase is three squares on the **lower** z, typed `IsoObjectType`
  stairsBN/MN/TN (north-facing: T at the smallest y, B at T.y + 2, climbed towards -y) or stairsBW/MW/TW (T at the smallest
  x, climbed towards -x); the top leads onto z + 1 at the square beyond T. `square:getStairs()` (the type, or MAX),
  `HasStairs()`, `HasStairsNorth/West()`, `HasStairTop()`, `HasStairsBelow()`, `getStairsDirection()` (N, W or nil),
  `isSameStaircase(x, y, z)`. Sheet ropes: field `haveSheetRope`, `getSheetRope()`. Bottom = `HasStairs() and not
  HasElevatedFloor()` (elevated = M and T squares).
- Step checks between neighbouring squares (42.21, IsoGridSquare ~667-1000, `isEdgeElementTo` ~3624): orthogonal
  neighbours only (a diagonal pair is always false), and symmetric (both squares' facing edges are tested). `isWallTo` =
  `collideN` / `collideW` edge that is not a window; `isWindowTo` = `windowN` / `windowW`; `isDoorTo` = an `IsoDoor` or door
  `IsoThumpable` on that edge, **open or closed**; `isSomethingTo` = wall or window or door, so it calls every doorway
  blocked (no furniture). `isBlockedTo` = wall, blocked window, blocked door or stair side. A wall on a square's own
  north / west edge is `square:has(IsoFlagType.collideN / collideW)`; a south / east wall belongs to the next square.
  Whether a closed door also sets `collide*` was not traced (TienLastSeenWhere's route search uses `isWallTo and not
  isDoorTo`, which is right either way).
- `ISUIElement:drawTextureAllPoint(tex, tlx, tly, trx, try, brx, bry, blx, bly, r, g, b, a)` goes straight to
  `SpriteRenderer` (`UIElement.DrawTexture`, 4-point overload): **absolute screen coordinates**, no element offset, no
  scroll (add `getAbsoluteX/Y()` and, in a list, `getYScroll()`). Textured `renderPoly` / this map u0,v0 to vertex 1, then
  TL, TR, BR, BL.
- Item tags (42.20): script `Item:getTags()` is a `Set<ItemTag>` (iterate with `:iterator()`); `tostring(tag)` = its
  ResourceLocation, e.g. `"base:saw"`.
- `PZAPI.ModOptions` also has `addColorPicker(id, name, r, g, b, a, tooltip)` (`getValue()` = `{ r, g, b, a }`),
  `addSlider(id, name, min, max, step, value, tooltip)`, `addTextEntry`, `addMultipleTickBox`, `addButton`. A combo's
  `addItem(textKey, selected)` translates the key itself; `getValue()` = 1-based index.
  `MainOptions:addModOptionsPanel` (42.21) also runs `getText` on every page/option **name and tooltip**, so pass
  translation keys, not `getText(key)`: `getText` of a string that is not a key and contains `%` (e.g. the translated
  "Arrow size (%)") goes to `Translator.reportMissingArgumentsFromPastAbuse`, whose log line is built with
  `String.format` → `UnknownFormatConversionException: Conversion = ')'` at MainOptions.lua:3025, and the whole Mods
  options page fails to build (at the main menu and again on every Lua reload).
- Enum sandbox option value labels: `Sandbox_<valueTranslation or translation>_option<n>` (`SandboxOptions` ~1650).
- `getFileWriter(name, create, append)` creates missing folders (`mkdirs`) and only accepts .ini/.cfg/.txt/.log/.json;
  `..` is refused (`hasRelativePath`); both read and write under `<cachedir>/Lua`. On a dedicated server that is the
  server's cache folder.
- Death events: `OnCharacterDeath(character)` fires everywhere `IsoGameCharacter.OnDeath` runs, server included;
  `OnPlayerDeath(player)` only for a **local** player on a client / single player (`IsoPlayer.OnDeath`, `!GameServer.server`).
- `square:getLightLevel(playerNum)` (forage uses it, vanilla reading checks compare with 0.43). `ISGrabItemAction:new(player,
  worldItem, ISWorldObjectContextMenu.grabItemTime(player, worldItem))` picks a floor item up;
  `ISInventoryTransferUtil.newInventoryTransferAction(player, item, src, dest)` for containers. `ISBaseTimedAction` has no
  generic `setOnComplete` (only some subclasses); poll `ISTimedActionQueue.isPlayerDoingAction(player)` instead.

### Loot window: what the player is shown (42.20, `ISInventoryPage` / `ISInventoryPane`)

- No vanilla event says "player N is looking at container C". The loot page (`not page.onCharacter`) is open when
  `page:isReallyVisible() and not page.isCollapsed` (vanilla's open/close sound test, `updateContainerOpenCloseSounds`
  ~1072); the shown container is `page.inventoryPane.inventory`, `page.player` the player number. Expanding a collapsed
  page refreshes nothing, so poll (wrapping `ISInventoryPage.update` works). `isExplored()` is not "seen":
  `refreshBackpacks` calls `checkExplored` on every container in reach, even while collapsed.
- `refreshBackpacks` (~1537): player page = main inventory + equipped bags + keyrings; in a vehicle every part with
  `getItemContainer()` and `canAccessContainer`; on foot the 3x3 squares that `canReachTo` and the safehouse allow: floor
  items into the fake `GetFloorContainer(playerNum)` (bags on the floor get their own button), corpses from
  `getStaticMovingObjects()` (an **animal** corpse `break`s the loop, skipping the rest of that square's static objects),
  every `getContainerByIndex(i)` of every object, then an adjacent vehicle's parts, then the Floor button.
  `OnRefreshInventoryWindowContainers(page, "begin" | "beforeFloor" | "buttonsAdded" | "end")` fires during it,
  for **both** pages (`page.onCharacter` is true for the inventory page). Putting a piece of clothing on or taking it
  off marks the pages dirty many times over, so the inventory page rebuilds again and again; a handler that walks
  every `page.backpacks[i].inventory` recursively reaches a nested bag once per button that leads to it (the main
  inventory, the bag holding it, and its own button when a nested-containers mod adds one, e.g. ExtraSauce Quality of
  Life), times two pages. Tien's Coolers froze for 3-5 s per change of clothes that way (fixed in its 1.5.4 by
  skipping `onCharacter` pages and a same-game-time guard).
- A bag inside a container gets no button and is never shown in line; its contents are visible only once it is on the
  floor, in a vehicle seat or trunk, or equipped. `ISInventoryPane.refreshContainer` lists `inventory:getItems()` only
  (not recursive); it reruns when `inventory:isDrawDirty()`, so MP contents arriving after
  `requestServerItemsForContainer` show up later.
- `ISObjectClickHandler.doClick` (container branch ~281) only drives **player 0**'s loot window
  (`getPlayerLoot(0):setNewContainer(c)`, then un-collapse: `isCollapsed = false`, `clearMaxDrawHeight()`,
  `collapseCounter = -30`). `ISOpenContainerTimedAction` is no longer queued by vanilla. Select a container in the window
  with `page:setForceSelectedContainer(c, ms)` + `page:selectButtonForContainer(c)`.
- Locks (42.21): an `IsoThumpable` stores only `lockedByPadlock` + `keyId` and `lockedByCode` (the code), **no owner**
  (`ISPadlockAction` sets the flag and key ID, hands out the keys, writes no modData). `isLockedToCharacter(chr)` =
  code > 0 (everyone, until the lock is removed by entering it), or padlock without a key of that ID; false on a
  **client** for a role with `CanOpenLockedDoors` (not on the server). A locked crate keeps its loot button (lock icon,
  no click) and `checkExplored` runs on it, so its contents are on the client; `update` (~511), `selectContainer` and
  `selectButtonForContainer` keep the pane off it, but `setForceSelectedContainer` does not check (one frame until
  `update`). Neither `ISInventoryTransferAction` nor `TransactionManager` checks locks: a transfer queued from Lua
  empties a locked crate.
- Every other UI that lists nearby items (handcraft, build, recipe tooltips, health, radials) takes
  `ISInventoryPaneContextMenu.getContainers(character)` = every loot button's container (except locked thumpables).
- Container locator helpers: `container:getContainingItem()` (a bag; `bag:getWorldItem()` when on the floor),
  `getVehiclePart()`, `getParent()` (IsoObject / IsoDeadBody), `isInCharacterInventory(player)`, `getSourceGrid()`.
- Directions: `IsoDirections` N = (0, -1), i.e. world -y (drawn up-right on screen, up on the world map); E = +x.
  `IsoDirections.fromAngle(dx, dy)` (8-way, `atan2(dy, dx)`) / `cardinalFromAngle(dx, dy)` (4-way), `dx()`/`dy()`,
  `toString()` = "N", "NE"... Vanilla shows them untranslated (`ISAnimalTracksUI` prints `getDir():toString()`); no
  direction-name strings exist in Translate/EN. A world offset (dx, dy) appears on screen along (dx - dy, (dx + dy) / 2).
- Containers are filled on first view: `ISInventoryPage` (~1108, `checkExplored` ~1511), `ISObjectClickHandler` (~309) and
  `ISOpenContainerTimedAction` call `ItemPicker.fillContainer` (SP) or `container:requestServerItemsForContainer()` (MP)
  when `not container:isExplored()`, then `setExplored(true)`. `RequestItemsForContainerPacket.processServer` has no
  distance check (any unexplored container), and `IsoObject.save` writes its containers' items into the chunk data
  clients get, so a client already holds every explored container's contents in its loaded chunks. The loot window's Floor is a per-player
  `ItemContainer.new("floor")` rebuilt in `refreshBackpacks` (~1637) from `getWorldObjects()` of the 3x3 squares around
  the player that `canReachTo` and `SafeHouse.isSafehouseAllowLoot` allow; a floor bag adds its own container button.
  Square visibility: `square:isCanSee(playerNum)`, `isCouldSee(playerNum)`, `isSeen(playerNum)` read the per-player
  lighting flags `bCanSee` / `bCouldSee` / `bSeen` (IsoGridSquare ~9156-9356; vanilla click handlers gate on `isSeen(0)`,
  cursors on `isCouldSee`). `bSeen` = the player has ever seen the square: an unseen square gets dark multiplier 0
  (`CalcVisibility` ~8990), so unvisited interiors are drawn dark. With the native lighting the Java bit is sent to
  native in `LightingJNI.updateChunk` (`visionMatrix` bit 27 + player, only for chunks with `lightCheck`) and read
  back on every lighting update. It is saved in the chunk data (`IsoGridSquare.save/load` ~2976 / ~3362, one bit per
  player index) **only in single player**: a server writes 0, a client ignores it, so in MP every chunk loads with
  nothing seen. Lua: `square:setIsSeen(playerNum, true)` then `chunk:checkLightingLater_OnePlayer_AllLevels(playerNum)`
  (`*_SeenRooms.lua`). `RoomDef.explored` (set on a client by `checkRoomSeen` when a square of the room is seen within
  10 tiles, 50 in the same building) is saved only in map_meta.bin, which clients never load; on a client it only
  drives the "SeeUnexploredRoom" music cue and `OnSeeNewRoom`, while zombies, loot and stories use the server's.
  `getClientUsername()` is the account name from the connection on (before the player exists).
- Drag and drop inside a panel: on `onMouseDown` remember the mouse, in `onMouseMove` and `onMouseMoveOutside` (both
  keep arriving while the button is pressed) start the drag past a few pixels with `self:setCapture(true)`, finish in
  `onMouseUp` / `onMouseUpOutside` (release the capture, reset `pressed` so ISButton does not also click). A ghost that
  follows the mouse is a top-level panel with `setAlwaysOnTop(true)` and `setWantMouseEvents(false)`, moved in its own
  `prerender`. The admin hotbar's slot reordering is the worked example.

### Data lists available to Lua

- Items: `getScriptManager():getAllItems()` (Item List skips `getObsolete()` and `isHidden()`), `getItem(fullType)`,
  `getDisplayName()`, `getFullName()`; `instanceItem("Module.Type")`.
- Vehicles: `getScriptManager():getAllVehicleScripts()`, `getVehicle(fullName)`, display name
  `getText("IGUI_VehicleName" .. script:getName())`; `player:getVehicle()`, `player:getNearVehicle()`,
  `vehicle:isHotwired()`, `isAlarmed()`, `getId()`; vehicle client commands take `{ vehicle = id, ... }`
  (`cheatHotwire {hotwired, broken}`, `setAlarmed {alarmed}`, `repair`, `getKey`).
- Zombie outfits: `getAllOutfits(false)` (male) / `getAllOutfits(true)` (female), ArrayLists with `contains`.
- Animals: `getAllAnimalsDefinitions()` → `getAnimalType()`, `getGroup()`, `getBreeds()` (`getName()`),
  `canBeSkeleton()`; `AnimalDefinitions.getDef(type):getBreedByName(name)`; names `IGUI_AnimalType_<type>`,
  `IGUI_Breed_<breed>`.
- Perks: `for i = 1, Perks.getMaxIndex() do local perk = PerkFactory.getPerk(Perks.fromIndex(i - 1))`, skip
  `perk:getParent() == Perks.None`; id for `/addxp` = `tostring(perk:getType())`; back with `Perks.FromString(id)`.
- Stories: `getWorld():getRandomizedVehicleStoryList()` / `getRandomizedZoneList()` → `getName()`.
- Players: `getNumActivePlayers()` + `getSpecificPlayer(i)` (local); `player:teleportTo(x, y, z)`.

## Features built on these findings

- `*_BodyStats.lua` (shared/server/client): admin body stats editor. Server applies every change
  (`BodyStats.apply`) and replies with a full snapshot; the window polls every second, batches slider changes every
  200 ms, numbers each change (session + seq per field, stale ones dropped server side) and shows the dragged value
  until acked. Gate: `Capability.CanModifyBodyStats` + target role position <= admin's.
  Body part conditions (option `BodyStatsEditor`, hotbar `players.bodyPart`) are extra fields keyed
  `Part:<BodyPartType>:<condition>` resolved by `BodyStats.getField` but not in `getFields()`, set like vanilla's
  `onHealthCheatCurrentPlayer` (which has no access check) then `syncBodyPart`; value `flip` for another player's
  part, whose body this client cannot read.
- `*_AdminHotbar*.lua` (client only): admin hotbar. Core (bar, slots, settings dialog, pickers, persistence per
  server in `Zomboid/Lua/ZomboidFixesB42_AdminHotbar_<ip>_<port>.ini`, sidebar button, ModOptions keys), Actions (the
  catalog, one `Hotbar.registerAction` per admin tool), Capture ("Add to Hotbar" in vanilla windows), Icons (icon refs
  `sym:` / `item:` / `tex:`, picker; the media/ui path list is generated from the install). A slot = action + settings;
  toggles read their state back from the game every 200 ms; `window = true` slots open the vanilla window.
  Actions marked `opensWindow` (plus openUI and the windows category) remember the UIs that appear within 1.5 s
  and a second click closes them. `slot.steps` = extra `{ action, settings, window }` run after the slot's own
  (`Hotbar.partsOf`): all resolved first (asked player / square / vehicle shared), one confirm, then each step after its own `delay` (ms, default 300, 0 = same frame, `Hotbar.stepDelay`); the slot's `syncMode` ("On click", `Hotbar.syncModeOf`) sets how toggles turn: `flip` (saved explicitly; nil on load = older slot, becomes `update` if a step follows) flips every toggle from its own state; `update` flips part 1 and each step with `follow` (`same`/`opposite`, nil = independent) takes the state part 1 asked for at click time (`runParts` passes it on; own flip when part 1 is no toggle or its state is unknown); `only` does not run part 1 and turns the followers to its current state (independent and non-toggle steps skipped, nothing when the state is unknown); new steps default to `follow = same`;
  saved as `steps.#n.*` on the slot line. `slot.repeatMode` (`click` / `hold`, `repeatMs` >= 100, `repeatTimes` 0 = no
  limit): the first run resolves and confirms as usual (answers memoised), each later run re-resolves synchronously
  with them from `onRepeatTick` (at most one run a frame, a stall's backlog dropped); `hold`
  starts on `SlotButton:onMouseDown` / `OnKeyStartPressed` and polls `isMouseButtonDown(0)` / `isKeyDown(key)`, and
  falls back to `click` when the first run had to ask or confirm; a slot that picks a square or vehicle on the map
  (`Hotbar.picksSquare`) is never offered `hold` and runs a saved one as `click`. Keep-picking slots ignore it. Focus (`Bar:updateFocus`): many vanilla windows never `bringToTop` on a
  click (ISInventoryPage), so on each press the bar brings itself, or the window it covers that was clicked, to the front. The walk stops at the first element that consumes mouse events (a context menu over the bar), else the bar came above the menu between press and release and the release clicked a slot instead of the option.
  Single player: only with `-debug` (`isDebugEnabled()`), every capability assumed, each action has vanilla's single
  player branch, server-only actions greyed out; the sidebar button goes under the lowest button (no Admin button),
  slots saved to `ZomboidFixesB42_AdminHotbar_SinglePlayer.ini`.
- `*_FastForward*.lua` + `*_Transfer.lua`: multiplayer fast forward. A speed button or key is a vote; the server runs
  the slowest speed voted once every living player votes (`setMultiplier`), retimes running actions, fires the missing
  anim events, pays the missing cooking and times transfer batches. Auto fast forward (a right-clicked, yellow button)
  votes after `AutoFastForwardDelay` seconds busy, at once and mid-action, shaped by two string options of action
  `Type` names: `AutoFastForwardIgnoredActions` (never busy, never an action finishing; `Fishing` = `FishingState`) and
  `AutoFastForwardFinishFirstActions` (vote only as one starts, `AUTO_START_MS`, else after it). A listed transfer
  votes as a batch opens instead (`castAutoVoteForBatch`, asked by the `createItemTransaction` wrapper), and that batch
  waits (`zfixDeferred`, `maxTime` still -1) until the server's broadcast lists the vote (`autoVoteSettled`, at most
  `AUTO_HOLD_MS`), then opens at the new speed; while it waits, only movement keys or a moving vehicle count as moving.
  Corpse transfers (never timed) wait for the whole transfer. Manual votes stay immediate (see the paramount rule in
  "Time speed and timed actions in multiplayer"). The server's zombie stop (`ZomboidFixesB42.isZombieNear`, any living
  player: clears every vote) needs a clear line (`player:CanSee(zombie)` = `LosUtil.lineClear`, fine on a server)
  within 4 tiles, or a zombie targeting the player, and skips dragged corpses; until 2026-12-03 distance alone counted,
  so a zombie unseen behind a base wall kept fast forward from starting, with no message. Vanilla's own stop
  (`IsoPlayer.updateLOS` ~5852, 42.22.2, runs on the server) is 4 tiles (7 once more than 4 are visible), same floor,
  zombie seen, not asleep, not ghost mode. The broadcast after a stop carries `stopped` (that player's name, or true
  for vanilla's drop) and the speed bar shows it for 6 s; the check also runs before speeding up.
- `shared/ZomboidFixesB42_Jobs.lua` (no option, infrastructure): time-sliced coroutine jobs. `Jobs.Start(name, fn)`
  (replaces a job of that name), `Jobs.Step()` in loops (yields once the tick's budget is spent, checked every 25
  calls), `Jobs.WaitWhile(fn)`, `Jobs.Finish(name)` (runs one to the end now, for a caller that cannot wait),
  `Jobs.Sort(list, less)` (stable bottom-up merge sort that steps; `table.sort` cannot yield). One budget per tick for
  all jobs: 8 ms on a server, 3 ms on a client, halved down to 1 ms while ticks are slow (server > 130 ms, client > 50 ms),
  +1 ms after 3 healthy seconds. Each mod keeps its own copy (TienLastSeenWhere has one), no shared library.
  Users: Lost Entities (chunk world items, joining players, loading vehicles), the admin hotbar icon picker (Items tab,
  tile sets; the short tabs are built on the spot) and the hotbar's item list (`items()`, prepared at `OnGameStart` for
  someone who can use the bar, finished on the spot if asked first).
- `server/ZomboidFixesB42_LostEntities.lua` (option `RepairLostEntities`): MapObjects load callbacks on every sprite of
  an entity that goes to meta rebuild component-less ones from their script and re-register ones the engine turned
  away (MetaTag trick); `LoadChunk` queues the chunk and a job does the same for its world items (empty container from
  the item script; a chunk whose anchor square no longer belongs to it is skipped); joining
  players' inventories and loading vehicles get rain-catching items without a FluidContainer fixed
  (`sendReplaceItemInContainer`); chunks holding such objects are saved again after load, 2 per tick, unless
  `BackupsPeriod` > 0.
- `*_TransferResync.lua` (client/server, option `TransferResync`): watches every vanilla transaction of
  `ISInventoryTransferAction` / `ISGrabItemAction` and asks the server where the items really are
  (`ZomboidFixesB42.resyncTransfer` -> `locateTransferItem`: dst, src, player inventory, ground within reach, none) when
  one is late (2.5 s past its end), gone (timed out; held open by wrapping `isItemTransactionDone/Rejected`, retried once
  if the items are still at the source), refused, or a grab ended without the item arriving. The server re-sends with
  `sendAddItemToContainer` what the client does not show (for the inventory tree only if the client holds it nowhere
  in it); the client drops world items and world/vehicle container items the server does not have there (never from its
  own inventory). `clearGhostsOf` drops a floor copy of an item that has arrived in the inventory. Fast transfers
  send floor hints (`encodeFloorHints`, `findItemOnGroundNear`), log why they decline, and fall back to a vanilla
  transaction for declined items still at the source. Not fixable from Lua: a real floor item the client lost to a
  wrong-index removal (no way to send one world item to one client; the Java add-on's `GhostFloorItems` removes by ID
  where both sides have it). The cross-player Reject of vanilla cancels was fixed by vanilla 42.22.
- `server/ZomboidFixesB42_BagContentsSync.lua` (option `BagContentsSync`): wraps `sendAdd/RemoveItem(s)…`
  and `sendReplaceItemInContainer`; for a bag lying directly in a vehicle part the bag's container is parented to
  the vehicle for the call (client keeps the same object, so a fast transfer waiting for arrival sees it); a bag
  deeper in a car or in a crate is re-sent whole once per tick, and the fast transfer's `batchMoved` decodes the
  destination again when the old object lacks the item. Reported 2026-10-19: eggs into a Tien's Coolers cooler in a
  trunk with fast forward / Fast Timed Actions hung 10 s and the cooler kept showing its old contents.
- `*_AnimalCarryAll.lua` (client/server, option `AnimalCarryAll`): an admin's animal submenu (wrapped
  `AnimalContextMenu.doMenu`, submenu found by the option index noted before the call) picks up every loose animal
  of the clicked one's type and breed in its connected zones into the main inventory, 20 a server tick, the way
  `ISPickupAnimal:complete` does but sent with `sendAddItemToContainer`; a carried animal's inventory menu
  (`doInventoryMenu`) puts all of a kind down over the 3x3 round the admin with `AddWorldInventoryItem`, only once
  the zones under those squares have been fully loaded for 3.5 s (refused after 15 s; the client refuses first if its
  own copy is not), so a zone's catch-up replay never lands on animals just put down (see "Pen catch-up").
- `*_AnimalGroupCheats.lua` (shared/server/client, option `AnimalGroupCheats`): admin hotbar actions
  `animals.cheat.<id>` (stress, hunger, thirst, health, age, breed, birth, milk, wool, acceptance, invincible),
  each with value, picked square, scope (pen = zone + joined zones + their hutches, hutch, radius 5-30) and type
  filter. One `animalGroupCheat` command; the server applies vanilla's setters to its animals (`Cheats.run`) and
  answers with the count and online IDs, which the client outlines for 2.5 s. Values reach clients by AnimalPacket.
- `server/*_BabyAnimalCatchUp.lua` (option `BabyAnimalCatchUp`, 42.22): mirrors `checkStreamed` per animal
  zone every update (the hour it was first seen not fully loaded); while a zone is back but not made up, its babies
  that no `check()` has counted (no zone yet, or all of them when it came back in the server's preupdate or, in
  single player, when probes say no check ran) get `setOnHook(true)` + `setDZone(zone)` in `OnTickEvenPaused` and
  the flag off in `OnTick`; a flagged baby whose zone is gone by then means `check()` (and so the zone's first
  `doMeta`) ran without it, so each is given `updateStatsAway(hours)` + `forceWanderNow` once, also for 0 hours
  (vanilla's doMeta runs at 0 too; up to 4.0.2 this skipped 0, leaving every baby back from the worker frozen with
  `fromMeta` and invisible to all players). Single player
  probes: while a zone is away, up to 3 animals still on it get the zone appended to `getConnectedDZone()` (live
  ArrayList, `check()` clears and refills it) for one update; still there = no check ran. Checked in lupa against a
  Lua port of the 42.22 Java (2026-11-10): babies 1 call instead of N; a baby arriving, or a
  far corner loading in single player, in the very update of the check keeps vanilla's N (~4-7%), never N + 1.
- `server/*_PenAwayAfterRestart.lua` (option `PenAwayAfterRestart`, 2026-11-29, played (beta dropped 2026-12-16); steps aside for Java
  `AnimalPenCatchUp`): `DesignationZone.streamed` is not saved and starts true, so the first `checkStreamed` after a
  load overwrites the saved `hourLastSeen` of a pen out of range with the load hour, and every restart drops the away
  time before it (a farm left for months: no eggs, no dung). Lua keeps `ModData` `ZomboidFixesB42_PenAway`
  [zone id] = hour it went away (cleared when back), samples once a second, and for a pen away at session start pays
  the lost `first sample hour - recorded hour` 4 s after it is back: `updateStatsAway` once per animal in
  `getAnimalsInZone()`, `hutch:doMeta`, `forceWanderNow`. The Java `AnimalPenCatchUp` SAVE / RESTART patches write the
  current hour for a live pen in `DesignationZone.save`, keep each saved value in `<save>/zomboidfixes_pens.txt`, and
  on a pen's first check after a load keep a saved hour that file confirms (`zfix.rt.PenAway`).
- `*_AnimalZoneResync.lua` (client/server/shared, option `AnimalZoneResync`): the client mirrors `checkStreamed`
  per animal zone every second; a zone back after an hour boundary is checked 5 s later with its connected zones,
  in 10x10 blocks (`animalZoneCheck`: world items `x,y,id,fingerprint`, troughs' water and items). The server
  answers ghosts (dropped locally), records (missing items rebuilt with `setID` and inserted at the server's object
  index so index-addressed removals line up, or part-eaten food corrected) and trough ghosts, and re-sends its trough
  items (`sendReplaceItemInContainer`) and water (`sendSyncEntity`). The answer is applied 1.5 s late, to what is
  still there, so packets in flight land first. Missing items are put back only on squares whose signature (object
  count + world item IDs in order) is the one sent with the check; a changed square (a rake in between) is left
  alone and the block re-checked 3 s later, up to 3 tries (a stale index would misalign the square for later
  index-addressed pickups; a guard from reading the code, not from a bug seen in game).
- `*_InventoryPerformance.lua` / `*_CraftingPerformance.lua` (client, options `InventoryPerformance`,
  `CraftingPerformance`): rebuilds held back by their own measured cost (next one after cost x 8 ms, max 300 ms;
  crafting: quiet period, max 1 s latency), requests merged by taking the dirty flags back and setting them again;
  big collapsed food stacks get a sliced `v.items` during `renderdetails` (not while dragging); context menu
  helpers rewritten with the same output; `calcWidth` incremental only inside `addOption` on menus over 30 options.
- `*_Throwables.lua` (shared/client/server, option `ThrowableBallistics`): Gunworks' throw physics in fixed
  1/60 s steps on real time, for every item whose script has a non-Ball PhysicsObject and that Gunworks does not
  register. The thrower's client picks bounces / rotation / spin, flies its copy at once and sends `throwable {item
  ID, origin, destination, token}`; the server takes the item out by ID, flies the same path (same numbers, same
  steps, so the same landing), broadcasts `throwableFly` / `throwableEnd`, and ends it with
  `IsoTrap.new(thrower, item, ...):place()`. Single player: the client calls `Throwables.launch` directly.
- `*_Storm.lua` (shared/client/server, option `StormControls`): a Storm tab registered after vanilla's in
  `ISAdminWeather:initialise`; the server (`Capability.ClimateManager`; SP: the tab calls `Storm.start`) builds a
  modded period with the chosen angle / strength / front, keeps the settings in global mod data
  `ZomboidFixesB42_Storm`, and in `OnClimateTick` replaces the storm stage's clouds (count, radius, strength,
  ratio, centred on a player) and retargets the wind overrides; it is "ours" while the running period's first stage
  start equals the saved `startHour`.
- `shared/*_RaceCarTuning.lua` (option `RaceCarTuning`, off by default, played (beta dropped 2026-12-16);
  drafted 2026-11-29, checked in lupa): at OnLoadMapZones through ScriptFixes each script in the file's
  static `TUNING` table gets `VehicleScript:Load(name, "vehicle X { key = v, }")`. Until 4.2.2 the numbers were the
  sandbox text `RaceCarTuningStats`; dropped (the user, 2026-12-05) because a server keeps a string option's value
  from its first start, so new defaults never reached it. On the
  server / SP `OnSpawnVehicleEnd` sets a tuned car's saved engine power to vanilla's spawn formula for the new
  force, up or down (until 2026-11-29 only up) + `transmitEngine`; the script goes to the physics with
  `toBullet()` on clients / SP. `brakes N` (not a script key) multiplies the brake parts' sum on the driver's game
  (`OnPlayerUpdate`: a `getBrakingForce()` other than the one set last = `updatePartStats` recomputed it); the script's
  `brakingForce` is read by no braking code, parts are `…Brake1` 17/20/25 and `…Brake3` 20/23/27, x13 while braking.
  Defaults (2026-11-29, "reaches top speed in seconds", understeer, no brakes): RaceCar12 180 / 8500 / 1050,
  RaceCar34 200 / 9000 / 1150, RaceCar58 165 / 10500 / 1150, rollInfluence 0.4, steeringClamp 0.15 / 0.12 / 0.18,
  brakes 3: force per kg 7.8-9.1 (stock 120 / 7000 / 800 / 0.3 / roll 0.7 = 8.75), so the climb near the top is slow
  (pull x (1 - km/h / 200), and fades from maxSpeed to +20). Understeer on the first build was mostly the stock roll
  (no `toBullet`); steering lock at a given speed is already above stock's. Script
  `wheelFriction` is overwritten every update by the tire items (`updateBulletStats`) and `steeringIncrement` is
  read by nothing, so neither is used; steering clamp and rate scale on speed / maxSpeed (`VehicleScript.getSteeringClamp`
  = (0.9 - steeringClamp) x (1 - km/h / maxSpeed) + steeringClamp; `CarController.control` steers at 0.06 x (1 - km/h /
  maxSpeed, min 0.1) a frame). Wheel friction reaching the physics = the tire part's `getWheelFriction()` (x 0.7 off
  road, - 0.3 rain; `updateBulletStats`, every update), set by `updatePartStats` from the tire item (condition, + 0.1
  per installer Mechanics level, max 2.3); `grip N` sets the part's value to that x N on the driver's game, from the
  item each time. 4.2.2 (the user: speeds fine, should steer farther at speed without skidding, weak brakes): grip 1.5,
  rollInfluence 0.2, brakes 5, steeringClamp kept 0.15 / 0.12 / 0.18. x 5 spun the cars (brakes are rear-only, see
  "Vehicle top speed"); 4.2.3: brake parts x 1, `brakeAssist 0.8` g as a central force while `isBraking()`,
  `grip 1.5` front / `gripRear 1.8` (rears carry engine and brakes). Only shows above
  122 km/h with the Java `VehicleSpeedLimit`; an earlier draft of 2026-10-25 was dropped (its timer, and the cap).
- `client/*_StatusTextOffRadio.lua` (option `StatusTextOffRadio`, "Status Messages Stay Off The Radio", 42.23 folder
  only, beta, 2026-12-16): `IsoGameCharacter.ProcessSay` (42.23 ~7154, same in 42.22) draws a "default" `Say` only locally
  (`showInfoMessage`) but stores it in `lastSpokenLine`, and `ZomboidRadio.update` (~503) sends a local player's new
  `lastSpokenLine` over every equipped, switched-on two-way radio (mic on) of any player within its mic range, and
  placed / vehicle ones. So Gunworks' `Say` status texts (fire mode, bipod, underbarrel) reached everyone on the
  frequency like radio chat; 42.23 made it common by counting hotbar radios as equipped. Each receiving radio's
  `DeviceData.doReceiveSignal` also makes a world sound at the listener (radius outdoors 5 + BaseVolumeRange x volume, in
  a room 3 + 0.4 x that; not at volume 0 or with headphones); `Say` itself makes none. The file wraps `Say` on IsoPlayer's
  class table and puts `lastSpokenLine` back after the call. Typed chat never uses it (`processSayMessage` ->
  `ChatManager.sendMessageToChat` -> radio chat), nor does voice; Java's own lines bypass the wrapper. Gunworks itself is
  not touched. Checked in lupa together with `*_RadioStatic.lua`, which wraps `Say` too.
- `client/*_RadioStatic.lua` (option `QuietHotbarRadios`, "Quiet Radios On The Hotbar", 42.23 folder only, beta, **off
  by default on both sides**, user 2026-12-15; the first version's key `QuietAttachedRadios`, default on, was renamed on
  purpose so servers that saved it on start off; the Java option has the same name)
  + Java `QuietHotbarRadios` (2026-12-15). **The user's goal: no static and no radio text from a radio on the
  hotbar, while voice chat over it keeps working both ways** (a first rework that also set its volume to 0 was
  rejected: received radio voice plays at `DeviceData.getDeviceVolume()`, `VoiceManager` ~742, so volume 0 mutes people). 42.23's `radioEquipedCheck` takes
  `getFirstActiveHotbarRadio` (first switched-on Radio with `getAttachedSlot() > -1`), so a belt radio is the equipped
  one; in MP every switched-on radio in the main inventory also receives broadcasts (`VoiceManager`'s radio list), and
  `WaveSignalDevice.AddDeviceText` draws them over the head for `getEquipWornOrHotbarParent` (42.23; 42.22:
  `player.isEquipped(item)` = worn or hand, chat window only). Voice (VoIP) needs no equipped radio: `VoiceManager`
  sends and receives through every switched-on radio in the main inventory (~855-872, both builds); only typed local
  chat sent out over a radio in SP (`ZomboidRadio.checkPlayerForDevice`, `lastSpokenLine`) and the radio chat stream
  check (`ChatManager.isPlayerCanUseRadioChat`) use the equipped one; MP typed local chat goes out through
  `ChatManager.getTransmittingRadio` (the VoIP list: any switched-on two-way radio). Lua (user: "try harder", perf hits
  fine), while the equipped radio is on the hotbar and not in a hand: sounds `device:getEmitter():setVolumeAll(0)` +
  `tick()` every tick (a `RadioButton` click is let finish; the loop cannot be stopped, `updateEmitter` restarts it with
  a `RadioZap`, but sounds with a `DeviceVolume` parameter keep the volume set: FMOD banks checked); *bzzt* =
  `Radio.AddDeviceText` -> `SayRadio` -> `ProcessSay`, which does nothing while `setAllowConversation(false)`: held
  false, with Lua `Say` / `SayShout` / `SayWhisper` / `Callout` wrapped on IsoPlayer's class table to pass for the
  call and the Shout key (`OnKeyStartPressed`, before the player update) passing until the next OnTick; Java's own
  lines (sneeze / cough text, sleep talk, joypad callout) stay hidden; battery: `getPower` held at its mark with
  `setPower` (a higher power raises the mark). Not reachable: MP broadcast / typed radio chat lines over the head
  (`WaveSignalDevice.AddDeviceText` -> `ChatElement.addChatLine` "default": ChatElement is not exposed, so no clear,
  and the over-head check `getEquipWornOrHotbarParent` is Java), the static's zombie noise (`doTriggerWorldSound`,
  device volume only). Lua cannot unequip (private field, Java-only check); device volume 0 would hide all text but
  mutes received voice. Java = the
  user's pick, "mimic 42.22" (after two reworks: volume 0 muted voice; muting sounds + hiding all text went past 42.22):
  EQUIP `IsoGameCharacter.getFirstActiveHotbarRadio` returns null (its only caller is `radioEquipedCheck`), OVERHEAD
  the `getEquipWornOrHotbarParent` call in `WaveSignalDevice.AddDeviceText` -> `zfix.rt.QuietRadios.overheadOwner`
  (owner only if `isEquipped`). pzopt replaces `IsoGameCharacter` on clients: a 42.23 pzopt build needs its fingerprint
  added to EQUIP. Back radios unchanged. Lua checked in lupa against mocks.
- `shared/*_WebbingSlots.lua` + `media/registries.lua` (option `ChestRigOverSuspenders`, off by default): the ALICE belts
  and the chest rigs move from `base:webbing` to `zomboidfixesb42:suspenders` / `zomboidfixesb42:chestrig`
  (`DoParam` BodyLocation + CanBeEquipped at OnLoadMapZones), placed after webbing in that order; each copies every
  webbing rule both ways and stays exclusive with webbing, but not with the other. Locations are registered and
  set up whatever the option, so items saved as worn there still load worn. Vanilla models, no mesh changes.
- `*_ZombieCarDamage.lua` (client/server, option `ZombieCarDamageSync`): the client snapshots door / bodywork
  conditions of every vehicle a known player sits in each tick; a drop while a zombie it owns is in "attackvehicle"
  for someone in that car goes to the server (`zombieCarDamage`), which checks the owner (`getOwnerPlayer`), the
  part and rates and applies it like `AttackVehicleState`. God Vehicle's held cars are skipped on both sides.
- `*_ClothingWear.lua` (client/server, option `ClothingWearRework`, played on a server 2026-10-06; replaced `ZombieAttacksWearClothing` and
  `SyncBrokenClothing`): queued per-swing events. The victim's client watches every zombie targeting a local player
  (own or remote) for `getAttackOutcome()` turning `"success"` (set at `SetAttackOutcome`, end of the `start` anim; the
  `success` anim is not looped, holds `AttackCollisionCheck` and ends with `ZombieBiteDone=true`, then the state is left
  and the next swing starts at `"start"`), checks vanilla's `triggerPlayerReaction` conditions and rolls part / thump /
  blocked / through with its own clothing. When the swing ends (`ZombieBiteDone`, outcome leaving `"success"`, or 2 s)
  it sends `clothingWear {zombie, part, scratch}` for a thump or blocked roll, or with no part when vanilla's local
  roll of an own zombie changed the clothing (`OnClothingUpdated` with `getAttackedBy()` that zombie). The server applies
  each event with vanilla's `player:addHoleFromZombieAttacks` (hit layer from its own copy, condition + ItemStats, drop
  at 0), syncs each changed player once per tick (`syncVisuals`, which also replaces the owner's local fake holes),
  and for 5 s puts back holes / condition a client SyncVisuals takes away. Breaks the client sees are reported
  (`brokenClothing`, `removeOnBroken` cleared on the client's worn copies); worn ghosts (a worn item not in the main
  inventory for 2 s) are swapped for the inventory item with its ID or taken off. `getSurroundingAttackingZombies`
  counts zombies within 0.9 tiles in AttackState, AttackNetworkState, LungeState or LungeNetworkState. No Lua path
  sends one zombie's ZombieHitPlayerPacket (`sendHitZombie(player)` is a deprecated debug global that sends one from
  every zombie the client knows). The ghost check never takes make-up off (its window previews live outside the
  inventory). Known gaps: the wound and the wear are separate rolls (same odds, same average); a fake local hole a
  client sync pushes before the server's copy arrives becomes real (vanilla does that too); a condition raise within
  5 s of a swing (repair) is taken back; fake-dead and vehicle attacks are not rolled.
- `client/ZomboidFixesB42_AdminFullBright.lua` (option `AdminFullBright`; with the Java add-on's `FullBright` on it
  flips the engine's no-lighting switch instead of placing the lamps described here): an Admin Powers option (`ISAdminPowerUI.AddOption`,
  `*_AdminHotbarActions.lua` turns every option into a hotbar toggle, also ones added after it loads). Always Day
  (ClimateManager day/ambient values while `isAlwaysDayCheat`) lights only the outdoors; the native lighting lights
  interiors only from windows, room lights and light sources. `FBORenderChunk.NoLighting` / `ForceSkyLightLevel` are
  debug-only (`BooleanDebugOption.getValue` = default without `-debug`), `IsoRoomLight` is not exposed, and per-square
  lighting is overwritten natively and cached in the chunk renders. So it adds `IsoLightSource`s with
  `getCell():addLamppost` (radius capped at 20, falloff (1 - d/r)^2, walls block, dropped by `checkLights` outside the
  loaded area, `removeLamppost(light)` = life 0; each square is lit on its own, so a short radius shows as steps across
  a two-tile object) every `AdminFullBrightSpacing` tiles (radius `AdminFullBrightRadius`) through the rects of the rooms near the player
  (`getMetaGrid():getRoomsIntersecting(x, y, w, h, list)`, `RoomDef:getRects()`), client only.
  Below ground (z < 0) Always Day lights nothing and tunnels are no rooms (Sewars strips them on the server and has
  none on clients unless an admin marked the ground indoors), so on the player's level one light per spacing-sized
  block goes on the room-less floor square nearest the block's centre, within 24 tiles (blocks cached 20 s).
  It borrows the Always Day cheat flag (`CheatType.ALWAYS_DAY`; the cheat set is saved with the player by
  `IsoGameCharacter.save`, on the server in MP, locally in SP). `sendPlayerExtraInfo` (synchronous:
  `ExtraInfoPacket.set` reads every flag at the call) carries it to the server, which echoes the packet to
  **every** client, the owner included (`sendToClients(ExtraInfo, null)` → `processClient` sets all flags, fires
  `RefreshCheats`; that event fires nowhere else). The faded cheat list in the bottom right corner is
  `ISVersionWaterMark.lua`'s `WaterMarkUI:render`: one `IGUI_CheatPanel_<CheatType:getTooltip()>` line per
  `isCheatSet` for `getSpecificPlayer(0)`, drawn with `self:drawTextRight`. So the global `sendPlayerExtraInfo`
  is wrapped to send the own Always Day, `RefreshCheats` re-sets the flag, the watermark's `drawTextRight` is
  swapped for one render, and the state is kept in `Zomboid/Lua/ZomboidFixesB42_FullBright.ini` (vanilla
  restores Admin Powers only in SP, from `CheatPanel.ini`, written only by the window's Save).
- `client/ZomboidFixesB42_GunworksGripSync.lua` (option `GunworksGripSync`): Gunworks' held-pose selector
  (`WeaponSystems/Utils/GripAnim.lua`, variable `GunworksGripAnim`, local player from OnPlayerUpdate, remote ones
  from a 3-tick OnTick sweep on clients) writes the variable only when its value changes in `lastGripByOnlineId`,
  a cache keyed by online ID, not by character. A character rebuilt with the same ID (a remote player back after
  `timeoutRemotePlayers`' 5 s, a relog, ID reuse, a respawn, a world loaded without a Lua reload; split-screen
  players share one ID) holding the same gun never gets it, so others see vanilla's nodes until the weapon changes
  (reproduced with lupa against the real GripAnim.lua). Gunworks' reload selector (`ReloadAnim/Sync.lua`) already
  compares with the character's variable; the fix does the same for the grip every 10 ticks (local players, plus
  `getOnlinePlayers()` on a client), with Gunworks' own `GripAnim.GetGripForGun`. Users: Heavy Ordnance's RPG, Guns
  of Marz's SMG stance (MP5, MP5SD, MP5A2, Thompson, FAMAS) and foregrip stances. Since 2026-11-22 the grip also
  follows installed parts (`RegisterForegrip(s)` → "Foregrip" on any gun; a gun's `variants` → "ForegripSMG"), so it
  changes with a foregrip too; the per-check `GetGripForGun` call already covers that (re-checked 2026-11-23, the
  `lastGripByOnlineId` early return is still in Gunworks).
- `shared/ZomboidFixesB42_GunworksFireRate.lua` (option `GunworksFireRateCatchUp`, beta, 2026-12-11, at the user's
  request for testing; by the gun-fix rule it belongs in a gun mod or upstream in Gunworks): a full-auto shot costs
  3-4 frames whatever the rpm (Attack hook once per player update while `CanAttack`, then the actiongroup's
  `ranged` substate in and out on `ActiveAnimFinishing`; Gunworks' clips are shorter than their 0.15 s blend out),
  and `RateOfFire.canFire` drops what a late shot owed. A `canFire` wrapper counts the intervals a RealAuto shot
  came late while the trigger stays down (max 10). Those rounds fly as extra projectiles: `MaxHitCount` x (1 + owed)
  for that shot (`calculateHitInfoList` keeps the first MaxHitCount valid ballistics targets; raised in the canFire
  wrapper, before Gunworks' `DoAttack` -> `pressedAttack` builds the list, and again in `OnWeaponSwingHitPoint`, before
  `attackCollisionCheck` rebuilds it; back on the next OnTick), so each round can hit a target of its own, rolled by
  vanilla on both sides. Rounds with no target of their own (rest = 1 + owed - ceil(targets / MaxHitCount), targets =
  `getHitInfoList():size()` from `pressedAttack`, still that list in `OnWeaponSwingHitPoint`) raise the first hit's
  damage x (1 + rest), back at that gun's first `OnWeaponHitCharacter` (fired in `IsoGameCharacter.Hit` after the
  hit's damage was rolled). Gunworks spread grows per round. MP: the server keeps a client's damage only on zombies
  and only 0-200 (`fields/hit/Hit.process`), so every full-auto shot sends `gunworksExtraRounds {itemId, n, rest}`;
  the server takes the rounds at once (owns the count, keeps one for onShoot), caps n by the rpm (rounds bank at the
  rpm, max 11, a shot spends 1 + n) and raises its own gun's first hit by rest for that player's next hit packet
  (`PlayerHitPacket.processServer` fires `OnWeaponSwingHitPoint` with the server's item right before rolling).
  `PlayerHit` is priority 0 (IMMEDIATE), `ClientCommand` 1 (HIGH), so the command usually arrives after the shot's own
  hit packet and the server's part lands one shot late. SP: rounds leave on the next OnTick, after vanilla's onShoot.
  Lua cannot fire a shot of its own (`CombatManager` and `BallisticsController` not exposed; `sendHitPlayer` is
  players only). `ProjectileCount` only counts with `rangeFalloff`, which doubles every hit (`getRangeDel` 1 -> 2,
  `processHitDamage` = damage x it). Server `AntiCheatHitWeapon` (`AntiCheatHit`, default 2 = kick after 2 strikes,
  `CantBeKickedByAnticheat` roles only lose the packet): hits of the server copy's `ProjectileCount x MaxHitCount`
  (`max(3, ...)` with sandbox MultiHitZombies) x 3 per 450 ms, 45 ms for fire mode "Auto" but Gunworks' "RealAuto"
  takes the 150 ms branch, so a gun with MaxHitCount 1 passes 400 rpm of hits at most: high-rpm full auto into a crowd
  may trip it at any frame rate (not checked in a server log); this fix sends no more hits per second than a high
  frame rate player. Checked in lupa (10 fps 1200 rpm, 3 s: 55 of 60 rounds, 10 without; one target 10 hits carrying
  55 rounds' damage, 20 targets 55 hits; an MP pair, a client claiming 10 owed every shot stays at the gun's rate).
- `shared/ZomboidFixesB42_ScriptFixes.lua` + `*_ItemFixesClothing/Weapons/Food.lua`: item and recipe data fixes, behind
  `ItemDataFixes` / `RecipeFixes`, applied once at `OnLoadMapZones` (a changed option waits for the next world load)
  (`ScriptFixes.register(option, name, apply)`, several fixes per option, `name` for the log;
  `setParams`, `addTag`, `newMapperEntry`, `setRecipeCall`, `newFixer`, `onBeforeUse` hooks in
  ISEatFoodAction / ISDumpContentsAction / ISAddItemInRecipe for per-instance ReplaceOnUse).
