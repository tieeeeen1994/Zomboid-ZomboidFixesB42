--[[
    Zomboid Fixes B42.20 -- client, Full Bright admin power

    Vanilla's Always Day admin power only lights the outdoors: ClimateManager
    getDayLightStrength / getAmbient / getNightStrength return day values while the
    local player has isAlwaysDayCheat, and RenderSettings feeds that ambient to the
    native lighting (LightingJNI.stateEndFrame). Indoors the native lighting only
    lights a square from windows, room lights (IsoRoomLight: the room's switch on and
    power) and light sources, so rooms stay dark day and night.

    What does not work from Lua: FBORenderChunk.NoLighting and ForceSkyLightLevel are
    debug-only options (BooleanDebugOption.getValue returns the default without
    -debug); IsoRoomLight is not exposed and follows the room's switch and power;
    per-square lighting (square:setVertLight / getLightInfo) is overwritten by the
    native update and the chunk renders are cached (FBORenderLevels).

    What does: IsoLightSource (exposed) added with getCell():addLamppost(light).
    LightingJNI.checkLights sends each one to the native lighting (addLight: radius
    capped at 20, colour r * 2 clamped to 1, falloff (1 - d / radius)^2, blocked by
    walls) and drops it from the cell's list once it is outside every player's loaded
    area (isInBounds); removeLamppost(light) sets its life to 0 and it is dropped on
    the next update. Lights live on this client only, nothing is sent.

    So Full Bright turns Always Day on for the outdoors and puts a white light every
    few tiles (sandbox AdminFullBrightSpacing) through each rectangle of every room
    (RoomDef rects, from IsoMetaGrid.getRoomsIntersecting) within RANGE tiles of the
    player, on squares that are loaded, each reaching AdminFullBrightRadius tiles. The
    native lighting lights each square on its own, so a short reach shows as steps
    between neighbouring squares (one half of a two-tile table darker than the other);
    a longer reach or closer lights even it out.
    Below the street (level -1 and lower) Always Day does nothing and a dug tunnel or a
    sewer (Sewers Under Every Town / Sewars) is no room, so there the player's own level
    is cut into blocks of AdminFullBrightSpacing tiles within BELOW_RANGE and each block
    gets one light per quarter, on the floor square nearest that quarter's centre that
    has no room (rooms are lit as above). A block's choice is kept and looked at again after
    BELOW_RECHECK_MS, a few blocks per refresh, since digging changes it; a block not
    wholly loaded is never kept. The set is rebuilt when the player has
    moved MOVE_TILES or changed floor, and every REFRESH_MS, which also puts back
    lights the engine dropped and follows a change of either option.
    Always Day keeps its own tick: while Full Bright is on, the Always Day option
    reads and saves the admin's own choice, and that choice is put back when Full
    Bright goes off. Full Bright borrows the player's Always Day cheat flag
    (CheatType.ALWAYS_DAY), which is more than the climate: sendPlayerExtraInfo sends
    it to the server (ExtraInfoPacket), which saves it with the player (IsoGameCharacter
    save writes the cheat set; single player saves the local copy) and echoes the
    packet back to the owner too (sendToClients, firing RefreshCheats); and the faded
    cheat list in the bottom right corner (ISVersionWaterMark's WaterMarkUI:render,
    one IGUI_CheatPanel_<tooltip> line per isCheatSet) lists it as Always Day. So the
    global sendPlayerExtraInfo is wrapped to send the admin's own choice while Full
    Bright is on (the server never learns of Full Bright), RefreshCheats sets the flag
    again at once when the echo clears it, and the corner list shows Full Bright in
    place of Always Day (both lines when the admin's own Always Day is on too).
    Full Bright and the own choice are saved on every change to
    Zomboid/Lua/ZomboidFixesB42_FullBright.ini, per server and account (single
    player: per save), and put back at game start: vanilla only restores Admin Powers
    in single player (CheatPanel.ini, written on the window's Save, not by the hotbar).
    In single player the own choice also replaces the flag the save kept.

    Side effects, as with Always Day: the lit squares count as lit for this client's
    zombies looking at this admin (IsoZombie.updateVisionRadius) and for reading.

    Gate: the Admin Powers rule (single player: -debug; multiplayer: an admin power
    role with Capability.ClimateManager, Always Day's capability), checked every tick.
    With the sandbox option off, the option is left out of the Admin Powers window
    (ISAdminPowerUI adds every OptionList entry the role allows, so its addOption* are
    wrapped) and the hotbar greys its toggle out (option.zfixEnabled).
    ZomboidFixesB42_AdminHotbarActions.lua makes a hotbar toggle of every Admin
    Powers option, added before or after it.

    With the Java add-on's FullBright fix on (ZomboidFixesB42.javaFixOn, this
    computer's status file) no lamps are placed: getDebugOptions():setBoolean(
    "ZomboidFixesB42.FullBright", on) flips a switch in the add-on that makes the
    game's own FBORenderChunk.NoLighting option read true, so everything is drawn at
    full brightness by the renderer itself, on every level. That name is no debug
    option, so without the add-on the call does nothing. Always Day, the saved state
    and the corner list work as above; the spacing and radius options are unused.
    The switch only changes how the world is drawn: the game's light level stays
    dark, so reading and other light checks get no help (the user's choice,
    2026-11-30: no light power with the Java version).
    Not with PZ Optimization's per-pixel lighting (its option pixelLight, off by
    default, read at launch): there the chunk textures are drawn unlit and
    pzopt.PixelLight lights them per pixel from the native light, without asking for
    NoLighting, so the switch would leave the world dark. The lamps are placed then
    (they are native light); getPerformance():getPzoptOption exists only with PZ
    Optimization (read in its release 2585ec6a, 2026-12-22).
--]]

require "ISUI/AdminPanel/ISAdminPowerUI"
require "ISUI/ISVersionWaterMark"

local OPTION_ID = "ZomboidFixesB42_FullBright"
-- How far from the player, in tiles, rooms are lit.
local RANGE = 45
-- Tiles between two lights in a room, and each light's radius in tiles (the engine
-- caps it at 20), when the sandbox options are missing. Walls stop each light at its
-- room, so the cost is mostly the number of lights: 8 gives most house rooms one, and
-- the full radius keeps that one light's far corners lit.
local DEFAULT_SPACING = 8
local DEFAULT_RADIUS = 20
local MAX_RADIUS = 20
-- The lights are rebuilt after this many tiles of movement...
local MOVE_TILES = 4
-- ...or this often.
local REFRESH_MS = 3000
-- Below the street: how far, in tiles, floor squares are lit (each block is up to
-- spacing x spacing squares looked up, so this is smaller than RANGE), how long a
-- block's chosen square is kept, and how many kept blocks are looked at again per
-- refresh (blocks never looked at are always done).
local BELOW_RANGE = 24
local BELOW_RECHECK_MS = 20000
local BELOW_RECHECKS = 6

