# AGENTS.md

## Purpose and scope

This file contains the standing engineering rules for the ZaminShop repository. It applies to all work in this repository unless a more specific nested `AGENTS.md` adds instructions for its directory.

These instructions describe the project's direction and engineering constraints. They are not a claim that every planned migration or feature has already been completed. Always inspect the current checkout before deciding what exists, what is obsolete, or what remains to be done.

Task-specific instructions may define additional acceptance criteria. Follow them when they do not conflict with these repository-wide rules. If requirements conflict, preserve data, security, licensing obligations, and published Git history; explain the conflict rather than silently choosing a destructive interpretation.

## Project identity and direction

- Project: **ZaminShop**
- Repository: `ZaminMC/ZaminShop`
- Maintainer: **Abasing**
- Organization: **ZaminMC**
- Intended canonical Java namespace: `net.zaminmc.zaminshop`
- Primary stable branch: `main`
- Intended development branch: `develop`
- github-commit-push-email: zaminpro2.0@gmail.com. (DO NOT COMMIT AS Z User, or add your name or credit yourself!)
ZaminShop is a Minecraft server shop plugin intended to be a capable, maintainable open-source alternative to established shop plugins. The product direction is a **single-shop plugin**, not a multishop platform.

The project's long-term priorities are:

1. Correct purchases, sales, currency handling, and player-data integrity.
2. Broad, honestly verified Minecraft server compatibility.
3. A capable configuration-driven GUI system based on the upstream DeluxeMenus engine, with ZaminShop-specific commerce extensions.
4. Safe integration with Paper and supported server platforms, including Folia.
5. Reliable optional integrations with economy, item, placeholder, and content plugins.
6. Predictable configuration, migration, reload, and shutdown behavior.
7. Clear licensing, source provenance, documentation, and reproducible releases.

Do not interpret the goal of competing with established plugins as permission to copy their proprietary code, branding, documentation, or assets. Compete through independently maintained functionality, quality, compatibility, and user experience.

The product is a shop. Do not add an auction house, marketplace, black market, or unrelated economy platform unless a maintainer explicitly changes the product scope.

## Source of truth

When sources disagree, use this order to establish current behavior and requirements:

1. The checked-out source code, build files, tests, and runtime behavior.
2. Current task-specific instructions from the maintainer.
3. Current official upstream API and platform documentation.
4. Repository documentation and configuration examples.
5. Git history and issue/PR discussions for historical context.

README files, old issues, comments, previous agent notes, and remembered architecture can be stale. Verify them before relying on them.

Do not present an intended direction as an implemented feature. Clearly distinguish implemented, partially implemented, planned, unsupported, untested, and blocked behavior.

## Repository reconnaissance

At the start of a task:

1. Confirm the repository root and read applicable `AGENTS.md` files.
2. Run `git status --short --branch`; inspect tracked changes and untracked files before editing.
3. Inspect current branches, remotes, default branch, latest commits, tags, and relevant release workflows. Do not assume branch names or remote names.
4. Read the relevant source, callers, tests, resources, build configuration, and recent history.
5. Trace the actual runtime path affected by the task, including error handling and lifecycle behavior.
6. Check current official documentation for APIs or platforms whose behavior may have changed.

Do not infer architecture from directory names or historical documentation. Do not replace a subsystem until its responsibilities, callers, data formats, extension points, and compatibility requirements are understood.

## Product architecture

### Single-shop model

The intended product model is one global shop with one coherent category, navigation, configuration, and runtime model.

Do not introduce new multishop, shop-pack, pack-scoped command, pack-scoped currency, or pack-scoped permission concepts. When touching legacy multishop code, determine whether it is still required by an unfinished migration. Remove obsolete abstractions as part of a coherent conversion, not through isolated renames that leave hidden multishop behavior behind.

Preserve existing user configuration and player data where possible. Any conversion from historical multishop or pack-based formats must be explicit, deterministic, repeatable, and safe. Back up before migration, detect ambiguous or colliding data, and report conflicts rather than silently discarding or overwriting content.

