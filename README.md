# ZaminShop

<p align="center">
  <strong>The all-in-one shop plugin for production Minecraft servers.</strong>
</p>

<p align="center">
  <a href="https://github.com/ZaminMC/ZaminShop/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/ZaminMC/ZaminShop?display_name=tag&sort=semver"></a>
  <a href="https://github.com/ZaminMC/ZaminShop/actions/workflows/ci.yml"><img alt="Build status" src="https://github.com/ZaminMC/ZaminShop/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Java 8 bytecode" src="https://img.shields.io/badge/bytecode-Java%208-orange">
  <img alt="Minecraft compatibility" src="https://img.shields.io/badge/Minecraft-1.8.8%20to%20latest-2ea44f">
</p>

ZaminShop is a pack-driven GUI shop plugin for Minecraft servers that need more than one basic `/shop` menu.

It is built for server owners who want polished shop menus, unlimited shop setups, safer economy handling, readable configuration, and strong compatibility across old and modern server versions.

ZaminShop is one shop plugin. It is not trying to turn every server economy into one giant unreadable setup.

---

## What ZaminShop Is

ZaminShop lets server owners create multiple independent shop experiences from one plugin.

A server can run one normal survival shop, or it can separate shops by rank, world, event, season, currency, region, or gameplay mode.

Each shop can have its own menus, categories, commands, items, prices, access rules, and behavior.

The goal is simple: give owners control without forcing the entire shop system into one giant config mess.

---

## Why ZaminShop Exists

The hard part of a shop plugin is not opening the first menu.

The hard part is keeping the system safe and maintainable after the server grows.

ZaminShop is built around problems that show up on real servers:

- prices drifting over time
- players finding buy and sell loops
- multiple shops needing different behavior
- custom items needing to work across versions
- YAML mistakes needing readable errors
- legacy servers needing clean item support
- menus needing consistent behavior across search, recent, favorites, sell flows, and categories
- admins needing useful diagnostics before players find the mistake

ZaminShop treats shop configuration as part of the server economy, not just decoration.

---

## Core Features

- unlimited shop packs
- GUI-based shop menus
- category shop menus
- configurable buy and sell flows
- sell GUI workflows
- bulk buy and bulk sell menus
- amount selector menus
- search
- favorites
- recent transactions
- shared pagination layouts
- placeholder-aware menu rendering
- configurable category commands and subcommands
- named economy providers
- multi-currency shop support
- transaction locking
- rollback-aware transaction flow
- sell limits
- suspicious transaction monitoring
- physical shop block links
- modern item directives
- legacy runtime compatibility
- custom item hooks
- spawner hooks
- readable startup checks and diagnostics

---

## Shop Packs

ZaminShop is organized around shop packs.

A shop pack is a self-contained shop experience. It can have its own main menu, categories, commands, currency rules, and access behavior.

This makes it possible to keep different shop experiences separate without mixing everything into one flat setup.

Example use cases:

- survival shop
- donor shop
- event shop
- seasonal shop
- world-specific shop
- region-specific shop
- admin test shop

Each shop stays focused, and the server owner decides how many shops the server needs.

---

## Menus and Player Flow

ZaminShop is designed so player-facing menus feel connected instead of random.

Search, favorites, recent items, amount selectors, sell menus, bulk flows, and category menus are part of the same shop runtime.

That means the plugin can preserve context properly:

- search stays scoped to the correct shop
- back buttons return to the correct menu
- favorites remember the source shop and item
- recent items point back to the right place
- pagination behaves consistently across menus
- disabled or locked items can show useful feedback

The goal is a shop experience that feels deliberate, not stitched together.

---

## Economy Safety

A single bad price can damage a server economy.

ZaminShop includes safety systems designed to catch risky setups before players exploit them.

These checks help with:

- suspicious sell greater than buy relationships
- direct arbitrage
- cross-category pricing mistakes
- cross-shop pricing mistakes
- cross-pack pricing mistakes
- invalid transaction amounts
- unsafe resale paths
- high-volume suspicious selling
- repeated same-item selling
- unusual money earned in a short time

ZaminShop does not treat these as rare edge cases. These are normal production problems for servers with active economies.

---

## Compatibility

ZaminShop is designed for Bukkit, Spigot, Paper, and legacy-compatible server stacks.

Minecraft changed a lot across versions:

- material names
- item data values
- sounds
- inventory behavior
- metadata handling
- custom item behavior
- server API details

ZaminShop handles version-aware item resolution internally so shop files can stay cleaner and easier to maintain.

Modern item names and directives can be used where possible, while older runtimes are handled through compatibility services instead of forcing owners to maintain separate shop setups for every version.

---

## Custom Items and Hooks

ZaminShop is built to work with normal Minecraft materials and extended item sources.

Supported areas include:

- normal materials
- modern material directives
- player heads
- texture-based heads
- spawners
- custom item hooks
- runtime-aware compatibility checks

When something cannot be represented on the current server version, the plugin should fail cleanly with useful diagnostics instead of producing confusing behavior.

---

## Physical Shop Blocks

ZaminShop can link placed blocks to shop packs or categories.

Players can open a shop by interacting with a linked block instead of typing a command.

This is useful for spawn shops, NPC areas, market rooms, event zones, and physical server layouts where shops should feel attached to the world.

---

## Checks and Troubleshooting

ZaminShop checks configuration during startup and reload.

Checks are designed to catch problems like:

- broken YAML
- invalid menu definitions
- command collisions
- broken category targets
- unsupported item metadata
- invalid pagination layouts
- unsafe price relationships
- missing or invalid values

Errors should be readable for server owners, not just useful to developers.

---

## Documentation

The full wiki is available here:

[abasing.gitbook.io/en-us](https://abasing.gitbook.io/en-us)

Use the wiki for setup, file formats, configuration examples, commands, permissions, placeholders, safety options, shop pack guides, GUI setup, troubleshooting, and detailed feature explanations.

This README is only the project overview.

---

## Building From Source

ZaminShop uses Maven.

Build requirements:

- Maven
- JDK 17 or newer for the build toolchain

The produced plugin still targets Java 8 bytecode.

```bash
mvn clean package
```

---

## Contributing

Contributions should keep the plugin practical, maintainable, and owner-friendly.

Before opening a pull request:

- keep the change focused
- avoid unrelated formatting
- do not rewrite systems without a clear reason
- test legacy behavior when touching materials, sounds, inventories, menus, or version adapters
- keep config names readable
- keep diagnostics understandable
- avoid generated-looking comments, branding, or wording
- explain what problem was fixed and why

Good changes make ZaminShop safer, cleaner, faster, or easier to run on real servers.

---

## Support

When asking for support, include:

- Minecraft version
- server software and version
- ZaminShop version
- Java version
- relevant config or shop files
- startup log
- startup check output
- console errors

Reports with logs and config snippets are much easier to fix than "it does not work."

---

## License

ZaminShop is free to use on private servers.

If your server makes money, buying a license is recommended.

We won't stop you from compiling and using the plugin, but redistribution is prohibited. That includes redistributed jars, repackaged source, modified public builds, copied releases, or claiming the project as your own in any form.

See the repository license file for the exact terms.