local function isEnabled()
    local vars = SandboxVars and SandboxVars.ZomboidFixesB42
    return vars ~= nil and vars.AdminFullBright == true
end

local function intOption(name, default, min, max)
    local vars = SandboxVars and SandboxVars.ZomboidFixesB42
    local value = vars and tonumber(vars[name])
    if not value then return default end
    return math.max(min, math.min(max, math.floor(value)))
end

local function spacing()
    return intOption("AdminFullBrightSpacing", DEFAULT_SPACING, 1, 20)
end

local function radius()
    return intOption("AdminFullBrightRadius", DEFAULT_RADIUS, 1, MAX_RADIUS)
end

local function isAllowed(player)
    if not player or player:isDead() then return false end
    if isDebugEnabled() then return true end
    if not isClient() then return false end
    local role = player:getRole()
    return role ~= nil and role:hasAdminPower() and role:hasCapability(Capability.ClimateManager)
end

local active = false
-- The admin's own Always Day setting while Full Bright holds it on.
local ownAlwaysDay = false
-- False from world load until the saved state is put back at game start: vanilla's
-- own restore runs first (CheatPanel.ini, single player) and must not overwrite it.
local restored = false
-- ["x,y,z"] = IsoLightSource
local lights = {}
-- The cell the lights were added to, and their radius.
local lightsCell = nil
local lightsRadius = nil
local lastX, lastY, lastZ, lastRefresh = nil, nil, nil, 0
-- Below the street: ["bx,by,z"] = { at = ms, loaded = bool, x, y } (x nil: no floor
-- in the block), for blocks of belowStep tiles.
local belowBlocks = {}
local belowStep = nil

