# Currencies

Currencies are configured in `currency.yml`.

The shop exposes providers through its `currencies` list in the category file (`shops/categories/<category>.yml`); items can override with `currency-provider`.

## Provider Selection

```yaml
default-provider: vault

provider-priority:
  - vault
  - essentials
  - playerpoints
  - excellenteconomy
  - gemseconomy
  - tokenmanager
  - votingplugin
  - mysql-tokens
  - tokenenchant
  - item
  - exp
  - exp_levels
```

`zaminbalance` is the built-in final fallback name. Older `internal` and `zamin_balance` IDs are aliases for `zaminbalance`.

Disabled providers are never selected.

## Provider Example

```yaml
providers:
  vault:
    type: VAULT
    enabled: true
    display-name: Vault
    icon:
      material: EMERALD
    prefix: "$"
    suffix: ""
```

## Provider Types

Supported provider types include:

| Type | Used for |
| ---- | -------- |
| `VAULT` | Vault economy. |
| `ESSENTIALS` | Direct Essentials economy fallback. |
| `INTERNAL` | ZaminShop internal SQL-backed provider. |
| `PLAYER_POINTS` | PlayerPoints. |
| `ITEM` | Item-backed currency. |
| `EXP` | Player experience points. |
| `EXP_LEVELS` | Player experience levels. |
| `EXCELLENT_ECONOMY` | ExcellentEconomy. |
| `GEMS_ECONOMY` | GemsEconomy. |
| `MYSQL_TOKENS` | MySQL-Tokens. |
| `TOKEN_ENCHANT` | TokenEnchant. |
| `TOKEN_MANAGER` | TokenManager. |
| `VOTING_PLUGIN` | VotingPlugin. |
| `CUSTOM` | API-registered custom provider. |

## Built-In Balance Provider

```yaml
providers:
  zaminbalance:
    type: INTERNAL
    enabled: auto
    display-name: ZaminBalance
```

Use `zaminbalance` in new configs. `internal` still works as a compatibility alias.

## Item Currency

```yaml
providers:
  item:
    type: ITEM
    enabled: false
    display-name: Coins
    icon:
      material: EMERALD
    prefix: ""
    suffix: " Coins"
    decimal-places: 0
    denominations:
      emerald:
        value: 1
        item:
          material: EMERALD
      emerald-block:
        value: 9
        item:
          material: EMERALD_BLOCK
```

## Shop Currencies

Per-shop currency exposure is configured with the `currencies` list in the category file
(`shops/categories/<category>.yml`), and per-item overrides use `currency-provider`:

```yaml
items:
  'vip_rank':
    type: SHOP_ITEM
    material: NETHER_STAR
    buy-price: 5000
    currency-provider: playerpoints
```

Do not put `currencies` in the main menu file (`shops/menus/shop-main.yml`).

## Item Currency Provider

Use the provider ID on a shop item:

```yaml
diamond:
  type: SHOP_ITEM
  material: DIAMOND
  buy-price: 250
  sell-price: 50
  currency-provider: vault
```

## Currency Selection

```yaml
currency-selection:
  enabled: true
  open-before-amount-selector: true
  remember-last-provider: true
  menu:
    title: "&8Choose Currency"
    rows: 3
    open-sound: UI_BUTTON_CLICK
    slots:
      - 11
      - 13
      - 15
```

When enabled, players can choose from the providers exposed by the shop or item.
