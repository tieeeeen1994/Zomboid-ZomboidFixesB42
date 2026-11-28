--[[
    Zomboid Fixes B42.20 -- client, an animal corpse no longer hides the corpses next to it in the loot window

    ISInventoryPage:refreshBackpacks (42.22, ~1709) gives every container among a square's static moving objects (the
    corpses) its own button, but on the first animal corpse it meets it `break`s out of that square's loop instead of
    skipping just the animal (animal corpses are butchered, not looted). So a human corpse lying after an animal corpse
    in the square's list has no button and cannot be looted until the animal is gone.

    The page fires OnRefreshInventoryWindowContainers(page, "beforeFloor") right after that loop, on the loot page while
    the player is on foot, before the Floor button. This adds the buttons the break skipped: the same 3x3 squares round
    the player, the same reach and safehouse tests, and for each square every corpse container after its first animal
    corpse that has no button yet (animal corpses still get none). They come after the other buttons instead of in
    their square's place.

    Option AnimalCorpseLoot.
--]]

local function isEnabled()
    local vars = SandboxVars and SandboxVars.ZomboidFixesB42
    return vars ~= nil and vars.AnimalCorpseLoot == true
end

local function isAnimalCorpse(object)
    return instanceof(object, "IsoDeadBody") and object:isAnimal()
end

local function onRefresh(page, state)
    if state ~= "beforeFloor" or page.onCharacter or not isEnabled() then return end
    local playerObj = getSpecificPlayer(page.player)
    if not playerObj or playerObj:getVehicle() then return end
    local current = playerObj:getCurrentSquare()
    local cx, cy, cz = playerObj:getX(), playerObj:getY(), playerObj:getZ()
    local shown = nil
    for dy = -1, 1 do
        for dx = -1, 1 do
            local gs = getCell():getGridSquare(cx + dx, cy + dy, cz)
            -- vanilla's tests: no looting through walls, nor in a safehouse that does not allow it
            if gs and current and gs ~= current and not current:canReachTo(gs) then gs = nil end
            if gs and isClient() and not SafeHouse.isSafehouseAllowLoot(gs, playerObj) then gs = nil end
            if gs then
                local sobs = gs:getStaticMovingObjects()
                local afterAnimal = false
                for i = 0, sobs:size() - 1 do
                    local so = sobs:get(i)
                    local container = so:getContainer()
                    if container ~= nil then
                        if isAnimalCorpse(so) then
                            afterAnimal = true
                        elseif afterAnimal then
                            if not shown then
                                shown = {}
                                for _, button in ipairs(page.backpacks) do
                                    if button.inventory then shown[button.inventory] = true end
                                end
                            end
                            if not shown[container] then
                                local title = getTextOrNull("IGUI_ContainerTitle_" .. container:getType())
                                    or "!Needs IGUI_ContainerTitle defined for: " .. container:getType()
                                local button = page:addContainerButton(container, nil, title, title)
                                page:checkExplored(button.inventory, playerObj)
                                shown[container] = true
                            end
                        end
                    end
                end
            end
        end
    end
end

Events.OnRefreshInventoryWindowContainers.Add(onRefresh)
