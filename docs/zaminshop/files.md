# Files

ZaminShop stores owner files in `plugins/ZaminShop/`.

```text
plugins/ZaminShop/
├── config.yml
├── currency.yml
├── gui-settings.yml
├── pricemodifiers.yml
├── sell-gui.yml
├── lang/
│   └── en_US.yml
├── webhooks/
│   └── config.yml
└── shops/
    ├── categories/
    │   ├── building_blocks.yml
    │   ├── colorful_blocks.yml
    │   ├── food.yml
    │   ├── minerals.yml
    │   ├── miscellaneous.yml
    │   ├── mob_drops.yml
    │   ├── redstone_items.yml
    │   └── spawners.yml
    └── menus/
        ├── shop-main.yml
        ├── category.yml
        ├── amount-selector.yml
        ├── bulk-buy.yml
        ├── bulk-sell.yml
        ├── purchase-confirmation.yml
        ├── favorites.yml
        ├── recent.yml
        ├── search.yml
        └── example-menu.yml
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

## lang/

Language files.

The bundled default is `en_US.yml`. Player/admin messages and language-backed text belong here.

## pricemodifiers.yml

Price modifier rules (additive and multiplicative) applied on top of base item prices.

## sell-gui.yml

Layout of the native sell GUI (sell slots, summary, sell-all button).

## shops/

The shop content:

* `categories/` — one YAML file per category (every category file in the folder is loaded; there is no registry file).
* `menus/` — engine menus: `shop-main.yml` (main category menu), `category.yml`, `amount-selector.yml`, `bulk-buy.yml`, `bulk-sell.yml`, `purchase-confirmation.yml`, `favorites.yml`, `recent.yml`, `search.yml`, plus `example-menu.yml`.

Shared menu defaults for the amount selector, bulk menus, and purchase confirmation are selected in `gui-settings.yml` under `shared-menu-defaults`.

## webhooks/config.yml

Discord webhook settings.

Keep real webhook URLs private. Webhook templates use brace placeholders such as `{player}`, `{item}`, `{amount}`, `{price}`, `{currency}`, `{shop}`, `{category}`, `{reason}`, `{transaction_id}`, and `{time}`.
