# PlaceholderAPI

ZaminShop registers a PlaceholderAPI expansion when PlaceholderAPI is installed.

Use ZaminShop placeholders like this:

```text
%zaminshop_placeholder_name%
```

PlaceholderAPI keys are snake_case only, for example `%zaminshop_daily_sell_money%`. Dashed PAPI keys are not resolved. Inside ZaminShop menu YAML, internal placeholders are kebab-case only (see [Menus](menus.md)); the two styles never mix.

## Listing placeholders in game

Players with `zaminshop.player.placeholders` (on by default) can run:

```text
/zaminshop placeholders
/zshop ph
```

The command prints every documented placeholder with the calling player's live value, so you can copy a working placeholder straight from chat.

Example:

```yaml
profile:
  material: PLAYER_HEAD
  slot: 4
  display-name: "&b%player_name%"
  lore:
    - "&7Balance: &a%zaminshop_eco_balance_formatted%"
    - "&7Favorites: &e%zaminshop_favorites_count%"
```

## Balance Placeholders

These use the economy provider currently selected by ZaminShop. They work through ZaminShop's economy layer, so they can display Vault, VaultUnlocked, Essentials, ZaminBalance, item currency, EXP, EXP levels, or another active provider.

```text
%zaminshop_eco_balance%
%zaminshop_eco_balance_fixed%
%zaminshop_eco_balance_formatted%
%zaminshop_eco_balance_commas%
%zaminshop_eco_balance_<number>dp%
```

Examples:

| Placeholder | Example output | Notes |
| ----------- | -------------- | ----- |
| `%zaminshop_eco_balance%` | `1747229.1` | Raw number without currency prefix/suffix. |
| `%zaminshop_eco_balance_fixed%` | `1747229.10` | Two decimal places. |
| `%zaminshop_eco_balance_formatted%` | `$1,747,229.1` | Uses the provider prefix/suffix and ZaminShop number formatting. |
| `%zaminshop_eco_balance_commas%` | `1,747,229.10` | Grouped number with two decimal places. |
| `%zaminshop_eco_balance_0dp%` | `1747229` | Fixed decimal count from the placeholder. |
| `%zaminshop_eco_balance_3dp%` | `1747229.100` | Supports `0dp` through `10dp`. |

`%zaminshop_balance%` still works and is treated like the formatted active balance.

## Player Menu Counts

These are safe to use in menus, lore, and messages where a player is available.

```text
%zaminshop_favorites_count%
%zaminshop_favorites%
%zaminshop_favorite_limit%
%zaminshop_recent_count%
%zaminshop_recent_bought_count%
%zaminshop_recent_sold_count%
```

## Last Transaction

These return the latest recent transaction known for the player.

```text
%zaminshop_last_transaction_amount%
%zaminshop_last_transaction_price%
%zaminshop_last_transaction_type%
```

If the player has no recent transaction, numeric values return `0` and text values return an empty string.

## Sell Limits

Use these when sell limits are enabled.

```text
%zaminshop_daily_sell_money%
%zaminshop_daily_sell_money_limit%
%zaminshop_daily_sell_money_remaining%
%zaminshop_weekly_sell_money%
%zaminshop_weekly_sell_money_limit%
%zaminshop_weekly_sell_money_remaining%
%zaminshop_daily_items_sold%
%zaminshop_daily_items_sold_limit%
%zaminshop_daily_items_sold_remaining%
%zaminshop_weekly_items_sold%
%zaminshop_weekly_items_sold_limit%
%zaminshop_weekly_items_sold_remaining%
```

## Menu Context

These depend on the menu currently being rendered. They are useful in shop item lore, search menus, amount selectors, recent menus, and favorite menus.

```text
%zaminshop_page%
%zaminshop_max%
%zaminshop_query%
%zaminshop_search_query%
%zaminshop_search_count%
%zaminshop_shop%
%zaminshop_shop_id%
%zaminshop_shop_name%
%zaminshop_category%
%zaminshop_category_id%
%zaminshop_category_name%
%zaminshop_current_shop%
%zaminshop_current_shop_id%
%zaminshop_current_shop_name%
%zaminshop_current_category%
%zaminshop_current_category_id%
%zaminshop_current_category_name%
%zaminshop_item%
%zaminshop_item_id%
%zaminshop_current_item%
%zaminshop_current_item_id%
%zaminshop_current_item_name%
%zaminshop_material%
%zaminshop_damage%
%zaminshop_buyprice%
%zaminshop_sellprice%
%zaminshop_buy_price%
%zaminshop_sell_price%
%zaminshop_amount%
%zaminshop_quantity%
%zaminshop_amount_input%
%zaminshop_amount_max%
%zaminshop_amount_control_max%
%zaminshop_max_buyable%
%zaminshop_storage_buyable%
%zaminshop_currency%
%zaminshop_currency_name%
%zaminshop_cost%
%zaminshop_price%
%zaminshop_transaction_id%
%zaminshop_reason%
%selected-item%
%selected-item-name%
```

## Local Menu Placeholders

Bundled menus also use short local placeholders. These are not global PlaceholderAPI placeholders; they are replaced by ZaminShop while rendering that menu.

```text
%query%
%page%
%max_page%
%amount%
%quantity%
%input%
%currency%
%cost%
```

## Message Prefix

Use this for the configured ZaminShop message prefix:

```text
%zaminshop_message_prefix%
```

Inside ZaminShop language files, use:

```text
%prefix%
```

`%selected-item%` resolves to the selected menu item's material directive. `%selected-item-name%` resolves to the selected item's display name or a friendly material name. `%zaminshop_amount_control_max%` is the quick-control cap used by classic amount selector add/set buttons. `%zaminshop_storage_buyable%` computes live how many of the selected item fit in the player's current main inventory storage; outside an amount selector it returns `0`, never a stale value. The internal menu form is `%storage-buyable%`.

## Missing Values

Known ZaminShop numeric placeholders return `0` when no value exists. Known text placeholders return an empty string.

Unknown placeholders are left for PlaceholderAPI or another plugin to resolve.
