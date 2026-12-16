Zomboid Fixes B42.23 is a set of fixes for Project Zomboid Build 42.22.2 and 42.23, mostly for multiplayer. Install it on both the server and clients. Every fix is on by default and can be turned off in the sandbox options; the few that are off by default say so.

- Changing an animal's gender in the animal info window also changes its model and type, and no longer reverts for other players.
- The foraging debug menu can add, move and refresh icons, and added icons can be picked up.
- Item editor changes save for items in crates, vehicles, on the floor and in other players' inventories.
- Debug Add Fluid fills rain collectors and other world containers instead of emptying them.
- The hutch window's debug Remove Egg puts the egg in your inventory in multiplayer instead of losing it until you relog.
- The debug Delete options delete on the server too: Selection deletes every item instead of only the first ~300 a second (the rest came back after relogging and could grow a character too big to save and log in with), items in a bag inside furniture, a corpse, a floor bag or a bag in a car are deleted instead of coming back, and One item deletes the item you right-clicked.
- The debug Remove Item Tool removes corpses on the server in multiplayer instead of only on your screen (players' corpses from before a restart could never be removed, moderators could not remove players' corpses, and anything past ~300 corpses a second came back after relogging), and its Items mode also clears your leftover ghost floor items.
- The admin tag shows for every admin panel cheat. It can also be set to never show, or left as vanilla.
- Shin armor run speeds follow the same pattern as thigh armor: articulated is faster than plain metal, spiked slower.
- No fall damage on stairs while Fast Move is on.
- Items with negative weight are deleted.
- Clothing wear down rework for multiplayer: zombie attacks that clothing or armor stops wear it down like in single player, so armor with full protection no longer lasts forever; clothing destroyed while worn falls off for everyone and stays destroyed after relogging, with no plain copy of itself left on your character (a white scarf for a green one).
- Picking up a floor item in multiplayer no longer removes a different one, which happened on the spot where a hat, helmet, mask or pair of glasses was knocked off when something else dropped there at the same time, like the scarf the same zombie attack tore off.
- Chickens the game deletes after laying in a full hutch are put back.
- Baby animals in a pen you come back to live the time you were away once, like the grown animals, instead of once for every animal in the pen as 42.22 does, which could make them grow up, starve or die at once. (42.22 only: 42.23 fixed it.)
- Animal pens remember how long you were away over server restarts: every restart reset the pen's clock, so a farm left for months was made up only for the time since the last restart, with no eggs, dung or growth.
- Hutches and nest boxes get dirty at a quarter of the normal speed. The speed can be changed, or set back to vanilla.
- Grab Eggs takes every egg in the nest box, also with Timed Action Instant on a server or fast forward in single player, which used to leave most of them behind.
- Running into a stair railing no longer vaults you over it.
- Speed controls are back in multiplayer. The game fast forwards once every player votes for it, timed actions (milking, shearing, reading and reloading included), looting and cooking speed up with it, and right-clicking a fast forward button makes your timed actions vote for that speed automatically once you have been busy for a few seconds (5 by default).
- Guns of Marz tooltips wrap instead of stretching across the screen: an attachment's list of guns (200 characters a line by default) and every Information line, kept as wide as the item's own rows.
- A Guns of Marz gun's tooltip names the magazine really in it, with its capacity, instead of an earlier one; with jungle (clamped) magazines it counts the side in the gun and shows the other side's rounds.
- Guns with a Gunworks held pose of their own (Heavy Ordnance's RPG, Guns of Marz's SMG and foregrip stances) keep it when a player comes back into range, relogs or respawns, and in split screen, instead of showing the vanilla pose until they change weapons.
- Gunworks full-auto guns keep their rate of fire at low frame rates: the game fires at most one round every few frames, so a 900 rpm gun managed about 450-600 at 30 FPS; each shot now also fires the rounds it missed (they leave the magazine as extra projectiles: each can hit another target, and the rest add their damage to the first hit) (beta).
- Better Containers' Smart Deposit no longer freezes the game for seconds when a big stack is dragged onto its Proximity view next to full containers; the items go where they went before.
- Better Walkie Talkies no longer checks every carried item on every tick, which lagged the game with thousands of items carried.
- A switched-on radio on your belt or in any other hotbar slot no longer plays static, shows *bzzt* or drains its battery until it is in your hand; voice chat over it still works both ways (Build 42.23 only, off by default, beta).
- Status messages that mods show over your head, such as Gunworks' fire mode switch, no longer go out over your radio as if you had said them, where everyone on your frequency read them and their radios made a noise zombies hear; typed chat and voice chat work as before (Build 42.23 only, beta).
- Plysken Attachments Reborn's bag attachment slot box is drawn at the tooltip's font size (the slot names no longer overlap or spill out of the box with bigger fonts) and under the lines other mods add to a bag's tooltip, such as Dynamic Backpack Upgrades' upgrade slots, in any load order.
- Grab amount... between Grab one and Grab all takes exactly as many items from a stack as you type, in loot windows and search mode.
- Empty slices are left out of the firearm radial menu, so it only shows what can be done.
- Clicking a context menu option that lies over the equipment hotbar chooses the option instead of sometimes using the hotbar slot under it.
- Turbo Game cartridges and batteries go in and come out on multiplayer servers, including in consoles spawned from the item list, the battery charge, best scores and mood effects are kept, best scores belong to the console they were set on, the character no longer walks around while a game is open, and the game closes when a zombie is near or it is too dark.
- Mod items still written the Build 41 way (`Type = Normal`, e.g. Slocan Lake's maps) get a plain item type, so they spawn and the admin Item List opens again instead of stopping with an error.
- Admins who join are fully healed and in god mode for a set time, so an admin revived on the server does not die again on load (off by default, set a number of seconds to turn it on).
- Admins and moderators can change any online player's hunger, mood, health, nutrition, weight and other body stats, like the debug menu's Body panel, from a Body button in the Player Stats window, the admin panel or the scoreboard. The changes are made on the server, so they stick and the player sees them. A Health button next to Body opens the player's health window without asking them for a medical check.
- Admins and moderators get a Body part condition shortcut for the admin hotbar: one click turns a bite, scratch, laceration, deep wound, bleeding, glass shards, a lodged bullet, a burn, a fracture, a wound infection or a muscle strain on or off on any body part of any online player, or heals the part, with the same permission checks and admin log as the body stats editor (vanilla's own health cheat has none in multiplayer). The health window's Cheat menu also gets Full Health, Keep Treatment for a part or the whole body, which heals every injury but leaves bandages, poultices, splints and stitches on.
- Admins and moderators can send and stop the chopper from the right-click Debug menu, and the debug menu's chopper buttons work on servers. Stopping it ends today's chopper event, so it does not fly straight back, and reaches every player, including anyone who still hears a chopper that already left, which vanilla's stop cannot fix.
- The admin Climate Control window gets a Storm tab: choose a thunderstorm, tropical storm or blizzard, the side it comes from, what it passes over (a random player, yourself, any online player or a random spot), its length and strength and whether it gets colder or warmer, and optionally the number of thunder clouds, how wide the storm is, how often it flashes and how much of that is lightning, the wind speed, and the wind blowing from the storm's side. Vanilla's trigger buttons only set the length, and every storm they make comes from the west at the same strength. Thunder clouds come back after a server restart.
- Admins can right-click an animal and pick up every loose animal of the same type and breed in its pen into their inventory at once (every Rhode Island Red hen, say), then put them all down again wherever they stand; turn on Unlimited Carry first.
- Admins get vanilla's animal cheats for a whole group on the admin hotbar: pick a square and set the stress, hunger, thirst, health, age, milk, wool or your own acceptance of every animal in the animal zone there and the zones joined to it, hutches included (or in one hutch, or within a radius), of every type or only one; make every adult female pregnant (egg layers fertilized) or end it, choose how many days until the births, or make them invincible. The animals it changed are outlined for a moment.
- Admins and moderators get an admin hotbar, opened from a new sidebar button under Admin: a floating bar of one-click shortcuts to every admin tool (admin powers, admin panel windows, the Tools and Debug menus, weather and climate, meta events, foraging, player actions). Each shortcut keeps its own settings, such as a target player, a location, an item or a saved climate preset, toggles show whether they are on, a second click closes the window a shortcut opened, one shortcut can run several actions in a row, each after a delay you choose or all at once (for example pick a square, then spawn a horde and make noise there), a picked square can be set to keep picking, so every click on the map runs the shortcut again until right-click or Esc (and that right-click no longer opens the context menu), a shortcut can hold a chosen tile and paint it with the Brush Tool on every click, or remove tiles one at a time (R steps through everything on the square, attached sprites included), a shortcut's toggles can each flip on their own, or the first one flips and the others take its new state (or its opposite), so one click turns a set of cheats on or off together, or the first one stays as it is and the others are synced to it, a shortcut can repeat itself every N milliseconds (100 or more), a set number of times, until clicked again or while its button or key is held, and any image in the game can be its icon. Single player gets it with the -debug launch option.
- Picking a square in the debug Horde Manager or Tile Picker no longer walks your character over to it.
- Saving the options no longer resets or deletes the mod options, or the Key Bindings tab keys, of mods that are not loaded, and settings an earlier save left glued together are read back instead of reset. Enable Zomboid Fixes in the main menu's Mods list too, since options saved at the main menu are only protected while it is loaded there.
- With Plysken Attachments Reborn, the Hotbar 6, 7 and 8 keys in the Key Bindings tab show the key you set and can be changed again, instead of a second copy of each showing 6, 7 and 8 in game, and hotbar keys set with Shift, Ctrl or Alt no longer also fire without it.
- Finished skill books stay read after relogging, including books read with the instant timed actions cheat.
- Admins get a Full Bright admin power, next to Always Day in the Admin Powers window and on the admin hotbar: Always Day plus every room around them lit, so interiors are no longer dark, and below ground the tunnels around them too (sewer mods included). Only the admin sees it; how far apart its lights are and how far each reaches can be set (8 and 20 tiles by default).
- Admins get a God Vehicle admin power, next to the Mechanics Cheat in the Admin Powers window and on the admin hotbar: while they sit in a vehicle, it and the trailer it tows never wear down, so no damage, no broken windows, no fuel used, no air lost from the tires and no battery drain. Repairs, refuelling and taking parts off still work, and it ends when the admin gets out.
- Admins get a No Wear admin power, in the Admin Powers window and on the admin hotbar: their weapons, tools and clothing never wear down, keeping full condition, head condition and sharpness and no holes in clothing, and turning it on repairs and sharpens everything at once. Either everything they carry or only what they hold, wear and have attached (everything by default).
- Admins get an Endless Supplies admin power, in the Admin Powers window and on the admin hotbar: everything with charges they carry (batteries, lighters, propane torches, thread, duct tape, glue, paint) stays at full charges, and turning it on fills them all at once.
- Admins get an Endless Liquids admin power, in the Admin Powers window and on the admin hotbar: every container of liquid they carry (water, fuel, bleach, paint) stays full of what is in it, and turning it on fills them all at once.
- Admins get a Fast Reload admin power, in the Admin Powers window and on the admin hotbar: all their reloading (magazines, rounds, racking, unloading, Gunworks guns too) runs four times as fast.
- Vanilla's Refill Container (right-click a container's button, for admins and the LootZed power) refills the container on servers instead of often only emptying it, and the loot window gets a Reroll button next to Take All that does the same for the same people. The admin hotbar can reroll every container on a picked square.
- The admin Server Options window no longer leaves an option's description stuck on screen, following the mouse around, after the mouse leaves the window or it is closed.
- The User Panel can hide the game version and the coordinates and resolution line in the bottom right corner.
- A closed chat window stays closed when you join again, and with -debug a closed Lua console stays closed at the next start, until you open them again.
- Vehicle batteries no longer drain twice as fast as intended from headlights, the radio, the lightbar, the siren and the heater.
- Welding a gas tank that is still on a vehicle finishes the repair instead of using up the materials for nothing.
- Adding fuel to a generator takes as long as the fuel that actually goes in, not as long as the whole can.
- Washing clothes is slowed down by unhappiness, drunkenness, sore hands and body temperature once, like every other action, instead of twice, which multiplied the slowdowns with themselves.
- Milking a stressed animal fails only as often as its stress, your Animal Care and its trust in you say, as shearing does, instead of every time at Animal Care 7 or lower (off by default).
- Milking moves on to the next container in your inventory with room once one is full, instead of stopping unless you carry another of exactly the same kind, and the Milk menu no longer offers full containers or shows sizes like 0.20000000298023224L.
- A room you built yourself, with no map building behind it, shelters you from corpse smell the way a map house does: no Bad Smell moodle and no corpse sickness in it, instead of the full count of corpses nearby as if you were in the street.
- A chest rig can be worn over ALICE belt and suspenders: each gets a slot of its own instead of sharing the webbing slot (off by default).
- Each of the three race cars gets its own top speed, engine, handling and brakes instead of all three being one car with different paint. RaceCar34 is set up to reach 200 km/h, the most any car can do. Passing about 122 km/h also needs the Java add-on's car top speed fix on the driver's game (off by default).
- Spiked armor hurts the zombies that scratch or bite it: each spike takes what an ice pick hit would (0.6 to 0.9 health, two or three for a normal zombie), where the game only made the zombie bleed.
- Pipe bombs, Molotovs, aerosol bombs, smoke bombs, noise makers and firecrackers fly in an arc to the point under the mouse, the way Guns of Marz throws its grenades, up to the item's range in any direction, bouncing off walls, closed doors and windows; vanilla aimed at whatever tile was under the mouse when the swing began, threw further on diagonals, and added a random push that made short throws miss by half their length.
- Less lag with hundreds or thousands of items in your inventory or nearby: the inventory windows no longer rebuild their lists for every little change, every step and every frame, right-clicking a big stack no longer freezes the game, and starting a transfer of hundreds of items no longer stalls.
- Hovering a big pile on the floor in the loot window no longer drops the frame rate: a stack lights up only its top 8 items on each tile.
- An animal corpse no longer hides the other corpses on its tile in the loot window.
- The debug Vehicle Blood window's All Vehicles box works, and in multiplayer every vehicle's blood reaches the server.
- Recipe groups in the crafting and build windows stay open or closed the way you left them, instead of snapping back on every refresh.
- The Add ingredient menus of soups, stews, salads and other dishes list each ingredient once (30 salt packets no longer give 30 Salt lines).
- The crafting and build windows no longer stutter with many items nearby: they refresh once things settle and once per batch of crafts instead of over and over.
- Water dispenser bottles can no longer be duplicated by taking the bottle twice or putting one on from a bag.
- Make-up in multiplayer: removing it deletes it on the server instead of leaving it hidden in your inventory, applying new make-up deletes the make-up it replaces, leftovers from before are deleted when you join (Build 42.23), and applied make-up no longer comes off after two seconds with the clothing wear rework on.
- A second medical check on a player whose health window is still open no longer resets their hunger, thirst, tiredness, pain, panic, stress and other stats in multiplayer.
- A notebook or note you lock in multiplayer stays locked after relogging and for whoever you give it to, and what you write is saved the moment you press OK.
- A padlock taken off in multiplayer can be put on again straight away, and its key no longer stays on your key ring.
- Small vanilla typos: faction invitations name the faction instead of "null faction", the admin Manage Inventory title is centred, and right-clicking a crop with a trowel or shovel no longer shows "Not enough soil to plant here".
- A timed action the server never answers no longer stays stuck at 100% blocking every action after it: it is stopped after a while (15 seconds plus its own length by default) so you can act again.
- Crafting at a forge, kiln, furnace or other station keeps working after something else on its tile is removed, instead of every craft there sticking at 100%.
- Scrapping a forged gold or silver key ring no longer deletes the keys on it, and cutting up a sack or bag, or making a hollow book, no longer deletes what is inside: those recipes only take empty containers.
- Plank barricades take 2 nails, as the menu asks, and the barricade cursor stops once the last plank is used instead of building nothing.
- The once-a-day Mechanics XP per vehicle part holds after reloading or a server restart; vehicles used to get a new hidden ID every time they loaded, which reset it.
- Crafted items show their real values in multiplayer: fish fillets have their share of the fish's calories instead of 205 kcal until dropped, and the same for other recipes that adjust what they make.
- Crafts done while walking (opening ammo boxes, for one) no longer finish with nothing made when you walk a few tiles from a crate, a car or items on the floor that the craft does not even use.
- Walking or running cancels taking a burnt car apart with a blowtorch and washing a car, instead of welding or washing on until done.
- Bags with a max item size check it per item, so a whole stack of magazines goes into ALICE webbing in one drag instead of 1 to 4 at a time.
- Optional: no max item size at all, so only a bag's capacity limits what goes in (off by default).
- Optional: the shoulder holster's pouch takes any item that fits, not only two pistol magazines (off by default).
- Paper maps marked before Build 42.22, when this mod kept their markings, get them back the first time they are opened; the game keeps markings by itself since then.
- Brochures and fliers you read show on the world map in multiplayer right away, and their locations follow your own auto-reveal option.
- Admins with Timed Action Instant and the Handy trait build instantly in multiplayer instead of waiting half an hour per build.
- The world map's admin tools (right-click Teleport Here, grids, all map options) show for moderators and custom roles that may teleport, not only for the admin role.
- Rooms you have seen in multiplayer stay lit after relogging instead of going dark again.
- Removing a bush or wall vines with a cutting tool costs endurance and arm strain and wears the tool again, breaking up rocks, ore, boulders and stumps wears the hammer, pickaxe or other tool used, a broken tool is swapped for another, and in multiplayer the inventory window refreshes when the server swaps a tool or uses up building materials.
- Removing a bush clears every bush on its square and no longer ends in an error when something else is on the square.
- Watering a plant in multiplayer no longer gives it twice the water or empties the can twice as fast.
- Other players hear you add ingredients in multiplayer: adding an ingredient to a soup, stew, salad or drink is heard by everyone nearby, not only by the cook (crafting sounds are already shared by the game).
- Reloading in multiplayer keeps pace with the animation: shells and rounds go in as the hand moves, a shotgun pump or a rifle magazine swap is no longer cut off half way, and filling or emptying a magazine goes at the hand's pace with a click for every bullet.
- With Fast Timed Actions, item transfers and grabs from the ground finish as soon as the server hears of them instead of each waiting for its next update, so looting a crate takes a moment instead of seconds (off by default; steps aside where the server runs the Java add-on's instant transfers).
- Item transfers the server fails without telling the player repair themselves: items only the player's game still shows on the floor or in a container are removed, items the server moved but the player could not see (until relogging) appear, a transfer the server dropped is tried again, and one that did happen ends instead of hanging for up to 20 seconds.
- Bags lying in a car (a cooler or backpack in the trunk, glove box or a seat) or in furniture (reachable with container mods) show what the server put in or took out: fast transfers into or out of them no longer hang and leave the bag showing old contents, and other mods' changes in them appear.
- Zombies banging on a car someone sits in dent its doors and body panels for everyone in multiplayer and the damage stays, instead of only on the screen of the player whose game runs the zombie until the car loads again.
- Zombies on a server no longer stand unseen by everyone and then appear out of nowhere next to players: the server reused a killed zombie with its old owner and never told that player's game about it, so nobody saw it until another player came close. Admin hordes could miss most of their zombies the same way (beta).
- Coming back to an animal pen in multiplayer no longer shows fake eggs, feathers and dung that cannot be picked up, or food and trough water that seem eaten but are still there: your game's own replay of the time away is checked against the server and corrected.
- Putting an item back in its bag after eating or using it no longer cancels the actions queued after it when the item is gone, as after Eat All.
- Clicking Craft several times crafts that many times; the crafting window used to ignore clicks while a craft was running.
- Rain collectors, wells, amphoras, drying racks, and buckets, pots and other items that catch rain, no longer break after a server crash, a killed server or a restored backup. Ones already broken are rebuilt, empty, when their area loads, and broken items already picked up are fixed when their owner joins or their vehicle loads.
- The right spiked metal and spiked scrap metal thigh armor can be moved to the left thigh, like every other thigh armor.
- Spiked articulated metal shoulder pads can be smelted like the plain ones.
- The plain left knee pad and the right gaiter spawn with their other half, like every other pair.
- The full bow tie weighs 0.1 instead of 1.0.
- Full chainmail sleeves no longer have their combat speed penalties swapped between the right and left arm.
- The left tire shoulder pad wears out like the right one, and both protect their own upper arm instead of the torso.
- The sawn-off double barrel shotgun can be repaired, with itself or the full double barrel shotgun.
- The sawn-off pump shotgun plays its start and stop loading sounds and an unloading sound.
- The x2 scope fits the pump shotgun and the sawn-off pump shotgun, which have a model and a place for it.
- The katana and the broken katana can be sharpened like the other long blades.
- Pasta cooked in a forged cooking pot gives back the forged pot instead of a normal one.
- Leeks, jars of leeks and grapefruits have real nutrition values instead of absurd carbohydrates and protein.
- Pasta and rice cooked in a copper saucepan can be split into bowls, giving back the copper saucepan.
- Splitting a pot into clay bowls gives clay bowls of food, and beans, oatmeal, cereal and cake made with a clay bowl give the clay bowl back.
- Opening a pumpkin or sunflower seed packet you made gives back the 25 seeds packing it took, instead of 5; found packets still give 5.
- Boxing ammunition always saves weight: the .44, .357, .38 and shotgun shell boxes weigh 0.8 of their rounds, like the 9mm and .45 boxes, and their cartons ten boxes.
- The Rangers baseball shirt covers the arms, the red baseball cap falls off like the others, the seafood cooler makes cooler sounds, and the metal, copper, gold, silver and tumbler hot drinks and the clay bowl fruit salad have names.

## Java add-on (optional, installed separately)

A few fixes cannot be made in Lua, so they come as a small Java add-on that ships inside this mod and is installed on its own. It is optional: the mod works without it, and a server and its players can each have it or not, in any mix. Each fix can be turned on or off from **ZOMBOID FIXES** in the game's main menu (added by the add-on itself, no mod to enable), or on a server by its line in `java.ini`; the pinned Discussions thread on the Workshop page names them, after the Lua fixes.

- Finishing a craft no longer freezes the game with thousands of items nearby, and the crafting window refreshes faster: each recipe line checks only the items it can use, instead of comparing every nearby item against every type it accepts.
- The crafting window's recipe list no longer grows by hundreds of dead entries every time the window refreshes.
- Each craft of a queued batch (Craft x N) starts without the 100 to 600 ms freeze it had, when the game read every queued craft's ingredients again for every ingredient it checked, and it checks each ingredient it adds once instead of twice.
- A game launched with `-debug` (admins keep it for the Lua console) no longer acts on the hidden Ctrl shortcuts on a server: Ctrl+A spawned a bull (and it is also the inventory's Select All), Ctrl+D killed your character, Ctrl+R / S / V / Z repaired a car, reset your network state, spawned a car or a zombie.
- With PZ Optimization, the loading screen no longer freezes for up to half a minute while joining a server.
- Coming back to an animal pen no longer makes fake eggs, feathers and dung on your screen, or eats food only for you: only the server replays the time the pen was away. The Lua fix "Animal Pens Resync" turns itself off on a computer with this on.
- On the server or in single player, baby animals catch up the time their pen was away once instead of once per animal in the pen, animals and hutches where zones overlap catch up once instead of once per zone, animals that come back after the catch-up no longer stay frozen, and a pen keeps its time away over restarts. The Lua fixes "Baby Animals Catch Up Once" and "Animal Pens Remember Time Away Over Restarts" turn themselves off there.
- Fast forward on the server, in the game's own code: actions that work on animation events (milking, reading, drinking, filling, chopping, reloading) keep pace with the game speed, food warms, cools and cooks and wet things dry at it (cooking in small steps, so food never jumps from half cooked to burnt), and item transfers take vanilla's time at it. With the Fast Timed Actions cheat, event-driven actions such as taking eggs from a hutch do all their work instead of stopping partway. The matching Lua parts of "Multiplayer Fast Forward" turn themselves off there.
- On the server, with the Fast Timed Actions cheat, each batch of an item transfer or grab moves as soon as the server hears of it instead of waiting for its next update (up to a tenth of a second each), so looting a crate takes a moment instead of seconds. The Lua fix "Fast Item Transfers With Fast Timed Actions" turns itself off for players on such a server.
- On the server, what the server puts into or takes out of a bag lying in a car (a cooler in the trunk) or in a crate reaches the players nearby, also when the game's own code makes the change. The Lua fix "Bags In Cars And Furniture Show What The Server Changed" turns itself off there.
- On the server, rain collectors, wells, drying racks and rain-catching items no longer lose their contents after a crash or a restored backup: the file holding their contents is written in one safe step, periodic backups take it at the same moment as the chunk files, and the server saves chunks it changed instead of only when they unload.
- On the server, a timed action whose details can no longer be read (a forge or furnace that moved, a vehicle that is gone) is refused at once instead of leaving the bar stuck at 100%.
- Cars are no longer held to about 122 km/h whatever the car or the server's `SpeedLimit`: the cap of a car you drive is the server's `SpeedLimit` option (nothing changes at 122 or below), and single player has no cap beyond what the car's engine can do. On a server with the add-on, `SpeedLimit` goes up to 200 instead of 150, where every car's engine stops pulling; players without it are sent 150.
- Floor items are removed by their ID: the server told players which floor item to remove by its position in its own list, so a game whose list was in another order kept the picked-up item as a ghost and lost a real one from the screen. Helps where both the server and the player have the add-on.
- On the server, a player's game can only change the details of items it carries or that are within 10 tiles (condition, name, liquid, mod data); a modified game could do it to any container on the loaded map. Roles with the Edit Item permission are not limited.
- The Full Bright admin power uses the game's own no-lighting mode instead of invisible lamps: every level evenly lit, with no steps between tiles.
- On the server, zombies no player is simulating (the far ones) look for a nearby player twice a second instead of ten times: with a horde loaded that check took most of the server's time.
- A radio on your belt or in any other hotbar slot works as in Build 42.22 again: no static, no *bzzt* text, no broadcasts over your head and no battery drain until it is in your hand. Voice chat and typed chat over it work as before; in multiplayer the broadcasts it receives show in the chat window, as in 42.22 (Build 42.23, off by default).
- Hosted games (Host on the main menu) run the add-on on their server too: the game started that server without it, so none of the server-side fixes ran in a hosted game.
- For server admins and hosts, off by default: a server profile (`Zomboid/zfix-server-profile.out`) showing how long the server's updates take, where the time goes (world, Lua by mod and file, packets, chunks, saves) and what it was doing during each lag spike.
- For testing, off by default: log lines, on players' games and on the server, for every zombie that first shows up close to a player or that a player cannot see because the game simulating it sends nothing, to find out why zombies appear next to players on a server.

**Requirements**

- Project Zomboid Build 42.23 (the commands below). Still on Build 42.22.2? Use `42.20` in place of `42.23` in the installer's path: that folder holds the last add-on made for 42.22, which stays as it is. On another build each Java fix checks the game's code first and skips itself (it says so in `ProjectZomboid/ZomboidFixesB42/agent.log`).
- The Zomboid Fixes mod, subscribed and downloaded (the add-on ships inside it).
- On the game: [PZ Optimization](https://github.com/xD3I/PZ_Optimization), installed first by its own guide, including its Steam launch option. The Java add-on loads right after it and uses that same launch option.
- A dedicated server needs neither PZ Optimization nor a launch option (PZ Optimization is not for servers). Windows: PowerShell, built in. Linux: bash and Python 3.

**Install (Windows, the game or a dedicated server).** Close the game, subscribe to the mod and let Steam download it, then paste this into PowerShell (change the drive if your Steam library is elsewhere):

```
powershell -ExecutionPolicy Bypass -File "C:\Program Files (x86)\Steam\steamapps\workshop\content\108600\3800148259\mods\ZomboidFixesB42\42.23\java\install.ps1"
```

It copies the add-on into the game folder (`ProjectZomboid\ZomboidFixesB42\`) and adds it to the game's launcher and the server start files. **On the game, one more step**, or it closes at start: copy the line the installer prints (it is also on the clipboard) into Steam > Project Zomboid > Properties > General > Launch Options, keeping anything you had after `%command%`. With PZ Optimization installed that line is its own launch option, already in place, so there is nothing more to do. A dedicated server needs no launch option.

**Install (Linux, the game or a dedicated server).** Close the game or stop the server, let Steam download the mod, then run the installer with `PZ_DIR` set to the folder that holds `ProjectZomboid64.json` (on a dedicated server the game's jar sits one folder down, in `java/`). The game, from a default Steam library:

```sh
PZ_DIR="$HOME/.steam/steam/steamapps/common/ProjectZomboid" \
  bash "$HOME/.steam/steam/steamapps/workshop/content/108600/3800148259/mods/ZomboidFixesB42/42.23/java/install.bash" install
```

A dedicated server installed with SteamCMD keeps its Workshop downloads in its own folder:

```sh
PZ_DIR=/path/to/server bash /path/to/server/steamapps/workshop/content/108600/3800148259/mods/ZomboidFixesB42/42.23/java/install.bash install
```

It copies the add-on into `<folder>/ZomboidFixesB42/` and adds it to `ProjectZomboid64.json`, which both the game and the server start from, right after PZ Optimization's agent. Linux needs no launch option. Uninstall with `uninstall` in place of `install`.

**After a game update or Steam's Verify integrity**, run the installer again: they reset the launcher file. **Turn a fix off** from ZOMBOID FIXES in the main menu (applies at the next start; the screen also shows a fix the last update skipped), or on a server in `ProjectZomboid\ZomboidFixesB42\java.ini` (set its line to `false`, restart). **Uninstall:** on Windows the same command with ` -Uninstall` at the end, then clear the launch option. Each start writes what it did to `ProjectZomboid\ZomboidFixesB42\agent.log`; a fix whose game code changed in an update switches itself off there instead of breaking anything.

Steam Workshop ID 3800148259, mod ID ZomboidFixesB42. Licensed under the GNU GPL v3, see [LICENSE](LICENSE).
