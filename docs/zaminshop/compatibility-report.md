# ZaminShop compatibility report - Paper server matrix (Phase G, stage 1)

Plugin under test: ZaminShop 0.7.0 (branch `wip/single-shop-conversion`, HEAD `d9ceada` plus the uncommitted guarded `MusicInstrument` probe fix described below, JAR `target/ZaminShop-0.7.0.jar`, built 2026-12-25). Boot-only compatibility: server startup + plugin enable were verified; GUI interaction, transactions and third-party integrations were NOT tested in this stage. A later phase (Phase H) added live integration smoke tests with a full third-party plugin stack - see "Integration smoke tests" below.

## MusicInstrument fix (1.19 - 1.19.2)

The stage-1 sweep had Paper 1.19, 1.19.1 and 1.19.2 failing plugin enable with `NoClassDefFoundError: org/bukkit/MusicInstrument` raised from `VersionCapabilityMatrix.supportsGoatHorns` (the probe lambda referenced `MusicInstrument.class`, planting a constant-pool class reference to a class that only exists from 1.19.3 on). The fix probes by binary name instead: `probe.classPresent("org.bukkit.MusicInstrument")`, consistent with the file's other optional-API probes (`OminousBottleMeta`, `PlayerProfileHeads`). Goat-horn items are now reported unsupported on 1.19 - 1.19.2 (the material exists there but the instrument API does not) and the plugin degrades gracefully instead of crashing during enable. Two regression tests were added to `VersionCapabilityMatrixTest`: `goatHornsGateOnTheMusicInstrumentApiPresenceWithoutLoadingIt` (1.19.2-era probe seam: `GOAT_HORN` registered, API absent) and `goatHornProbeCarriesNoConstantPoolClassReferenceToMusicInstrument` (bytecode guard: the compiled matrix must not contain the `org/bukkit/MusicInstrument` class reference). Test suite: 592 tests green (590 before + 2), `mvn verify` clean. All three versions were retested below with the fixed jar.

## Method

- Server jars: latest build per Minecraft version from the official PaperMC **fill v3 API** (`https://fill.papermc.io/v3/projects/paper`); the legacy v2 API (`api.papermc.io`) is sunset and returns `error: sunset` for all requests. SHA-256 verified against the API metadata.
- Release versions only: 1.8.8 through 26.4.1 (56 versions; 1.7.10 was never published for Paper and the `-rc-*` pre-releases are excluded). 26.4.1 was published after the stage-1 sweep, so the matrix grew from 55 to 56 rows; every version still lists its latest published build.
- Boot test: `scripts/ci/boot-paper-server.sh` (headless `nogui` boot, eula pre-accepted, log scanned for the `ZaminShop v... enabled` and `Status: Ready` markers plus fatal bootstrap errors, `BOOT_TIMEOUT_SECONDS` timeout, kill/wait cleanup).
- Java runtimes: Temurin JRE 8u514 (1.8.8-1.16.5), 11.0.33.1 (fallback), 16.0.2 (1.17.0 only -- Paper 1.17.0 hard-rejects Java 17), 17.0.21.1 (1.17.1-1.20.4), 21.0.13.1 (1.20.5-1.21.11), 25.0.5.1 (26.x - Paper requires Java 25 for Minecraft 26.1+).
- Each version: clean workdir, 300s startup timeout, `-Xms512M -Xmx1024M -XX:+UseSerialGC`.

## Results matrix

