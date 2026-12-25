# Migrating from ShopGUIPlus or EconomyShopGUI

ZaminShop can convert an existing ShopGUIPlus or EconomyShopGUI setup into ZaminShop categories with one command. The migration reads the other plugin's config folder, writes category files, merges the main menu, reports what moved, and reloads.

## Command

```text
/zaminshop migratefrom shopguiplus
/zaminshop migratefrom economyshopgui
```

Permission:

```text
zaminshop.admin.migrate
```

Console works the same way as in-game. Migrated categories are written into the single-shop layout (`shops/categories/`) with a source prefix, e.g. `shopguiplus-food.yml`, and one `SHOP_CATEGORY` button per category is added to `shops/main-menu.yml` at free grid slots. Existing files are never overwritten; colliding names get a numeric suffix.

The optional pack name argument is still accepted but ignored — the single shop has no packs.

## What gets migrated

| Source | Read from | Becomes |
| ------ | --------- | ------- |
| ShopGUIPlus shops | `plugins/ShopGUIPlus/shops/*.yml` | One ZaminShop category per shop |
| ShopGUIPlus main menu | `shopMenuName` in `plugins/ShopGUIPlus/config.yml` | The shop menu title |
| EconomyShopGUI shops | `plugins/EconomyShopGUI/shops/*.yml` | One ZaminShop category per shop |
| EconomyShopGUI sections | `plugins/EconomyShopGUI/sections/*.yml` | Category title and main-menu icon |
| EconomyShopGUI main title | `shop-title` in `plugins/EconomyShopGUI/config.yml` | The shop menu title |

Per item, the migration carries over:

- Material, including legacy `MATERIAL:data` values (as `material` + `damage`), spawner entities (`SPAWNER-PIG`), potion effects, and custom item providers such as `itemsadder:namespace:item`, which map to ZaminShop's `itemsadder-namespace:item` directives.
- Buy and sell prices. A disabled direction (`sell: -1`, missing `buyPrice`) stays disabled.
- Item quantity, display name, lore, and enchantments.
- Page and slot order: items fill the category in the same order they appeared in the source.

The migrated items reuse ZaminShop's shared amount selector, bulk buy, bulk sell, and purchase confirmation menus, and use the `vault` currency. Section-specific economies from EconomyShopGUI are not carried over; assign `currency-provider` per item afterwards if you used a non-Vault economy.

## The report

After the command finishes you get one summary line plus details:

```text
Migrated 16 shops and 742 items.
```

Everything that could not be mapped is listed — skipped decorations (`type: special` in ShopGUIPlus, `display-item: true` sections in EconomyShopGUI), disabled sections, entries with no buy or sell price, and any item key with no ZaminShop equivalent. Nothing is dropped silently: every skipped entry shows up in the report, and the printed count only includes items that were actually converted.

## After migrating

1. The plugin reloads automatically and the migrated pack is live.
2. Open `/shop` and walk through the migrated categories.
3. Adjust layouts, prices, or the main menu in `plugins/ZaminShop/shops/`.
4. Run `/zaminshop check` if anything looks off — it validates the generated files with file paths and line numbers.

Keep the source plugin disabled or removed once you are happy with the migration so both plugins do not sell the same items.
