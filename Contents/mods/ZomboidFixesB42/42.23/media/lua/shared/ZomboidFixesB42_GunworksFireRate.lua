--[[
    Zomboid Fixes B42 -- shared, Gunworks full auto keeps its rate of fire at low frame rates (beta)

    Gunworks (workshop 3722064198) gives a registered gun a rate of fire (RateOfFire.RegisterWeapon, rpm) and gates
    each shot in RateOfFire.canFire, called from its Attack hook (RAFattackHook, CustomSystemHooks.lua):

        local nextAllowed = RateOfFire.lastFireTime[playerId] or 0
        if now >= nextAllowed then
            local newNext = nextAllowed + intervalMs
            if newNext < now then newNext = now + intervalMs end   -- a late shot drops what it owed

    That gate can only slow a gun down. How fast the game offers a shot is set by frames (42.22.2, traced 2026-12-11):
    - IsoPlayer.updateInternal calls AttemptAttack, and so the Lua Attack hook, at most once per player update, and
      only while CanAttack() (no attack animation playing, not racking) and the recoil delay is spent.
    - A shot that passes sets initiateAttack; the player's actiongroup enters the "ranged" substate on its next
      update (aim/to_ranged.xml), whose node plays Bob_AttackRifle / Bob_AttackHandgun (Gunworks' FirearmRealAuto.xml
      / HandgunRealAuto.xml) with the bullet at AttackCollisionCheck (TimePc 0.001,
      CombatManager.attackCollisionCheck, which fires OnWeaponSwingHitPoint first). The substate leaves on
      ActiveAnimFinishing (ranged/transitionOut.xml); Gunworks' clips are sped up so far that their 0.15 s blend out
      is longer than the clip, so that comes on the next update. Only then is the player back in aim.
    So each round costs a few frames whatever the rpm: about 3-4, which is ~900-1200 rpm at 60 fps and ~450-600 at
    30 (from the code, not measured). A 600 rpm gun keeps up at 60 fps, faster ones and lower frame rates fall behind,
    and the game has no way to fire two rounds in one frame.

    This pays the missed rounds with the next shot, the usual fixed-timestep catch-up: while the trigger stays down on
    the same gun in RealAuto, a wrapper of RateOfFire.canFire keeps when the next round was due and counts how many
    whole intervals the real shot came late (at most MAX_EXTRA). That shot then fires them as extra projectiles:
    - MaxHitCount x (1 + owed) for that shot, so each owed round can hit a target of its own, rolled and damaged by
      vanilla like any hit (CombatManager.calculateHitInfoList keeps the first MaxHitCount valid ballistics targets;
      the canFire wrapper raises it before Gunworks calls DoAttack -> pressedAttack, which builds the shot's list, and
      OnWeaponSwingHitPoint sets it again before attackCollisionCheck builds it anew; back on the next OnTick).
      In MP each extra target is its own hit in the hit packet, and the server rolls players and animals with its own
      copy as usual. The hits per second equal a high frame rate player's at the gun's rpm, which is what the
      server's AntiCheatHitWeapon measures (ProjectileCount x MaxHitCount hits per 150 ms, over 450 ms).
    - rounds with no target of their own (one zombie in front, MaxHitCount targets per round) go into the first hit:
      its damage x (1 + rest), rest = 1 + owed - ceil(targets / MaxHitCount), targets = the size of the hit list
      pressedAttack built (IsoGameCharacter.getHitInfoList, still that list when OnWeaponSwingHitPoint fires, the
      targets of a moment before the bullet). MinDamage / MaxDamage are raised in OnWeaponSwingHitPoint, which fires
      before any hit is rolled, and put back at the first OnWeaponHitCharacter of that gun (fired inside
      IsoGameCharacter.Hit, after that hit's damage was rolled) or the next OnTick. In MP a client's damage on a
      zombie is kept when 0-200 (fields/hit/Hit.process, isHitRolledByClient = IsoZombie); for anything else the
      server raises its own gun the same way, from CMD_GUNWORKS_EXTRA_ROUNDS {itemId, n, rest}, for that player's next
      hit packet (PlayerHitPacket.processServer fires OnWeaponSwingHitPoint with the server's item right before it
      rolls). PlayerHit goes out at IMMEDIATE priority and a ClientCommand at HIGH, so the command usually arrives
      after the shot's own hit packet: the server's part lands on the following shot.
    - Gunworks' spread grows once per owed round (RateOfFire.applySpreadOnShot);
    - the owed rounds leave the magazine (and Gunworks' AmmoList of round types): single player on the next OnTick,
      after vanilla's onShoot took the shot's own; in MP the server takes them when the command arrives (keeping one
      for onShoot), since it owns the count (vanilla onShoot only lowers it when not isClient), and syncs the gun back
      (syncHandWeaponFields carries the count and modData). The server only acts on the sender's own registered gun in
      hand and caps n by the gun's rpm (rounds bank at the rpm, at most MAX_EXTRA + 1, each shot spends 1 + n), so a
      client cannot get more ammo-backed damage over time than the gun's rate.
    Not done: one sound, one muzzle flash and one Hot Brass casing per real shot (at these rates they blur anyway);
    the extra rounds fly along the same aim as the real one (a high frame rate player sweeping the gun between rounds
    spreads them wider); burst fire (RateOfFire.burstTickHandler) is left alone. Lua cannot fire a shot of its own:
    CombatManager is not exposed, and the only hit senders (sendHitPlayer) are deprecated, players only. A shotgun
    style spread (ProjectileCount needs rangeFalloff) was rejected: rangeFalloff doubles every hit's damage
    (getRangeDel -> IsoGameCharacter.processHitDamage) and changes target filtering. Does nothing without Gunworks.
--]]

ZomboidFixesB42 = ZomboidFixesB42 or {}

local MAX_EXTRA = 10

local function isEnabled()
    local vars = SandboxVars and SandboxVars.ZomboidFixesB42
    return vars ~= nil and vars.GunworksFireRateCatchUp == true
end

-- Takes n more rounds out of the gun, as vanilla's onShoot takes one: the count only where it is owned (single
-- player, server), Gunworks' AmmoList (top = next round) on both sides, like its own consumeRound. `keep` rounds
-- stay in the magazine (the server takes them before vanilla's onShoot takes the shot's own).
local function takeRounds(player, weapon, n, keep)
    local per = math.max(1, weapon:getAmmoPerShoot())
    if not isClient() then
        n = math.min(n, math.floor(weapon:getCurrentAmmoCount() / per) - keep)
        if n <= 0 then return end
        weapon:setCurrentAmmoCount(weapon:getCurrentAmmoCount() - n * per)
        if weapon:isManuallyRemoveSpentRounds() then
            weapon:setSpentRoundCount(weapon:getSpentRoundCount() + n * per)
        end
    end
    local modData = weapon:getModData()
    local list = modData.AmmoList
    if type(list) == "table" then
        for _ = 1, n do
            if #list == 0 then break end
            list[#list] = nil
        end
        if #list == 0 then modData.AmmoList = nil end
    end
    if isServer() then syncHandWeaponFields(player, weapon) end
end

-- The first hit's damage x (1 + n), put back at that gun's first hit, on the next OnTick or before its next boost.
-- Only what is still ours is put back: a stat layer that rewrote the value meanwhile wins.
local boosted = {}  -- { weapon, min, max, setMin, setMax }

local function restore(weapon)
    for i = #boosted, 1, -1 do
        local b = boosted[i]
        if weapon == nil or b[1] == weapon then
            if b[1]:getMinDamage() == b[4] then b[1]:setMinDamage(b[2]) end
            if b[1]:getMaxDamage() == b[5] then b[1]:setMaxDamage(b[3]) end
            table.remove(boosted, i)
        end
    end
end

local function boost(weapon, n)
    restore(weapon)
    local min, max = weapon:getMinDamage(), weapon:getMaxDamage()
    weapon:setMinDamage(min * (1 + n))
    weapon:setMaxDamage(max * (1 + n))
    boosted[#boosted + 1] = { weapon, min, max, weapon:getMinDamage(), weapon:getMaxDamage() }
end

-- Fired inside IsoGameCharacter.Hit, after that hit's damage was rolled: the boost was for this hit only.
local function onWeaponHitCharacter(wielder, target, weapon)
    if #boosted > 0 and weapon then restore(weapon) end
end

-- Server: every full-auto shot of a client announces its owed rounds (0 included). The rounds leave the server's gun
-- at once; the server's own copy of the gun hits harder for the first hit of the next hit packet, whose
-- processServer fires OnWeaponSwingHitPoint just before it rolls the damage of every target the client does not roll
-- (players, animals; zombies above the 200 the server accepts from a client).
if isServer() then
    local pending = {}  -- [onlineId] = { rest, weaponId, ms }
    local credit = {}   -- [onlineId] = { rounds the rate allows now, ms }

    local function onClientCommand(module, command, player, args)
        if module ~= ZomboidFixesB42.MODULE or command ~= ZomboidFixesB42.CMD_GUNWORKS_EXTRA_ROUNDS then return end
        if not player or not isEnabled() or type(args) ~= "table" then return end
        local n, rest = tonumber(args.n), tonumber(args.rest) or 0
        local weapon = player:getPrimaryHandItem()
        if not n or not weapon or not instanceof(weapon, "HandWeapon") or not weapon:isRanged() then return end
        if weapon:getID() ~= tonumber(args.itemId) then return end
        local okRequire, RateOfFire = pcall(require, "WeaponSystems/Utils/RateOfFire")
        if not okRequire or type(RateOfFire) ~= "table" or not RateOfFire.IsWeaponRegistered(weapon) then return end

        -- The client's word is capped by the gun's rate: rounds come back at the rpm (at most MAX_EXTRA + 1
        -- banked) and each shot spends its own round plus the owed ones. So more damage per shot is always
        -- paid with ammo, and never more rounds than the rpm allows over time, whatever a client sends.
        local id, now = player:getOnlineID(), getTimestampMs()
        local intervalMs = 60000 / math.max(1, RateOfFire.getWeaponRPM(weapon))
        local c = credit[id]
        if not c then
            c = { 1, now }
            credit[id] = c
        end
        c[1] = math.min(MAX_EXTRA + 1, c[1] + (now - c[2]) / intervalMs)
        c[2] = now
        n = math.max(0, math.min(MAX_EXTRA, math.min(math.floor(n), math.floor(c[1]) - 1)))
        c[1] = math.max(-(MAX_EXTRA + 1), c[1] - 1 - n)
        rest = math.max(0, math.min(n, math.floor(rest)))

        if n > 0 then takeRounds(player, weapon, n, 1) end
        if rest > 0 then
            pending[id] = { rest, weapon:getID(), now }
        else
            pending[id] = nil
        end
    end

    local function onWeaponSwingHitPoint(owner, weapon)
        if not owner or not weapon or not instanceof(owner, "IsoPlayer") then return end
        local id = owner:getOnlineID()
        local p = pending[id]
        if not p then return end
        pending[id] = nil
        if not isEnabled() or weapon:getID() ~= p[2] or getTimestampMs() - p[3] > 1000 then return end
        boost(weapon, p[1])
    end

    local function onTick()
        if #boosted > 0 then restore(nil) end
    end

    Events.OnClientCommand.Add(onClientCommand)
    Events.OnWeaponSwingHitPoint.Add(onWeaponSwingHitPoint)
    Events.OnWeaponHitCharacter.Add(onWeaponHitCharacter)
    Events.OnTick.Add(onTick)
    return
end

-- Client / single player: the catch-up itself.
local chains = {}   -- [playerNum] = { weaponId, due = ms the next round is due }
local owed = {}     -- [playerNum] = rounds the coming shot carries
local toTake = {}   -- { player, weapon, n }, single player
local raised = {}   -- { weapon, base MaxHitCount, set }
local RateOfFire = nil

local function restoreHits(weapon)
    for i = #raised, 1, -1 do
        local r = raised[i]
        if weapon == nil or r[1] == weapon then
            if r[1]:getMaxHitCount() == r[3] then r[1]:setMaxHitCount(r[2]) end
            table.remove(raised, i)
        end
    end
end

-- MaxHitCount x (1 + n): room in the shot's hit list for a target per owed round. Returns the gun's own count.
local function raiseHits(weapon, n)
    restoreHits(weapon)
    local base = weapon:getMaxHitCount()
    if n > 0 and base > 0 then
        weapon:setMaxHitCount(base * (1 + n))
        raised[#raised + 1] = { weapon, base, weapon:getMaxHitCount() }
    end
    return base
end

local function wrapCanFire()
    if RateOfFire.zfixCatchUpWrapped then return end
    RateOfFire.zfixCatchUpWrapped = true
    local canFire = RateOfFire.canFire
    RateOfFire.canFire = function(player, weapon)
        local ok, intervalMs = canFire(player, weapon)
        if not ok or not intervalMs or not isEnabled() or not weapon or weapon:getFireMode() ~= "RealAuto" then
            return ok, intervalMs
        end
        local id = player:getPlayerNum()
        local now = getTimestampMs()
        local chain = chains[id]
        local extra = 0
        if chain and chain.weaponId == weapon:getID() then
            extra = math.max(0, math.min(MAX_EXTRA, math.floor((now - chain.due) / intervalMs)))
            chain.due = chain.due + (1 + extra) * intervalMs
            if chain.due <= now then chain.due = now + intervalMs end
        else
            chains[id] = { weaponId = weapon:getID(), due = now + intervalMs }
        end
        owed[id] = extra
        -- Before Gunworks' DoAttack -> pressedAttack builds the shot's hit list, so it holds a target per round.
        raiseHits(weapon, extra)
        return ok, intervalMs
    end
end

local function onWeaponSwingHitPoint(owner, weapon)
    if not owner or not instanceof(owner, "IsoPlayer") or not owner:isLocalPlayer() then return end
    local id = owner:getPlayerNum()
    local n = owed[id]
    owed[id] = nil
    if not n or not weapon or not weapon:isRanged() or not isEnabled() then
        restoreHits(weapon)
        return
    end
    n = math.max(0, math.min(n, math.floor(weapon:getCurrentAmmoCount() / math.max(1, weapon:getAmmoPerShoot()))))

    -- Targets pressedAttack found (still its list: attackCollisionCheck rebuilds it right after this event).
    local targets = 0
    local list = owner:getHitInfoList()
    if list then targets = list:size() end
    -- attackCollisionCheck builds the list again after this event: room for one target per round it really fires.
    local base = raiseHits(weapon, n)
    local rest = 0
    if n > 0 and base > 0 then
        rest = 1 + n - math.max(1, math.min(1 + n, math.ceil(targets / base)))
    end

    if isClient() then
        -- Sent for every full-auto shot, so a shot that owes nothing clears what an earlier one left on the server.
        sendClientCommand(owner, ZomboidFixesB42.MODULE, ZomboidFixesB42.CMD_GUNWORKS_EXTRA_ROUNDS,
            { itemId = weapon:getID(), n = n, rest = rest })
    end
    if n <= 0 then return end

    if rest > 0 then boost(weapon, rest) end
    local intervalMs = 60000 / math.max(1, RateOfFire.getWeaponRPM(weapon))
    for _ = 1, n do RateOfFire.applySpreadOnShot(owner, weapon, intervalMs) end

    if isClient() then
        takeRounds(owner, weapon, n, 0)
    else
        toTake[#toTake + 1] = { owner, weapon, n }
    end
end

local function onTick()
    if #boosted > 0 then restore(nil) end
    if #raised > 0 then
        -- A raise still waiting for its shot's bullet (pressed, not yet at AttackCollisionCheck) stays.
        for i = #raised, 1, -1 do
            local r = raised[i]
            local waiting = false
            for pid, n in pairs(owed) do
                local player = getSpecificPlayer(pid)
                if player and player:getPrimaryHandItem() == r[1] then waiting = true end
            end
            if not waiting then restoreHits(r[1]) end
        end
    end
    -- Single player: after vanilla's onShoot, whichever order the two handlers run in.
    for i = #toTake, 1, -1 do
        local t = toTake[i]
        toTake[i] = nil
        takeRounds(t[1], t[2], t[3], 0)
    end
    -- A chain lasts while the trigger stays down on the same gun.
    for id, chain in pairs(chains) do
        local player = getSpecificPlayer(id)
        local weapon = player and player:getPrimaryHandItem()
        if not weapon or not player:isAttackButtonDown() or weapon:getID() ~= chain.weaponId then
            chains[id] = nil
            owed[id] = nil
        end
    end
end

local function onGameStart()
    local ok, module = pcall(require, "WeaponSystems/Utils/RateOfFire")
    if not ok or type(module) ~= "table" or type(module.canFire) ~= "function" then return end
    RateOfFire = module
    wrapCanFire()
    Events.OnWeaponSwingHitPoint.Remove(onWeaponSwingHitPoint)
    Events.OnWeaponSwingHitPoint.Add(onWeaponSwingHitPoint)
    Events.OnWeaponHitCharacter.Remove(onWeaponHitCharacter)
    Events.OnWeaponHitCharacter.Add(onWeaponHitCharacter)
    Events.OnTick.Remove(onTick)
    Events.OnTick.Add(onTick)
end

Events.OnGameStart.Add(onGameStart)
