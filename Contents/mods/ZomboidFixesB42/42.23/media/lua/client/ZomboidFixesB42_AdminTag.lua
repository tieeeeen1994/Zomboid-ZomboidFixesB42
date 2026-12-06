--[[
    Zomboid Fixes B42.20 -- client, admin tag

    The red admin tag over a staff member's head is decided by
    IsoPlayer.calculateShowAdminTag(), which shows it if any of these are on:

        invisible, god mode, ghost mode, noclip, instant timed actions,
        unlimited carry, unlimited endurance, build, farming, fishing, health,
        mechanics, movables, see all, hear all, zombies don't attack

    The admin panel's own help text says "If nothing in the list is selected the red
    Admin tag above your head won't be displayed" -- but the list has nine cheats that
    calculation never looks at: fast move, unlimited ammo, know all recipes, brush
    tool, LootZed, loot log, animal cheats, animal extra values and always day. Turn
    one of those on by itself and nobody can tell.

    Why this is a per-tick override rather than a one-off set: the tag is not stored,
    it is recomputed. IsoGameCharacter.updateInternal() runs every tick for every
    player and does

        if role has Capability.ToggleWriteRoleNameAbove then
            setShowAdminTag(calculateShowAdminTag())
        else
            setShowAdminTag(false)

    so anything set from Lua is overwritten the next frame. It is read back in a
    separate phase, renderlast() -> updateUserName(). IngameState.updateInternal runs
    IsoWorld.update() -- where every character recomputes -- before it fires OnTick,
    and rendering comes after both, so a value set in OnTick is the one that gets
    drawn.

    This runs on each client for every player it can see, because that is where the
    tag is computed and drawn. The cheat flags it reads are the per-player ones that
    ExtraInfoPacket replicates, not the admin panel's client-side globals such as
    ISBuildMenu.cheat, which only describe the local player.

    The AdminTag sandbox option picks the mode: 1 = vanilla (this does nothing, and
    the tag is vanilla's own calculation again from the next tick), 2 = shown for
    every cheat, 3 = never shown.

    42.23 (traced in 42.23.0-RC2, 2026-12-06 / 07): calculateShowAdminTag is gone and
    setShowAdminTag is empty. IsoPlayer.isShowAdminTag() is worked out on every call
    from the cheats (invisible, god mode, noclip, instant actions, unlimited carry /
    endurance, build, farming, fishing, health, mechanics, movables, see all, hear
    all, zombies don't attack; ghost mode no longer counts), and the name drawing
    (IsoGameCharacter.updateUserName ~7313, called from renderlast right before the
    name is drawn, no Lua in between) shows the tag only when

        showMyUsername && role != null
            && role.hasCapability(Capability.ToggleWriteRoleNameAbove)
            && isShowAdminTag()

    So the per-tick override above can no longer work. Both modes are still reached:

    Every Cheat. isShowAdminTag is only asked while the world is drawn, so for a
    player with an admin panel cheat vanilla does not count, one flag vanilla does
    count is raised for exactly that span and nothing else ever sees it. The frame
    is GameWindow.frameStep: logic() (GameClient.update = packets, mouse, keys,
    UIManager.update = clicks, then IngameState.update, which fires OnTick near its
    end), then the world render (IsoGameCharacter.renderlast -> updateUserName ->
    the tag), then OnPostRender (IngameState.renderFrameInternal, right after
    IsoWorld.render), then the UI with OnPreUIDraw. The flag is raised in OnTick,
    the last Lua hook before the world is drawn, and dropped in OnPostRender (and
    OnPreUIDraw, for a frame whose world is not drawn: asleep). The flag is the
    farming cheat (setFarmingCheat; the health cheat when the role lacks
    UseFarmingCheat, IsoGameCharacter.setCheat refuses a cheat the role cannot use).
    In 42.23 Java reads isFarmingCheat only in isShowAdminTag and the player save
    (IsoGameCharacter.save, never on an MP client), and vanilla Lua only in the
    Admin Powers window (UI, drawn after the flag is down); isHealthCheat is read
    by ISDisinfect's complete (server side in MP). setCheat sends nothing; cheats
    reach the server only through sendPlayerExtraInfo, called from clicks handled
    before OnTick. The fishing cheat would be no good (FishingManager's OnTick).
    The tag is drawn only on an MP client (renderlast: GameClient.client), so single
    player is left alone.

    Never. The drawing also needs the role's ToggleWriteRoleNameAbove, which is read
    by nothing else in the game (no CheatType needs it, the client has no other use),
    so each player this client knows is given its own copy of its role without that
    capability (player:setRole, client side only: no packet, and IsoPlayer.setRole's
    revokeCheats only drops cheats whose capability went away, none here). The shared
    roles from getRoles() are never touched: the roles editor (ISModalEditRole) reads
    and saves those, so nothing leaks back to the server. The server replaces a
    player's role with the shared one whenever roles change (RolesPacket,
    PlayerRolePacket, looked up by name, which the copy keeps), and the next tick
    copies it again. Other modes give every copied player its role back.
--]]

ZomboidFixesB42 = ZomboidFixesB42 or {}

local MODE_EVERY = 2
local MODE_NEVER = 3

--- The AdminTag sandbox option: 1 vanilla, 2 every cheat, 3 never.
local function tagMode()
    local vars = SandboxVars and SandboxVars.ZomboidFixesB42
    return vars and tonumber(vars.AdminTag) or 1
end

-- Every cheat in ISAdminPowerUI, plus ghost mode (42.22's calculateShowAdminTag counted it).
local CHEAT_GETTERS = {
    "isInvisible", "isGodMod", "isGhostMode", "isNoClip", "isFastMoveCheat", "isTimedActionInstantCheat",
    "isUnlimitedCarry", "isUnlimitedEndurance", "isUnlimitedAmmo", "isKnowAllRecipes", "isBuildCheat",
    "isFarmingCheat", "isFishingCheat", "isHealthCheat", "isMechanicsCheat", "isMovablesCheat", "canSeeAll",
    "canHearAll", "isZombiesDontAttack", "isCanUseBrushTool", "canUseLootZed", "canUseLootLog", "isAnimalCheat",
    "isAnimalExtraValuesCheat", "isAlwaysDayCheat",
}

-- Counted by isShowAdminTag and read by nothing that runs while the world is drawn (see the header).
local BORROWED = { "FarmingCheat", "HealthCheat" }

local function hasAnyCheat(player)
    for _, getter in ipairs(CHEAT_GETTERS) do
        local method = player[getter]
        if method and method(player) then return true end
    end
    return false
end

-- Every Cheat ---------------------------------------------------------------

local raised = {} -- { player, name } raised this frame

local function raiseFor(player)
    if player:isShowAdminTag() or not hasAnyCheat(player) then return end
    for _, name in ipairs(BORROWED) do
        if not player["is" .. name](player) then
            player["set" .. name](player, true)
            if player["is" .. name](player) then
                table.insert(raised, { player, name })
                return
            end
        end
    end
end

local function lower()
    for i = #raised, 1, -1 do
        local entry = raised[i]
        entry[1]["set" .. entry[2]](entry[1], false)
        raised[i] = nil
    end
end

-- Never ---------------------------------------------------------------------

-- copy -> the role it was made from.
-- ponytail: copies the server later replaced stay here (a few per role change); prune if that ever grows.
local originals = {}
local anyCopies = false

local function strippedCopy(role, capability)
    local copy = Role.new(role:getName())
    copy:setId(role:getId())
    copy:setDescription(role:getDescription())
    copy:setColor(role:getColor())
    copy:setPosition(role:getPosition())
    local all = getCapabilities()
    for i = 0, all:size() - 1 do
        local c = all:get(i)
        if c ~= capability and role:hasCapability(c) then copy:addCapability(c) end
    end
    if role:isReadOnly() then copy:setReadOnly() end -- last: a read-only role takes no capabilities
    originals[copy] = role
    anyCopies = true
    return copy
end

local function setHidden(player, hide, capability)
    local role = player:getRole()
    if not role then return end
    if hide then
        if role:hasCapability(capability) then player:setRole(strippedCopy(role, capability)) end
    elseif originals[role] then
        player:setRole(originals[role])
        originals[role] = nil
    end
end

-- ---------------------------------------------------------------------------

local function eachPlayer(fn)
    -- Everyone this client knows about.
    local online = getOnlinePlayers()
    if online then
        for i = 0, online:size() - 1 do
            local player = online:get(i)
            if player and not instanceof(player, "IsoAnimal") then fn(player) end
        end
    end
    -- Local players (split screen); already in the online list, which does no harm.
    for i = 0, getNumActivePlayers() - 1 do
        local player = getSpecificPlayer(i)
        if player then fn(player) end
    end
end

local function onTick()
    lower() -- a frame whose world and UI were both skipped
    if not isClient() then return end
    local capability = Capability.ToggleWriteRoleNameAbove
    if not capability then return end
    local mode = tagMode()
    local hide = mode == MODE_NEVER
    if hide or anyCopies then
        if not hide then anyCopies = false end -- one pass gives back every copy this client still shows
        eachPlayer(function(player) setHidden(player, hide, capability) end)
    end
    if mode == MODE_EVERY then
        eachPlayer(raiseFor)
    end
end

-- Added at game start so that, of the OnTick handlers, this one runs as late as it can.
Events.OnGameStart.Add(function()
    Events.OnTick.Remove(onTick)
    Events.OnTick.Add(onTick)
end)
Events.OnPostRender.Add(lower)
Events.OnPreUIDraw.Add(lower)
