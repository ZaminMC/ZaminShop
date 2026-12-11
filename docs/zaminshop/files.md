# Files

ZaminShop stores owner files in `plugins/ZaminShop/`.

```text
plugins/ZaminShop/
├── config.yml
├── currency.yml
├── gui-settings.yml
├── shops_registration.yml
├── lang/
│   └── en_US.yml
├── menus/
│   ├── favorites_menu.yml
│   ├── recent_menu.yml
│   ├── search_menu.yml
│   └── sell_menu.yml
├── shops/
│   ├── packs/
│   │   └── survival_shop/
│   │       ├── main.yml
│   │       └── categories/
│   │           ├── building_blocks.yml
│   │           ├── colorful_blocks.yml
│   │           ├── food.yml
│   │           ├── minerals.yml
│   │           ├── miscellaneous.yml
│   │           ├── mob_drops.yml
│   │           ├── redstone_items.yml
│   │           └── spawners.yml
│   └── shared_menus/
│       ├── amount-selectors/
│       ├── bulk-buy/
│       ├── bulk-sell/
│       └── purchase-confirmation/
└── webhooks/
    └── config.yml
```

## config.yml

Global plugin settings.

This file owns database settings, command labels, startup behavior, search/recent toggles, buy and sell behavior, pricing settings, item matching, access checks, safety checks, sell limits, block links, diagnostics, formatting, logging, and technical advanced settings.

Messages do not belong in `config.yml`.

## currency.yml

Currency providers and currency selection settings.

The bundled provider list uses:

```text
vault
essentials
zaminbalance
playerpoints
item
```

Other supported provider IDs can be enabled when their plugins are installed.

## gui-settings.yml

Shared GUI behavior.

This file owns built-in menu defaults, shop item lore formats, favorite/recent limits and item formats, default click behavior, amount/search input settings, and sell GUI behavior.

## shops_registration.yml

The runtime registry for shop packs.

This file owns:

* enabled shop packs
* pack folders
* pack main menu files
* pack currency lists
* shared menu selections
* listed categories
* category permissions

Runtime loading is registry-only. ZaminShop does not scan category folders as a fallback.

## lang/

Language files.

The bundled default is `en_US.yml`. Player/admin messages and language-backed text belong here.

## menus/

Standalone menus:

* `favorites_menu.yml`
* `recent_menu.yml`
* `search_menu.yml`
* `sell_menu.yml`

These menus can define commands, items, actions, requirements, and layouts.

## shops/packs/

Shop pack content.

Each pack folder contains a `main.yml` menu and category files. The pack folder does not register itself; it must be listed in `shops_registration.yml`.

## shops/shared_menus/

Shared buy/sell menus selected by shop packs:

* `amount-selectors/default.yml`
* `bulk-buy/default.yml`
* `bulk-sell/default.yml`
* `purchase-confirmation/default.yml`

Pack selections are configured in `shops_registration.yml`.

## webhooks/config.yml

Discord webhook settings.

Keep real webhook URLs private. Webhook templates use brace placeholders such as `{player}`, `{item}`, `{amount}`, `{price}`, `{currency}`, `{shop}`, `{category}`, `{reason}`, `{transaction_id}`, and `{time}`.