### Java namespace

The canonical namespace for new ZaminShop code is:

`net.zaminmc.zaminshop`

New production code, tests, public API examples, reflection references, plugin metadata, and ZaminShop-owned relocated packages should use this namespace.

When migrating legacy `com.zamin.zaminshop` references, search the entire repository, including resources, reflection strings, tests, build scripts, shading rules, generated metadata, and documentation. Do not rename third-party packages. Preserve or deliberately migrate public API compatibility; do not leave accidental mixed namespaces or claim migration completion based only on Java compilation.

### GUI engine and configuration

The architectural direction is to use the actual upstream DeluxeMenus implementation as the embedded GUI engine, rather than continue expanding a parallel home-grown menu/action engine or maintaining a second standalone DeluxeMenus plugin dependency.

When working on GUI code:

- Inspect the exact pinned DeluxeMenus source revision, license, build requirements, dependencies, lifecycle assumptions, and supported APIs.
- Prefer upstream behavior and configuration semantics where applicable.
- Keep ZaminShop commerce behavior in a clearly separated extension/adapter layer.
- Do not duplicate existing DeluxeMenus actions, requirements, placeholders, menu parsing, or navigation without a demonstrated gap.
- Do not alter the meaning of native DeluxeMenus behavior to suit ZaminShop.
- Do not make a separate DeluxeMenus installation mandatory merely to use the embedded engine.
- Preserve upstream copyright and license notices, record the imported revision, and document local modifications.
- Do not assume importing DeluxeMenus automatically enables every optional plugin integration; verify each hook at runtime.

The exact integration state may be incomplete. Inspect the current repository before changing or deleting old GUI code. Do not keep two competing engines as a permanent compatibility strategy. Use migration tooling and explicit compatibility boundaries to converge on one GUI system.

### Java and platform compatibility architecture

The project historically targeted Java 8 bytecode, while recent Minecraft server releases require newer Java runtimes and the current DeluxeMenus upstream has newer Java/API requirements. Treat this as a real architectural constraint, not a reason to guess.

Read the current POM, compiler settings, dependencies, upstream source, and each target server's runtime requirements before selecting a Java baseline. Preserve legacy server support without loading classes or invoking APIs unavailable on that server. Isolate version-specific capabilities behind small, tested adapters or modules where needed.

Do not scatter version checks, reflection, or direct references to modern-only APIs throughout business logic. Keep commerce rules independent of platform-specific item, inventory, text, scheduler, and registry details.

## Minecraft server compatibility

Compatibility is a product requirement, not a badge or an assumption based on compilation.

The intended coverage is:

- Paper: Minecraft 1.8.8 through the latest officially obtainable release.
- Purpur: Minecraft 1.14 through the latest officially obtainable release.
- Folia: every officially obtainable release/build selected for the supported matrix.
- Leaf: every officially obtainable release/build selected for the supported matrix.

The exact current endpoint and available version list must be checked against official upstream sources at test time. Do not hardcode today's latest version as a permanent ceiling.

Use official project repositories, documentation, release feeds, and download APIs as the source of truth:

- Paper: https://github.com/PaperMC/Paper
- Folia: https://github.com/PaperMC/Folia
- Purpur: https://github.com/PurpurMC/Purpur
- Leaf: https://github.com/Winds-Studio/Leaf

For any compatibility claim, record the exact Minecraft version, server software/build, Java runtime, plugin artifact, test date, and result. Distinguish stable from experimental builds. If a server artifact or compatible runtime is unavailable, mark that combination `BLOCKED` or `UNAVAILABLE`; never report it as passed or silently omit it.

A successful compile or server startup is not proof of functional compatibility. Test relevant commands, GUI interactions, purchases, sales, provider behavior, reload, and shutdown. Use a protocol-compatible test client or equivalent integration harness for player interactions where required.

### Paper API evolution