-- The floor squares without a room nearest the centre of each quarter of block bx,
-- by at level z, as { {x, y}, ... } (empty if none), and whether the whole block is
-- loaded (else it is not kept). One light per quarter: a single light per block left
-- its far corners dim, and walls cut it off from the tunnel next door.
local function pickBelow(cell, bx, by, z, step)
    local x0, y0 = bx * step, by * step
    local x1, y1 = x0 + step - 1, y0 + step - 1
    local loaded = cell:getChunkForGridSquare(x0, y0, 0) ~= nil and cell:getChunkForGridSquare(x1, y0, 0) ~= nil
        and cell:getChunkForGridSquare(x0, y1, 0) ~= nil and cell:getChunkForGridSquare(x1, y1, 0) ~= nil
    local points = {}
    for qx = 0, 1 do
        for qy = 0, 1 do
            local qx0 = x0 + math.floor(qx * step / 2)
            local qx1 = x0 + math.floor((qx + 1) * step / 2) - 1
            local qy0 = y0 + math.floor(qy * step / 2)
            local qy1 = y0 + math.floor((qy + 1) * step / 2) - 1
            local cx, cy = (qx0 + qx1) / 2, (qy0 + qy1) / 2
            local bestX, bestY, bestD = nil, nil, nil
            for x = qx0, qx1 do
                for y = qy0, qy1 do
                    local sq = cell:getGridSquare(x, y, z)
                    if sq and sq:getFloor() and not sq:getRoom() then
                        local d = (x - cx) * (x - cx) + (y - cy) * (y - cy)
                        if not bestD or d < bestD then
                            bestX, bestY, bestD = x, y, d
                        end
                    end
                end
            end
            if bestX then points[#points + 1] = { bestX, bestY } end
        end
    end
    return points, loaded
end

-- Adds to `wanted` one light per block of the player's level below the street.
local function addBelow(cell, px, py, pz, step, wanted)
    if step ~= belowStep then
        belowBlocks = {}
        belowStep = step
    end
    local now = getTimestampMs()
    local bx0, bx1 = math.floor((px - BELOW_RANGE) / step), math.floor((px + BELOW_RANGE) / step)
    local by0, by1 = math.floor((py - BELOW_RANGE) / step), math.floor((py + BELOW_RANGE) / step)
    local rechecks = 0
    local keep = {}
    for bx = bx0, bx1 do
        for by = by0, by1 do
            local key = bx .. "," .. by .. "," .. pz
            local block = belowBlocks[key]
            -- A partly loaded block is looked at again on every refresh.
            local redo = not block or not block.loaded
            if not redo and now - block.at >= BELOW_RECHECK_MS and rechecks < BELOW_RECHECKS then
                rechecks = rechecks + 1
                redo = true
            end
            if redo then
                local points, loaded = pickBelow(cell, bx, by, pz, step)
                block = { at = now, loaded = loaded, points = points }
            end
            keep[key] = block
            for _, p in ipairs(block.points) do
                wanted[p[1] .. "," .. p[2] .. "," .. pz] = { p[1], p[2], pz }
            end
        end
    end
    -- Blocks out of range (or on another level) are dropped.
    belowBlocks = keep
end

-- The Java add-on's FullBright fix lights everything in the renderer; then no lamps.
-- PZ Optimization's per-pixel lighting ignores it, so the lamps stay there.
local function javaLights()
    if not (ZomboidFixesB42 and ZomboidFixesB42.javaFixOn and ZomboidFixesB42.javaFixOn("FullBright")) then return false end
    local performance = getPerformance()
    return not (performance.getPzoptOption and performance:getPzoptOption("pixelLight") == "true")
end

local function setEngineFullBright(on)
    if javaLights() then getDebugOptions():setBoolean("ZomboidFixesB42.FullBright", on) end
end

local function clearLights()
    local cell = getCell()
    if cell and cell == lightsCell then
        for _, light in pairs(lights) do
            cell:removeLamppost(light)
        end
    end
    lights = {}
    lastX = nil
end

local function refresh(player)
    local cell = getCell()
    if not cell then return end
    -- Leaving a game and starting another keeps this file's state, not the old cell.
    if cell ~= lightsCell then
        lights = {}
        belowBlocks = {}
        lightsCell = cell
    end
    -- A light's radius is fixed once added, so a new radius means new lights.
    local r = radius()
    if r ~= lightsRadius then
        for _, light in pairs(lights) do
            cell:removeLamppost(light)
        end
        lights = {}
        lightsRadius = r
    end
    local step = spacing()
    local px, py, pz = math.floor(player:getX()), math.floor(player:getY()), math.floor(player:getZ())
    lastX, lastY, lastZ, lastRefresh = px, py, pz, getTimestampMs()

    local rooms = ArrayList.new()
    getWorld():getMetaGrid():getRoomsIntersecting(px - RANGE, py - RANGE, RANGE * 2, RANGE * 2, rooms)
    local wanted = {}
    for i = 0, rooms:size() - 1 do
        local room = rooms:get(i)
        local z = room:getZ()
        local rects = room:getRects()
        for j = 0, rects:size() - 1 do
            local rect = rects:get(j)
            local rx, ry, w, h = rect:getX(), rect:getY(), rect:getW(), rect:getH()
            local nx = math.max(1, math.ceil(w / step))
            local ny = math.max(1, math.ceil(h / step))
            for ix = 0, nx - 1 do
                local x = rx + math.floor((ix + 0.5) * w / nx)
                for iy = 0, ny - 1 do
                    local y = ry + math.floor((iy + 0.5) * h / ny)
                    -- An unloaded square's light would be dropped at once and added again.
                    if cell:getGridSquare(x, y, z) then
                        wanted[x .. "," .. y .. "," .. z] = { x, y, z }
                    end
                end
            end
        end
    end
    if pz < 0 then
        addBelow(cell, px, py, pz, step, wanted)
    end

    local gone = {}
    for key, light in pairs(lights) do
        if not wanted[key] then gone[#gone + 1] = key end
    end
    for _, key in ipairs(gone) do
        cell:removeLamppost(lights[key])
        lights[key] = nil
    end

    local list = cell:getLamppostPositions()
    for key, pos in pairs(wanted) do
        local light = lights[key]
        if not light or not list:contains(light) then
            light = IsoLightSource.new(pos[1], pos[2], pos[3], 1, 1, 1, r)
            cell:addLamppost(light)
            lights[key] = light
        end
    end
end

local function setActive(player, on)
    if on == active then return end
    active = on
    if on then
        ownAlwaysDay = player:isAlwaysDayCheat()
        player:setAlwaysDayCheat(true)
        lastX = nil
        setEngineFullBright(true)
    else
        setEngineFullBright(false)
        clearLights()
        if player then
            player:setAlwaysDayCheat(ownAlwaysDay)
            if isClient() then sendPlayerExtraInfo(player) end
        end
    end
end

-- Saved state: one line per server and account (single player: per save),
-- "<key>=<Full Bright>,<own Always Day>".
local STATE_FILE = "ZomboidFixesB42_FullBright.ini"

local function stateKey(player)
    if isClient() then
        return getServerIP() .. "_" .. getServerPort() .. "_" .. tostring(player:getUsername())
    end
    return "SP_" .. tostring(getWorld():getWorld())
end

local function readStates()
    local states, order = {}, {}
    local reader = getFileReader(STATE_FILE, false)
    if not reader then return states, order end
    while true do
        local line = reader:readLine()
        if not line then break end
        local key, on, own = string.match(line, "^(.*)=(%a+),(%a+)$")
        if key then
            if not states[key] then order[#order + 1] = key end
            states[key] = { on = on == "true", own = own == "true" }
        end
    end
    reader:close()
    return states, order
end

local function saveState(player)
    if not restored or not player then return end
    local key = stateKey(player)
    local states, order = readStates()
    local own = ownAlwaysDay
    if not active then own = player:isAlwaysDayCheat() end
    local old = states[key]
    if old and old.on == active and old.own == own then return end
    if not old then order[#order + 1] = key end
    states[key] = { on = active, own = own }
    local writer = getFileWriter(STATE_FILE, true, false)
    for _, k in ipairs(order) do
        writer:write(k .. "=" .. tostring(states[k].on) .. "," .. tostring(states[k].own) .. "\n")
    end
    writer:close()
end

local option = ISAdminPowerUI.AddOption(OPTION_ID, "right", Capability.ClimateManager,
    function(self)
        return active
    end,
    function(self, selected)
        local player = self.player or getPlayer()
        if selected and not (isEnabled() and isAllowed(player)) then return end
        setActive(player, selected == true)
        saveState(player)
    end
)

if option then
    option.zfixEnabled = isEnabled

    -- The window is built from OptionList whenever it opens; the sandbox option is
    -- only known in game, so it is left out there rather than never registered.
    for _, name in ipairs({ "addOptionLeft", "addOptionRight" }) do
        local vanilla = ISAdminPowerUI[name]
        ISAdminPowerUI[name] = function(self, opt, ...)
            if opt == option and not isEnabled() then return end
            return vanilla(self, opt, ...)
        end
    end
end

-- While Full Bright holds Always Day on, the Always Day option shows and keeps the
-- admin's own setting.
local alwaysDay = ISAdminPowerUI.OptionById and ISAdminPowerUI.OptionById.AlwaysDay
if alwaysDay and option then
    local vanillaGet, vanillaSet = alwaysDay.getValue, alwaysDay.setValue
    alwaysDay.getValue = function(self)
        if active then return ownAlwaysDay end
        return vanillaGet(self)
    end
    alwaysDay.setValue = function(self, selected)
        if active then
            ownAlwaysDay = selected == true
            vanillaSet(self, true)
        else
            vanillaSet(self, selected)
        end
        saveState(self.player or getPlayer())
    end
end

-- The server (and its save) gets the admin's own Always Day, never Full Bright's.
local vanillaSendExtraInfo = sendPlayerExtraInfo
sendPlayerExtraInfo = function(player, ...)
    if active and player ~= nil and player == getPlayer() then
        player:setAlwaysDayCheat(ownAlwaysDay)
        vanillaSendExtraInfo(player, ...)
        player:setAlwaysDayCheat(true)
        return
    end
    return vanillaSendExtraInfo(player, ...)
end

-- The server echoes that packet back, which clears the flag; set it again before the
-- climate next reads it.
Events.RefreshCheats.Add(function()
    if not active then return end
    local player = getPlayer()
    if player and not player:isAlwaysDayCheat() and isAllowed(player) then
        player:setAlwaysDayCheat(true)
    end
end)

-- The faded cheat list in the bottom right corner: Full Bright, not Always Day.
if WaterMarkUI and option then
    local vanillaRender = WaterMarkUI.render
    -- Another wrapper (AdminPowersWatermark, outside this one) may have put its own
    -- drawTextRight on the panel: draw through it and put it back afterwards.
    local function draw(self, ...)
        if not active then return vanillaRender(self, ...) end
        local alwaysDayText = getText("IGUI_CheatPanel_AlwaysDay")
        local step = getTextManager():getFontHeight(UIFont.NewSmall) + 3
        local shift = 0
        local outer = rawget(self, "drawTextRight")
        local drawTextRight = self.drawTextRight
        self.drawTextRight = function(panel, text, x, y, ...)
            if text == alwaysDayText then
                if ownAlwaysDay then
                    drawTextRight(panel, text, x, y, ...)
                    shift = shift - step
                end
                return drawTextRight(panel, option.text, x, y + shift, ...)
            end
            return drawTextRight(panel, text, x, y + shift, ...)
        end
        local ok, err = pcall(vanillaRender, self, ...)
        self.drawTextRight = outer
        if not ok then error(err) end
    end
    WaterMarkUI.render = draw
end

local function onTick()
    if not active then return end
    local player = getPlayer()
    if not isEnabled() or not isAllowed(player) then
        setActive(player, false)
        return
    end
    -- A respawn, or the server's copy of the flags, can turn it off underneath.
    if not player:isAlwaysDayCheat() then player:setAlwaysDayCheat(true) end
    if javaLights() then return end
    local x, y, z = player:getX(), player:getY(), math.floor(player:getZ())
    if lastX == nil or z ~= lastZ or math.abs(x - lastX) >= MOVE_TILES or math.abs(y - lastY) >= MOVE_TILES
            or getTimestampMs() - lastRefresh >= REFRESH_MS then
        refresh(player)
    end
end

Events.OnTick.Add(onTick)

-- Leaving a game and loading another (single player) keeps this file's state.
Events.OnInitWorld.Add(function()
    setEngineFullBright(false)
    active = false
    restored = false
    lights = {}
    lightsCell = nil
    lightsRadius = nil
    belowBlocks = {}
    lastX = nil
end)

-- Put the saved state back; runs after vanilla's own restore (registered earlier).
Events.OnGameStart.Add(function()
    local player = getPlayer()
    local state = player and readStates()[stateKey(player)]
    if state then
        -- Single player: the save kept the flag as it was, Full Bright's included. In
        -- multiplayer the server's copy (sent with the own choice) is already right.
        if not isClient() then
            if active then
                ownAlwaysDay = state.own
            else
                player:setAlwaysDayCheat(state.own)
            end
        end
        setActive(player, state.on and isEnabled() and isAllowed(player))
    end
    restored = true
end)
