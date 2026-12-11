# ZaminShop Test Checklist

Use this as the general manual pass before release.

## Setup

- Start with a clean server log.
- Confirm `plugins/ZaminShop/` generated without YAML load errors.
- Test once as OP and once as a normal player.
- Keep `debug: true` for one pass, then repeat key flows with `debug: false`.

## Startup

- Plugin enables cleanly.
- Only one clear startup flow is shown.
- Ready summary grammar is correct.
- Loaded pack/category/item counts look correct.
- Active economy provider is the one you expect.
- Optional missing hooks do not spam warnings unless they break a configured feature.

## Core Menus

- `/shop` opens the starter pack main menu.
- Category buttons open the right category.
- Back/next/previous buttons work.
- Decorative items do not trigger actions.
- Reloaded old menus are safely rejected instead of executing stale actions.

## Buy/Sell

- Left-click buy works on a normal buyable item.
- Right-click sell works on a normal sellable item.
- Sell GUI opens and accepts sellable items.
- `sell hand`, `sell all`, and GUI selling behave consistently.
- Full inventory buy failure is clean.
- Insufficient funds failure is clean.
- Unsupported item selling returns items safely.

## Amount Input

- Chat input opens and captures input.
- Sign input opens and submits correctly.
- Cancel words cancel the session.
- Invalid input shows the invalid state.
- Limit-exceeded input shows the limit state.
- Valid input updates the selector and purchase flow correctly.
- No stuck input session remains after cancel, timeout, quit, reload, or disable.

## Search

- `/shop search` opens the configured input flow.
- Normal text search works.
- Search with spaces works.
- Provider/category filter behavior works.
- Zero-result placeholders show `0`, not raw placeholder text.
- Search results respect access rules cleanly.

## Reload

- `/zaminshop reload` succeeds with valid files.
- `/zaminshop reload shop <pack>` only refreshes that pack.
- `/zaminshop reload category <pack> <category>` only refreshes that category.
- Broken YAML reload fails safely and keeps the old runtime active.
- Repeating reload does not duplicate listeners, tasks, or sessions.

## Economy

- Vault path works when Vault is installed and ready.
- Direct fallback works when Vault is absent and a supported direct provider is available.
- Buy/sell failures report clean player messages.
- With `debug: true`, backend reason is visible in console.

## Permissions and Access

- Starter shop is usable by normal players by default.
- Pack/category/item permissions only block what is explicitly configured.
- Search does not leak inaccessible content.
- Sell menu access matches the configured rules.

## Block Links

- Add link works.
- Remove link works.
- List works, including teleport button if present.
- Linked block opens the target shop.
- Protected linked block cannot be broken when protection is enabled.

## Shutdown

- Plugin disable does not throw session/task cleanup errors.
- No repeating task warnings appear after disable.

