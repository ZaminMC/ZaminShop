# FAQ

## Does ZaminShop require Vault?

No. ZaminShop does not require Vault to start.

Vault is the default economy bridge. If Vault is missing or no Vault economy service is registered, ZaminShop can use another configured provider such as Essentials, PlayerPoints, item currency, or ZaminBalance.

## Can I use multiple currencies?

Yes. Register providers in `currency.yml`, then list provider IDs in `shops_registration.yml` for each shop pack.

## Can I use custom items?

Yes. Supported item hooks include HeadDatabase, Oraxen, Nexo, ItemsAdder, MMOItems, MythicMobs, Slimefun, CraftEngine, CrackShot, QualityArmory, WeaponMechanics, CustomItems, BreweryX, ExecutableItems, and ExecutableBlocks.

## Can I make multiple shops?

Yes. Add another pack under `shops/packs/`, then register it in `shops_registration.yml`.

ZaminShop does not auto-load unlisted category files during runtime.

## Does it support older Minecraft versions?

ZaminShop includes legacy material and inventory compatibility code. Use material names that match your server version and test custom item features on your target server version.

## Can I reload without restarting?

Use `/zaminshop reload` for normal config, shop, menu, language, registry, and currency changes.

Restart after changing installed plugins, database settings, command roots used by other plugins, or the plugin jar.

## Can players exploit buy and sell prices?

ZaminShop includes price checks, transaction locks, click cooldowns, suspicious transaction checks, and sell limits. Keep safety settings enabled.

## Can I use PlaceholderAPI?

Yes. Install PlaceholderAPI and use `%zaminshop_<placeholder>%` or placeholders from other plugins in supported text fields.

## Can I make rank-only shops?

Yes. Use category permissions in `shops_registration.yml` or menu/item requirements.

```yaml
categories:
  vip_items:
    file: categories/vip_items.yml
    view-permission: "shops.vip.view"
    buy-permission: "shops.vip.buy"
```
