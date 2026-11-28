--[[
    Zomboid Fixes B42.20 -- client, recipe groups in the crafting and build windows stay as the player left them

    The recipe list shows groups (one header, the recipes under it) as open, partly open (only what can be crafted now)
    or closed; a click on the header (ISRecipeScrollingListBox:toggleGroup) or the controller's A
    (ISRecipeScrollingListBox:onJoypadDown, groupNode:toggleExpandedState) changes it. But every refresh of the window
    (a container change, a finished craft, the search box) runs Java BaseCraftingLogic.filterRecipeList (42.22 ~187),
    which builds new nodes and then CraftRecipeListNodeCollection.setInitialExpandedStates: each group open when all
    its recipes can be crafted, closed when none can, partial otherwise. So a group the player opened or closed snaps
    back a moment later, and with things moving nearby, again and again.

    Here each group the player toggles is remembered for the session, by its title path (parent group titles and its
    own), and when the list adds a group again (ISRecipeScrollingListBox:addGroup, called for every group on each
    rebuild) the remembered state is set on the new node before the list is drawn. Groups never touched keep the
    game's state. Vanilla's own promotion of a partial group to open when everything in it can be crafted
    (doDrawGroup) still applies.

    Option CraftGroupStates.
--]]

require "Entity/ISUI/CraftRecipe/ISRecipeScrollingListBox"

local function isEnabled()
    local vars = SandboxVars and SandboxVars.ZomboidFixesB42
    return vars ~= nil and vars.CraftGroupStates == true
end

local chosen = {} -- group title path -> CraftRecipeListNodeExpandedState the player left it in

local function keyOf(node)
    local parts = {}
    while node do
        table.insert(parts, 1, tostring(node:getTitle()))
        node = node:getParent()
    end
    return table.concat(parts, "/")
end

local function remember(node)
    if node and isEnabled() then chosen[keyOf(node)] = node:getExpandedState() end
end

local addGroup = ISRecipeScrollingListBox.addGroup
function ISRecipeScrollingListBox:addGroup(groupNode, nodes, recipeToSelect, showAll)
    if groupNode and isEnabled() then
        local state = chosen[keyOf(groupNode)]
        if state and state ~= groupNode:getExpandedState() then groupNode:setExpandedState(state) end
    end
    return addGroup(self, groupNode, nodes, recipeToSelect, showAll)
end

local toggleGroup = ISRecipeScrollingListBox.toggleGroup
function ISRecipeScrollingListBox:toggleGroup(groupNode)
    local result = toggleGroup(self, groupNode)
    remember(groupNode)
    return result
end

local onJoypadDown = ISRecipeScrollingListBox.onJoypadDown
function ISRecipeScrollingListBox:onJoypadDown(button, joypadData)
    local selected = self.items[self.selected]
    local node = selected and selected.groupNode
    local result = onJoypadDown(self, button, joypadData)
    if node and button == Joypad.AButton then remember(node) end
    return result
end