| Software | Minecraft | Server build | Java | Startup | Plugin enable | GUI | Transactions | Integrations | Logs |
|---|---|---|---|---|---|---|---|---|---|
| Paper | 26.4.1 | 90 (BETA) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/26.4.1/console.log) |
| Paper | 26.4 | 71 (ALPHA) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/26.4/console.log) |
| Paper | 26.3 | 278 (STABLE) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/26.3/console.log) |
| Paper | 26.2 | 135 (STABLE) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/26.2/console.log) |
| Paper | 26.1.2 | 74 (STABLE) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/26.1.2/console.log) |
| Paper | 26.1.1 | 29 (ALPHA) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/26.1.1/console.log) |
| Paper | 1.21.11 | 133 (STABLE) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.21.11/console.log) |
| Paper | 1.21.10 | 130 (STABLE) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.21.10/console.log) |
| Paper | 1.21.9 | 59 (ALPHA) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.21.9/console.log) |
| Paper | 1.21.8 | 60 (STABLE) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.21.8/console.log) |
| Paper | 1.21.7 | 32 (STABLE) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.21.7/console.log) |
| Paper | 1.21.6 | 48 (STABLE) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.21.6/console.log) |
| Paper | 1.21.5 | 114 (ALPHA) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.21.5/console.log) |
| Paper | 1.21.4 | 232 (STABLE) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.21.4/console.log) |
| Paper | 1.21.3 | 83 (STABLE) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.21.3/console.log) |
| Paper | 1.21.1 | 133 (STABLE) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.21.1/console.log) |
| Paper | 1.21 | 130 (STABLE) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.21/console.log) |
| Paper | 1.20.6 | 151 (STABLE) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.20.6/console.log) |
| Paper | 1.20.5 | 22 (ALPHA) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.20.5/console.log) |
| Paper | 1.20.4 | 499 (STABLE) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.20.4/console.log) |
| Paper | 1.20.2 | 318 (STABLE) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.20.2/console.log) |
| Paper | 1.20.1 | 196 (STABLE) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.20.1/console.log) |
| Paper | 1.20 | 17 (STABLE) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.20/console.log) |
| Paper | 1.19.4 | 550 (STABLE) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.19.4/console.log) |
| Paper | 1.19.3 | 448 (STABLE) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.19.3/console.log) |
| Paper | 1.19.2 | 307 (STABLE) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.19.2/console.log) |
| Paper | 1.19.1 | 111 (STABLE) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.19.1/console.log) |
| Paper | 1.19 | 81 (STABLE) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.19/console.log) |
| Paper | 1.18.2 | 388 (STABLE) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.18.2/console.log) |
| Paper | 1.18.1 | 216 (STABLE) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.18.1/console.log) |
| Paper | 1.18 | 66 (ALPHA) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.18/console.log) |
| Paper | 1.17.1 | 411 (STABLE) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.17.1/console.log) |
| Paper | 1.17 | 79 (STABLE) | 16 (Temurin JRE 16.0.2) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.17/console.log) |
| Paper | 1.16.5 | 794 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.16.5/console.log) |
| Paper | 1.16.4 | 416 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.16.4/console.log) |
| Paper | 1.16.3 | 253 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.16.3/console.log) |
| Paper | 1.16.2 | 189 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.16.2/console.log) |
| Paper | 1.16.1 | 138 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.16.1/console.log) |
| Paper | 1.15.2 | 393 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.15.2/console.log) |
| Paper | 1.15.1 | 62 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.15.1/console.log) |
| Paper | 1.15 | 21 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.15/console.log) |
| Paper | 1.14.4 | 245 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.14.4/console.log) |
| Paper | 1.14.3 | 134 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.14.3/console.log) |
| Paper | 1.14.2 | 107 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.14.2/console.log) |
| Paper | 1.14.1 | 50 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.14.1/console.log) |
| Paper | 1.14 | 17 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.14/console.log) |
| Paper | 1.13.2 | 657 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.13.2/console.log) |
| Paper | 1.13.1 | 386 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.13.1/console.log) |
| Paper | 1.13 | 173 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.13/console.log) |
| Paper | 1.12.2 | 1620 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.12.2/console.log) |
| Paper | 1.12.1 | 1204 (STABLE) | 8 (Temurin JRE 8u514) | FAIL | NOT DETECTED | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.12.1/console.log) |
| Paper | 1.12 | 1169 (STABLE) | 8 (Temurin JRE 8u514) | FAIL | NOT DETECTED | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.12/console.log) |
| Paper | 1.11.2 | 1106 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.11.2/console.log) |
| Paper | 1.10.2 | 918 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.10.2/console.log) |
| Paper | 1.9.4 | 775 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.9.4/console.log) |
| Paper | 1.8.8 | 445 (STABLE) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [console.log](logs/1.8.8/console.log) |

Legend: Startup = server reached `Done (`; Plugin enable = `[ZaminShop] Ready in <n>ms` logged with no error count. GUI / Transactions / Integrations were not exercised.

## Summary

- Versions attempted: 56
- Boot PASS: 54
- Boot FAIL: 2
- Plugin enable PASS: 54
- Plugin enable FAIL: 0
- NOT RUN / pending: 0
- UNAVAILABLE: 0

### Failed or pending runs

- 1.12.1 build 1204 java 8: boot=FAIL plugin=NOT DETECTED errors=0 (paperclip-1.12.1 fetches the vanilla jar from the retired Mojang Minecraft.Download S3 URL (FileNotFoundException) - server cannot assemble, exited before Done)
- 1.12 build 1169 java 8: boot=FAIL plugin=NOT DETECTED errors=0 (paperclip-1.12 fetches the vanilla jar from the retired Mojang Minecraft.Download S3 URL (FileNotFoundException) - server cannot assemble, exited before Done)

## Environment boot failures (not ZaminShop incompatibilities)

The boot failures below happen before the plugin is ever loaded: the Paperclip launcher in Paper 1.12 and 1.12.1 fetches the vanilla `minecraft_server` jar from the retired `https://s3.amazonaws.com/Minecraft.Download/` URL, which no longer serves files (`java.io.FileNotFoundException`), so the server cannot assemble and exits before `Done (`. This is an upstream infrastructure failure independent of the plugin - 1.12.2 (newer Paperclip) boots and enables ZaminShop fine on the same Java runtime, and no ZaminShop code runs in these logs. No Java runtime choice changes the outcome; the vanilla jar URL is gone.

## Failure patterns (log excerpts)

#### Paper 1.12.1 (build 1204, java 8)

```text
java.io.FileNotFoundException: https://s3.amazonaws.com/Minecraft.Download/versions/1.12.1/minecraft_server.1.12.1.jar
	at com.destroystokyo.paperclip.Paperclip.main(Paperclip.java:130)
```

