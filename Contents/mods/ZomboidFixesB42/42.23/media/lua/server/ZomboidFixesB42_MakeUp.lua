--[[
    Zomboid Fixes B42.20 -- server, removing make-up in multiplayer

    Takes a make-up item off the player and out of their inventory, and tells the
    owner. See shared/ZomboidFixesB42_MakeUp.lua for why vanilla's removal leaves
    the item in the server's inventory.

    Only the sender's own make-up, found by item ID among their worn items and in
    their main inventory: the client's worn copy can be one SyncClothingPacket made
    (in no inventory, with the real item's ID), so either can be missing.

    Leftovers: vanilla's applies and removals (42.23 still keeps both, see the shared
    file) left every replaced or removed make-up hidden in the server's inventory,
    0.2 weight each (MakeUp_* scripts), saved for good. Once per session, on the
    first poll that sees a player online (every 2 s), every make-up in their main
    inventory that no worn item has the ID of is removed and sent. Only then: while
    the make-up window is open its preview takes the real make-up's place on the
    server (SyncClothing), so a sweep during play could take a make-up the preview
    only covers; a join has no window open.
--]]

if isClient() then return end

ZomboidFixesB42 = ZomboidFixesB42 or {}

local function isEnabled()
    local vars = SandboxVars and SandboxVars.ZomboidFixesB42
    return vars ~= nil and vars.MakeUpSync == true
end

local function findWorn(player, id)
    local wornItems = player:getWornItems()
    if not wornItems then return nil end
    for i = 0, wornItems:size() - 1 do
        local worn = wornItems:get(i)
        local item = worn and worn:getItem()
        if item and item:getID() == id then return item end
    end
    return nil
end

local function onRemoveMakeUp(player, args)
    if not player or not isEnabled() then return end

    local id = tonumber(args.id)
    if not id then return end

    local inventory = player:getInventory()
    local worn = findWorn(player, id)
    local item = inventory:getItemWithID(id)
    if not ZomboidFixesB42.isMakeUp(worn or item) then return end

    -- false: never drop it on the floor for being over the weight limit. On the
    -- server this sends SyncClothing and SyncVisuals to everyone.
    if worn then
        player:removeWornItem(worn, false)
    end
    if item then
        sendRemoveItemFromContainer(inventory, item)
        inventory:Remove(item)
    end
end

local function onClientCommand(module, command, player, args)
    if module ~= ZomboidFixesB42.MODULE then return end
    if command ~= ZomboidFixesB42.CMD_REMOVE_MAKEUP then return end
    onRemoveMakeUp(player, args or {})
end

Events.OnClientCommand.Add(onClientCommand)

local function removeLeftovers(player)
    local worn = {}
    local wornItems = player:getWornItems()
    for i = 0, wornItems:size() - 1 do
        local item = wornItems:get(i):getItem()
        if item then worn[item:getID()] = true end
    end
    local inventory = player:getInventory()
    local items = inventory:getItems()
    local leftovers = {}
    for i = 0, items:size() - 1 do
        local item = items:get(i)
        if ZomboidFixesB42.isMakeUp(item) and not worn[item:getID()] then
            table.insert(leftovers, item)
        end
    end
    for _, item in ipairs(leftovers) do
        sendRemoveItemFromContainer(inventory, item)
        inventory:Remove(item)
    end
    if #leftovers > 0 then
        print("[ZomboidFixesB42] Make-up: removed " .. tostring(#leftovers)
            .. " leftover make-up item(s) from " .. tostring(player:getUsername()))
    end
end

local POLL_MS = 2000
local lastPoll = 0
local swept = {}  -- player -> true, for the players online at the last poll

local function onTick()
    local now = getTimestampMs()
    if now - lastPoll < POLL_MS then return end
    lastPoll = now
    if not isEnabled() then
        swept = {}
        return
    end
    local seen = {}
    local online = getOnlinePlayers()
    for i = 0, online:size() - 1 do
        local player = online:get(i)
        if not swept[player] then removeLeftovers(player) end
        seen[player] = true
    end
    swept = seen
end

Events.OnTick.Add(onTick)
