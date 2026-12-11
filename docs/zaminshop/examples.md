# Example Shops

## Register A Shop Pack

`shops_registration.yml`:

```yaml
shop-packs:
  survival_shop:
    enabled: true
    folder: survival_shop
    main-menu: main.yml

    currencies:
      - vault

    menus:
      amount-selector: default.yml
      bulk-buy: default.yml
      bulk-sell: default.yml
      purchase-confirmation: default.yml

    categories:
      blocks:
        file: categories/blocks.yml

      food:
        file: categories/food.yml
```

## Pack Main Menu

`shops/packs/survival_shop/main.yml`:

```yaml
menu-title: "&8Survival Shop"
open-command: shop
register-command: true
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

`shops/packs/survival_shop/categories/blocks.yml`:

```yaml
menu-title: "&8Blocks"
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

The pack must expose `playerpoints` in `shops_registration.yml`.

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
