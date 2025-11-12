# GUI Menu System - Deluxe Menus Style

This Enhanced Fabric Plugin now includes a comprehensive GUI menu system similar to the popular Deluxe Menus plugin. This system allows you to create customizable GUI menus with clickable items that can execute commands, switch servers (via Velocity proxy), and more.

## Features

- **Customizable GUI Menus**: Create unlimited custom menus with JSON configuration
- **Velocity Server Switcher**: Seamlessly switch between servers on a Velocity proxy network
- **Command Execution**: Execute player commands or console commands from menu items
- **Menu Navigation**: Link menus together with open menu actions
- **Permission Support**: Control access to menus and individual menu items
- **Dynamic Updates**: Reload menu configurations without restarting the server
- **Rich Customization**: Full control over item appearance, lore, enchantments, and more

## Commands

- `/menu` - Opens the default main menu
- `/menu <menuId>` - Opens a specific menu by ID
- `/menureload` - Reloads all menu configurations (requires `enhancedfabric.admin.menureload` permission)

## Configuration

### Main Config

The GUI menu system can be enabled/disabled in the main config (`config/enhancedfabric/config.json`):

```json
{
  "guiMenu": {
    "enabled": true,
    "menusDirectory": "config/enhancedfabric/menus",
    "menuFiles": {
      "main": "main_menu.json",
      "servers": "server_selector.json"
    }
  }
}
```

### Menu Configuration Files

Menu configuration files are stored in `config/enhancedfabric/menus/` and use JSON format.

#### Example: Main Menu (`main_menu.json`)

```json
{
  "name": "main",
  "title": "&6&lMain Menu",
  "size": 27,
  "openCommand": "menu",
  "permission": "",
  "updateOnTick": false,
  "updateInterval": 20,
  "items": [
    {
      "slot": 11,
      "material": "COMPASS",
      "displayName": "&b&lServer Selector",
      "lore": [
        "&7Click to view available servers",
        "",
        "&eClick to open!"
      ],
      "amount": 1,
      "glowing": true,
      "customModelData": 0,
      "leftClickActions": [
        {
          "type": "OPEN_MENU",
          "action": "servers"
        }
      ]
    },
    {
      "slot": 13,
      "material": "ENDER_PEARL",
      "displayName": "&d&lTeleport Hub",
      "lore": [
        "&7Quick teleport commands",
        "",
        "&eLeft Click: &fTeleport to spawn",
        "&eRight Click: &fGo back"
      ],
      "leftClickActions": [
        {
          "type": "COMMAND",
          "action": "spawn",
          "permission": "enhancedfabric.spawn"
        }
      ],
      "rightClickActions": [
        {
          "type": "COMMAND",
          "action": "back",
          "permission": "enhancedfabric.back"
        }
      ]
    },
    {
      "slot": 15,
      "material": "BARRIER",
      "displayName": "&c&lClose Menu",
      "lore": [
        "&7Click to close this menu"
      ],
      "leftClickActions": [
        {
          "type": "CLOSE"
        }
      ]
    }
  ]
}
```

#### Example: Server Selector (`server_selector.json`)

```json
{
  "name": "servers",
  "title": "&b&lServer Selector",
  "size": 27,
  "permission": "",
  "items": [
    {
      "slot": 10,
      "material": "GRASS_BLOCK",
      "displayName": "&a&lSurvival Server",
      "lore": [
        "&7Join the survival server",
        "",
        "&eClick to connect!"
      ],
      "leftClickActions": [
        {
          "type": "SERVER",
          "action": "survival"
        }
      ]
    },
    {
      "slot": 12,
      "material": "COMMAND_BLOCK",
      "displayName": "&e&lCreative Server",
      "lore": [
        "&7Join the creative server",
        "",
        "&eClick to connect!"
      ],
      "leftClickActions": [
        {
          "type": "SERVER",
          "action": "creative"
        }
      ]
    },
    {
      "slot": 14,
      "material": "DIAMOND_SWORD",
      "displayName": "&c&lMinigames Server",
      "lore": [
        "&7Join the minigames server",
        "",
        "&eClick to connect!"
      ],
      "leftClickActions": [
        {
          "type": "SERVER",
          "action": "minigames"
        }
      ]
    },
    {
      "slot": 16,
      "material": "ARROW",
      "displayName": "&e&lBack",
      "lore": [
        "&7Return to main menu"
      ],
      "leftClickActions": [
        {
          "type": "OPEN_MENU",
          "action": "main"
        }
      ]
    }
  ]
}
```

## Menu Configuration Reference

### Menu Properties

| Property | Type | Description | Default |
|----------|------|-------------|---------|
| `name` | String | Internal menu identifier | Required |
| `title` | String | Menu title (supports color codes) | Required |
| `size` | Integer | Menu size (9, 18, 27, 36, 45, or 54) | 54 |
| `openCommand` | String | Custom command to open this menu | null |
| `permission` | String | Permission required to open the menu | "" |
| `updateOnTick` | Boolean | Whether to update the menu periodically | false |
| `updateInterval` | Integer | Update interval in ticks (20 ticks = 1 second) | 20 |
| `items` | Array | List of menu items | [] |

### MenuItem Properties

