# Safety

ZaminShop includes checks for menus, shop loading, prices, transactions, suspicious selling, and sell limits.

Keep safety settings enabled unless you are debugging a specific issue.

## Validation

ZaminShop validates menu, registry, and shop YAML while loading.

It checks common problems such as:

* duplicate YAML keys
* invalid registry paths
* missing category files
* invalid category permission combinations
* removed runtime keys in `main.yml`
* malformed actions
* invalid sounds
* invalid materials
* broken shop resources

Use:

```text
/zaminshop check
```

## Transaction Checks

```yaml
safety:
  transactions:
    enabled: true
    per-player-lock: true
    lock-timeout-ms: 5000
    click-cooldown-ms: 150
    block-while-inventory-open: false
    debug-failures: false
```

## Price Checks

```yaml
safety:
  price-protection:
    enabled: true
    block-unsafe-shop-items: true
    notify-admins: true
    require-confirmation: true
    max-sell-buy-ratio: 0.8
    allow-sell-higher-than-buy: false
```

ZaminShop checks unsafe prices and profit loops through its price protection service.

## Suspicious Transactions

```yaml
safety:
  suspicious-transactions:
    enabled: false
    notify-admins: true
    log-console: true
    cooldown-between-alerts-seconds: 60
    thresholds:
      transactions-per-10-seconds: 20
      money-earned-per-minute: 1000000
      items-sold-per-minute: 50000
      same-item-sales-per-10-seconds: 15
    actions:
      warn-admins: true
      temporarily-block-selling: false
      block-duration-seconds: 30
```

This watches rapid sell behavior and can warn admins or temporarily block selling.

## Sell Limits

```yaml
limits:
  sell:
    enabled: false
    reset-timezone: "server"
    daily:
      enabled: false
      max-money: 50000
      max-items: 50000
    weekly:
      enabled: false
      max-money: 500000
      max-items: 500000
```

Sell limits can cap money and item volume daily or weekly.

## GUI Click Safety

```yaml
safety:
  gui:
    close-on-invalid-session: true
```

Invalid or stale menu sessions are closed instead of allowing unsafe item movement.

Detailed GUI security logs are controlled by the global debug setting.
