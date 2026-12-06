--[[
    Zomboid Fixes B42.20 -- client, the debug Vehicle Blood window's "All Vehicles" works

    ISVehicleBloodUI (client/Vehicles/ISUI, 42.22) sets the blood on each side of the selected vehicle from its four
    sliders every frame (prerender), and with the "All Vehicles" tick box on, on every vehicle of the cell:
    getCell():getVehicles():get(i - 1). Since 42.21 getVehicles() is a Set, which has no get, so ticking the box throws
    every frame. In multiplayer its close() then tells the server about the selected vehicle only
    (vehicle.setBloodIntensity per side), so the other vehicles kept their blood for everyone else.

    Here prerender walks a copy of the set as a list (ArrayList.addAll), and close() sends every vehicle's sides while
    the box is ticked. Debug menu only.

    Option VehicleBloodDebugAll.
--]]

require "Vehicles/ISUI/ISVehicleBloodUI"

local function isEnabled()
    local vars = SandboxVars and SandboxVars.ZomboidFixesB42
    return vars ~= nil and vars.VehicleBloodDebugAll == true
end

local SIDES = { "Front", "Rear", "Left", "Right" }

local function allVehicles()
    local list = ArrayList.new()
    list:addAll(getCell():getVehicles())
    return list
end

local function allTicked(self)
    return self.tickBoxAll and self.tickBoxAll:isSelected(1)
end

local vanillaPrerender = ISVehicleBloodUI.prerender
function ISVehicleBloodUI:prerender()
    if not isEnabled() or not allTicked(self) then return vanillaPrerender(self) end
    ISCollapsableWindow.prerender(self)
    if self.vehicle and self.vehicle:getMovingObjectIndex() < 0 then
        self:clearVehicle()
    end
    if not self.vehicle then return end
    local vehicles = allVehicles()
    for _, id in ipairs(SIDES) do
        local intensity = self.sliderBlood[id].currentValue / 100
        for i = 0, vehicles:size() - 1 do
            vehicles:get(i):setBloodIntensity(id, intensity)
        end
        self.sliderBlood[id]:drawText(tostring(self.sliderBlood[id].currentValue), 20, -20, 1, 1, 1, 1, UIFont.Small)
    end
end

local vanillaClose = ISVehicleBloodUI.close
function ISVehicleBloodUI:close()
    if isEnabled() and allTicked(self) and self.vehicle and isClient() then
        local vehicles = allVehicles()
        for i = 0, vehicles:size() - 1 do
            local vehicle = vehicles:get(i)
            if vehicle ~= self.vehicle then
                for _, id in ipairs(SIDES) do
                    sendClientCommand(self.character, "vehicle", "setBloodIntensity",
                        { vehicle = vehicle:getId(), id = id, intensity = self.sliderBlood[id].currentValue / 100 })
                end
            end
        end
    end
    -- vanilla sends the selected vehicle's sides and closes
    return vanillaClose(self)
end
