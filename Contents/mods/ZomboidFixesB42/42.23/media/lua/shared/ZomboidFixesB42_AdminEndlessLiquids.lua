--[[
    Zomboid Fixes B42.20 -- shared, Endless Liquids admin power

    While an admin has Endless Liquids on, every container of liquid they carry
    (main inventory, held, worn and attached items, and everything in their bags)
    stays full of what is in it: water bottles, fuel cans, bleach, paint buckets,
    pots. Turning it on fills them all at once. Endless Supplies does the same for
    charges and leaves liquids alone. Kept by the server per admin
    (shared/ZomboidFixesB42_ServerPowers.lua); the capability is AddItem, like
    Endless Supplies, since endless liquids make materials out of nothing.

    How (42.22.2, FluidContainer): adjustAmount(amount) clamps to the capacity and
    scales every fluid in the container by the same ratio, so a mix stays the same
    mix, and it does nothing to an empty container (there is no liquid to choose).
    So an empty container stays empty, and one emptied in a single step (poured
    out, drunk to the last drop) is not filled again. SyncItemFieldsPacket carries
    the whole FluidContainer to the owner (item:syncItemFields() on the server).
--]]

require "ZomboidFixesB42_ServerPowers"

local EndlessLiquids = {}
ZomboidFixesB42.EndlessLiquids = EndlessLiquids

EndlessLiquids.power = ZomboidFixesB42.ServerPowers.define({
    id = "ZomboidFixesB42_EndlessLiquids",
    option = "AdminEndlessLiquids",
    capability = Capability.AddItem,
    side = "right",
    logName = "Endless Liquids",
})

--- Fills one item's liquid up to its capacity. Returns whether it changed.
function EndlessLiquids.fillItem(item)
    local fluids = item:getFluidContainer()
    if not fluids or fluids:isEmpty() or fluids:isFull() then return false end
    fluids:adjustAmount(fluids:getCapacity())
    return true
end
