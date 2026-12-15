--[[
    Zomboid Fixes B42, Java add-on: the main menu's "ZOMBOID FIXES" item and its screen of switches.

    Not a mod file: it ships beside zfix-agent.jar (<game>/ZomboidFixesB42/menu.lua), and the agent's MainMenu patch runs
    it with LuaManager.RunLua at the end of LuaManager.LoadDirBase() (start-up, every Lua reload, joining a game), on
    clients only. So it needs no mod enabled, and it is in no list of Lua files: the multiplayer file check
    (NetChecksum, fed from LoadDirBase's own list) never sees it, and a server without the add-on lets the player in.
    A loose file under media/lua would be checked (the game's SandboxVars.lua exemption compares a lowercased path with
    "SandboxVars.lua", so it never matches) and needs a Java edit of that check to join servers.

    The item sits under PZ Optimization's (or under Options), pushing the rows below it down, as pzopt's own does; pzopt's
    fitMenuColumn fits the column, ours included. Main menu only, not the pause menu: a change applies at the next start.

    Files (<Zomboid>/Lua, read and written through the agent's zfixReadFile / zfixWriteFile, since 42.23.0-RC3 refuses
    getFileReader / getFileWriter to Lua outside a mod folder): ZomboidFixesB42_java_status.txt, written by the agent
    at every start ("Option=on|off|skipped", skipped = the game code it edits has changed), lists the fixes and how they
    run now; ZomboidFixesB42_java.ini, written here on every click, holds the player's switches, which win over the game
    folder's java.ini at the next start. The search box keeps the rows holding every word typed (name, text or java.ini
    name); the rows scroll (mouse wheel, scrollbar). Mouse and keyboard (Escape closes the screen); no controller support.
--]]

if isServer() or not MainScreen or MainScreen.zfixMenuItem then return end
MainScreen.zfixMenuItem = true

local STATUS_FILE = "ZomboidFixesB42_java_status.txt"
local SWITCH_FILE = "ZomboidFixesB42_java.ini"
local ITEM_TEXT = "ZOMBOID FIXES"
local HIDDEN = { MainMenu = true } -- switches the screen does not offer (this screen itself: java.ini only)