#### Paper 1.12 (build 1169, java 8)

```text
java.io.FileNotFoundException: https://s3.amazonaws.com/Minecraft.Download/versions/1.12/minecraft_server.1.12.jar
	at com.destroystokyo.paperclip.Paperclip.main(Paperclip.java:130)
```

## Appendix: SHA-256 of every server jar tested

| Minecraft | Paper build | Channel | File | SHA-256 | Size |
|---|---|---|---|---|---|
| 26.4.1 | 90 | BETA | paper-26.4.1-90.jar | `4fe63c65668d856c61fb827bdeaaad4388b3ef42a5ee7be0b49bf7aebe0dc52d` | 55763721 |
| 26.4 | 71 | ALPHA | paper-26.4-71.jar | `78efd34434bddbce82c796b2a5829ecebe1a7ef96260ecb66d380e0da5c69ddd` | 55686025 |
| 26.3 | 278 | STABLE | paper-26.3-278.jar | `4f241ca112ac83c862ef6ccb06fa9b6f89a2e65a3ca20d0d3e0ab90815683a80` | 55330203 |
| 26.2 | 135 | STABLE | paper-26.2-135.jar | `ef3dbc68b013deafdbbee3bebf1ba351671ebcda94a8f136809b7532d5ba2fe1` | 64525370 |
| 26.1.2 | 74 | STABLE | paper-26.1.2-74.jar | `1d70b1dab9cf4a6de615209a536f3a45a2186240253c428213ce2188ab95e5f7` | 52893229 |
| 26.1.1 | 29 | ALPHA | paper-26.1.1-29.jar | `43d08ed52c7af4e9f72769122501a5c15f99c7ace0c428a3eef040fd3f6fdbc5` | 52896049 |
| 1.21.11 | 133 | STABLE | paper-1.21.11-133.jar | `2b1e11c038d4ea44d7932c3bbd00c41b120f7e5b7824dd008fdc4dd18e5e8db1` | 54844192 |
| 1.21.10 | 130 | STABLE | paper-1.21.10-130.jar | `158703f75a26f842ea656b3dc6d75bf3d1ec176b97a2c36384d0b80b3871af53` | 54475623 |
| 1.21.9 | 59 | ALPHA | paper-1.21.9-59.jar | `aec002e77c7566e49494fdf05430b96078ffd1d7430e652d4f338fef951e7a10` | 53440323 |
| 1.21.8 | 60 | STABLE | paper-1.21.8-60.jar | `8de7c52c3b02403503d16fac58003f1efef7dd7a0256786843927fa92ee57f1e` | 52811717 |
| 1.21.7 | 32 | STABLE | paper-1.21.7-32.jar | `83838188699cb2837e55b890fb1a1d39ad0710285ed633fbf9fc14e9f47ce078` | 52771702 |
| 1.21.6 | 48 | STABLE | paper-1.21.6-48.jar | `35e2dfa66b3491b9d2f0bb033679fa5aca1e1fdf097e7a06a80ce8afeda5c214` | 52639704 |
| 1.21.5 | 114 | ALPHA | paper-1.21.5-114.jar | `2ae6ae22adf417699746e0f89fc2ef6cb6ee050a5f6608cee58f0535d60b509e` | 51427274 |
| 1.21.4 | 232 | STABLE | paper-1.21.4-232.jar | `5ee4f542f628a14c644410b08c94ea42e772ef4d29fe92973636b6813d4eaffc` | 51437498 |
| 1.21.3 | 83 | STABLE | paper-1.21.3-83.jar | `87e973e1d338e869e7fdbc4b8fadc1579d7bb0246a0e0cf6e5700ace6c8bc17e` | 50931273 |
| 1.21.1 | 133 | STABLE | paper-1.21.1-133.jar | `39bd8c00b9e18de91dcabd3cc3dcfa5328685a53b7187a2f63280c22e2d287b9` | 49394394 |
| 1.21 | 130 | STABLE | paper-1.21-130.jar | `ab9bb1afc3cea6978a0c03ce8448aa654fe8a9c4dddf341e7cbda1b0edaa73f5` | 49049109 |
| 1.20.6 | 151 | STABLE | paper-1.20.6-151.jar | `4b011f5adb5f6c72007686a223174fce82f31aeb4b34faf4652abc840b47e640` | 45826876 |
| 1.20.5 | 22 | ALPHA | paper-1.20.5-22.jar | `3cd7da2f8df92e082a501a39c674aab3c0343edd179b86f5baccaebfc9974132` | 45593685 |
| 1.20.4 | 499 | STABLE | paper-1.20.4-499.jar | `cabed3ae77cf55deba7c7d8722bc9cfd5e991201c211665f9265616d9fe5c77b` | 42781488 |
| 1.20.2 | 318 | STABLE | paper-1.20.2-318.jar | `ba340a835ac40b8563aa7eda1cd6479a11a7623409c89a2c35cd9d7490ed17a7` | 41741453 |
| 1.20.1 | 196 | STABLE | paper-1.20.1-196.jar | `234a9b32098100c6fc116664d64e36ccdb58b5b649af0f80bcccb08b0255eaea` | 43230582 |
| 1.20 | 17 | STABLE | paper-1.20-17.jar | `1e4ccfc0599f491ee6fee4455d3722332ac5d78584fccd55cbb3b51e11504505` | 43328884 |
| 1.19.4 | 550 | STABLE | paper-1.19.4-550.jar | `e587d78cba3e99ef8c4bc24cf20cc3bdbbe89e33b0b572070446af4eb6be5ccf` | 42666406 |
| 1.19.3 | 448 | STABLE | paper-1.19.3-448.jar | `3007f2c638d5f04ed32b6adaa33053fe3634ccfa74345c83d3ea4982d38db5dc` | 39127595 |
| 1.19.2 | 307 | STABLE | paper-1.19.2-307.jar | `2eb5c7459ec94bcdc597ed711d549a3ab4b0fda13e412a0792a1a069b5903864` | 38319498 |
| 1.19.1 | 111 | STABLE | paper-1.19.1-111.jar | `5afe23a1fade92c547124fa874bc7d908fa676f49f09879fa876224b62e9d51b` | 38038416 |
| 1.19 | 81 | STABLE | paper-1.19-81.jar | `0d39cacc51a77b2b071e1ce862fcbf0b4a4bd668cc7e8b313598d84fa09fabac` | 38158691 |
| 1.18.2 | 388 | STABLE | paper-1.18.2-388.jar | `0578f18f4d632b494b468ec56b3b414b5b56fea087ee7d39cf6dcdf4c9d01f05` | 34829667 |
| 1.18.1 | 216 | STABLE | paper-1.18.1-216.jar | `a94917a4472c2cbc9907a15c666bbb784f95ecd7b53c77bc08fe71103e5487f5` | 34617939 |
| 1.18 | 66 | ALPHA | paper-1.18-66.jar | `3c995f20dae4e4e21d5554fac957a0a8a5c85bd5bf34915fac4b4f16e0ef101b` | 34477644 |
| 1.17.1 | 411 | STABLE | paper-1.17.1-411.jar | `6cc1ee2f94253ce10b5374ed85fffc735a97d8f1b64db293683dfa24dd3cc05f` | 61886260 |
| 1.17 | 79 | STABLE | paper-1.17-79.jar | `760a93b94a58d619bd647d71af84688617d0444d22b716500bc6b343858dc871` | 60391784 |
| 1.16.5 | 794 | STABLE | paper-1.16.5-794.jar | `e67da4851d08cde378ab2b89be58849238c303351ed2482181a99c2c2b489276` | 53944842 |
| 1.16.4 | 416 | STABLE | paper-1.16.4-416.jar | `963268ed564ac7d2ec076463e921ffa09570235f587bbd1a4d91a23ca4264b66` | 46987530 |
| 1.16.3 | 253 | STABLE | paper-1.16.3-253.jar | `940303ee5f5bcc08377e388ea1c1daa109c1ac8c4d189dc67de1106853f2fc23` | 46856246 |
| 1.16.2 | 189 | STABLE | paper-1.16.2-189.jar | `e5e10517daaa9bd6d54a8a0d22d866e31da7c1b47cb9e425ffaac236fde75ec9` | 46848237 |
| 1.16.1 | 138 | STABLE | paper-1.16.1-138.jar | `929559ba1dfc6de2904e17289fb3d1ac95f0ab48c7540cf5b8c2f055fea9d59c` | 46983807 |
| 1.15.2 | 393 | STABLE | paper-1.15.2-393.jar | `bd2dd6f2cc489cf9e2bb800cb4fb6d63e9d293945d3ac10b09dd9c6098fa9f34` | 45026753 |
| 1.15.1 | 62 | STABLE | paper-1.15.1-62.jar | `22a7a19f378db8edf92cdba57d91ceea7e4fa6470b677e6bbe57e8f7e1d9a4dd` | 43943383 |
| 1.15 | 21 | STABLE | paper-1.15-21.jar | `8b726c0deb6c3a265d679a3d3a2c0f8e5243fbc6ddcfcaf42e24209cb1f829b4` | 43926936 |
| 1.14.4 | 245 | STABLE | paper-1.14.4-245.jar | `bd8ec5cdb22370d37816a6de26798df3d2b0d6f9c7c96c88ca45a1303fea50e8` | 43972138 |
| 1.14.3 | 134 | STABLE | paper-1.14.3-134.jar | `b6d2d8ac67d685141697a8cecd99c47baf604900007eb0e270fd6ea86cbbc540` | 44316692 |
| 1.14.2 | 107 | STABLE | paper-1.14.2-107.jar | `12034e578e014eb369e2929f3725bd409858bf94128e46d1f286d5be36c3cb0e` | 44257364 |
| 1.14.1 | 50 | STABLE | paper-1.14.1-50.jar | `2bcf8017485cc41b3e72daa7285a46f26a85d055b9d638bc9a07f77632168ad7` | 44231593 |
| 1.14 | 17 | STABLE | paper-1.14-17.jar | `338be77f5239c44cff3f80f5c107b5e61ac48fb39348bce7249303209201072a` | 44195664 |
| 1.13.2 | 657 | STABLE | paper-1.13.2-657.jar | `11e828d0565ab76a0a0e180c056364a95de44958cfd6a6af3f9b1dc70b03e9cd` | 44991089 |
| 1.13.1 | 386 | STABLE | paper-1.13.1-386.jar | `6637401d87d0f5db5aaee90d7103f52c5e1baaf6b6d4643a5793e7b02b5775cb` | 43029770 |
| 1.13 | 173 | STABLE | paper-1.13-173.jar | `00db82d214242c9345266d44ff8d11a8e857a1a02edf7cb5fcc2d1d973283129` | 41881625 |
| 1.12.2 | 1620 | STABLE | paper-1.12.2-1620.jar | `3a2041807f492dcdc34ebb324a287414946e3e05ec3df6fd03f5b5f7d9afc210` | 40979699 |
| 1.12.1 | 1204 | STABLE | paper-1.12.1-1204.jar | `dba2219d674ad85e4ef2c41931d34b6fa4be75a887973ecaaf286727a03812da` | 38617469 |
| 1.12 | 1169 | STABLE | paper-1.12-1169.jar | `1e7e88a2ed6f2b70fa3f6ec6611373458c5d72b2a8707e60921df601c791e60e` | 38347817 |
| 1.11.2 | 1106 | STABLE | paper-1.11.2-1106.jar | `3d0f40ec1f9630dfdbafa626cc20c266d7fb90fc22583dc1b995e7fbfb76830d` | 24287234 |
| 1.10.2 | 918 | STABLE | paper-1.10.2-918.jar | `83354d24a22b6265e76c089b3d17a568abb446c0ccd12c2452f5e148412b16c2` | 21051207 |
| 1.9.4 | 775 | STABLE | paper-1.9.4-775.jar | `15a5821ddeacc596432c3fbf24262a2d264f556060ecd6f1838fb01ab5629a81` | 20965788 |
| 1.8.8 | 445 | STABLE | paper-1.8.8-445.jar | `7ff6d2cec671ef0d95b3723b5c92890118fb882d73b7f8fa0a2cd31d97c55f86` | 19520829 |

