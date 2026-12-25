# Shop Structure

ZaminShop is a single-shop plugin: there is one shop, its category files, and its menus.
The old multi-shop "shop pack" system (pack folders, `shops_registration.yml`, per-pack
commands and currencies) was removed; upgraded servers' legacy folders are converted by the
migration service instead of being loaded as packs.

## Layout

```text
plugins/ZaminShop/
`-- shops/
    |-- categories/
    |   |-- building_blocks.yml
    |   |-- colorful_blocks.yml
    |   |-- food.yml
    |   |-- minerals.yml
    |   |-- miscellaneous.yml
    |   |-- mob_drops.yml
    |   |-- redstone_items.yml
    |   `-- spawners.yml
    `-- menus/
        |-- shop-main.yml
        |-- category.yml
        |-- amount-selector.yml
        |-- bulk-buy.yml
        |-- bulk-sell.yml
        |-- purchase-confirmation.yml
        |-- favorites.yml
        |-- recent.yml
        |-- search.yml
        `-- example-menu.yml
```

* `shops/categories/` — every YAML file in the folder is a category; there is no registry
  file to list them. Each file is a menu-format file whose items carry `buy-price` /
  `sell-price`.
* `shops/menus/` — engine menus. `shop-main.yml` defines the main category menu, its
  `open_command` (default `/shop`), and the `[zshop_open]` links to categories. The other
  files are the amount selector, bulk menus, purchase confirmation, favorites, recent
  transactions, and search menus; `gui-settings.yml` selects their shared defaults under
  `shared-menu-defaults`.

## Categories

A category file is a menu file plus priced shop items:

```yaml
menu_title: "ZaminShop ➜ Minerals"
rows: 5
pagination:
  shop-item-slots:
    - 10-16
    - 19-25
    - 28-34
items:
  'coal':
    type: SHOP_ITEM
    material: COAL
    buy-price: 100
    sell-price: 1.8
```

A missing `buy-price` or `sell-price` disables that trade direction. Items can set
`currency-provider: <provider-id>` to trade in a specific currency; otherwise the shop /
global default from `currency.yml` applies.

## Main menu

`shops/menus/shop-main.yml` is a normal engine menu. Categories are linked with click
commands such as `- "[zshop_open] minerals"` and can be rendered dynamically with the
`%zshop_category_<n>_*%` placeholders. Its `open_command` label is registered at runtime
(collision-checked) and can be changed there.

## Legacy packs

Servers upgrading from a pack-based layout keep working: the migration service
(`/zaminshop migrate`) converts legacy pack folders into single-shop categories, and
`/zaminshop migratefrom <shopguiplus|economyshopgui>` converts competitor configs. See
[migration.md](migration.md).
