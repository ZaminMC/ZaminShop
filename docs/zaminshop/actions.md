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

Standard engine actions:

| Action | Description |
| ------ | ----------- |
| `[message]` | Sends a message to the player. |
| `[minimessage]` | Sends a MiniMessage-formatted message to the viewer. |
| `[broadcast]` / `[minibroadcast]` | Broadcasts a message. |
| `[console]` | Runs a command as console. |
| `[player]` | Runs a command as the player. |
| `[chat]` | Makes the player send chat text. |
| `[commandevent]` | Fires a player command event. |
| `[sound]` / `[rawsound]` | Plays a sound for the player. |
| `[broadcastsound]` / `[broadcastrawsound]` / `[broadcastsoundworld]` / `[broadcastrawsoundworld]` | Broadcasts sounds. |
| `[close]` | Closes the menu. |
| `[refresh]` | Refreshes items in the current menu view. |
| `[openmenu]` / `[openguimenu]` | Opens an internal configured menu. |
| `[json]` / `[jsonbroadcast]` / `[broadcastjson]` | Sends JSON messages. |
| `[actionbar]` | Sends an action bar message. |
| `[log]` | Logs a message to console. |
| `[connect]` | Connects the player to a server. |
| `[giveexp]` / `[takeexp]` / `[givemoney]` / `[takemoney]` / `[givepermission]` / `[takepermission]` | Resource and permission actions. |
| `[meta]` / `[ephemeralcooldown]` | Persistent meta and cooldown actions. |
| `[placeholder]` | Outputs a parsed placeholder. |

ZaminShop commerce actions (the full list is handled by `ZShopCommerceActions`):

| Action | Description |
| ------ | ----------- |
| `[zshop_open] <category>` | Opens a category menu (empty target opens the main menu). |
| `[zshop_back]` | Reopens the previous ZaminShop menu. |
| `[zshop_category_page] <next\|prev\|first\|last\|N>` | Switches main-menu category pages. |
| `[zshop_buy] <category> <itemId> [amount]` | Executes a buy. |
| `[zshop_sell] <category> <itemId> [amount]` | Executes a sell. |
| `[zshop_sellall] [category] [itemId]` | Opens the sell-all menu, or sells every matching item. |
| `[zshop_slot] <slot>` (+ `_right`, `_middle`, `_shift_left`, `_shift_right`) | Runs the commerce action bound to the item in that slot. |
| `[zshop_amount_selector] <buy\|sell> <category> <itemId> [amount]` | Opens the amount selector. |
| `[zshop_amount] <set\|add\|remove\|max> [n]` | Mutates the pending amount. |
| `[zshop_amount_input]` | Opens typed amount entry (sign or chat). |
| `[zshop_amount_buy]` / `[zshop_amount_sell]` / `[zshop_amount_sellall]` | Executes the pending trade. |
| `[zshop_confirm_buy]` / `[zshop_confirm_sell]` | Confirms the pending trade. |
| `[zshop_cancel_pending]` | Drops the pending trade and returns to the shop. |
| `[zshop_bulk_buy] <stacks>` / `[zshop_bulk_sell] <stacks>` | Bulk trades N stacks. |
| `[zshop_bulk_buy_menu]` / `[zshop_bulk_sell_menu]` | Opens the bulk menus. |
| `[zshop_favorite_toggle] <category> <itemId>` | Toggles the item in favorites. |
| `[zshop_favorites] [page] [sort]` / `[zshop_recent] [page] [sort]` | Opens the favorites / recent menus. |
| `[zshop_search]` / `[zshop_search_results] [page] [sort]` | Starts search / reopens results. |
| `[zshop_sort_next]` / `[zshop_sort_prev]` / `[zshop_sort_reset]` | Changes list sorting. |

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

Open a category:

```yaml
blocks:
  material: GRASS_BLOCK
  slot: 21
  display-name: "&aBlocks"
  left-click-actions:
    - "[zshop_open] building_blocks"
```

Reopen the previous menu:

```yaml
'back-to-shop':
  material: BARRIER
  slot: 49
  display-name: "&cBack"
  left-click-actions:
    - "[zshop_back]"
```

`[zshop_back]` reopens the previous ZaminShop menu and falls back to the shop main menu when
there is no history.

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
