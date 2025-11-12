package com.enhanced.fabric.gui;

import com.enhanced.fabric.EnhancedFabricMod;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;

/**
 * Handles click events in menu GUIs.
 */
public class MenuClickHandler {

    public static void register(EnhancedFabricMod mod) {
        // Click handling is done through screen handler callbacks
        // This is registered in the screen handler itself
        EnhancedFabricMod.LOGGER.info("Menu click handler registered");
    }

    public static boolean handleScreenClick(ServerPlayerEntity player, int slot, SlotActionType actionType) {
        MenuManager menuManager = EnhancedFabricMod.getInstance().getMenuManager();
        if (menuManager == null) {
            return false;
        }

        MenuInventory activeMenu = menuManager.getActiveMenu(player);
        if (activeMenu == null) {
            return false;
        }

        // Prevent item movement in menu
        if (actionType == SlotActionType.PICKUP ||
            actionType == SlotActionType.QUICK_MOVE ||
            actionType == SlotActionType.SWAP ||
            actionType == SlotActionType.CLONE ||
            actionType == SlotActionType.THROW ||
            actionType == SlotActionType.PICKUP_ALL ||
            actionType == SlotActionType.QUICK_CRAFT) {

            // Determine click type
            boolean isLeftClick = false;
            boolean isRightClick = false;
            boolean isMiddleClick = false;

            switch (actionType) {
                case PICKUP:
                    isLeftClick = true;
                    break;
                case QUICK_MOVE:
                    isRightClick = true;
                    break;
                case CLONE:
                    isMiddleClick = true;
                    break;
                default:
                    isLeftClick = true;
                    break;
            }

            // Handle the click if it's in the menu inventory
            if (slot >= 0 && slot < activeMenu.getConfig().size) {
                activeMenu.handleClick(slot, isLeftClick, isRightClick, isMiddleClick);
                return true; // Cancel the event
            }
        }

        return false;
    }
}
