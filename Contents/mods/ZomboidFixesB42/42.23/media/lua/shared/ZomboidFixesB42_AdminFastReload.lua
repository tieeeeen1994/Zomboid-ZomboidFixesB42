--[[
    Zomboid Fixes B42.20 -- shared, Fast Reload admin power

    While an admin has Fast Reload on, every reload action runs SPEED times as fast:
    magazines in and out, rounds into a gun or a magazine, racking, unloading. Kept
    by the server per admin (shared/ZomboidFixesB42_ServerPowers.lua); the
    capability is ToggleUnlimitedAmmo, vanilla's Unlimited Ammo one.

    How (42.22.2): every reload action starts with
    ISReloadWeaponAction.setReloadSpeed(character, rack), which sets the character's
    ReloadSpeed animation variable from the Reloading level, panic, ammo straps and
    driving. Everything after reads that variable: the client's reload animations
    play at it (m_SpeedScale ReloadSpeed in the Load* / Rack* / Unload* nodes, and
    ISLoadBulletsInMagazine's loop), the server's emulated events come every
    getReloadTime(base) = base / ReloadSpeed ms (shared/TimedActions/*: ISReloadWeaponAction,
    ISInsertMagazine, ISEjectMagazine, ISRackFirearm, ISLoadBulletsInMagazine,
    ISUnloadBulletsFromMagazine), and Gunworks' own reload timing
    (WeaponSystems/ReloadAnim/Timing.lua) divides by it too. Each side calls
    setReloadSpeed itself (the client in start, the server in serverStart), so the
    wrapper multiplies the variable on both: the client for its own player while the
    server last said the power is on, the server (and single player) from the
    power's record. Tien's Skill Mastery wraps the same function the same way
    (multiplies what it finds), so either order gives the product.
--]]

require "ZomboidFixesB42_ServerPowers"

local ServerPowers = ZomboidFixesB42.ServerPowers

-- How many times as fast.
local SPEED = 4

local FastReload = {}
ZomboidFixesB42.FastReload = FastReload

FastReload.power = ServerPowers.define({
    id = "ZomboidFixesB42_FastReload",
    option = "AdminFastReload",
    capability = Capability.ToggleUnlimitedAmmo,
    side = "left",
    logName = "Fast Reload",
})
local power = FastReload.power

local function isOn(character)
    if isClient() then
        return character:isLocalPlayer() and power.active == true and ServerPowers.isEnabled(power)
            and ServerPowers.isAllowed(power, character)
    end
    return ServerPowers.isOn(power, character)
end

local vanilla = ISReloadWeaponAction.setReloadSpeed
ISReloadWeaponAction.setReloadSpeed = function(character, rack, ...)
    local result = vanilla(character, rack, ...)
    if character and isOn(character) then
        character:setVariable("ReloadSpeed", character:getVariableFloat("ReloadSpeed", 1.0) * SPEED)
    end
    return result
end
