--[[
    Zomboid Fixes B42.20 -- server, Endless Liquids admin power

    Keeps the liquids of every admin with Endless Liquids on full (what that means:
    shared/ZomboidFixesB42_AdminEndlessLiquids.lua). Drinking, pouring and crafting
    use up the server's copy, so the work is done here: the items in hand every
    tick, everything carried every SCAN_MS, each change sent to the owner with
    item:syncItemFields().
--]]

if isClient() then return end

local ServerPowers = ZomboidFixesB42.ServerPowers
local EndlessLiquids = ZomboidFixesB42.EndlessLiquids
local power = EndlessLiquids.power

-- How often everything carried is filled, in ms (the items in hand every tick).
local SCAN_MS = 500

local function fill(item)
    if EndlessLiquids.fillItem(item) then item:syncItemFields() end
end

local lastScan = 0

local function onTick()
    local players = ServerPowers.activePlayers(power)
    if #players == 0 then return end
    local now = getTimestampMs()
    local scan = now - lastScan >= SCAN_MS
    if scan then lastScan = now end
    for _, player in ipairs(players) do
        if scan then
            ServerPowers.eachCarriedItem(player, fill)
        else
            ZomboidFixesB42.EndlessSupplies.eachHandItem(player, fill)
        end
    end
end

Events.OnTick.Add(onTick)
