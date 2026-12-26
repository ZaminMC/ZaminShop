# ZaminShop

This wiki tracks the current local ZaminShop build.

ZaminShop is a GUI shop plugin for Minecraft servers. It loads one shop from YAML (category files plus engine menus), supports buy and sell flows, amount selectors, search, favorites, recent transactions, multiple currency providers, custom item providers, PlaceholderAPI, block-linked shops, Discord webhooks, and safety checks around transactions and prices.

## Core Features

* Single-shop layout: `shops/main-menu.yml` plus one file per category in `shops/categories/`
* Category-based shop menus
* Buy, sell, sell-all, sell hand, and sell GUI flows
* Amount selector menus with chat and sign input
* Search menu and `/shop search`
* Favorites and recent transaction menus
* Multiple currency providers
* Item currency support
* Custom item plugin hooks
* PlaceholderAPI expansion
* Block-linked shops
* Discord webhook logging
* Transaction locks, price checks, sell limits, and YAML diagnostics

## Required Dependencies

None.

ZaminShop can start without Vault, but money-based shop purchases need at least one usable economy provider. The default setup expects Vault or another configured provider in `currency.yml`.

## Optional Dependencies

Optional hooks currently declared by the plugin:

* Vault
* VaultUnlocked
* LuckPerms
* Essentials
* PlaceholderAPI
* HeadDatabase
* Oraxen
* Nexo
* ItemsAdder
* MMOItems
* MythicMobs
* Slimefun
* CraftEngine
* CrackShot
* QualityArmory
* WeaponMechanics
* CustomItems
* BreweryX
* floodgate
* ExecutableItems
* ExecutableBlocks
* SCore
* ExcellentEconomy
* GemsEconomy
* MySQL-Tokens
* PlayerPoints
* TokenEnchant
* TokenManager
* VotingPlugin
* LangUtils
* MineableSpawners
* SilkSpawners

## Start Here

Read these first:

* [Installation](installation.md)
* [Files](files.md)
* [Shop Structure](shop-packs.md)
* [Items](items.md)
