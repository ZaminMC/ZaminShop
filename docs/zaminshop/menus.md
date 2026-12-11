# Menus

Menus are YAML inventories.

ZaminShop uses pack main menus, category menus, standalone menus, and shared transaction menus.

## Basic Menu

```yaml
menu-title: "&8Example Menu"
size: 27
open-command: examplemenu
register-command: true

items:
  'info':
    material: OAK_SIGN
    slot: 13
    display-name: "&eInformation"
    lore:
      - "&7This is a static menu item."
```

The loader also accepts the older underscore keys used by bundled defaults, such as `menu_title` and `open_command`. New examples use kebab-case.

Static menu items do not need `type`. ZaminShop still accepts `CUSTOM` as a legacy alias, but owner-facing examples should omit it.

## Menu Options

Common top-level keys:

```yaml
menu-title: "&8Menu"
size: 54
rows: 6
open-command: menu
open-commands:
  - menu
register-command: true
update-interval: 20
open-requirement:
open-actions:
close-actions:
pagination:
items:
```

## Click Action Keys

```yaml
left-click-actions:
  - "[message] &aLeft click"
right-click-actions:
  - "[message] &eRight click"
shift-left-click-actions:
  - "[message] &bShift left"
shift-right-click-actions:
  - "[message] &dShift right"
middle-click-actions:
  - "[message] &6Middle click"
click-actions:
  - "[message] &7Any click"
```

## Page-Specific Slots

General menu items and dynamic list renderers can use page-specific slots.

```yaml
items:
  'empty-slot':
    material: RED_STAINED_GLASS_PANE
    display-name: "&cEmpty Slot"
    slots:
      single-page:
        - 10-16
        - 19-25
      first-page:
        - 10-16
        - 19-25
      middle-page:
        - 9-17
        - 18-26
      last-page:
        - 11-17
        - 20-26
```

Only use page states that the menu's pagination layout actually uses.

## Built-In Menus

| Menu ID | File |
| ------- | ---- |
| `shop-main` | `shops/menus/shop-main.yml` |
| `category` | `shops/menus/category.yml` |
| `amount-selector` | `shops/menus/amount-selector.yml` |
| `bulk-buy` | `shops/menus/bulk-buy.yml` |
| `bulk-sell` | `shops/menus/bulk-sell.yml` |
| `purchase-confirmation` | `shops/menus/purchase-confirmation.yml` |
| `favorites` | `shops/menus/favorites.yml` |
| `recent` | `shops/menus/recent.yml` |
| `search` | `shops/menus/search.yml` |
| `sell` | `sell-gui.yml` (ZaminShop-built sell GUI layout) |

For the bundled standalone menus, `[openguimenu]` accepts the file-style IDs without `.yml`:

```text
favorites_menu
recent_menu
search_menu
sell_menu
```

Those resolve to the built-in runtime menus. Shared pack menus such as amount selectors and confirmation menus are still selected through `shops_registration.yml`.

## Amount Selector Items

Amount controls are plain menu items whose behavior comes entirely from click actions:

```yaml
'set16':
  material: LIME_STAINED_GLASS_PANE
  slot: 12
  display-name: "&aSet 16"
  click_actions:
    - "[amount] set 16"
```

```yaml
'custom-amount':
  type: AMOUNT_INPUT
  material: OAK_SIGN
  slot: 22
  display-name: "&eCustom Amount"
  click_actions:
    - "[amount-input]"
```

`type: AMOUNT_INPUT` is only for the dynamic input display; every behavior, including opening the input, lives in `click_actions`. The old `type: AMOUNT_CONTROL` with `amount-action`/`amount-value` metadata is no longer supported and startup validation reports it with the replacement.

Amount and bulk menus never treat item ids such as `confirm`, `cancel`, `buyMore`, `sellMore`, or `set64` as implicit built-in controls. Configure confirm, back, and bulk navigation through normal `click-actions`.

Selected item preview slots do not need `type: SHOP_ITEM` in shared menus anymore.

```yaml
'selected-item':
  material: "%selected-item%"
  slot: 13
  display-name: "%selected-item-name%"
```

Shared amount and bulk menus can also use the selected item display name directly:

```yaml
'selected-item':
  material: "%selected-item%"
  display-name: "%selected-item-name%"
```

Amount selector view requirements can also use:

- `%menu_mode%` or `%zaminshop_menu_mode%` for `buy` / `sell`
- `%selected-item-max-stack%` or `%zaminshop_selected-item-max-stack%` for the current item stack cap
- `%amount-control-max%` or the PlaceholderAPI form `%zaminshop_amount_control_max%` for the quick-control cap used by add/set buttons
- `%amount_max%` or `%zaminshop_max_amount%` for the current allowed amount
- `%storage-buyable%` or `%zaminshop_storage_buyable%` for how many of the selected item fit in the player's current inventory

Amount selector and bulk stack menu actions can be declared as plain configured items with click actions:

```yaml
'confirm-buy-action':
  material: GREEN_STAINED_GLASS
  slot: 33
  click-actions:
    - "[buy] %selected-item% %amount%"
```

```yaml
'buy-one-action':
  material: LIME_STAINED_GLASS_PANE
  slot: 29
  click-actions:
    - "[buy] %selected-item% 1"

'buy-stack-action':
  material: LIME_STAINED_GLASS_PANE
  slot: 30
  click-actions:
    - "[buy] %selected-item% 64"

'fill-inventory-action':
  material: CHEST
  slot: 31
  click-actions:
    - "[buy] %selected-item% %storage-buyable%"
```

```yaml
'open-bulk-buy-action':
  material: CHEST
  slot: 31
  click-actions:
    - "[open_bulk_buy]"
```

```yaml
'open-bulk-sell-action':
  material: CHEST
  slot: 31
  click-actions:
    - "[open_bulk_sell]"
```

Bulk stack entries still use click actions with an explicit stack count:

```yaml
'stack-4':
  material: CHEST
  slot: 14
  click-actions:
    - "[bulk_buy] 4"
```

Back buttons in amount and bulk menus can use the normal back action:

```yaml
'back-action':
  material: BARRIER
  slot: 40
  click-actions:
    - "[back]"
```

Input mode is configured in `gui-settings.yml`. Current input modes are `SIGN` and `CHAT`.

## Back On Close

Use `[BACK_ON_CLOSE]` before a menu-opening action when the next menu should reopen the current menu after a manual close.

```yaml
'open-category':
  material: CHEST
  slot: 11
  click-actions:
    - "[BACK_ON_CLOSE]"
    - "[menu] building-blocks"
```

This is per transition, not a global stack:

- `Main -> Category` with `[BACK_ON_CLOSE]`: closing `Category` reopens `Main`
- `Category -> Amount Selector` with `[BACK_ON_CLOSE]`: closing `Amount Selector` reopens `Category`
- If the next menu opens without `[BACK_ON_CLOSE]`, that new menu closes normally
- If `[BACK_ON_CLOSE]` is followed by no menu action, it does nothing

The related config lives in `config.yml`:

```yaml
menu-navigation:
  back-on-close:
    enabled: true
    max-depth: 5
    debug: false
```
