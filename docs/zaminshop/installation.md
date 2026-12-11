# Installation

## Install

1. Stop your server.
2. Put the ZaminShop jar in the server `plugins` folder.
3. Install optional plugins you want ZaminShop to hook into, such as Vault, VaultUnlocked, Essentials, PlaceholderAPI, HeadDatabase, Oraxen, ItemsAdder, or PlayerPoints.
4. Start the server.
5. Check the console for startup warnings.
6. Open `plugins/ZaminShop/` and review the generated files.

## First Boot

ZaminShop creates its default files on startup.

The important files are:

```text
plugins/ZaminShop/
├── config.yml
├── currency.yml
├── gui-settings.yml
├── shops_registration.yml
├── lang/
├── sell-gui.yml
├── shops/
└── webhooks/
```

The bundled starter shop is registered in `shops_registration.yml` and stored under:

```text
plugins/ZaminShop/shops/packs/survival_shop/
```

## Economy Setup

The default provider is `vault`.

If you use Vault, install Vault and a Vault-compatible economy plugin before starting the server. If Vault is missing or no Vault economy service is registered, ZaminShop can use another configured provider such as `essentials`, `playerpoints`, `item`, or the built-in `zaminbalance` fallback when enabled.

Provider selection and priority are configured in `currency.yml`.

## Reloads

Use:

```text
/zaminshop reload
```

for normal config, menu, language, shop, and registry changes.

Restart the server after:

* adding or removing integration plugins
* changing database settings
* replacing the ZaminShop jar
* changing command roots used by other plugins
