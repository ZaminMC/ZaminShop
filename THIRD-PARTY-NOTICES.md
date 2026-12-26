# Third-Party Notices

Attribution and license notices for third-party code that is redistributed inside the
ZaminShop plugin JAR, plus a statement about third-party code that is compiled against but
not redistributed.

ZaminShop itself is licensed under the GNU Lesser General Public License v3.0 or later
(LGPL-3.0-or-later). See [`LICENSE`](LICENSE). The complete source code of every release is
published in this repository; source provenance is documented in
[`docs/PROVENANCE.md`](docs/PROVENANCE.md).

## What is actually bundled

The contents below were verified against the build rather than assumed:

- `mvn dependency:list` (pom.xml) — compile-scope dependencies that enter the shaded JAR.
- The Maven Shade configuration in `pom.xml` (`artifactSet` includes and `relocations`).
- Inspection of the built artifact (`target/ZaminShop-0.7.0.jar`): it contains only
  `net/zaminmc/zaminshop/**` classes, of which the relocated library packages are
  `libs/nbtapi` (113 classes), `libs/signgui` (92), `libs/metrics` (31), `libs/folialib` (27),
  and the source-embedded engine `libs/deluxemenus`. No other third-party packages are
  present in the JAR.

| Component | Version | License | Origin | Bundled as |
| --- | --- | --- | --- | --- |
| DeluxeMenus (embedded engine) | upstream pin `bac8d8d2c92a` | MIT | HelpChat/DeluxeMenus | source, relocated to `net.zaminmc.zaminshop.libs.deluxemenus` |
| item-nbt-api | 2.15.7 | MIT | de.tr7zw:item-nbt-api | shaded, relocated to `net.zaminmc.zaminshop.libs.nbtapi` |
| SignGUI | 2.5.4 | MIT | de.rapha149.signgui:signgui | shaded, relocated to `net.zaminmc.zaminshop.libs.signgui` |
| FoliaLib | 0.5.1 | MIT | com.tcoded:FoliaLib (github.com/TechnicallyCoded/FoliaLib) | shaded, relocated to `net.zaminmc.zaminshop.libs.folialib` |
| bStats (bstats-bukkit + bstats-base) | 3.0.0 | MIT | org.bstats:bstats-bukkit, org.bstats:bstats-base | shaded, relocated to `net.zaminmc.zaminshop.libs.metrics` |

## Embedded DeluxeMenus engine (MIT)

The menu engine under `net.zaminmc.zaminshop.libs.deluxemenus` is derived from
[DeluxeMenus](https://github.com/HelpChat/DeluxeMenus) by HelpChat (extended_clip), embedded
at upstream revision `bac8d8d2c92a` and modified for ZaminShop. Every functional deviation
from upstream, the list of removed upstream files, and the relocation details are recorded in
[`docs/third-party/deluxemenus-MODIFICATIONS.md`](docs/third-party/deluxemenus-MODIFICATIONS.md).
The upstream license text is preserved verbatim in
[`docs/third-party/deluxemenus-LICENSE.txt`](docs/third-party/deluxemenus-LICENSE.txt).

MIT License

Copyright (c) 2023 HelpChat

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

## item-nbt-api 2.15.7 (MIT)

Used for cross-version NBT item marking. Maven artifact `de.tr7zw:item-nbt-api:2.15.7`;
the license is declared as "MIT License" in the `item-nbt-parent` POM published with the
artifact and matches the upstream repository
([tr7zw/item-nbt-api](https://github.com/tr7zw/item-nbt-api)). Shaded into the plugin JAR
and relocated to `net.zaminmc.zaminshop.libs.nbtapi`.

The MIT License (MIT)

Copyright (c) 2015 - 2024, tr7zw

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE.

## SignGUI 2.5.4 (MIT)

Used for the sign-based amount input. Maven artifact `de.rapha149.signgui:signgui:2.5.4`;
the license is declared as "MIT License" in the artifact POM and matches the upstream
repository ([rapha149/SignGUI](https://github.com/rapha149/SignGUI)). Shaded into the plugin
JAR and relocated to `net.zaminmc.zaminshop.libs.signgui`.

MIT License

Copyright (c) 2024 Rapha149

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

## FoliaLib 0.5.1 (MIT)

Used for scheduler abstraction on Folia, Paper and Spigot. Maven artifact
`com.tcoded:FoliaLib:0.5.1`; the published artifact POM carries no license section, so the
license was verified from the upstream repository
([TechnicallyCoded/FoliaLib](https://github.com/TechnicallyCoded/FoliaLib)), whose release
`0.5.1` matches the artifact coordinates. Shaded into the plugin JAR and relocated to
`net.zaminmc.zaminshop.libs.folialib`.

Copyright 2023 TechnicallyCoded

Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

## bStats 3.0.0 (MIT)

Optional anonymized usage metrics (`bstats-bukkit` and `bstats-base`). Maven artifacts
`org.bstats:bstats-bukkit:3.0.0` and `org.bstats:bstats-base:3.0.0`; the license is declared
as "MIT License" in both artifact POMs and matches the upstream repository
([BtoBastian/bStats](https://github.com/BtoBastian/bStats)). Shaded into the plugin JAR and
relocated to `net.zaminmc.zaminshop.libs.metrics`. Metrics collection is opt-out and can be
disabled globally in the bStats `config.yml` of the server.

MIT License

Copyright (c) 2022 Bastian Oppermann

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

## Compile-time dependency that is not redistributed

- **Gson 2.14.0** (`com.google.code.gson:gson`) — Apache-2.0, as declared in the artifact
  POM (`https://www.apache.org/licenses/LICENSE-2.0.txt`). Gson is used at compile time
  (webhook payloads, data storage, item display helpers) but is deliberately not part of the
  Shade `artifactSet`, so it is **not bundled** in the distributed JAR; it is resolved from
  the server's own libraries at runtime. ZaminShop does not redistribute it and therefore
  does not carry its license in the JAR.

## Provided-scope dependencies (compiled against, not bundled)

The following are present on the compile classpath with `provided` scope only and are not
contained in the distributed JAR: Spigot/Paper API, BungeeCord chat, VaultAPI, LuckPerms API,
PlaceholderAPI, HeadDatabase API, BreweryX, Slimefun4, commons-lang3 (3.18.0, Apache-2.0,
which supersedes the retired commons-lang 2.6 and contains the fix for
GHSA-j288-q9x7-2f5v), fastutil, and the API artifacts of the other optional integrations
listed in `plugin.yml` (`softdepend`). Server installations obtain these plugins
independently; ZaminShop makes no redistribution of them. Modern Spigot/Paper servers
provide `org.apache.commons.lang3` at runtime; Oraxen and Nexo are soft-depend runtime integrations resolved
reflectively through the installed plugin's class loader; they are not compile-time
dependencies because their API jars carry Java-21 class files that the JDK 8/17 javac CI
legs cannot read.

## Test-scope dependencies

JUnit Jupiter, Mockito, and sqlite-jdbc are used only by the test suite and are never
shaded into the plugin JAR.
