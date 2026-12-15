--[[
    Zomboid Fixes B42.23 -- client / single player, a radio on the hotbar behaves as in 42.22 as far as Lua can reach

    42.23 made a switched-on radio in a hotbar slot "equipped" (IsoGameCharacter.radioEquipedCheck now also takes
    getFirstActiveHotbarRadio: the first Radio with getAttachedSlot() > -1 that is on). Radio.update then runs it like a
    radio in a hand. In 42.22 only hands and the back counted. Lua cannot unequip it (a private Java field set by Java code
    Lua takes no part in), so this file undoes, one by one, what being equipped does to a radio on the hotbar that is not
    in a hand (traced 2026-12-15 in 42.23.0):

    - Sounds: DeviceData.updateEmitter loops "RadioStatic" (restarted with a "RadioZap" when stopped) and plays
      "RadioTalk" for broadcasts. The game only writes a radio sound's volume when the sound has no "DeviceVolume"
      parameter (DeviceData.setSoundVolume), and all of a radio's sounds have one or are one-shots, so everything on the
      emitter gets volume 0 each tick (a "RadioButton" click is let finish), and 1 once the radio is in a hand.
    - *bzzt* lines: DeviceData.updateStaticSounds -> Radio.AddDeviceText -> IsoGameCharacter.SayRadio -> ProcessSay,
      which shows nothing while the character's allowConversation is false (the line over the head and the chat window
      line both come from there). So it is false while such a radio is equipped. ProcessSay also serves Say, SayShout and
      SayWhisper: calls made from Lua get it back for the call (wrapped on IsoPlayer's class table), and the shout key
      gets it back until the next OnTick (the callout runs in the player's update, before OnTick). Java's own lines (the
      sneeze and cough text, sleep talk) stay hidden meanwhile.
    - Broadcasts (and other players' typed radio chat) are not changed: they reach a carried radio through
      WaveSignalDevice.AddDeviceText, which since 42.23 also puts the line over the head for a hotbar radio (42.22: worn or
      in a hand only), with tag "default" and through ChatElement, which is not exposed to Lua, so nothing can hide or
      clear it. On a radio channel that is mostly what you want to read anyway.
    - Battery: DeviceData.update drains the equipped radio. Its power is put back to where it was when it went on the
      hotbar, every tick (a new battery raises the mark).

    Voice chat is not touched: VoiceManager sends and plays it through every switched-on radio in the main inventory,
    held or not, on its own FMOD channels at the radio's device volume, which is left alone; typed chat goes out over
    such a radio the same way (ChatManager.getTransmittingRadio). Lua cannot stop the zombie-attracting noise of the
    static (DeviceData.updateSimple: doTriggerWorldSound, gated on the device volume only).
    The Java add-on's QuietHotbarRadios puts back 42.22's code itself, and this file steps aside where it runs.
    Radios on the back, placed in the world or in vehicles are not changed.
--]]

local states = {} -- per local player: { radio, muted, quiet, power }

local function isEnabled()
    local vars = SandboxVars and SandboxVars.ZomboidFixesB42
    return vars ~= nil and vars.QuietHotbarRadios == true
        and not ZomboidFixesB42.javaFixOn("QuietHotbarRadios")
end

local function inHand(player, item)
    return item == player:getPrimaryHandItem() or item == player:getSecondaryHandItem()
end

-- The equipped radio when it is on the hotbar and not in a hand.
local function hotbarRadio(player)
    local radio = player:getEquipedRadio()
    if radio and radio:getDeviceData() and radio:getAttachedSlot() > -1 and not inHand(player, radio) then
        return radio
    end
    return nil
end

local function stateOf(playerNum)
    local state = states[playerNum]
    if not state then
        state = {}
        states[playerNum] = state
    end
    return state
end

local function release(player, state)
    if state.muted and state.radio then
        local device = state.radio:getDeviceData()
        local emitter = device and device:getEmitter()
        if emitter then emitter:setVolumeAll(1) end
    end
    if state.quiet then player:setAllowConversation(true) end
    state.radio, state.muted, state.quiet, state.power = nil, nil, nil, nil
end

local function updatePlayer(playerNum, player, enabled)
    local state = stateOf(playerNum)
    local radio = enabled and hotbarRadio(player) or nil
    if not radio then
        if state.radio or state.quiet then release(player, state) end
        return
    end
    if state.radio ~= radio then
        release(player, state)
        state.radio = radio
    end
    local device = radio:getDeviceData()

    -- sounds
    local emitter = device:getEmitter()
    if emitter and not emitter:isPlaying("RadioButton") then
        emitter:setVolumeAll(0)
        -- The emitter hands a volume to the sound engine in its tick; the game's next one is a frame away.
        emitter:tick()
        state.muted = true
    elseif not emitter then
        state.muted = nil
    end

    -- *bzzt* lines
    if player:isAllowConversation() then player:setAllowConversation(false) end
    state.quiet = true

    -- battery
    if device:getIsBatteryPowered() and device:getHasBattery() then
        local power = device:getPower()
        if not state.power or power > state.power then
            state.power = power
        elseif power < state.power then
            device:setPower(state.power)
        end
    else
        state.power = nil
    end
end

Events.OnTick.Add(function()
    local enabled = isEnabled()
    for playerNum = 0, getNumActivePlayers() - 1 do
        local player = getSpecificPlayer(playerNum)
        if player then updatePlayer(playerNum, player, enabled) end
    end
end)

-- The shout key: the callout's text goes through SayShout, so it is let through until the next OnTick.
Events.OnKeyStartPressed.Add(function(key)
    if not getCore():isKey("Shout", key) then return end
    for playerNum, state in pairs(states) do
        if state.quiet then
            local player = getSpecificPlayer(playerNum)
            if player then player:setAllowConversation(true) end
        end
    end
end)

-- Speech asked for from Lua (vanilla's "I can't..." lines, emotes, other mods) is let through for the call.
local function letSpeak(name)
    local class = __classmetatables and __classmetatables[IsoPlayer.class]
    local index = class and class.__index
    local original = index and index[name]
    if not original then return end
    index[name] = function(self, ...)
        if self:isAllowConversation() then return original(self, ...) end
        self:setAllowConversation(true)
        local ok, result = pcall(original, self, ...)
        self:setAllowConversation(false)
        if not ok then error(result) end
        return result
    end
end
for _, name in ipairs({ "Say", "SayShout", "SayWhisper", "Callout" }) do letSpeak(name) end
