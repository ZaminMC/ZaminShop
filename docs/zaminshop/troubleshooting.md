# Troubleshooting

## Plugin Did Not Start

Check:

* the server is running a supported Bukkit/Spigot/Paper version
* the jar is inside `plugins/`
* the console does not show YAML load errors
* optional plugins are installed before ZaminShop if your config depends on them
* the category files under `shops/categories/` and menus under `shops/menus/` are what you expect

## Commands Do Not Work

Check:

* the command is enabled in `config.yml` or the relevant menu file
* the command label is not used by another plugin
* the player has the required permission
* dynamic commands were reloaded or the server was restarted

Menu commands are configured in the menu file:

```yaml
open_command: shop
register_command: false
```

## Shop Does Not Load

Check:

* the category files exist under `shops/categories/` (every file there is loaded)
* `shops/menus/shop-main.yml` exists and its `open_command` is not taken by another plugin
* the startup/reload validation summary reports the exact file and key of any failure

## Menu Does Not Open

Check:

* the file exists
* `size` is a multiple of 9
* actions use valid tokens
* requirements pass
* the menu passed validation

## Item Does Not Appear

Check:

* the slot is inside the menu size
* the item type is valid for that menu
* the material exists on your Minecraft version
* `view-requirement` is not hiding the item
* a lower numeric priority item is not taking the same slot
* the player has category view permission if one is configured

## Material Does Not Work

Use Bukkit material names for your server version.

For custom items, make sure the provider plugin is installed and the key format is correct.

Examples:

```yaml
material: STONE
material: hdb-12345
material: oraxen-example_item
material: itemsadder-namespace:item
material: mmoitems-MATERIAL:EXAMPLE
```

## Economy Provider Not Detected

Check:

* the provider plugin is installed
* `currency.yml` has the provider enabled
* the shop's `currencies` list (or the item's `currency-provider`) includes the provider ID
* Vault has a registered economy service if using `VAULT`
* Essentials is installed if using the direct `ESSENTIALS` provider

## Placeholder Not Replacing

Check:

* PlaceholderAPI is installed for external placeholders
* the placeholder is valid in that context
* local amount placeholders are only used in amount selector menus
* shop/item placeholders require a shop or item context
* `material: "%selected-item%"` must be quoted

## Search Input Not Working

Check:

* `shops.search.enabled` is `true`
* `gui-settings.yml` input mode is `SIGN` or `CHAT`
* `fallback-mode` is valid
* category view permissions are not hiding all matching items

## Reload Did Not Apply Changes

Run:

```text
/zaminshop reload
```

If reload fails, ZaminShop keeps the previous runtime active where possible and logs the file/key that failed.

Restart the server after changing:

* installed plugins
* database settings
* command roots used by other plugins
* the ZaminShop jar

## YAML Errors

Check indentation first.

Correct:

```yaml
items:
  stone:
    type: SHOP_ITEM
    material: STONE
```

Wrong:

```yaml
items:
stone:
type: SHOP_ITEM
```
