--[[
    Zomboid Fixes B42.20 -- client, paper map markings saved by this mod before 42.22 come back once

    Before 42.22 nothing sent the symbols drawn on a paper map (MapItem) to the server, which saved its copy blank, so
    this file kept the user-drawn symbols in the map's modData (KEY below, synced with syncItemFields) and drew them back
    when a blank copy was opened. 42.22 syncs them itself: ISWorldMapSymbolTool:syncMapItem calls syncItemFields after
    every edit, and SyncItemFieldsPacket now carries a MapItem's symbols (MapItem.saveData / loadData,
    clearUserAnnotations before loading). Maps whose markings only live in that modData still need one restore.

    So this only restores: a map opened with saved markings and none of its own gets them drawn back once (through the
    map element's V2 symbols API, as before), then the modData entry is cleared and the map synced, which in 42.22
    carries the markings to the server for good. A map that already has markings of its own just loses the stale entry.
    Skipped for illiterate characters (their symbol texts read back as "???"); single player saved the item itself.
    The file can go once old saves no longer need it.
--]]

if not isClient() then return end

require "ISUI/Maps/ISMap"

ZomboidFixesB42 = ZomboidFixesB42 or {}

local KEY = "zfixMapSymbols"

local function isEnabled()
    local vars = SandboxVars and SandboxVars.ZomboidFixesB42
    return vars ~= nil and vars.MapSymbolsSave == true
end

-- ISMap keeps the V1 API (getAPIv1, 42.21), which has no getSymbolsAPIv2; the V2 API
-- of the same element wraps the same symbols (UIWorldMap.symbols).
local function symbolsAPIOf(mapUI)
    local element = mapUI and mapUI.javaObject
    local mapAPI = element and element:getAPIv2()
    return mapAPI and mapAPI:getSymbolsAPIv2()
end

local function userSymbolCount(api)
    local count = 0
    for i = 0, api:getSymbolCount() - 1 do
        local s = api:getSymbolByIndex(i)
        if s and s:isUserDefined() then count = count + 1 end
    end
    return count
end

local function restore(api, list)
    for _, e in ipairs(list) do
        local s
        if e.kind == "symbol" and e.id then
            s = api:addTexture(e.id, e.x, e.y)
        elseif e.kind == "key" and e.text then
            s = api:addUntranslatedText(e.text, e.layer or api:getDefaultTextLayerID(), e.x, e.y)
        elseif e.kind == "text" and e.text then
            s = api:addTranslatedText(e.text, e.layer or api:getDefaultTextLayerID(), e.x, e.y)
        end
        if s then
            -- Drawn by the player, as they were (default annotations are not).
            s:setUserDefined(true)
            s:setRGBA(e.r or 1, e.g or 1, e.b or 1, e.a or 1)
            s:setAnchor(e.ax or 0.5, e.ay or 0.5)
            if e.scale then s:setScale(e.scale) end
            if e.rot then s:setRotation(e.rot) end
            if e.persp ~= nil then s:setMatchPerspective(e.persp) end
            if e.zoom ~= nil then s:setApplyZoom(e.zoom) end
            if e.minZoom then s:setMinZoom(e.minZoom) end
            if e.maxZoom then s:setMaxZoom(e.maxZoom) end
        end
    end
end

local vanillaInstantiate = ISMap.instantiate

function ISMap:instantiate(...)
    local result = vanillaInstantiate(self, ...)
    local map, character = self.mapObj, self.character
    if isEnabled() and map and character and not character:hasTrait(CharacterTrait.ILLITERATE) then
        local modData = map:getModData()
        local saved = modData[KEY]
        if saved ~= nil then
            local api = symbolsAPIOf(self)
            if type(saved) == "table" and api and userSymbolCount(api) == 0 then
                local ok, err = pcall(restore, api, saved)
                if not ok then print("[ZomboidFixesB42] map symbols: could not restore: " .. tostring(err)) end
            end
            -- 42.22 keeps the markings in the item itself from here on
            modData[KEY] = nil
            syncItemFields(character, map)
        end
    end
    return result
end
