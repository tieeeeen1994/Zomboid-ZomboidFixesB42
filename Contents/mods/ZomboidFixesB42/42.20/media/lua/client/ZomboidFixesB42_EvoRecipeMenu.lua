--[[
    Zomboid Fixes B42.20 -- client, no duplicate lines in the "Add ingredient" menus of soups, stews, salads...

    ISInventoryPaneContextMenu.doEvorecipeMenu (42.22 ~4206) adds one line per usable item through
    ISInventoryPaneContextMenu.addItemInEvoRecipe. It only skips an item when the last item of the same type it recorded
    gives the same "use" text, and spices (Food isSpice, or a non-Food item whose script is a spice) are never
    recorded at all: 30 salt packets give 30 identical "Salt (Spice)" lines, and every line costs the menu a width
    measurement of all the lines before it (ISContextMenu:addOption -> calcWidth).

    Here, while doEvorecipeMenu runs, a line is added only if its submenu has no line yet with the same text, the same
    item type and the same greyed-out reasons (frozen and not allowed frozen, not cooked enough). The line kept is the
    first such item, as vanilla's own check keeps.

    Option EvoRecipeMenuDuplicates.
--]]

require "ISUI/ISInventoryPaneContextMenu"

local function isEnabled()
    local vars = SandboxVars and SandboxVars.ZomboidFixesB42
    return vars ~= nil and vars.EvoRecipeMenuDuplicates == true
end

local seen = nil -- submenu -> { line key = true } while doEvorecipeMenu runs

local addItemInEvoRecipe = ISInventoryPaneContextMenu.addItemInEvoRecipe
ISInventoryPaneContextMenu.addItemInEvoRecipe = function(subMenuRecipe, baseItem, evoItem, extraInfo, evorecipe2, player)
    if seen and evoItem and subMenuRecipe then
        -- the same text vanilla builds, plus what greys the line out
        local txt = getText("ContextMenu_From_Ingredient", evoItem:getName(), extraInfo)
        if evorecipe2:isResultItem(baseItem) then
            txt = getText("ContextMenu_Add_Ingredient", evoItem:getName(), extraInfo)
        end
        local frozen = instanceof(evoItem, "Food") and evoItem:isFrozen() and not evorecipe2:isAllowFrozenItem()
        local uncooked = not evorecipe2:needToBeCooked(evoItem)
        local key = string.trim(txt) .. "|" .. evoItem:getFullType() .. "|" .. tostring(frozen) .. "|" .. tostring(uncooked)
        local lines = seen[subMenuRecipe]
        if not lines then
            lines = {}
            seen[subMenuRecipe] = lines
        end
        if lines[key] then return end
        lines[key] = true
    end
    return addItemInEvoRecipe(subMenuRecipe, baseItem, evoItem, extraInfo, evorecipe2, player)
end

local doEvorecipeMenu = ISInventoryPaneContextMenu.doEvorecipeMenu
ISInventoryPaneContextMenu.doEvorecipeMenu = function(...)
    if not isEnabled() then return doEvorecipeMenu(...) end
    local outer = seen
    seen = {}
    local ok, err = pcall(doEvorecipeMenu, ...)
    seen = outer
    if not ok then error(err, 0) end
end
