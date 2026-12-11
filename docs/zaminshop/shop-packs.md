# Shop Layout

ZaminShop is a single shop plugin: one shop menu, one set of categories, one `/shop` command. There is no pack registration to maintain — drop a category file into the categories folder and ZaminShop picks it up.

Shop content lives in:

```text
plugins/ZaminShop/shops/
  main-menu.yml            # the shop menu (category grid, /shop command)
  categories/              # one file per category
  shared_menus/            # amount selector, bulk buy/sell, purchase confirmation
```

## Categories

Every `.yml` file in `shops/categories/` is loaded as a category. The file name is the category id, so `categories/food.yml` becomes the category `food`:

```yaml
# shops/categories/food.yml
menu_title: "&2&lFood (page %page%)"
rows: 6

pagination:
  shop-item-slots:
    - 10-16
    - 19-25
    - 28-34
    - 37-43

items:
  'filler':
    material: GRAY_STAINED_GLASS_PANE
    slots:
      - 0-53
    display-name: "&r"
    priority: 100

  'bread':
    type: SHOP_ITEM
    material: BREAD
    buy-price: 25
    sell-price: 5
```

Rules:

* Category ids must be unique; two files with the same name cannot exist anyway.
* Add a file, run `/zaminshop reload`, and the category is loaded — no registration edits.
* Remove the file (or rename it with a `disabled_` prefix) and the category is gone after a reload.

## Category Permissions

Category permissions live in the main menu on the `SHOP_CATEGORY` button, or on the category items themselves through the standard `required-permissions` keys.

## Main Menu

`shops/main-menu.yml` is the shop window players open with the configured command:

```yaml
menu_title: "&rZaminShop"
open_command: shop
register_command: true
size: 54

items:
  filler:
    material: GRAY_STAINED_GLASS_PANE
    slots:
      - 0-8
    display-name: "&r"

  blocks:
    type: SHOP_CATEGORY
    material: GRASS_BLOCK
    slot: 20
    display-name: "&aBlocks"
    shop: blocks
```

`SHOP_CATEGORY` opens the category whose id matches `shop:`. The same target can be triggered explicitly:

```yaml
left-click-actions:
  - "[openshopcategory] default blocks"
```

`main-menu.yml` must not define:

```yaml
currencies:
amount-selector:
bulk-buy:
bulk-sell:
purchase-confirmation:
```

## Shared Menus

The shared menus load from `shops/shared_menus/`:

```text
plugins/ZaminShop/shops/shared_menus/amount-selectors/default.yml
plugins/ZaminShop/shops/shared_menus/bulk-buy/default.yml
plugins/ZaminShop/shops/shared_menus/bulk-sell/default.yml
plugins/ZaminShop/shops/shared_menus/purchase-confirmation/default.yml
```

## Legacy Multi-Pack Layout

Older ZaminShop data folders used `shops/packs/<pack>/` plus `shops_registration.yml`. That layout keeps loading unchanged when present, so upgrading servers do not break. To switch to the single-shop layout:

1. Move the pack's `main.yml` to `shops/main-menu.yml`.
2. Move the pack's `categories/*.yml` to `shops/categories/`.
3. Delete `shops_registration.yml` and the empty `shops/packs/` folder.
4. Run `/zaminshop reload`.

Category ids inside files do not change; only their location does.