local FIXES = {
    HandcraftRecipeCacheLeak = { "Crafting window: no growing recipe cache",
        "The crafting window kept a copy of its whole recipe list that was never cleared, so it grew by hundreds of dead entries every time the window refreshed. It is cleared now." },
    CraftInputItems = { "Crafting checks look only at usable items",
        "Finishing a craft no longer freezes the game with thousands of items nearby, and the crafting window refreshes faster: each recipe line checks only the items it can use, instead of comparing every nearby item against every type it accepts. With this on, the Lua fix \"Smoother Crafting Window\" mostly stops waiting, since refreshes become cheap." },
    CraftQueuedAmount = { "Queued crafts start without a stall",
        "Each craft of a queued batch (Craft x N) froze the game for 100 to 600 ms as it started: for every ingredient it checked, the game read every queued craft's ingredients again. It now reads the queue once each time the queue changes, with the same result." },
    CraftAddInputOnce = { "Queued crafts check each ingredient once",
        "As a queued craft starts, the game checks each ingredient it adds against all the ones before it, and did that whole check twice per ingredient. The second check now reuses the first one's answer." },
    NoDebugShortcuts = { "No hidden Ctrl shortcuts with -debug",
        "A game launched with -debug had hidden shortcuts on a server while Ctrl is held: Ctrl+A spawned a bull (also the inventory's Select All), Ctrl+D killed your character, Ctrl+R / S / V / Z repaired a car, reset your network state, spawned a car or a zombie. They do nothing now. The Lua console and the debug menu stay." },
    PzoptLoadingFreeze = { "No loading screen freeze with PZ Optimization",
        "With PZ Optimization installed, the loading screen stopped drawing for up to half a minute while joining a server, waiting for the mods' load-time Lua. It keeps drawing now. Does nothing without PZ Optimization." },
    AnimalPenClientReplay = { "Animal pens: no replay on your screen",
        "Coming back to an animal pen, your game replayed the hours it was away on its own copy: eggs, feathers and dung that only you saw and could not pick up, food and water that vanished only for you. Now only the server does it. The Lua fix \"Animal Pens Resync\" (sandbox option) repairs that afterwards and turns itself off on this computer while this is on." },
    AnimalPenCatchUp = { "Animal pens: catch-up done right (server)",
        "On the server or in single player: baby animals catch up the hours a pen was away once instead of once per animal in the pen, animals that come back after the pen's catch-up no longer stay frozen and invisible, animals and hutches where animal zones overlap catch up once instead of once per zone, and a pen keeps its time away over server restarts (the game reset it at every restart, so a farm left for months was made up only since the last one). The Lua fixes \"Baby Animals Catch Up Once\" and \"Animal Pens Remember Time Away Over Restarts\" turn themselves off where this is on." },
    TimedActionReject = { "Reject unreadable timed actions (server)",
        "On the server: an action whose arguments cannot be read (a forge or furnace that moved, a vehicle that is gone) is refused at once instead of leaving the player's bar stuck at 100%. The Lua fix \"Unstick Timed Actions\" stays as a backstop for the other causes." },
    FastForwardAnimEvents = { "Fast forward: animation events (server)",
        "On the server: timed actions that work on animation events (milking a litre at a time, reading a page at a time, drinking, filling and emptying, chopping, reloading) kept the pace of normal speed during fast forward. They now follow the game speed, also when it changes in the middle of an action, and are unchanged at normal speed. With the Fast Timed Actions cheat, actions that shrink their events (taking eggs from a hutch) now do all their work instead of stopping partway. The matching Lua part of \"Multiplayer Fast Forward\" turns itself off there." },
    FastForwardItems = { "Fast forward: items (server)",
        "On the server: items updated every 5 real seconds as if the game ran at normal speed, so food warmed, cooled and cooked, and wet things dried, at normal speed during fast forward. They now follow the game speed, and food cooking in a stove is updated in small steps, so it never jumps from half cooked to burnt. Unchanged at normal speed. The Lua cooking catch-up turns itself off there." },
    FastForwardTransfers = { "Fast forward: transfers (server)",
        "On the server: moving items took the same real time whatever the game speed. A transfer started during fast forward is now that much shorter, timed by the game itself; players' games use it instead of the Lua timed-batch path once the server says it has this on." },
    InstantTransfers = { "Instant transfers finish at once (server)",
        "On the server: with the Fast Timed Actions cheat, moving items and picking them up is instant since 42.22, but each batch (one item, or up to 20 light items of one type) still waited for the server's next update, up to a tenth of a second, before the next could start, so looting a crate took seconds. Each batch now moves as soon as the server hears of it. Players' games then leave the Lua fix \"Fast Item Transfers With Fast Timed Actions\" off; with or without the add-on on their side, they get the game's own packets." },
    QuietHotbarRadios = { "Quiet radios on the hotbar (off by default)",
        "Since Build 42.23 a switched-on radio on your belt or in any other hotbar slot counts as held: it plays static, shows *bzzt* and broadcast lines over your head and drains its battery. Now it works as in Build 42.22 again: only a radio in your hand or on your back counts. Voice chat over it is not touched: people are still heard and still hear you. As in 42.22, in multiplayer the broadcasts it receives show in the chat window. The Lua fix \"Quiet Radios On The Hotbar\" (sandbox option) turns itself off on this computer while this is on." },
    BagContentsSync = { "Bags in cars and furniture (server)",
        "On the server: what the server put into or took out of a bag lying in a car (a cooler in the trunk) or in a crate reached nobody, so the bag kept showing its old contents. It now reaches the players nearby, also when the game's own code makes the change. The Lua fix \"Bags In Cars And Furniture Show What The Server Changed\" turns itself off where this is on." },
    ConsistentSaves = { "Consistent saves and backups (server)",
        "On the server: rain collectors, wells, amphoras, drying racks and buckets or pots on the ground lost their contents after a crash or a restored backup, because the chunk files and the file holding those objects' contents (entity_data.bin) no longer matched. That file is now written in one safe step, the periodic backup takes it at the same moment as the chunk files, and the server saves chunks it has changed instead of only when they unload. The Lua fix \"Rain Collectors And Drying Racks Survive Crashes\" still mends saves damaged before." },
    VehicleSpeedLimit = { "Car top speed follows the server's SpeedLimit",
        "No car passes about 122 km/h in the stock game, whatever the car, its engine or the server's SpeedLimit option. With this on, the cap of a car you drive is the server's SpeedLimit (servers at 122 or below see no change) and single player has no cap beyond what the car's engine can do. On a server that also has this on, SpeedLimit goes up to 200 instead of 150, the speed where every car's engine stops pulling; players without the add-on are sent 150 and drive as before. Stock cars top out near 120 to 140 by their engines; faster modded cars, Race Car Tuning and a higher SpeedLimit now work. Driving through bushes and fences slows you as before." },
    GhostFloorItems = { "Floor items removed by ID",
        "When an item is taken off the floor, the server told every player which one by its position in its own list of that tile, and a game whose list was in another order removed a different item: the picked-up item stayed as a ghost you could never pick up, and a real one vanished from your screen. A server with this on also sends the item's ID, and a game with this on removes that item wherever it is. Needs both the server and your game to have it on; with only one, everything works as before." },
    ItemSyncReach = { "Item changes only within reach (server)",
        "On the server: a player's game can tell the server to change an item's condition, name, pages, liquid, clothing holes and mod data, and the server did so for any item in any container on the loaded map. A modified game could break tools or empty bottles in someone else's base from anywhere. The server now accepts such a change only for an item the player carries or one in a container within 10 tiles. Roles with the Edit Item permission are not limited (the admin item editor uses this)." },
    FullBright = { "Full Bright: the game's own no-lighting mode",
        "The Lua admin power Full Bright lights rooms with a grid of invisible lamps, which leaves steps between tiles and has to follow you around. With this on it switches the renderer's own no-lighting mode instead: everything on every level is drawn at full brightness, on your screen only. The Lua power uses it by itself while this is on, and its two lamp options (spacing, radius) are then unused. Does nothing unless you use Full Bright." },
    ZombiePopInLog = { "Zombie pop-in log (testing only)",
        "On a server, writes a line starting with [ZomboidFixesB42] pop-in to console.txt for every zombie your game first hears of while it stands within 25 tiles on a tile you can see: how far, whose game was simulating it, and whether your game had it before; also when a zombie close by jumps more than 3 tiles. When you host, your server also logs when a zombie first reaches a player close by and which zombies near a player the game simulating them has stopped sending. Changes nothing in the game; it is for finding out why zombies appear next to players." },
    ServerProfile = { "Server profile (testing)",
        "When you host a game, its server writes Zomboid/zfix-server-profile.out: how long its updates take, where the time goes (world, Lua by mod and file, packets, chunks, saves) and what it was doing during each lag spike. Changes nothing in the game. Does nothing in single player or when you join someone else's server. A dedicated server has no menu: set ServerProfile=true in its ZomboidFixesB42/java.ini." },
    ZombieOwnerChecks = { "Fewer zombie owner checks (server)",
        "Ten times a second the server checks every loaded zombie that no player's game is simulating (the far ones, usually most of them) for a player close enough to take it over. With thousands of zombies loaded, a horde, that took most of the server's time. Each such zombie is now checked twice a second instead; zombies near players, chasing someone or grabbed are checked as before. Applies to a dedicated server or a game you host." },
    HostedServer = { "Hosted games run these fixes too",
        "Host on the main menu starts the game's server as a separate program, and the game never passed this add-on on to it, so none of the fixes that work on the server side ran in a hosted game. With this on, the hosted server runs the add-on with the same switches as this screen." },
    Verify = { "Verify (testing only)",
        "Also runs the game's own code beside the fixes that have a self-check and writes any difference to console.txt. Costs time: leave it off for play." },
}

