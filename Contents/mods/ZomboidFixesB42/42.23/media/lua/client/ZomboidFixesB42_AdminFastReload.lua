--[[
    Zomboid Fixes B42.20 -- client, Fast Reload admin power

    Adds Fast Reload to the Admin Powers window and so to the admin hotbar
    (ZomboidFixesB42_AdminHotbarActions.lua). What it does and how:
    shared/ZomboidFixesB42_AdminFastReload.lua.
--]]

require "ISUI/AdminPanel/ISAdminPowerUI"

ZomboidFixesB42.ServerPowers.addOption(ZomboidFixesB42.FastReload.power)