## Purpur matrix (secondary sweep)

Purpur jars from `https://api.purpurmc.org/v2/purpur` (latest build per version, md5-verified against the API metadata; jar deleted after its boot attempt - the manifest row keeps url + checksum).

| Software | Minecraft | Server build | Java | Startup | Plugin enable | GUI | Transactions | Integrations | Logs |
|---|---|---|---|---|---|---|---|---|---|
| Purpur | 26.4.1 | 2668 (LATEST) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-26.4.1/console.log) |
| Purpur | 26.4 | 2667 (LATEST) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-26.4/console.log) |
| Purpur | 26.3 | 2662 (LATEST) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-26.3/console.log) |
| Purpur | 26.2 | 2633 (LATEST) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-26.2/console.log) |
| Purpur | 26.1.2 | 2592 (LATEST) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-26.1.2/console.log) |
| Purpur | 1.21.11 | 2568 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.21.11/console.log) |
| Purpur | 1.21.10 | 2535 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.21.10/console.log) |
| Purpur | 1.21.9 | 2505 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.21.9/console.log) |
| Purpur | 1.21.8 | 2497 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.21.8/console.log) |
| Purpur | 1.21.7 | 2477 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.21.7/console.log) |
| Purpur | 1.21.6 | 2465 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.21.6/console.log) |
| Purpur | 1.21.5 | 2450 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.21.5/console.log) |
| Purpur | 1.21.4 | 2416 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.21.4/console.log) |
| Purpur | 1.21.3 | 2358 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.21.3/console.log) |
| Purpur | 1.21.1 | 2329 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.21.1/console.log) |
| Purpur | 1.21 | 2284 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.21/console.log) |
| Purpur | 1.20.6 | 2233 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.20.6/console.log) |
| Purpur | 1.20.4 | 2176 (LATEST) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.20.4/console.log) |
| Purpur | 1.20.2 | 2095 (LATEST) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.20.2/console.log) |
| Purpur | 1.20.1 | 2062 (LATEST) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.20.1/console.log) |
| Purpur | 1.20 | 1990 (LATEST) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.20/console.log) |
| Purpur | 1.19.4 | 1985 (LATEST) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.19.4/console.log) |
| Purpur | 1.19.3 | 1933 (LATEST) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.19.3/console.log) |
| Purpur | 1.19.2 | 1858 (LATEST) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.19.2/console.log) |
| Purpur | 1.19.1 | 1751 (LATEST) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.19.1/console.log) |
| Purpur | 1.19 | 1735 (LATEST) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.19/console.log) |
| Purpur | 1.18.2 | 1632 (LATEST) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.18.2/console.log) |
| Purpur | 1.18.1 | 1566 (LATEST) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.18.1/console.log) |
| Purpur | 1.18 | 1433 (LATEST) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.18/console.log) |
| Purpur | 1.17.1 | 1428 (LATEST) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.17.1/console.log) |
| Purpur | 1.17 | 1255 (LATEST) | 16 (Temurin JRE 16.0.2) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.17/console.log) |
| Purpur | 1.16.5 | 1171 (LATEST) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.16.5/console.log) |
| Purpur | 1.16.4 | 956 (LATEST) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.16.4/console.log) |
| Purpur | 1.16.3 | 808 (LATEST) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.16.3/console.log) |
| Purpur | 1.16.2 | 750 (LATEST) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.16.2/console.log) |
| Purpur | 1.16.1 | 710 (LATEST) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.16.1/console.log) |
| Purpur | 1.15.2 | 606 (LATEST) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.15.2/console.log) |
| Purpur | 1.15.1 | 397 (LATEST) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.15.1/console.log) |
| Purpur | 1.15 | 346 (LATEST) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.15/console.log) |
| Purpur | 1.14.4 | 337 (LATEST) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.14.4/console.log) |
| Purpur | 1.14.3 | 202 (LATEST) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.14.3/console.log) |
| Purpur | 1.14.2 | 126 (LATEST) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.14.2/console.log) |
| Purpur | 1.14.1 | 63 (LATEST) | 8 (Temurin JRE 8u514) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [purpur console.log](logs/purpur-1.14.1/console.log) |