local FONT_SMALL = getTextManager():getFontHeight(UIFont.Small)
local FONT_MEDIUM = getTextManager():getFontHeight(UIFont.Medium)
local FONT_LARGE = getTextManager():getFontHeight(UIFont.Large)

-- zfixReadFile / zfixWriteFile: set by the agent (zfix.rt.MenuLua) before it runs this file; getFileReader /
-- getFileWriter throw on 42.23 for Lua that belongs to no mod.
local function readLines(name)
    local text = zfixReadFile(name)
    if not text then return nil end
    local list = {}
    for line in string.gmatch(text, "[^\r\n]+") do
        local id, value = string.match(line, "^%s*([%w_]+)%s*=%s*(%w+)")
        if id then list[#list + 1] = { id = id, value = value } end
    end
    return list
end

local function wrap(text, font, width)
    local lines, line = {}, ""
    for word in string.gmatch(text, "%S+") do
        local try = line == "" and word or (line .. " " .. word)
        if line ~= "" and getTextManager():MeasureStringX(font, try) > width then
            lines[#lines + 1] = line
            line = word
        else
            line = try
        end
    end
    if line ~= "" then lines[#lines + 1] = line end
    return lines
end

-- ------------------------------------------------------------------ the screen

-- The rows: a scrolling panel (mouse wheel, scrollbar) holding one tick box per fix, its note and its text drawn under it.
ZfixFixList = ISPanel:derive("ZfixFixList")

function ZfixFixList:new(x, y, w, h, screen)
    local o = ISPanel.new(self, x, y, w, h)
    o.background = false
    o.screen = screen
    return o
end

function ZfixFixList:createChildren()
    self:addScrollBars()
    self:setScrollChildren(true)
end

function ZfixFixList:onMouseWheel(del)
    local min = math.min(0, self.height - self:getScrollHeight())
    self:setYScroll(math.max(min, math.min(0, self:getYScroll() - del * 48)))
    return true
end

function ZfixFixList:prerender()
    self:setStencilRect(0, 0, self.width, self.height)
    local top, bottom = -self:getYScroll(), -self:getYScroll() + self.height
    for _, fix in ipairs(self.screen.fixes) do
        -- a row's tick box only while the row is in view: children are not clipped by their parent
        fix.box:setVisible(fix.shown and fix.y + fix.box:getHeight() > top and fix.y < bottom)
    end
end

function ZfixFixList:render()
    for _, fix in ipairs(self.screen.fixes) do
        if fix.shown then
            local note, r, g, b = nil, 0.6, 0.6, 0.6
            local running = fix.running ~= "off"
            if fix.on ~= running then
                note, r, g, b = "restart to apply", 1, 0.8, 0.3
            elseif fix.running == "skipped" then
                note, r, g, b = "skipped: the game code it edits has changed", 1, 0.45, 0.45
            end
            if note then
                local x = fix.box:getX() + fix.box:getWidth() + 16
                self:drawText("(" .. note .. ")", x, fix.y + (FONT_MEDIUM - FONT_SMALL) / 2 + 2, r, g, b, 1, UIFont.Small)
            end
            for i, line in ipairs(fix.lines) do
                self:drawText(line, 30, fix.y + FONT_MEDIUM + 6 + (i - 1) * FONT_SMALL, 0.7, 0.7, 0.7, 1, UIFont.Small)
            end
        end
    end
    if self.screen.matches == 0 then
        self:drawText(#self.screen.fixes == 0 and "No fixes listed." or "No fix matches the search.", 0, 0, 0.7, 0.7, 0.7, 1, UIFont.Small)
    end
    self:clearStencilRect()
end

ZfixMenuScreen = ISPanel:derive("ZfixMenuScreen")

function ZfixMenuScreen:new(w, h)
    local o = ISPanel.new(self, 0, 0, w, h)
    o.background = true
    o.backgroundColor = { r = 0, g = 0, b = 0, a = 0.92 }
    o.borderColor = { r = 0, g = 0, b = 0, a = 0 }
    return o
end

function ZfixMenuScreen:createChildren()
    self.fixes = {}
    local status = readLines(STATUS_FILE)
    local chosen = {}
    for _, e in ipairs(readLines(SWITCH_FILE) or {}) do chosen[e.id] = e.value == "true" end
    for _, e in ipairs(status or {}) do
        if not HIDDEN[e.id] then
            local on = chosen[e.id]
            if on == nil then on = e.value ~= "off" end
            local text = FIXES[e.id] or { e.id, "" }
            self.fixes[#self.fixes + 1] = { id = e.id, running = e.value, on = on, name = text[1], desc = text[2],
                find = string.lower(e.id .. " " .. text[1] .. " " .. text[2]) }
        end
    end

    local pad = math.floor(self.width * 0.08)
    self.textX, self.textW = pad, math.min(self.width - 2 * pad, 1100)
    local y = math.floor(self.height * 0.06)
    self.titleY = y
    y = y + FONT_LARGE + 8
    self.intro = wrap(status and "The optional Java add-on's fixes on this computer. A change applies the next time you start the game; a server keeps its own java.ini."
        or "The Java add-on found no status file in Zomboid/Lua. Start the game once more; if this stays, see agent.log in the game's ZomboidFixesB42 folder.",
        UIFont.Small, self.textW)
    self.introY = y
    y = y + #self.intro * FONT_SMALL + 12

    local entryH = FONT_MEDIUM + 8
    self.search = ISTextEntryBox:new("", self.textX, y, math.min(self.textW, 500), entryH)
    self.search.font = UIFont.Medium
    self.search:initialise()
    self.search:instantiate()
    self.search:setClearButton(true)
    self.search:setPlaceholderText("Search fixes")
    self.search.target = self
    self.search.onTextChangeFunction = ZfixMenuScreen.layout
    self:addChild(self.search)
    y = y + entryH + 16

    local btnH = FONT_MEDIUM + 10
    local bottomPad = math.floor(self.height * 0.05)
    self.back = ISButton:new(self.textX, self.height - btnH - bottomPad, 120, btnH, "BACK", self, ZfixMenuScreen.close)
    self.back:initialise()
    self.back.font = UIFont.Medium
    self:addChild(self.back)

    self.list = ZfixFixList:new(self.textX, y, self.textW + 20, self.back:getY() - 16 - y, self)
    self.list:initialise()
    self:addChild(self.list)
    for i, fix in ipairs(self.fixes) do
        local box = ISTickBox:new(0, 0, FONT_MEDIUM + 4, FONT_MEDIUM + 4, "", self, ZfixMenuScreen.onTick, i)
        box:initialise()
        box.font = UIFont.Medium
        self.list:addChild(box)
        box:addOption(fix.name)
        box:setSelected(1, fix.on)
        box:setWidthToFit()
        fix.box = box
        fix.lines = wrap(fix.desc, UIFont.Small, self.textW - 30)
    end
    self:layout()
end

-- Rows matching every word of the search (name, text or java.ini name), one under the other.
function ZfixMenuScreen:layout()
    local words = {}
    for w in string.gmatch(string.lower(self.search and self.search:getInternalText() or ""), "%S+") do words[#words + 1] = w end
    local y = 0
    self.matches = 0
    for _, fix in ipairs(self.fixes) do
        fix.shown = true
        for _, w in ipairs(words) do
            if not string.find(fix.find, w, 1, true) then fix.shown = false break end
        end
        if fix.shown then
            self.matches = self.matches + 1
            fix.y = y
            fix.box:setY(y)
            y = y + FONT_MEDIUM + 6 + #fix.lines * FONT_SMALL + 14
        end
    end
    self.list:setScrollHeight(y)
    self.list:setYScroll(0)
end

function ZfixMenuScreen:onTick(index, selected, fixIndex)
    self.fixes[fixIndex].on = selected
    local text = {
        "# Written by the main menu's ZOMBOID FIXES screen. Read by the Java add-on at game start; these lines win over\r\n",
        "# java.ini in the game folder. Delete this file to go back to java.ini.\r\n",
    }
    for _, fix in ipairs(self.fixes) do
        text[#text + 1] = fix.id .. "=" .. tostring(fix.on) .. "\r\n"
    end
    zfixWriteFile(SWITCH_FILE, table.concat(text))
end

function ZfixMenuScreen:render()
    ISPanel.render(self)
    self:drawText("ZOMBOID FIXES", self.textX, self.titleY, 1, 1, 1, 1, UIFont.Large)
    for i, line in ipairs(self.intro) do
        self:drawText(line, self.textX, self.introY + (i - 1) * FONT_SMALL, 0.8, 0.8, 0.8, 1, UIFont.Small)
    end
end

function ZfixMenuScreen:close()
    local ms = MainScreen.instance
    self:setVisible(false)
    if self.parent then self.parent:removeChild(self) end
    if ms then
        ms.zfixScreen = nil
        if ms.bottomPanel then ms.bottomPanel:setVisible(true) end
    end
end

local function openScreen()
    local ms = MainScreen.instance
    if not ms or (ms.delay or 0) > 0 then return end
    getSoundManager():playUISound("UIActivateMainMenuItem")
    if ms.zfixScreen then ms.zfixScreen:close() end
    local s = ZfixMenuScreen:new(getCore():getScreenWidth(), getCore():getScreenHeight())
    s:initialise()
    ms:addChild(s)
    s:bringToTop()
    ms.zfixScreen = s
    if ms.bottomPanel then ms.bottomPanel:setVisible(false) end
end

-- ------------------------------------------------------------------ the main-menu item

local function addItem(self)
    if self.inGame or not self.optionsOption or not self.bottomPanel or self.zfixMenuOption then return end
    local above = self.pzoptMenuOption or self.optionsOption
    local h = FONT_LARGE + 8 * 2
    local y = above:getBottom()
    for _, child in pairs(self.bottomPanel:getChildren()) do
        if child.Type == "ISLabel" and child ~= above and child:getY() >= y then
            child:setY(child:getY() + h)
        end
    end
    local label = ISLabel:new(self.optionsOption:getX(), y, h, ITEM_TEXT, 1, 1, 1, 1, UIFont.Large, true)
    label.internal = "ZFIX_MENU"
    label:initialise()
    label.onMouseDown = openScreen
    label.fade = UITransition.new()
    label.fade:setFadeIn(false)
    label.prerender = MainScreen.prerenderBottomPanelLabel
    label:setVisible(self.optionsOption:isVisible())
    label:setWidth(math.max(self.bottomPanel:getWidth(), getTextManager():MeasureStringX(UIFont.Large, ITEM_TEXT)))
    self.bottomPanel:setHeight(self.bottomPanel:getHeight() + h)
    self.bottomPanel:addChild(label)
    self.zfixMenuOption = label
end

local stockInstantiate = MainScreen.instantiate
function MainScreen:instantiate(...)
    stockInstantiate(self, ...)
    local ok, err = pcall(addItem, self)
    if not ok then print("[ZomboidFixesB42] menu item failed: " .. tostring(err)) end
end

-- the stock column shows its rows only once the intro has played: the item follows Options
local stockPrerender = MainScreen.prerender
function MainScreen:prerender(...)
    stockPrerender(self, ...)
    local label = self.zfixMenuOption
    if label and self.optionsOption and label:isVisible() ~= self.optionsOption:isVisible() then
        label:setVisible(self.optionsOption:isVisible())
    end
    if self.zfixScreen and self.bottomPanel and self.bottomPanel:isVisible() then self.bottomPanel:setVisible(false) end
end

local stockKeyRelease = MainScreen.onKeyRelease
function MainScreen:onKeyRelease(key, ...)
    if key == Keyboard.KEY_ESCAPE and self.zfixScreen then
        self.zfixScreen:close()
        return
    end
    return stockKeyRelease(self, key, ...)
end
