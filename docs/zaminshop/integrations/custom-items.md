# Custom Item Plugins

ZaminShop can load shop items from supported item plugins when the plugin is installed and enabled.

These examples go inside a shop item in a category file.

```yaml
example:
  type: SHOP_ITEM
  material: DIAMOND
  buy-price: 100
  sell-price: 25
```

Replace the normal `material` line with the provider key shown below, unless the example says otherwise.

## HeadDatabase

Use a HeadDatabase head ID.

```yaml
coin_head:
  type: SHOP_ITEM
  headDatabase: "12345"
  buy-price: 1000
  sell-price: 100
```

Shortcut material form:

```yaml
material: hdb-12345
```

Find the ID in the HeadDatabase browser/menu. The number is the same ID used by HeadDatabase commands and API lookups.

## Oraxen

Use the item ID from Oraxen's item configuration.

```yaml
oraxen_coin:
  type: SHOP_ITEM
  oraxen: "coin"
  buy-price: 100
  sell-price: 25
```

Shortcut material form:

```yaml
material: oraxen-coin
```

The ID is the key Oraxen uses for the item, not the display name players see.

## Nexo

Use the Nexo item ID from the Nexo item config.

```yaml
nexo_sword:
  type: SHOP_ITEM
  nexo: "steel_sword"
  buy-price: 500
  sell-price: 100
```

Use the configured item ID exactly. Do not use the display name.

## ItemsAdder

Use the ItemsAdder namespaced ID.

```yaml
itemsadder_coin:
  type: SHOP_ITEM
  itemsAdder: "zaminshop:coin"
  buy-price: 100
  sell-price: 25
```

Shortcut material form:

```yaml
material: itemsadder-zaminshop:coin
```

The value is `namespace:item_id`. You can find it in the ItemsAdder item config where the namespace and item key are defined.

## MMOItems

Use the MMOItems type and item ID.

```yaml
mmoitems_sword:
  type: SHOP_ITEM
  mmoItems:
    type: SWORD
    id: STEEL_SWORD
  buy-price: 2500
  sell-price: 500
```

Shortcut material form:

```yaml
material: mmoitems-SWORD:STEEL_SWORD
```

`type` is the MMOItems category/type. `id` is the item ID inside that type.

## MythicMobs

Use a MythicMobs item ID:

```yaml
mythic_blade:
  type: SHOP_ITEM
  mythicMobs:
    item: MythicBlade
  buy-price: 5000
  sell-price: 1000
```

Use a MythicMobs mob egg:

```yaml
zombie_king_egg:
  type: SHOP_ITEM
  mythicMobs:
    egg: ZombieKing
  buy-price: 7500
```

Use a MythicMobs spawner item:

```yaml
zombie_king_spawner:
  type: SHOP_ITEM
  mythicMobs:
    spawner: ZombieKing
  buy-price: 25000
```

The ID is the MythicMobs item or mob internal name from its MythicMobs config.

## Slimefun

Use the Slimefun item ID.

```yaml
slimefun_dust:
  type: SHOP_ITEM
  slimefun: "COPPER_DUST"
  buy-price: 50
  sell-price: 10
```

Slimefun IDs are usually uppercase internal IDs, not item display names.

## CraftEngine

Use the CraftEngine namespaced key.

```yaml
craftengine_coin:
  type: SHOP_ITEM
  craftEngine: "zaminshop:coin"
  buy-price: 100
  sell-price: 25
```

The value must include a namespace and item ID, such as `namespace:item_id`.

## CrackShot

Use the CrackShot weapon ID.

```yaml
ak47:
  type: SHOP_ITEM
  crackShot: "AK-47"
  buy-price: 3000
  sell-price: 750
```

The ID is the weapon key from the CrackShot weapon configuration.

## QualityArmory

Use the QualityArmory gun or item ID.

```yaml
qa_rifle:
  type: SHOP_ITEM
  qualityArmory: "AK47"
  buy-price: 3000
  sell-price: 750
```

The ID is the QualityArmory internal item name used by QualityArmory commands/configs. It is not the colored display name.

## WeaponMechanics

Use a WeaponMechanics weapon ID:

```yaml
wm_rifle:
  type: SHOP_ITEM
  weaponMechanics:
    weapon: "AK_47"
  buy-price: 3000
  sell-price: 750
```

Use a WeaponMechanics ammo ID:

```yaml
wm_ammo:
  type: SHOP_ITEM
  weaponMechanics:
    ammo: "RIFLE_AMMO"
  buy-price: 50
```

The ID is the weapon or ammo title from the WeaponMechanics configuration.

## CustomItems

Use the CustomItems item ID.

```yaml
custom_coin:
  type: SHOP_ITEM
  customItems: "coin"
  buy-price: 100
  sell-price: 25
```

Use the ID from the CustomItems config or command output.

## BreweryX

Use a BreweryX recipe and quality.

```yaml
wheatbeer:
  type: SHOP_ITEM
  brewery:
    recipe: Wheatbeer
    quality: 5
  buy-price: 250
  sell-price: 50
```

`recipe` is the BreweryX recipe name. `quality` should match the quality range you want players to buy or sell.

## ExecutableItems

Use the ExecutableItems ID.

```yaml
ei_scroll:
  type: SHOP_ITEM
  executableItems: "healing_scroll"
  buy-price: 1000
```

The ID is the ExecutableItems item identifier from its config/editor.

## ExecutableBlocks

Use the ExecutableBlocks ID.

```yaml
eb_generator:
  type: SHOP_ITEM
  executableBlocks: "cobblestone_generator"
  buy-price: 5000
```

The ID is the ExecutableBlocks block identifier from its config/editor.

## Common Mistakes

* Use internal IDs, not display names.
* Keep capitalization exactly as the provider expects.
* Make sure the provider plugin is installed before ZaminShop loads the shop.
* If a provider loads late, run `/zaminshop reload` after the provider is ready.
* Test the item by giving it through the provider plugin first. If the provider cannot give it, ZaminShop cannot sell it.

## Provider Docs

Use the provider's own docs when you are unsure what the ID is:

* [Oraxen docs](https://docs.oraxen.com/)
* [Nexo docs](https://docs.nexomc.com/)
* [ItemsAdder wiki](https://itemsadder.devs.beer/)
* [MythicMobs items wiki](https://git.mythiccraft.io/mythiccraft/MythicMobs/-/wikis/Items/Items)
* [Slimefun developer guide](https://github.com/Slimefun/Slimefun4/wiki/Developer-Guide)
* [QualityArmory wiki](https://github.com/Lorenzo0111/QualityArmory/wiki)
* [WeaponMechanics wiki](https://github.com/WeaponMechanics/MechanicsMain/wiki)
* [BreweryX plugin API](https://breweryx.breweryteam.dev/docs/for-developers/plugin-api/)
