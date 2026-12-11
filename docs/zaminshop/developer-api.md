# Developer API

ZaminShop exposes a small API package for plugin developers.

Use the public API package instead of internal runtime classes:

```text
net.zaminmc.zaminshop.api
```

## API Entry Points

Current public API classes and interfaces:

| Type | Purpose |
| ---- | ------- |
| `ZaminShop` | Static API access holder. |
| `ZaminShopAPI` | Main API access type. |
| `ShopManager` | Public shop manager API. |
| `ShopCategory` | Public category view. |
| `ShopItem` | Public item view. |

## Events

Current events:

| Event | Description |
| ----- | ----------- |
| `ZaminShopPostEnableEvent` | Fired after ZaminShop enables. |
| `ShopsPostLoadEvent` | Fired after shops load. |
| `PlayerDataPostLoadEvent` | Fired after player data loads. |
| `ShopPreTransactionEvent` | Fired before a shop transaction. Can be cancelled. |
| `ShopPostTransactionEvent` | Fired after a shop transaction. |

## Custom Economy Providers

The economy manager supports API-registered custom providers with provider IDs.

Use `CUSTOM` providers for plugin-defined currencies. Keep all buy, sell, and refund operations routed through the ZaminShop economy facade instead of calling external economy plugins from shop logic.

## Custom Item Providers

ZaminShop has item provider hooks used by built-in custom item integrations.

Use public extension points where available and avoid depending on internal menu/session classes.

## Safe Hooking

* Wait until ZaminShop has enabled before reading shops.
* Do not mutate player inventories asynchronously.
* Do not bypass transaction events for economy actions.
* Treat shop, menu, and transaction internals as subject to change.
