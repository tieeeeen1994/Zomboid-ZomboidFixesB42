--[[
    Zomboid Fixes B42.23 -- client / single player, text a mod makes your character "say" stays off the radio

    Many mods show a status message with character:Say(text, r, g, b, font, 0, "default"): Gunworks does it for every
    fire mode switch, bipod mode and underbarrel message, and some of vanilla's own Lua does it too. The line is meant for
    the player's own screen, and IsoGameCharacter.ProcessSay does draw it only there (ChatManager.showInfoMessage, a
    local message). But it also stores it in lastSpokenLine, and ZomboidRadio.update, every update, sends a local
    player's lastSpokenLine, whenever it differs from the last one sent, over every equipped (getEquipedRadio),
    switched-on two-way radio with its mic on, the player's own and those of players within mic range, and over placed
    and vehicle radios in range. So everyone on that frequency reads "Change Fire Mode: Auto" as if it were radio chat,
    and each radio that receives it makes a world sound (DeviceData.doReceiveSignal), which zombies hear, where the
    listener stands. 42.22 has the same code, but there only a radio in a hand or on the back was equipped; since 42.23
    a switched-on one on the hotbar is too, so a walkie on the belt sends every such line (traced 2026-12-16 in 42.23.0).

    So Say, called from Lua, puts lastSpokenLine back to what it was. ZomboidRadio.update runs later in the frame and
    sees nothing new to send; the text over the head is not touched.

    Not affected: typed chat (ISChat -> processSayMessage -> ChatManager.sendMessageToChat -> the radio chat, which never
    reads lastSpokenLine), voice chat (VoiceManager), and what Java itself makes the character say (shout key, sneezes and
    coughs: Java's calls do not go through Lua's class table). SayShout and SayWhisper are left alone: those are speech.
    A mod that means a Say as real speech loses it on the radio too; the game cannot tell the two apart.
--]]

local function isEnabled()
    local vars = SandboxVars and SandboxVars.ZomboidFixesB42
    return vars ~= nil and vars.StatusTextOffRadio == true
end

local class = __classmetatables and __classmetatables[IsoPlayer.class]
local index = class and class.__index
local original = index and index.Say
if original then
    index.Say = function(self, ...)
        if not isEnabled() then return original(self, ...) end
        local before = self:getLastSpokenLine()
        original(self, ...)
        self:setLastSpokenLine(before)
    end
end
