# Source Provenance Notes

This file records what is known about the origin of code in this repository and what was done about it. It is maintained so that licensing and ownership questions can be answered from evidence instead of memory.

## BConfig naming provenance

A former team member originally contributed a small configuration/command support layer whose naming style was derived from another shop plugin:

- `BConfig`
- `BCommand`
- `BSubCommand`
- `BInventoryHolder`
- `YamlLoadAssistant` (in `config/yaml/`)

### What the evidence shows

- The `B` prefix and the `Assistant` suffix do not match ZaminShop's naming conventions anywhere else in the codebase; they came from the contributor's other project.
- The initial Git history of this repository is a single squashed commit ("add current project files"), so the original upstream source cannot be traced through Git history alone.
- The maintainer's account is that the internal implementation was heavily modified over time and is substantially different from the original project. The repository evidence is consistent with a long-lived, locally evolved implementation, but the original upstream project is not available for a line-by-line comparison, so no claim of full implementation independence is made here.

### What was changed

- `BConfig` was renamed to `ZaminConfig`; `BCommand` to `ZaminCommand`; `BSubCommand` to `ZaminSubCommand`; `BInventoryHolder` to `ZaminInventoryHolder`; `YamlLoadAssistant` was renamed to `YamlLoader` with the error-detail logic split into `YamlLoadFailure`.
- `BConfigTest` and `BInventoryHolderTest` were renamed to `ZaminConfigTest` and `ZaminInventoryHolderTest`.
- All references, imports, and documentation entries that named the old classes were updated. A repository-wide search for `BConfig`, `BCommand`, `BSubCommand`, `BInventoryHolder`, and `YamlLoadAssistant` returns no source, resource, or documentation matches.

### Scope and limits

- The rename was done to establish independent naming identity. It was not done to disguise wholesale copied code: these classes are small utility wrappers (105–180 lines each) around Bukkit configuration/command plumbing whose behavior ZaminShop depends on.
- If the original project's owner demonstrates that specific implementation-level content was copied, the affected code will be rewritten from the required behavior rather than renamed. Any such finding will be recorded here.

## Embedded third-party engines

- The DeluxeMenus-derived GUI engine embedded under the `gui` (DeluxeMenus) engine package is imported from HelpChat/DeluxeMenus (MIT license) at a pinned upstream revision. Its copyright notice, MIT license text, imported revision, and the list of local modifications are recorded in the engine's `LICENSE`/`README` files inside the engine source directory.
- Bundled and shaded libraries (item NBT API, FoliaLib, SignGUI, Gson, bStats) remain under their own licenses and are relocated into ZaminShop's namespace only as unpacked binaries; their license notices are listed in `THIRD-PARTY-NOTICES.md`.

## License

The project is licensed LGPL-3.0-or-later. See `LICENSE` and the licensing section of the README for the transition record.
