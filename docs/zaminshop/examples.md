# Example Shops

## Add A Category

Create a file in `shops/categories/` (it is picked up on the next load/reload):

```yaml
menu_title: "ZaminShop ➜ Blocks"
rows: 5
pagination:
  shop-item-slots:
    - 10-16
    - 19-25
items:
  'coal':
    type: SHOP_ITEM
    material: COAL
    buy-price: 100
    sell-price: 1.8
```

Link it from the main menu with a `SHOP_CATEGORY` item or a `[zshop_open] <category-id>`
click action in `shops/menus/shop-main.yml`.

## Pack Main Menu

`shops/menus/shop-main.yml`:

```yaml
menu_title: "&8Survival Shop"
open_command: shop
register_command: true
size: 27

items:
  filler:
    material: GRAY_STAINED_GLASS_PANE
    slots:
      - 0-8
      - 18-26
    display-name: "&r"

  blocks:
    type: SHOP_CATEGORY
    material: GRASS_BLOCK
    slot: 11
    display-name: "&aBlocks"
    shop: blocks

  food:
    type: SHOP_CATEGORY
    material: APPLE
    slot: 15
    display-name: "&eFood"
    shop: food
```

## Category

`shops/categories/blocks.yml`:

```yaml
menu_title: "&8Blocks"
size: 27

items:
  stone:
    type: SHOP_ITEM
    material: STONE
    slot: 10
    buy-price: 16
    sell-price: 4

  oak_log:
    type: SHOP_ITEM
    material: OAK_LOG
    slot: 11
    buy-price: 24
    sell-price: 6

  back:
    material: BARRIER
    slot: 22
    display-name: "&cBack"
    click-actions:
      - "[BACK]"
```

## Rank Shop Button

```yaml
vip_items:
  material: DIAMOND
  slot: 13
  display-name: "&bVIP Items"
  view-requirement:
    requirements:
      vip:
        type: has permission
        permission: "group.vip"
  left-click-actions:
    - "[shop] vip_items"
```

## Multi-Currency Item

```yaml
nether_star:
  type: SHOP_ITEM
  material: NETHER_STAR
  slot: 13
  buy-price: 100
  sell-price: 25
  currency-provider: playerpoints
```

The item sets `currency-provider: playerpoints`, and the provider must be enabled in `currency.yml`.

## HeadDatabase Item

```yaml
coin_head:
  type: SHOP_ITEM
  material: hdb-12345
  slot: 14
  buy-price: 1000
  sell-price: 100
```

## Search Button

```yaml
search:
  material: COMPASS
  slot: 49
  display-name: "&eSearch"
  lore:
    - "&7Search all shop items."
  left-click-actions:
    - "[open] search"
```

## Custom Amount Input Button

```yaml
custom-amount:
  type: AMOUNT_INPUT
  material: OAK_SIGN
  slot: 22
  display-name: "&eCustom Amount"
  lore:
    - "&7Amount: &f%amount_input%"
    - "&7Cost: &f%cost% %currency%"
```
