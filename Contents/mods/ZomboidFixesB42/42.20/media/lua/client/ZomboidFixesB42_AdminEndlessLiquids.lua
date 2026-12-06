--[[
    Zomboid Fixes B42.20 -- client, Endless Liquids admin power

    Adds Endless Liquids to the Admin Powers window and so to the admin hotbar
    (ZomboidFixesB42_AdminHotbarActions.lua). The server keeps the admin's
    liquids full (server/ZomboidFixesB42_AdminEndlessLiquids.lua).
--]]

require "ISUI/AdminPanel/ISAdminPowerUI"

ZomboidFixesB42.ServerPowers.addOption(ZomboidFixesB42.EndlessLiquids.power)
