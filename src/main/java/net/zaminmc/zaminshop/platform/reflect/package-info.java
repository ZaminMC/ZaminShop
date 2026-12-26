/**
 * Structural reflection subsystem for ZaminShop, inspired by the engineering ideas of
 * ProtocolLib (structural matching over names, explicit resolution outcomes, typed accessors,
 * runtime class-layout discovery, class-loader-safe caching) but written independently.
 *
 * <h2>Design principles</h2>
 * <ul>
 *   <li><b>Structure over names.</b> Server internals are matched by member shape
 *       ({@link net.zaminmc.zaminshop.platform.reflect.FieldMatcher},
 *       {@link net.zaminmc.zaminshop.platform.reflect.MethodMatcher},
 *       {@link net.zaminmc.zaminshop.platform.reflect.ClassMatcher}); names are hard constraints
 *       only when known, and preferences otherwise. One matching member never validates a class.</li>
 *   <li><b>Explicit outcomes, never silent fallback.</b> Every lookup returns
 *       {@link net.zaminmc.zaminshop.platform.reflect.ResolutionResult}; ambiguity, access denial
 *       and linkage failures are reported with diagnostics and candidate lists, and ambiguity
 *       never resolves to a first-match winner.</li>
 *   <li><b>Resolve once, access many.</b> Typed accessors
 *       ({@link net.zaminmc.zaminshop.platform.reflect.FieldAccessor},
 *       {@link net.zaminmc.zaminshop.platform.reflect.MethodAccessor},
 *       {@link net.zaminmc.zaminshop.platform.reflect.ConstructorAccessor}) are immutable,
 *       thread-safe and cached per member by
 *       {@link net.zaminmc.zaminshop.platform.reflect.ReflectionCache}; never resolve per player
 *       interaction.</li>
 *   <li><b>Class-loader hygiene.</b> The cache splits by ownership: trusted classes (plugin and
 *       server loader chain) are cached strongly, foreign classes (optional provider plugins) go
 *       into weak, per-loader segments that die with the provider. A static
 *       {@code ConcurrentHashMap} keyed by foreign classes is exactly the bug this avoids.</li>
 *   <li><b>Runtime layout discovery.</b>
 *       {@link net.zaminmc.zaminshop.platform.reflect.ClassResolver} derives CraftBukkit and NMS
 *       packages from live anchors, supporting both legacy versioned
 *       ({@code org.bukkit.craftbukkit.v1_20_R1}, {@code net.minecraft.server.v1_20_R1}) and
 *       modern unversioned layouts without per-version hardcoded tables.</li>
 *   <li><b>Independent capability probing.</b>
 *       {@link net.zaminmc.zaminshop.platform.reflect.PresenceProbe} checks classes, methods,
 *       enum constants and materials against the live runtime; versions are metadata, never truth.</li>
 * </ul>
 */
package net.zaminmc.zaminshop.platform.reflect;
