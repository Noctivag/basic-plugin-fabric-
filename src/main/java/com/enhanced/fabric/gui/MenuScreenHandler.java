package com.enhanced.fabric.gui;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Custom screen handler for menu GUIs that prevents item movement
 * and handles click actions.
 */
public class MenuScreenHandler extends GenericContainerScreenHandler {
    private final MenuInventory menuInventory;
    private final int rows;

    public MenuScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory, int rows, MenuInventory menuInventory) {
        super(getScreenHandlerType(rows), syncId, playerInventory, inventory, rows);
        this.menuInventory = menuInventory;
        this.rows = rows;
    }

    private static ScreenHandlerType<GenericContainerScreenHandler> getScreenHandlerType(int rows) {
        return switch (rows) {
            case 1 -> ScreenHandlerType.GENERIC_9X1;
            case 2 -> ScreenHandlerType.GENERIC_9X2;
            case 3 -> ScreenHandlerType.GENERIC_9X3;
            case 4 -> ScreenHandlerType.GENERIC_9X4;
            case 5 -> ScreenHandlerType.GENERIC_9X5;
            case 6 -> ScreenHandlerType.GENERIC_9X6;
            default -> ScreenHandlerType.GENERIC_9X3;
        };
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slot) {
        // Prevent shift-clicking items
        return ItemStack.EMPTY;
    }

    @Override
    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        // Check if the slot is in the menu inventory (not player inventory)
        if (slotIndex >= 0 && slotIndex < rows * 9) {
            // Determine click type
            boolean isLeftClick = button == 0 && actionType == SlotActionType.PICKUP;
            boolean isRightClick = button == 1 && actionType == SlotActionType.PICKUP;
            boolean isMiddleClick = button == 2 && actionType == SlotActionType.CLONE;

            // Handle the menu click
            if (menuInventory != null) {
                menuInventory.handleClick(slotIndex, isLeftClick, isRightClick, isMiddleClick);
            }

            // Don't call super to prevent default behavior
            return;
        }

        // For player inventory slots, also prevent interaction
        // This keeps items from being moved in/out of the menu
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return this.inventory.canPlayerUse(player);
    }
}