| Property | Type | Description | Default |
|----------|------|-------------|---------|
| `slot` | Integer | Slot position (0-53) | Required |
| `material` | String | Minecraft item material | "STONE" |
| `displayName` | String | Item display name (supports color codes) | "&fItem" |
| `lore` | Array | Item lore lines (supports color codes) | [] |
| `amount` | Integer | Item stack size | 1 |
| `glowing` | Boolean | Whether the item should glow | false |
| `customModelData` | Integer | Custom model data value | 0 |
| `viewPermission` | String | Permission required to see this item | null |
| `leftClickActions` | Array | Actions to execute on left click | [] |
| `rightClickActions` | Array | Actions to execute on right click | [] |
| `middleClickActions` | Array | Actions to execute on middle click | [] |

### MenuAction Properties

| Property | Type | Description | Default |
|----------|------|-------------|---------|
| `type` | String | Action type (see below) | Required |
| `action` | String | Action parameter | Required |
| `permission` | String | Permission required to execute | null |
| `denyMessage` | String | Message shown when permission is denied | "&cYou don't have permission!" |

### Action Types

| Type | Description | Action Parameter |
|------|-------------|------------------|
| `COMMAND` | Executes a command as the player | Command to execute (without `/`) |
| `CONSOLE_COMMAND` | Executes a command as console | Command to execute (without `/`) |
| `SERVER` | Switches to another server (Velocity) | Server name to connect to |
| `CLOSE` | Closes the current menu | None (can be empty) |
| `OPEN_MENU` | Opens another menu | Menu ID to open |

## Placeholders

The following placeholders can be used in commands:

- `{player}` - Player's name
- `{uuid}` - Player's UUID
- `{world}` - Current world name
- `{x}` - Player's X coordinate
- `{y}` - Player's Y coordinate
- `{z}` - Player's Z coordinate

Example:
```json
{
  "type": "CONSOLE_COMMAND",
  "action": "give {player} diamond 1"
}
```

## Color Codes

Use Minecraft color codes with `&` prefix:

- `&0` - Black
- `&1` - Dark Blue
- `&2` - Dark Green
- `&3` - Dark Aqua
- `&4` - Dark Red
- `&5` - Dark Purple
- `&6` - Gold
- `&7` - Gray
- `&8` - Dark Gray
- `&9` - Blue
- `&a` - Green
- `&b` - Aqua
- `&c` - Red
- `&d` - Light Purple
- `&e` - Yellow
- `&f` - White
- `&l` - Bold
- `&m` - Strikethrough
- `&n` - Underline
- `&o` - Italic
- `&r` - Reset

## Velocity Server Switching

To use the server switching feature, you must be running your Minecraft servers behind a Velocity proxy. The plugin sends `/server <servername>` commands that the Velocity proxy intercepts and handles.

### Velocity Configuration

Ensure your Velocity `velocity.toml` has server switching enabled:

```toml
[servers]
survival = "127.0.0.1:25566"
creative = "127.0.0.1:25567"
minigames = "127.0.0.1:25568"
```

## Permissions

- `enhancedfabric.admin.menureload` - Allows reloading menu configurations
- Custom permissions can be defined in menu items and actions

## Examples

### Economy Shop Menu

```json
{
  "name": "shop",
  "title": "&6&lShop",
  "size": 27,
  "items": [
    {
      "slot": 10,
      "material": "DIAMOND",
      "displayName": "&b&l1 Diamond",
      "lore": [
        "&7Price: &a$100",
        "",
        "&eClick to purchase!"
      ],
      "leftClickActions": [
        {
          "type": "CONSOLE_COMMAND",
          "action": "give {player} diamond 1",
          "permission": "enhancedfabric.shop.diamond"
        }
      ]
    }
  ]
}
```

### Admin Tools Menu

```json
{
  "name": "admin",
  "title": "&c&lAdmin Tools",
  "size": 27,
  "permission": "enhancedfabric.admin",
  "items": [
    {
      "slot": 10,
      "material": "COMMAND_BLOCK",
      "displayName": "&c&lGamemode Creative",
      "viewPermission": "enhancedfabric.admin.gamemode",
      "leftClickActions": [
        {
          "type": "COMMAND",
          "action": "gamemode creative"
        }
      ]
    }
  ]
}
```

## Tips

1. **Slot Numbers**: Slots are numbered 0-53, starting from top-left (0) to bottom-right (53)
2. **Menu Size**: Must be a multiple of 9 (9, 18, 27, 36, 45, or 54)
3. **Testing**: Use `/menureload` to test changes without restarting the server
4. **Materials**: Use uppercase Minecraft item IDs (e.g., "DIAMOND_SWORD", "STONE", "GRASS_BLOCK")
5. **Validation**: Invalid menu configurations will be logged in the server console

## Troubleshooting

**Menu doesn't open:**
- Check that the menu is registered in the main config's `menuFiles` section
- Verify the JSON syntax is valid
- Check the server logs for errors

**Server switching doesn't work:**
- Ensure you're running Velocity proxy
- Verify server names match your Velocity configuration
- Check that players have permission to switch servers

**Items don't appear:**
- Verify the material name is correct (case-sensitive)
- Check if a `viewPermission` is set and the player has it
- Ensure the slot number is within the menu size

## Integration

The GUI menu system integrates seamlessly with other Enhanced Fabric Plugin features:

- Use with the economy system for shops
- Combine with teleport commands for warp menus
- Create admin panels with moderation commands
- Build server hubs with navigation menus

Enjoy your new GUI menu system!
