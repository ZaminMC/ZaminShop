# Items

Items are configured inside menu and category files under `items:`.

## Basic Shop Item

```yaml
'stone':
  type: SHOP_ITEM
  material: STONE
  slot: 10
  buy-price: 16
  sell-price: 4
```

## Static Menu Item

Static buttons do not need `type`.

```yaml
'info':
  material: OAK_SIGN
  slot: 4
  display-name: "&eShop Info"
  lore:
    - "&7Left-click items to buy."
    - "&7Right-click items to sell."
```

Add actions when the item should do something:

```yaml
'reward':
  material: DIAMOND
  slot: 13
  display-name: "&bReward"
  click-actions:
    - "[console] eco give %player_name% 100"
    - "[message] &aYou received $100."
```

Shared menus can use the current selected shop item directly in `material:`:

```yaml
'selected-item':
  material: "%selected-item%"
  slot: 13
  display-name: "%selected-item-name%"
```

`%selected-item%` resolves to ZaminShop's material directive form. `%selected-item-name%` resolves to the formatted display name for the selected item.

For amount selector logic, `%selected-item-max-stack%` resolves to the selected item's current stack cap.

## Lookup Command

Use `/zaminshop lookup` while holding an item to print the exact `material:` value ZaminShop expects.

Examples:

```text
material: STONE
```

```text
material: hdb-12345
```

```text
material: itemsadder-zaminshop:coin
custom-model-data: 123
```

## Render Command

Use `/zaminshop render` while looking at a chest or trapped chest to turn that layout into starter menu YAML.

What it does:

- reads the targeted chest block, not your currently open inventory
- keeps the chest name as `menu_title` when a custom name exists
- writes `rows`, static `items`, `display-name`, `lore`, `amount`, and other safe item metadata
- uploads the YAML through the built-in HelpChat paste service

What it does not do:

- it does not add `open_command`
- it does not add `register_command`
- it does not add click actions
- it does not add requirements
- it does not add `type`

Barrier row trim markers:

- a single `BARRIER` item still renders normally
- a full 9-slot row of plain barrier blocks is treated as a trim marker
- trim rows are removed from the output
- slots below trimmed rows are moved upward

That lets a rendered chest produce clean menus with 1 to 6 rows instead of always forcing 3 or 6.

## Common Options

| Option | Description |
| ------ | ----------- |
| `type` | Dynamic item type. Static items may omit it. |
| `material` | Bukkit material or supported custom material directive. |
| `slot` | Single inventory slot. |
| `slots` | Slot list or ranges, such as `0-8`. |
| `amount` | Display stack amount. |
| `quantity` | Alternate display amount key accepted by item parsing. |
| `display-name` | Item display name. |
| `lore` | Item lore lines. |
| `below-lore` | Extra lore appended below generated shop item lore where supported. |
| `priority` | Slot conflict priority. Lower numeric priority wins when multiple entries use the same slot. |
| `glow` | Adds enchantment glow where supported. |
| `item-flags` / `flags` | Bukkit item flags. |
| `custom-model-data` | Custom model data value on supported versions. |
| `model` | Model setting accepted by the item loader. |
| `item-model` | Modern item model key when supported by the server version. |
| `tooltip-style` | Tooltip style when supported by the server version. |
| `hide-tooltip` | Hides tooltip when supported by the server version. |
| `enchantment-glint-override` | Controls glint override when supported by the server version. |
| `nbt` and typed `nbt-*` sections | NBT matching and metadata options. |

## Menu Item Types

Current owner-facing item types used by shop and menu loading:

| Type | Used for |
| ---- | -------- |
| `SHOP_ITEM` | Buy/sell item or selected item display. |
| `SHOP_CATEGORY` | Category button in a pack main menu. |
| `PERMISSION` | Permission purchase. |
| `ENCHANTMENT` | Enchantment purchase. |
| `COMMAND` | Command purchase. |
| `SPECIAL` | Special shop item path used by the loader. |
| `SHOP_LINK` | Internal category/shop link item type. |
| `DUMMY` | Static item type when an explicit type is wanted. |
| `FAVORITE_ITEM` | Favorites menu item renderer. |
| `RECENT_ITEM` | Recent menu item renderer. |
| `SEARCH_ITEM` | Search result item renderer. |
| `SELL_SLOT` | Sell GUI input slot. |
| `SELL_ITEM` | Sell GUI returned/sellable item renderer. |
| `SELL_SUMMARY` | Sell GUI summary item. |
| `SEARCH` | Search menu input/control item. |
| `AMOUNT_INPUT` | Amount selector custom input button. |
| `SORT_CYCLE` | Sort mode button. |
| `CONFIRM` | Confirmation menu confirm item. |
| `PLAYER_SETTING` | Player setting toggle item. |

Use action-based buttons for navigation instead of legacy navigation item types:

```yaml
click-actions:
  - "[BACK]"
```

## Prices

```yaml
iron_ingot:
  type: SHOP_ITEM
  material: IRON_INGOT
  buy-price: 32
  sell-price: 8
```

Buy-only item:

```yaml
elytra:
  type: SHOP_ITEM
  material: ELYTRA
  buy-price: 50000
```

Sell-only item:

```yaml
cobblestone:
  type: SHOP_ITEM
  material: COBBLESTONE
  sell-price: 1
```

## Currency Provider

Use a provider ID from `currency.yml`.

```yaml
diamond:
  type: SHOP_ITEM
  material: DIAMOND
  buy-price: 250
  sell-price: 50
  currency-provider: vault
```

## Permission Item

```yaml
vip_fly:
  type: PERMISSION
  material: FEATHER
  slot: 22
  display-name: "&bVIP Fly"
  buy-price: 10000
  permissions:
    - "server.fly"
```

## Command Item

```yaml
kit_starter:
  type: COMMAND
  material: CHEST
  slot: 23
  display-name: "&aStarter Kit"
  buy-price: 500
  commands:
    - "kit starter %player_name%"
  commands-limit: 1
```

## Enchantment Item

```yaml
sharpness:
  type: ENCHANTMENT
  material: ENCHANTED_BOOK
  slot: 24
  display-name: "&eSharpness I"
  buy-price: 1500
  enchantment: SHARPNESS
  enchantment-level: 1
```

## Custom Material Directives

Supported material directives include:

| Format | Description |
| ------ | ----------- |
| `head-<owner>` | Player head by owner name. |
| `basehead-<value>` | Base64/texture head value. |
| `hdb-<id>` | HeadDatabase head ID. |
| `oraxen-<item-id>` | Oraxen item. |
| `craftengine-<namespace>:<item>` | CraftEngine item. |
| `brewery-<recipe>:<quality>` | BreweryX brew item. |
| `executableblocks-<id>` | ExecutableBlocks item. |
| `executableitems-<id>` | ExecutableItems item. |
| `itemsadder-<namespace>:<item>` | ItemsAdder item. |
| `mmoitems-<type>:<id>` | MMOItems item. |

Use the universal `material:` field for custom providers. Do not split provider IDs into separate keys.

```yaml
'custom_coin':
  type: SHOP_ITEM
  material: itemsadder-zaminshop:coin
  buy-price: 100
  sell-price: 25
```

```yaml
'steel_sword':
  type: SHOP_ITEM
  material: nexo-steel_sword
  buy-price: 500
  sell-price: 100
```
