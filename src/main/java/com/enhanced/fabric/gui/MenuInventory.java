package com.enhanced.fabric.gui;

import com.enhanced.fabric.util.PermissionUtil;
import com.enhanced.fabric.util.TextUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents an active menu inventory for a player.
 */
public class MenuInventory {
    private final ServerPlayerEntity player;
    private final MenuConfig config;
    private final MenuManager manager;
    private final SimpleInventory inventory;

    public MenuInventory(ServerPlayerEntity player, MenuConfig config, MenuManager manager) {
        this.player = player;
        this.config = config;
        this.manager = manager;
        this.inventory = new SimpleInventory(config.size);
        buildInventory();
    }

    private void buildInventory() {
        // Clear inventory
        inventory.clear();

        // Add items
        for (MenuConfig.MenuItem item : config.items) {
            // Check view permission
            if (item.viewPermission != null && !item.viewPermission.isEmpty()) {
                if (!PermissionUtil.hasPermission(player, item.viewPermission)) {
                    continue;
                }
            }

            ItemStack itemStack = createItemStack(item);
            if (item.slot >= 0 && item.slot < config.size) {
                inventory.setStack(item.slot, itemStack);
            }
        }
    }

    private ItemStack createItemStack(MenuConfig.MenuItem item) {
        // Get item from material name
        Item material = getMaterial(item.material);
        ItemStack stack = new ItemStack(material, item.amount);

        // Set display name
        stack.set(DataComponentTypes.CUSTOM_NAME, TextUtil.colorize(item.displayName));

        // Set lore
        if (!item.lore.isEmpty()) {
            List<Text> loreLines = new ArrayList<>();
            for (String line : item.lore) {
                loreLines.add(TextUtil.colorize(line));
            }
            stack.set(DataComponentTypes.LORE, new LoreComponent(loreLines));
        }

        // Set custom model data
        if (item.customModelData > 0) {
            stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new net.minecraft.component.type.CustomModelDataComponent(item.customModelData));
        }

        // Add glowing effect
        if (item.glowing) {
            stack.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        }

        return stack;
    }

    private Item getMaterial(String materialName) {
        try {
            Identifier id = Identifier.of("minecraft", materialName.toLowerCase());
            return Registries.ITEM.get(id);
        } catch (Exception e) {
            return Items.STONE;
        }
    }

    public void open() {
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, playerInventory, playerEntity) -> {
                    return new MenuScreenHandler(syncId, playerInventory, inventory, getRows(), this);
                },
                TextUtil.colorize(config.title)
        ));
    }

    private ScreenHandlerType<?> getScreenHandlerType() {
        int rows = getRows();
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

    private int getRows() {
        return config.size / 9;
    }

    public void handleClick(int slot, boolean isLeftClick, boolean isRightClick, boolean isMiddleClick) {
        // Find the menu item at this slot
        MenuConfig.MenuItem item = null;
        for (MenuConfig.MenuItem menuItem : config.items) {
            if (menuItem.slot == slot) {
                item = menuItem;
                break;
            }
        }

        if (item == null) {
            return;
        }

        // Get the appropriate actions
        List<MenuConfig.MenuAction> actions = new ArrayList<>();
        if (isLeftClick) {
            actions.addAll(item.leftClickActions);
        } else if (isRightClick) {
            actions.addAll(item.rightClickActions);
        } else if (isMiddleClick) {
            actions.addAll(item.middleClickActions);
        }

        // Execute actions
        for (MenuConfig.MenuAction action : actions) {
            ActionHandler.executeAction(player, action, manager);
        }
    }

    public Inventory getInventory() {
        return inventory;
    }

    public MenuConfig getConfig() {
        return config;
    }
}