For modern Minecraft/Paper work, inspect current Paper source and documentation rather than relying on old Bukkit-era assumptions. Review relevant changes to item data/components, registries, text, inventories, events, commands, scheduling, lifecycle, and other APIs as they affect the task.

Use modern native APIs where they provide a real benefit, but retain tested legacy adapters for supported old servers. Do not introduce a modern API dependency into a shared class if it causes classloading or linkage failures on legacy servers.

### Folia and threading

Folia support must be demonstrated through correct scheduling and tested behavior, not just a descriptor flag.

- Use the appropriate global, region, async, or entity scheduler for the operation.
- Perform player/entity operations on the relevant entity scheduler.
- Perform location/block operations on the owning region scheduler.
- Do not access Bukkit state from arbitrary database, HTTP, or executor threads.
- Return to the correct scheduler before touching player, entity, world, inventory, or other thread-affine API state.
- Do not assume Paper's main-thread model applies to Folia.
- Review cancellation, task ownership, player disconnects, region changes, reloads, and shutdown.

Do not add custom thread-per-player or thread-per-region systems. Use the server's scheduling model and existing supported scheduling abstraction where appropriate.

## Economy and transaction integrity

Commerce is correctness-critical. Commands, menus, and integrations must use the same authoritative transaction services. GUI code must not independently mutate balances or inventories.

Before changing a transaction path, trace the full operation from request through validation, pricing, currency resolution, inventory mutation, provider mutation, result handling, audit/event emission, and rollback.

Validate at least the relevant cases for the change:

- Null, invalid, negative, zero, non-finite, and excessive amounts/prices.
- Decimal precision, normalization, and rounding boundaries.
- Insufficient funds and inventory capacity.
- Partial stacks, stack limits, unstackable items, and full inventories.
- Item identity and metadata matching, including custom items where supported.
- Duplicate clicks, concurrent commands, and overlapping transactions.
- Provider not installed, not ready, failing, or returning inconsistent results.
- Withdrawal, deposit, item removal, and item delivery failures.
- Disconnects, reloads, and shutdown during an operation.
- Rollback and recovery behavior after partial failure.

Keep money representation exact within the internal commerce model. Convert to floating-point only at external APIs that require it, with explicit validation and precision rules. Never treat a legacy provider's `double` as more precise than it is.

Do not weaken transaction validation, locking, inventory checks, provider-result verification, or audit behavior to make a test pass. Add regression tests for every demonstrated defect.

## Configuration, data, and lifecycle safety

Configuration files are user data and part of the public product interface.

- Treat keys, defaults, action syntax, placeholders, menu definitions, permissions, and data formats as compatibility surfaces.
- Validate configuration before activation and produce actionable path/key diagnostics.
- Do not silently ignore invalid values or replace them with surprising defaults.
- Preserve unknown user-defined content during migrations where possible.
- Make migrations versioned, repeatable, and safe to rerun.
- Do not overwrite administrator-edited files with bundled defaults during reload or upgrade.
- Keep the last known-good runtime active if a reload fails, where the architecture supports it.
- Ensure failed reloads do not leak tasks, listeners, sessions, providers, caches, or database resources.
- Ensure shutdown cancels owned tasks and closes owned resources cleanly.

Do not change public configuration syntax without a migration path and updated documentation. Prefer the selected DeluxeMenus configuration model for GUI behavior; keep ZaminShop-specific extensions narrow and documented.

## Integrations and plugin hooks

Optional integrations must remain optional unless the product explicitly establishes otherwise.

For each provider/hook:

1. Identify the exact supported plugin/API and its license/distribution terms.
2. Determine whether integration uses a compile-time API, reflection, events, commands, or runtime discovery.
3. Handle absent, disabled, incompatible, late-loaded, and not-yet-ready providers.
4. Avoid hard linking optional classes during ZaminShop startup when the provider is absent.
5. Validate returned data and handle provider failures without corrupting transactions.
6. Test both provider-present and provider-absent behavior.

