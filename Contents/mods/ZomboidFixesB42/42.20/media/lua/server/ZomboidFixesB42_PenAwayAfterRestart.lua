--[[
    Zomboid Fixes B42.20 -- server, an animal pen's away time survives a restart

    The bug (42.22.2, traced 2026-11-29). An animal zone (pen) that is out of range
    is made up when it comes back: DesignationZone.checkStreamed, every 2.5 s, calls
    doMeta(world hour now - hourLastSeen) once both corner squares are loaded, and
    doMeta runs IsoAnimal.updateStatsAway(hours) on every animal in it (ageing,
    hunger, thirst, eggs, feathers, dung, milk, wool, pregnancy). hourLastSeen is
    saved with the world, but the zone's `streamed` flag is not: it starts true, so
    the first check after every server start (or single player load) sees a pen that
    is out of range as "just leaving" and writes the current hour over the saved one.
    So each restart starts the pen's away clock again, and a farm left for months on
    a server that restarts several times a day is only made up for the hours since
    the last restart: no eggs, no dung, nothing grown. Reported 2026-11-29: hens with
    no hutch, no eggs and no dung on the ground after months away.

    What Lua can do. Neither hourLastSeen nor streamed has a getter or setter, so the
    overwrite itself cannot be stopped (the Java add-on's AnimalPenCatchUp does that;
    this file steps aside where it runs). Instead this file keeps its own record, in
    global mod data (saved with the world): the world hour each pen went out of range,
    cleared when it is back. After a load, a pen still out of range that has such an
    hour lost the time from then to its first check in this session; when that pen
    comes back, vanilla's doMeta pays the hours since the restart, and a few seconds
    later (vanilla checks every 2.5 s) this file pays the lost hours: updateStatsAway
    once on every animal in the pen (babies too, once each) and the hutch catch-up
    (dirt), then forceWanderNow, as doMeta does.

    Limits. The world clock stands still while the server is down, so the lost time
    is exactly "away hour to the first check after the load". A pen whose record was
    lost (a crash before the world was saved, the first start with this fix, the
    option off) is left to vanilla. Animals the animal worker puts back after this
    file paid (the last chunks to load) are not paid the lost hours. Hens inside a
    hutch are not in the zone's list and are made up by nobody, as in vanilla.
    Sampled once a real second, a few zones; costs nothing to speak of.
]]

if isClient() then return end

local MOD_DATA = "ZomboidFixesB42_PenAway"
-- Vanilla checks pens every 2.5 s: pay the lost hours after its doMeta has run.
local PAY_DELAY_MS = 4000
local SAMPLE_MS = 1000

local function isEnabled()
    local vars = SandboxVars and SandboxVars.ZomboidFixesB42
    -- The Java add-on's AnimalPenCatchUp keeps the saved hour itself: step aside there.
    return vars ~= nil and vars.PenAwayAfterRestart == true and not ZomboidFixesB42.javaFixOn("AnimalPenCatchUp")
end

local function hourNow()
    return math.floor(getGameTime():getWorldAgeHours())
end

-- zone ID -> { lostFrom = hour, lostTo = hour } for pens away at the start of this session,
-- or { payAt = ms } once such a pen is back.
local session = {}
local started = false
local lastSample = 0

local function record()
    return ModData.getOrCreate(MOD_DATA)
end

local function describe(zone)
    return zone:getX() .. "," .. zone:getY() .. "," .. zone:getZ()
end

--- Pays `hours` to everything vanilla's doMeta would, once each.
local function pay(zone, hours)
    local animals = ArrayList.new()
    animals:addAll(zone:getAnimalsInZone())
    local count = 0
    for i = 0, animals:size() - 1 do
        local animal = animals:get(i)
        if animal and not animal:isDead() and animal:isExistInTheWorld() then
            animal:updateStatsAway(hours)
            count = count + 1
        end
    end
    local hutches = zone:getHutchsConnected()
    for i = 0, (hutches and hutches:size() or 0) - 1 do
        hutches:get(i):doMeta(hours)
    end
    for i = 0, animals:size() - 1 do
        local animal = animals:get(i)
        if animal and not animal:isDead() and animal:isExistInTheWorld() then animal:forceWanderNow() end
    end
    print("[ZomboidFixesB42] PenAwayAfterRestart: made up " .. count .. " animal(s) in the pen at " .. describe(zone)
        .. " for " .. hours .. " hour(s) a restart had dropped")
end

local function sample()
    local list = DesignationZoneAnimal.getAllZones()
    if not list then return end
    local data = record()
    local now = hourNow()
    local ms = getTimestampMs()
    local present = {}
    for i = 0, list:size() - 1 do
        local zone = list:get(i)
        local id = zone and zone:getId()
        if id then
            present[id] = true
            local full = zone:isFullyStreamed()
            if not started then
                -- First look this session: a pen away since a recorded hour loses the time up to now.
                if not full and data[id] and data[id] < now then
                    session[id] = { lostFrom = data[id], lostTo = now }
                end
            end
            local s = session[id]
            if full then
                data[id] = nil
                if s and s.lostFrom then
                    s.payAt = ms + PAY_DELAY_MS
                    s.hours = s.lostTo - s.lostFrom
                    s.lostFrom = nil
                elseif s and s.payAt and ms >= s.payAt then
                    pay(zone, s.hours)
                    session[id] = nil
                end
            else
                if s and s.payAt then session[id] = nil end -- left again before paying: vanilla's next return pays
                if data[id] == nil then data[id] = now end
            end
        end
    end
    started = true
    for id in pairs(data) do
        if not present[id] then data[id] = nil end
    end
end

local function onTick()
    if not isEnabled() then return end
    local ms = getTimestampMs()
    if ms - lastSample < SAMPLE_MS then return end
    lastSample = ms
    sample()
end

Events.OnTick.Add(onTick)

-- Leaving a single player game and loading another keeps this file's state.
Events.OnInitWorld.Add(function()
    session = {}
    started = false
    lastSample = 0
end)
