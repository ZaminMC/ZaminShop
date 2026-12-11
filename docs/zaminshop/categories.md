# Categories

Category files hold the items players buy and sell.

They live inside a shop pack folder, but they load only when listed in `shops_registration.yml`.

```text
plugins/ZaminShop/shops/packs/survival_shop/categories/
```

## Example

```yaml
menu-title: "&8Building Blocks"
size: 54

pagination:
  shop-item-slots:
    single-page:
      - 10-16
      - 19-25
      - 28-34
    first-page:
      - 10-16
      - 19-25
      - 28-33
    middle-page:
      - 9-17
      - 18-26
      - 27-35
    last-page:
      - 11-17
      - 20-26
      - 29-35

items:
  stone:
    type: SHOP_ITEM
    material: STONE
    buy-price: 16
    sell-price: 4

  oak_log:
    type: SHOP_ITEM
    material: OAK_LOG
    buy-price: 24
    sell-price: 6

  previous-page:
    material: PAPER
    slot: 48
    display-name: "&ePrevious page"
    click-actions:
      - "[PREVIOUS]"

  back:
    material: BARRIER
    slot: 49
    display-name: "&cBack"
    click-actions:
      - "[BACK]"

  next-page:
    material: PAPER
    slot: 50
    display-name: "&eNext page"
    click-actions:
      - "[NEXT]"
```

## Category Options

Common top-level keys:

```yaml
menu-title: "&8Category"
size: 54
rows: 6
pagination:
items:
```

`size` is the inventory size. `rows` is an alternate row count.

## Shop Items

`SHOP_ITEM` entries are buy/sell items.

```yaml
diamond:
  type: SHOP_ITEM
  material: DIAMOND
  buy-price: 250
  sell-price: 50
```

Shop items can use direct `slot` values or can be placed through `pagination.shop-item-slots`.

## Navigation

Current bundled category menus use action-based navigation:

```yaml
back:
  material: BARRIER
  slot: 49
  display-name: "&cBack"
  click-actions:
    - "[BACK]"
```

`[PREVIOUS]` and `[NEXT]` are accepted aliases for previous-page and next-page actions.

## Category Titles

Category menu titles can use current context placeholders:

```yaml
menu-title: "Shop - %zaminshop_current_category%"
```