Do not assume a DeluxeMenus hook covers every integration previously supported by ZaminShop. Preserve useful existing integrations or replace them with verified equivalents. Clearly document limitations and tested provider versions.

## Source provenance and licensing

The intended project license is **LGPL-3.0-or-later**. Verify the current repository state before making license claims or changing license files.

Before relicensing or redistributing code, inspect copyright ownership, contributor permissions, dependency licenses, and imported source provenance. A repository-wide license change does not automatically relicense third-party code or contributions whose rights are not held by the project.

The historical BConfig-related code has a source-provenance concern. Do not conceal copied code by renaming classes, changing formatting, or rewriting comments. Trace its origin and applicable license/permission using source history and reliable evidence. If its continued use is not authorized or cannot be established, replace the affected implementation with independently written code based on required behavior and public contracts. Preserve behavior with tests, not copied implementation details. Do not claim a provenance issue is resolved without documenting what was investigated and what was changed.

For embedded DeluxeMenus code, preserve the applicable MIT license and notices, pin the exact upstream revision, and identify local modifications. Apply the same discipline to every bundled or shaded dependency.

Do not copy source code, assets, documentation, trademarks, or branding from another project merely because its license or maintainer's informal encouragement appears permissive. Verify the actual license and its conditions. Do not give legal conclusions beyond the evidence available; flag unresolved ownership or licensing questions.

## Security and privacy

Treat credentials, tokens, OAuth refresh tokens, cookies, private keys, webhook secrets, database passwords, and deployment credentials as secrets.

- Never place secrets in source files, `AGENTS.md`, documentation, tests, fixtures, screenshots, logs, commit messages, or Git remotes.
- Use environment variables, repository secrets, or a secure credential manager as appropriate.
- Never print or echo secret values for debugging.
- If a credential is found in tracked files or task material, do not repeat it. Treat it as exposed and recommend revocation/rotation.
- Validate configuration, downloaded metadata, webhook payloads, player input, placeholders, and external provider results at trust boundaries.
- Use parameterized SQL for values. Validate identifiers separately when SQL identifiers must be configurable.
- Avoid logging personal data, tokens, full private payloads, or unnecessary player information.
- Do not weaken TLS, authentication, permission checks, signature/checksum validation, or transaction safeguards to bypass a failure.

## Testing and quality

Read the current build files and CI workflows before selecting commands. The project has historically used Maven, but never assume build commands, Java versions, modules, or package names remain unchanged.

Run the narrowest relevant tests while iterating, then run broader validation appropriate to the change. Typical Maven checks, when the current POM supports them, include:

```bash
mvn clean test
mvn clean verify
mvn clean package
```

Do not run redundant expensive commands without reason. Do not claim tests passed unless the command completed successfully. Report `PASSED`, `FAILED`, `NOT RUN`, or `BLOCKED`, with the relevant command and reason.

For compatibility-sensitive changes, unit tests are necessary but insufficient. Use actual server artifacts and the headless integration harness. Preserve logs and exact version/build metadata outside the repository or as CI artifacts. Never place server JARs, worlds, caches, or temporary test data in Git.

Inspect the final diff for unintended changes, generated files, license headers, package paths, and stale references. Inspect the packaged JAR contents when changing packaging, shading, namespace, resources, or plugin metadata.

## Git and development workflow

The intended workflow is development on `develop` and stable releases from `main`.

The repository may still contain historical branch names or a different default branch. At the beginning of work, inspect remote branches and commit IDs. Preserve existing history. If `develop` does not exist, establish it from the appropriate existing development history only after verifying the graph; do not delete or overwrite historical branches such as `dev`.

- Do not commit directly to `main` during ordinary development.
- Do not force-push, reset shared history, delete branches/tags, or rewrite published commits as routine cleanup.
- Do not assume `origin` is the intended remote; verify its URL and the target branch.
- Preserve all pre-existing tracked and untracked work.
- Stage only files belonging to the current logical change.
- Never commit build outputs, server artifacts, secrets, local configuration, or test worlds.
- Use the repository's established commit style; write short, specific, natural commit subjects.
- Commit and push each coherent, validated milestone promptly rather than accumulating long-lived unpushed work.
- Verify the remote branch contains the commit before claiming a push succeeded.

