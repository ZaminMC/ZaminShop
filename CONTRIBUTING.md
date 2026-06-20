# Contributing to ZaminShop

Thank you for contributing to ZaminShop.

This repository should stay practical, readable, and production-minded. Keep changes focused, preserve compatibility from `1.8.8` to latest, and avoid broad rewrites unless the change actually requires one.

## Before you open a pull request

- understand the existing code path before changing it
- keep the patch scoped to the problem being fixed
- avoid unrelated formatting or file churn
- preserve existing config compatibility where possible
- update bundled resources when code changes depend on them
- keep owner-facing wording clear and human

## Compatibility rule

ZaminShop must keep support from `1.8.8` to latest.

When changing code, watch for:

- legacy materials and data values
- inventory behavior differences
- sound compatibility
- command and menu behavior across versions
- optional plugin integrations

Do not introduce newer API usage without guarding it through the existing compatibility layers, version checks, or reflection where needed.

## Config and resource changes

If you change code that reads or validates configuration, update the matching bundled resources in `src/main/resources/` in the same change.

Keep resource ownership clear:

- global plugin settings belong in `config.yml`
- player/admin messages belong in language files
- GUI text belongs in GUI resources
- shop content belongs in shop pack resources
- webhook settings belong in webhook resources

Do not hardcode owner-facing text when the project already keeps it in resources.

## Commands and UX

Commands should stay owner-friendly and reload-safe.

When changing commands:

- preserve expected aliases unless the change is intentional
- keep help output updated
- avoid duplicate registration on reload
- validate permissions consistently
- prefer clean messages over raw syntax dumps

## Economy and item safety

Buy and sell logic is high risk.

Do not introduce paths that can:

- charge without delivery
- deliver without charging
- duplicate items
- create unsafe buy/sell loops
- bypass inventory or amount checks

If the change affects transactions, check the full flow instead of only the happy path.

## Code style

Match the existing project style.

- use simple, clear Java
- add comments only where they explain compatibility, safety, lifecycle, or non-obvious behavior
- do not rename public-facing things without reason
- do not add dependencies without a clear need
- do not add generated-looking wording, branding, or signatures

## Commit and pull request style

Use Conventional Commits.

Examples:

- `fix(commands): avoid duplicate worth registration`
- `fix(menu): restore sell gui clicks on legacy versions`
- `docs(repo): refresh readme and contribution guide`

Pull requests should explain:

- what changed
- why it changed
- what was tested
- any real compatibility or rollout risk

Keep the wording direct. Avoid hype and vague summaries.
