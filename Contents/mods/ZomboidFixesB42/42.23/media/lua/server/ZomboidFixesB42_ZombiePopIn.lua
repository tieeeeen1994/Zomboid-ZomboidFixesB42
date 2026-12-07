--[[
    Zomboid Fixes B42.20 -- server, zombies nobody can see that appear out of nowhere

    Every zombie on a server is simulated by one player's game, its owner
    (NetworkZombieManager.updateAuth / moveZombie), and the server keeps a list of
    zombies per connection (NetworkZombieList). A client only learns it owns a
    zombie from that list (ZombieListPacket), and the other clients only hear of a
    zombie through its owner's updates.

    Zombie objects are pooled (VirtualZombieManager.reusableZombies). Leaving the
    world, IsoZombie.removeFromWorld sets onlineId = -1 and calls
    moveZombie(this, null, null), but for a dead zombie that is not yet OnGround
    that call changes nothing, and resetForReuse never clears the owner either. So
    a killed zombie goes into the pool still owned by a connection, while
    getZombieAuth (every server update) drops it, having ID -1, from that
    connection's list. Made real again with a new ID, updateAuth keeps the old
    owner unless another player is 1.618 x closer, and moveZombie does nothing
    when the owner stays the same: the zombie is on nobody's list. Its owner's game
    is never told, so nothing is sent or relayed; it stands on the server, unseen
    by everyone, until the owner changes (another player comes closer, the owner
    leaves and returns, a disconnect), and then appears at once. Vanilla logs
    "moveZombie: There are no zombies in nz.zombies." at that hand-over. Seen on
    the dedicated server 2026-12-07: of three admin hordes of 5, 9 zombies stayed
    unseen, owned for 20+ minutes 6 s after they were made (42.22.2; the code is
    the same in 42.23.0-RC2).

    OnZombieCreate fires in createRealZombieAlways (server too) right before the
    new online ID is given, so clearing the owner there makes updateAuth treat the
    zombie as new and put it on a list. Should the old list still hold it (pooled
    and reused within one server update, before getZombieAuth ran), the leftover
    entry goes the first time that client sends it without owning it
    (NetworkZombiePacker.parseZombie -> NetworkZombieManager.recheck).
--]]

-- Owners exist on a server only (dedicated or hosted).
if not isServer() then return end

local function isEnabled()
    local vars = SandboxVars and SandboxVars.ZomboidFixesB42
    return vars ~= nil and vars.ZombiePopIn == true
end

local function onZombieCreate(zombie)
    if not zombie or not isEnabled() then return end
    if zombie:getOwner() ~= nil or zombie:getOwnerPlayer() ~= nil then
        zombie:setOwner(nil)
        zombie:setOwnerPlayer(nil)
    end
end

Events.OnZombieCreate.Add(onZombieCreate)
