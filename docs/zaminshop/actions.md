# Actions

Actions run from menu items, open actions, close actions, and requirement results.

## Syntax

```yaml
left-click-actions:
  - "[message] &aHello!"
  - "[console] say %player_name% clicked the menu"
```

Action names are case-insensitive.

## Click Types

```yaml
left-click-actions:
right-click-actions:
shift-left-click-actions:
shift-right-click-actions:
middle-click-actions:
click-actions:
```

`click-actions` is the fallback for clicks without a more specific action list.

## Action Types

Current action tokens:

| Action | Description |
| ------ | ----------- |
| `[message]` | Sends a message to the player. |
| `[broadcast]` | Broadcasts a message. |
| `[console]` | Runs a command as console. |
| `[player]` | Runs a command as the player. |
| `[chat]` | Makes the player send chat text. |
| `[sound]` | Plays a configured sound. |
| `[rawsound]` | Plays a raw Bukkit sound. |
| `[close]` | Closes the menu. |
| `[open]` / `[openguimenu]` | Opens an internal configured menu. |
| `[openshopmenu]` | Opens a shop pack main menu from `shops_registration.yml`. |
| `[openshopcategory]` | Opens a category inside a shop pack. |
| `[back_on_close]` | Arms the next menu open in the same action chain so a manual close returns to the current menu. |
| `[back]` | Goes back where the current session supports it. |
| `[refresh]` | Refreshes the current menu. |
| `[next]` / `[next_page]` | Goes to the next page. |
| `[previous]` / `[previous_page]` | Goes to the previous page. |
| `[toggle_favorite]` | Toggles a favorite item. |
| `[clear_favorites]` | Clears favorites. |
| `[clear_recent]` | Clears recent transactions. |
| `[sort_next]` | Moves to the next sort mode. |
| `[sort_previous]` | Moves to the previous sort mode. |
| `[sort_reset]` | Resets sorting. |
| `[toggle_player_setting]` | Toggles a player setting. |
| `[search]` | Starts or opens search flow. |
| `[change_amount]` / `[amount-input]` | Opens the sign/chat amount entry. |
| `[amount] set <n>` | Sets the amount selector value to n. |
| `[amount] add <n>` | Adds n to the amount selector value. |
| `[amount] remove <n>` | Removes n from the amount selector value. |
| `[amount_confirm]` | Confirms the amount selector (buy or sell). |
| `[amount_cancel]` | Cancels the amount selector. |
| `[amount_sell_all]` | Sells everything in the inventory from the amount selector. |
| `[open_bulk_buy]` | Opens the bulk buy menu. |
| `[open_bulk_sell]` | Opens the bulk sell menu. |
| `[return_from_bulk]` | Returns from a bulk menu to the amount selector. |
| `[buy]` | Buys the selected/current item. |
| `[sell]` | Sells the selected/current item. |
| `[sell_all]` | Sells all matching items. |
| `[shop]` | Opens a shop/category target using the current pack context. |
| `[category]` | Legacy alias for category/shop target actions. |

## Examples

Open another menu:

```yaml
favorites:
  material: ENDER_CHEST
  slot: 11
  display-name: "&eFavorites"
  left-click-actions:
    - "[openguimenu] favorites_menu"
```

Open a shop pack main menu:

```yaml
survival:
  material: EMERALD
  slot: 20
  display-name: "&aSurvival Shop"
  left-click-actions:
    - "[openshopmenu] survival_shop"
```

Open a category inside a pack:

```yaml
blocks:
  material: GRASS_BLOCK
  slot: 21
  display-name: "&aBlocks"
  left-click-actions:
    - "[openshopcategory] survival_shop building_blocks"
```

Open a menu that should return on manual close:

```yaml
'open-building-blocks':
  material: STONE
  slot: 10
  display-name: "&aBuilding Blocks"
  click-actions:
    - "[BACK_ON_CLOSE]"
    - "[menu] building-blocks"
```

`[BACK_ON_CLOSE]` is one-shot. It only applies to the next real menu open in the same action chain.

Run commands:

```yaml
reward:
  material: DIAMOND
  slot: 13
  display-name: "&bReward"
  left-click-actions:
    - "[console] eco give %player_name% 100"
    - "[message] &aYou received $100."
```