Purpur/Folia/Leaf stage-2 numbers: 43 versions attempted, boot PASS 43, plugin enable PASS 43, failures 0, jar unavailable 0. Boot-only scope as above.

## Folia matrix (secondary sweep)

Folia jars from `https://fill.papermc.io/v3/projects/folia` (every published version, sha256-verified; regionized multithreaded ticking - a plugin failure here is a recorded result, not a script error). Phase G update: the embedded DeluxeMenus engine was made Folia-safe - scheduling is routed through FoliaLib (context-free timers stay on the async pool; viewer-context menu work - open/close, item writes, placeholder updates, click actions - runs on the viewer's region scheduler; see docs/third-party/deluxemenus-MODIFICATIONS.md). The matrix below was re-run with the fixed jar: 13/13 boot PASS, plugin PASS, 0 error lines. Before the fix every version logged 2 designed-degradation ERROR lines (engine refused to start under regionized threading) and no shop menu could open; only the native sell GUI, currency selection and transaction services worked.

| Software | Minecraft | Server build | Java | Startup | Plugin enable | GUI | Transactions | Integrations | Logs |
|---|---|---|---|---|---|---|---|---|---|
| Folia | 26.3 | 31 (LATEST) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [folia console.log](logs/folia-26.3/console.log) |
| Folia | 26.2 | 7 (LATEST) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [folia console.log](logs/folia-26.2/console.log) |
| Folia | 26.1.2 | 8 (LATEST) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [folia console.log](logs/folia-26.1.2/console.log) |
| Folia | 1.21.11 | 14 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [folia console.log](logs/folia-1.21.11/console.log) |
| Folia | 1.21.8 | 6 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [folia console.log](logs/folia-1.21.8/console.log) |
| Folia | 1.21.6 | 6 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [folia console.log](logs/folia-1.21.6/console.log) |
| Folia | 1.21.5 | 12 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [folia console.log](logs/folia-1.21.5/console.log) |
| Folia | 1.21.4 | 6 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [folia console.log](logs/folia-1.21.4/console.log) |
| Folia | 1.20.6 | 6 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [folia console.log](logs/folia-1.20.6/console.log) |
| Folia | 1.20.4 | 31 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [folia console.log](logs/folia-1.20.4/console.log) |
| Folia | 1.20.2 | 20 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [folia console.log](logs/folia-1.20.2/console.log) |
| Folia | 1.20.1 | 17 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [folia console.log](logs/folia-1.20.1/console.log) |
| Folia | 1.19.4 | 39 (LATEST) | 17 (Temurin JRE 17.0.21.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [folia console.log](logs/folia-1.19.4/console.log) |

Purpur/Folia/Leaf stage-2 numbers: 13 versions attempted, boot PASS 13, plugin enable PASS 13, failures 0, jar unavailable 0. Boot-only scope as above.

## Leaf matrix (secondary sweep)

Leaf jars scraped from the `https://www.leafmc.one/en/download/<version>` pages (jar URLs at dl-data.leafmc.one; Leaf publishes no machine-readable version API and no checksums - the manifest records `-` for the checksum and the boot itself is the usability check).

| Software | Minecraft | Server build | Java | Startup | Plugin enable | GUI | Transactions | Integrations | Logs |
|---|---|---|---|---|---|---|---|---|---|
| Leaf | 26.3 | 44 (LATEST) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [leaf console.log](logs/leaf-26.3/console.log) |
| Leaf | 26.2 | 138 (LATEST) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [leaf console.log](logs/leaf-26.2/console.log) |
| Leaf | 26.1.2 | 3 (LATEST) | 25 (Temurin JRE 25.0.5.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [leaf console.log](logs/leaf-26.1.2/console.log) |
| Leaf | 1.21.11 | 187 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [leaf console.log](logs/leaf-1.21.11/console.log) |
| Leaf | 1.21.8 | 175 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [leaf console.log](logs/leaf-1.21.8/console.log) |
| Leaf | 1.21.7 | 53 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [leaf console.log](logs/leaf-1.21.7/console.log) |
| Leaf | 1.21.6 | 29 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [leaf console.log](logs/leaf-1.21.6/console.log) |
| Leaf | 1.21.5 | 68 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [leaf console.log](logs/leaf-1.21.5/console.log) |
| Leaf | 1.21.4 | 525 (LATEST) | 21 (Temurin JRE 21.0.13.1) | PASS | PASS | NOT TESTED | NOT TESTED | none tested | [leaf console.log](logs/leaf-1.21.4/console.log) |

Purpur/Folia/Leaf stage-2 numbers: 9 versions attempted, boot PASS 9, plugin enable PASS 9, failures 0, jar unavailable 0. Boot-only scope as above.

## Integration smoke tests (Phase H)

Live third-party coexistence smoke tests on Paper: ZaminShop booted together with a full free-plugin stack (Vault + EssentialsX + PlaceholderAPI + mcMMO), the console exercised through the FIFO stdin (`zaminshop hooks`, `zaminshop reload`, `zaminshop dump`), and the enable-time integration evidence collected from the console log. Runner: `scripts/ci/boot-zaminshop-integration.sh` (clean workdir, eula pre-accepted, `online-mode=false`, waits for `Done (`, then for the `[ZaminShop] Ready in <n>ms` marker, drives the console commands, graceful stop; per-row console log + evidence excerpt under `logs/integration-<mc>/`). Plugin under test: ZaminShop 0.7.0 (`develop`, HEAD `bda3d67` + the fix below, JAR sha256 `0aa8cdbafa9cb3b2779e11078feea92919c4cb3236e54f23b150bbe2ee73bb1f`).

### Stack provenance

- mcMMO built from source: github.com/mcMMO-dev/mcMMO, ref `9a0301738f38a3baa7b6779d40ced3e643aaf135` (master, 2026-12-21), `mvn clean package -DskipTests` with Temurin JDK 21 (pom targets Java 17, spigot-api 1.20.5). Produced `mcMMO.jar` 2.3.004-SNAPSHOT, sha256 `647e16c442b88b8c9915a4f9cc38c9d5228564875318119f2062b463f61d3e1b`. GPL-3.0 - used strictly as a test fixture, never bundled.
- Vault 1.7.3 (MilkBowl/Vault latest release asset `Vault.jar`), sha256 `a6b5ed97f43a5cf5bbaf00a7c8cd23c5afc9bd003f849875af8b36e6cf77d01d`.
- EssentialsX 2.22.1 (latest line; release notes cover up to MC 26.4.1), sha256 `0ca91cd8bdc0f05cdfa38f3d891bb51638f499ed02448259d5d677f566e0347f`; EssentialsX 2.19.7 (legacy line for 1.16.5), sha256 `b551bc94b616646bc7057b4cdf666164fa7c4eb9c58bf509834ddf60967dd4de`.
- PlaceholderAPI 2.12.3 (latest), sha256 `fde03259f5af6938f3c33eeb4d814000a1adabf1d2304ce14970be81f609a437`; PlaceholderAPI 2.11.7 (used on 1.16.5: the legacy-safe release, still Java 8 bytecode; 2.11.6 has no release jar), sha256 `f5a4ea718baaab6118cfe8f3983ea3a5660af1ee8572360182a3d1b6dbf2eb5d`.
- Paper server jars re-fetched from the fill v3 API (sha256-verified): 1.21.10 b130, 26.3 b278, 1.16.5 b794.
- mcMMO is a coexistence fixture, NOT an item hook: ZaminShop has zero mcMMO references in `src/main/java`, README and docs; mcMMO is not in `plugin.yml` softdepend. The item-provider hooks are the ones listed in `hook/item/` (Brewery, CrackShot, CraftEngine, CustomItems, ExecutableBlocks, ExecutableItems, HeadDatabase, ItemsAdder, MMOItems, MythicMobs, Nexo, Oraxen, QualityArmory, Slimefun, WeaponMechanics).

### Bug found and fixed during this phase: bStats shade collision (plugin self-disable on every version)

The first 1.16.5 run with the stack failed plugin enable:

```
[04:17:32 ERROR]: Error occurred while enabling ZaminShop v0.7.0 (Is it up to date?)
java.lang.NoSuchMethodError: net.zaminmc.zaminshop.libs.metrics.bukkit.Metrics.<init>(Lorg/bukkit/plugin/java/JavaPlugin;I)V
	at net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.bootstrapPlugin(ZaminShopPlugin.java:515)
```

Root cause: the shade plugin relocates `org.bstats` to `net.zaminmc.zaminshop.libs.metrics`, while an orphaned, uncommitted vendored copy `src/main/java/net/zaminmc/zaminshop/libs/metrics/bukkit/Metrics.java` (constructor `(Plugin, int)`) compiled into the same package that the relocated artifact class (`org.bstats.bukkit.Metrics`, constructor `(JavaPlugin, int)`) lands in. Call sites compiled against the artifact referenced `(JavaPlugin;I)V`; the shaded jar carried the vendored `(Plugin;I)V` class at that path - `NoSuchMethodError` at enable, plugin self-disables, on every server version (the boot-only matrix had been run with a jar built before the vendored file existed). The vendored source was unreferenced (nothing imports it; bStats chart classes still came from `bstats-base`) and its deletion was already recorded as pending worktree hygiene in the continuation plan - it had simply not been applied. Fix: deleted the orphaned vendored package. Regression tests added in `MetricsShadeCollisionTest`: `noCompiledMainClassReferencesTheShadedMetricsPackage` (bytecode guard: no class file under `target/classes` may reference the shaded `net/zaminmc/zaminshop/libs/metrics` package) and `noVendoredMetricsSourceUnderTheShadedPackage` (source guard). Suite after the fix: 604 tests green (602 + 2), then all three rows re-run with the fixed jar - the results below are the fixed-jar runs.

### Results

| Minecraft | Server build | Java | Stack | Boot | ZaminShop enable | Economy resolution | PAPI expansion | Console commands | Errors |
|---|---|---|---|---|---|---|---|---|---|
| Paper 1.21.10 | 130 | 21 (Temurin 21.0.13.1) | ZaminShop + Vault 1.7.3 + EssentialsX 2.22.1 + PAPI 2.12.3 + mcMMO 2.3.004-SNAPSHOT | PASS | PASS (`Ready in 596ms`) | Vault selected (`Using Vault for economy`, `economy-selected=vault`; essentials provider enabled, zaminbalance waiting as fallback) | registered (`Hooked into PlaceholderAPI: placeholders enabled.`) | hooks OK, `Reload complete in 342ms`, dump paste created | 0 |
| Paper 26.3 | 278 | 25 (Temurin 25.0.5.1) | same full stack | PASS | PASS (`Ready in 684ms`) | Vault selected (same evidence) | registered | hooks OK, `Reload complete in 423ms`, dump paste created | 0 |
| Paper 1.16.5 | 794 | 8 (Temurin 8u514) | ZaminShop + Vault 1.7.3 + EssentialsX 2.19.7 + PAPI 2.11.7 (no mcMMO) | PASS | PASS (`Ready in 795ms`) | Vault selected (same evidence) | registered | hooks OK, `Reload complete in 494ms`, dump paste created | 0 |

Every row: all stack plugins logged `Enabling ...` with no enable errors; absent item providers produced no crashes (`Item hooks: basehead, namedhead, texture` = the built-in DeluxeMenus head hooks only); the `/zaminshop hooks` output listed PlaceholderAPI registered, permissions resolved, economy providers with per-provider status, spawner handler. The `/zaminshop dump` pastes are live and retrievable (for example https://paste.helpch.at/raw/ejebitikuy for the 1.16.5 row, showing `Providers: economy Vault | permissions Permission_SuperPerms | placeholders active | items 0`). Logs: `logs/integration-1.21.10/`, `logs/integration-26.3/`, `logs/integration-1.16.5/` (console.log, stack-evidence.txt, result.txt, zaminshop-errors.log each).

### Honest notes and limits

- mcMMO does not support 1.16.5 on its current master (pom `api-version: 1.20.5`, Java 17 bytecode; the server would reject it with an unsupported-API-version error), so the 1.16.5 row ran Vault + EssentialsX + PlaceholderAPI only. Recorded rather than faked; no mcMMO tag for the 1.16.x line was built.
- mcMMO on 1.21.10 / 26.3 enabled cleanly and stayed silent (zero mcMMO error/exception lines in either console log) - coexistence evidence only; no mcMMO-driven item or XP behaviour was exercised because ZaminShop has no mcMMO integration by design.
- Console-level transactions: the console can run `hooks`, `reload`, `dump` (all `senderMustBePlayer = false`), but cannot trigger a real buy/sell - the shop/sell/worth paths require a `Player` (inventory + economy actor), the console gets the in-game-only notice. Real transactions remain covered by the 604-test unit suite; live player-driven buy/sell is still pending.
- Item-provider integrations with real paid plugins (MMOItems, Oraxen, ItemsAdder, MythicMobs, ...) remain untested live - those plugins are not free; the hooks' absent-provider paths are what this phase exercised (no crashes, correct `Item hooks:` degradation).
- EssentialsX 2.22.1 resolved its payment layer through Vault on every row (`[Essentials] Essentials found a compatible payment resolution method: Vault Compatibility Layer (v1.7.3-b131)`), which is the standard coexistence shape: ZaminShop's Vault provider and Essentials' own economy both resolve to the same underlying Vault service, and ZaminShop correctly selected `vault` over `essentials` per its provider priority.
- The 17 startup / 10 reload warnings on 1.21.10 and 26.3 are the pre-existing designed-degradation config warnings (`sound 'UI_BUTTON_CLICK' ... could not be resolved` - legacy sound names in the bundled config); 1.16.5 logs 0 warnings. Not integration failures; counted as warnings, not errors, by the runner.

