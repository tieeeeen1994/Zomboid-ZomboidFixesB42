--[[
    Zomboid Fixes B42.20 -- server, read brochures and fliers show on the world map

    The world map's print media layer (ISWorldMap:renderPrintMedia) draws an icon for
    every media ID in character:getReadPrintMedia(), a set saved with the player.
    In multiplayer it is filled on one side only:

      * Brochures and fliers: ISReadABook:complete runs on the server and calls
        self.character:addReadPrintMedia(mediaID) there. Nothing sends the set to the
        owner (sendSyncPlayerFields 0x7 covers recipes, traits and read books), so
        the icons only appear after a relog, when the player is loaded from the
        server. The auto-reveal of the locations (getCore()
        :getOptionAutoRevealPrintMediaMapLocations()) is also asked of the server's
        Core, not the player's own option.

    So the server tells the owner each media ID it adds
    (client/ZomboidFixesB42_PrintMedia.lua adds it and reveals the locations if the
    player's own option says so). Paper maps were recorded here as well until 42.22,
    whose ISReadMapItem (shared) calls addReadMap in its server complete.
--]]

if isClient() then return end

require "TimedActions/ISReadABook"

ZomboidFixesB42 = ZomboidFixesB42 or {}

local function isEnabled()
    local vars = SandboxVars and SandboxVars.ZomboidFixesB42
    return vars ~= nil and vars.PrintMediaSync == true
end

local vanillaComplete = ISReadABook.complete

function ISReadABook:complete(...)
    local item = self.item
    local mediaID = item and item:hasModData() and item:getModData().printMedia and item:getModData().printMedia.id
    local result = vanillaComplete(self, ...)
    if isServer() and isEnabled() and result ~= false and type(mediaID) == "string" and mediaID ~= ""
            and not self.forceStopped and self.character:isPrintMediaRead(mediaID) then
        sendServerCommand(self.character, ZomboidFixesB42.MODULE, ZomboidFixesB42.CMD_PRINT_MEDIA_READ, { id = mediaID, player = self.character:getOnlineID() })
    end
    return result
end
