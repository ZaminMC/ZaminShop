# FAQ

## Does ZaminShop require Vault?

No. ZaminShop does not require Vault to start.

Vault is the default economy bridge. If Vault is missing or no Vault economy service is registered, ZaminShop can use another configured provider such as Essentials, PlayerPoints, item currency, or ZaminBalance.

## Can I use multiple currencies?

Yes. Register providers in `currency.yml`, then reference them with the shop's `currencies` list in the category file (`shops/categories/<category>.yml`) or the per-item `currency-provider` key.

## Can I use custom items?

Yes. Supported item hooks include HeadDatabase, Oraxen, Nexo, ItemsAdder, MMOItems, MythicMobs, Slimefun, CraftEngine, CrackShot, QualityArmory, WeaponMechanics, CustomItems, BreweryX, ExecutableItems, and ExecutableBlocks.

## Can I make multiple shops?

No. ZaminShop is a single-shop plugin by design: one main menu, one set of category files.
Different currencies per item are supported with `currency-provider`; for fully isolated
economies, run separate servers.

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

Yes. Use view/permission requirements in the category or menu YAML:

```yaml
items:
  'vip_category':
    type: SHOP_CATEGORY
    material: NETHER_STAR
    slot: 12
    view_requirement:
      requirements:
        check:
          type: "string equals ignorecase"
          input: "%zaminshop-permission_shops.vip%"
          output: "true"
```