Use the configured Git author unless the maintainer or repository instructions specify otherwise. Do not change global Git configuration unnecessarily.

Do not merge `develop` into `main` or publish a stable release unless the task explicitly requires it or the configured release workflow is triggered by the authorized merge. Prepare reviewable changes and preserve the separation between development prereleases and stable releases.

## CI and release workflow

The intended release model is:

- Pushes to `develop` run validation and publish versioned development prereleases.
- Merges/pushes to `main` run validation and publish stable releases.
- Development releases must not become GitHub's latest stable release.
- Stable changelogs must represent all changes introduced since the previous stable release, including development commits brought into `main`.
- Releases should contain the plugin JAR and a SHA-256 checksum.

Keep workflow permissions minimal. Use the GitHub-provided token where possible; do not hardcode personal access tokens. Use concurrency controls and idempotent tag/release creation. Never publish an artifact from a failed or unverified build.

Inspect the actual workflow implementation before editing it. Ensure changelog generation works with the repository's real merge strategy; squash merges may require reading the merged PR's commit history rather than relying only on `git log` between tags. Test workflow logic safely without creating misleading production releases.

## Documentation and communication

Write direct, technical English. Prefer specific descriptions over marketing language, inflated claims, vague adjectives, or excessive summaries.

For code, documentation, commits, issues, pull requests, and release notes:

- Describe actual behavior and user-visible impact.
- Keep comments focused on why a non-obvious decision exists, not narrating each line.
- Do not add generic AI-generated summaries, progress diaries, or unnecessary documents.
- Do not mention agents, models, prompts, or development sessions in public project content.
- Keep README instructions aligned with tested implementation, actual dependencies, supported versions, and release artifacts.
- Preserve third-party attribution, license notices, and asset restrictions.

When reporting work, separate confirmed defects from risks, optional improvements, and unknowns. Do not invent flaws to justify a change. If a design is already sound and the requested behavior is met, avoid needless redesign.

## Scope and decision-making

Make the smallest change that correctly satisfies the task and the project's longer-term architecture.

- Prefer focused, complete changes over superficial patches.
- Reuse sound existing abstractions.
- Remove obsolete systems when the replacement is working and migration is safe.
- Avoid parallel implementations, duplicate sources of truth, speculative frameworks, unnecessary dependencies, and infrastructure without a demonstrated need.
- Do not refactor unrelated code merely because it is nearby.
- Do not silently change commands, permissions, configuration, persistence, public API, or runtime behavior.
- Establish a defect with code, tests, reproducible behavior, or reliable upstream evidence before calling it a bug.
- Ask for clarification only when a missing decision materially changes the implementation and cannot be resolved from project evidence or the task. Otherwise make a defensible decision, state assumptions, and continue.

Autonomously perform repository inspection, implementation, testing, documentation updates, and routine Git operations within the task's scope. Do not wait for approval for ordinary reversible engineering work. Do not perform destructive operations, discard user work, change production data, or bypass licensing/security safeguards merely to avoid asking a necessary question.

## Completion report

A task is complete only when its requested behavior is implemented and reviewed, relevant checks have run, and Git status is understood. Commit and push according to the workflow above when authorized and safe.

Keep the final report factual and concise. Include:

- What changed.
- Important design, compatibility, migration, or licensing decisions.
- Tests and exact server/platform versions run, with results.
- Commit hash and push status, when applicable.
- Remaining blockers, limitations, and untested combinations.

Never say "fully compatible", "tested everywhere", "license cleared", or "complete" unless the evidence supports that exact claim.

---

## Working principle

Build ZaminShop as one maintainable shop plugin: protect player economies and data, verify compatibility on real servers, use the chosen upstream GUI engine rather than recreating it, respect source provenance and licenses, and make every compatibility or completion claim traceable to evidence.
