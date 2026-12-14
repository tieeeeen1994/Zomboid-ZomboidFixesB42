--[[
    Zomboid Fixes B42.23 -- client / single player, a radio that is not in your hands makes no static

    The game treats three kinds of radio as "equipped" (IsoGameCharacter.radioEquipedCheck -> getEquipedRadio): one in
    a hand, one worn on the back, and any switched-on one in a hotbar slot (ItemContainer.getFirstActiveHotbarRadio:
    getAttachedSlot() > -1). Radio.update runs the device for that one and silences every other carried radio
    (cleanSoundsAndEmitter). So a walkie talkie put back on the belt while on hums for as long as it is on:
    DeviceData.updateEmitter loops "RadioStatic" whenever no signal comes in. Better Walkie Talkies makes it the normal
    case, since it switches a radio back on when it is put away.

    The loop cannot be stopped: updateEmitter sees it missing on the next update, plays "RadioZap" and starts it again,
    every update. Its volume can be set: the game only writes a radio sound's volume when the sound has no "DeviceVolume"
    parameter (DeviceData.setSoundVolume), and all of a radio's sounds have one or are one-shots (Static, Zap and
    TuneIn read from the 42.23.0 sound banks). So each tick that the static loop is playing on a radio not in a hand,
    everything on that radio's own emitter gets volume 0, and volume 1 (what playSoundImpl starts with) once it is back
    in a hand. A broadcast stops the static loop and starts "RadioTalk" as a new sound at full volume, so it is heard.

    Not touched: what the radio receives, its battery, voice chat, the *bzzt* text, and the noise static makes for
    zombies (updateStaticSounds -> WorldSoundManager). Placed and vehicle radios are not "equipped" and keep their static.
--]]

-- The radio whose static is muted, per local player.
local mutedRadio = {}

local function isEnabled()
    local vars = SandboxVars and SandboxVars.ZomboidFixesB42
    return vars ~= nil and vars.QuietAttachedRadios == true
end

local function updatePlayer(playerNum, player)
    local radio = player:getEquipedRadio()
    local device = radio and radio:getDeviceData()
    local emitter = device and device:getEmitter()
    if not emitter then
        -- The game stopped its sounds (put in a bag, switched off): the next ones start at full volume.
        mutedRadio[playerNum] = nil
        return
    end

    local inHand = radio == player:getPrimaryHandItem() or radio == player:getSecondaryHandItem()
    if isEnabled() and not inHand then
        -- The switch's click is left to finish first.
        if emitter:isPlaying("RadioStatic") and not emitter:isPlaying("RadioButton") then
            emitter:setVolumeAll(0)
            if mutedRadio[playerNum] ~= radio then
                mutedRadio[playerNum] = radio
                -- The emitter hands a volume to the sound engine in its tick; the game's next one is a frame away.
                emitter:tick()
            end
        else
            mutedRadio[playerNum] = nil
        end
    elseif mutedRadio[playerNum] then
        if mutedRadio[playerNum] == radio then emitter:setVolumeAll(1) end
        mutedRadio[playerNum] = nil
    end
end

Events.OnTick.Add(function()
    for playerNum = 0, getNumActivePlayers() - 1 do
        local player = getSpecificPlayer(playerNum)
        if player then updatePlayer(playerNum, player) end
    end
end)
