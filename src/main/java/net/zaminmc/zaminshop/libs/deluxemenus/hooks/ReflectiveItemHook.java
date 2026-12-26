package net.zaminmc.zaminshop.libs.deluxemenus.hooks;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.zaminmc.zaminshop.libs.deluxemenus.cache.SimpleCache;
import net.zaminmc.zaminshop.platform.reflect.AccessorFactory;
import net.zaminmc.zaminshop.platform.reflect.ClassLocator;
import net.zaminmc.zaminshop.platform.reflect.FieldMatcher;
import net.zaminmc.zaminshop.platform.reflect.MemberFinder;
import net.zaminmc.zaminshop.platform.reflect.MethodAccessor;
import net.zaminmc.zaminshop.platform.reflect.MethodMatcher;
import net.zaminmc.zaminshop.platform.reflect.ReflectionCache;
import net.zaminmc.zaminshop.platform.reflect.ScopedReflectionCache;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Base for item hooks that integrate an optional provider plugin WITHOUT any compile-time
 * dependency: the provider's API classes are located through the provider's registered plugin
 * class loader ({@code Bukkit.getPluginManager().getPlugin(...).getClass().getClassLoader()})
 * and every resolution is cached in the provider's own scoped segment of the shared
 * {@link ReflectionCache}.
 * <p>
 * Class-loader hygiene (the reason this base exists): provider classes are never cached
 * strongly by ZaminShop. The binding below holds the provider's {@link ScopedReflectionCache}
 * handle; when the provider is disabled or reloaded, the binding is dropped and its scoped
 * segment is released eagerly, so no provider class loader is pinned after disable. The
 * binding also self-heals on provider reload: it compares the provider's current class loader
 * with the one it was built against and rebuilds (after closing the old segment) when they
 * differ.
 * <p>
 * Semantics (matching upstream DeluxeMenus item hooks): {@link #getItem(String...)} always
 * returns an {@link ItemStack} — the resolved provider item or a stone fallback — and
 * {@link #itemMatchesIdentifiers(ItemStack, String...)} compares the provider id of an
 * ItemStack with the configured id, case-insensitively, returning {@code false} when the
 * provider cannot resolve the item. Successful lookups are cached per configured id
 * ({@link SimpleCache#clearCache()} clears them). Unexpected reflection failures degrade to
 * the same outcomes instead of throwing.
 * <p>
 * Hooks are resolved and invoked on the main thread only (menu building, click handling and
 * the {@code [zshop_*]} actions are all synchronous in ZaminShop), which mirrors the upstream
 * hooks that wrap provider calls with {@code Bukkit.getScheduler().callSyncMethod}.
 */
public abstract class ReflectiveItemHook implements ItemHook, SimpleCache {

    /** One-line debug output; wired to the engine debug logger by the registration code. */
    public interface DebugSink {
        void debug(String message);
    }

    private final String providerPluginName;
    private final String prefix;
    private final DebugSink debugSink;
    private final ConcurrentHashMap<String, ItemStack> itemCache = new ConcurrentHashMap<>();
    private volatile Binding binding;

    protected ReflectiveItemHook(final @org.jetbrains.annotations.NotNull String providerPluginName,
                                 final @org.jetbrains.annotations.NotNull String prefix,
                                 final @org.jetbrains.annotations.Nullable DebugSink debugSink) {
        this.providerPluginName = providerPluginName;
        this.prefix = prefix;
        this.debugSink = debugSink;
    }

    @Override
    public ItemStack getItem(@org.jetbrains.annotations.NotNull final String... arguments) {
        if (arguments == null || arguments.length == 0) {
            return stone();
        }

        final String id = arguments[0];
        final ItemStack cached = this.itemCache.get(id);
        if (cached != null) {
            return cached.clone();
        }

        Binding binding = this.currentBinding();
        ItemStack item = null;
        if (binding != null) {
            try {
                item = this.loadItem(binding, id);
            } catch (RuntimeException | LinkageError failure) {
                // missing/changed provider API or broken invocation: upstream outcome is the stone fallback
                item = null;
            }
        }
        if (item != null) {
            this.itemCache.put(id, item.clone());
            return item.clone();
        }
        return stone();
    }

    @Override
    public boolean itemMatchesIdentifiers(@org.jetbrains.annotations.NotNull final ItemStack item,
                                          @org.jetbrains.annotations.NotNull final String... arguments) {
        if (item == null || arguments == null || arguments.length == 0) {
            return false;
        }

        Binding binding = this.currentBinding();
        if (binding == null) {
            return false;
        }

        try {
            String id = this.resolveId(binding, item);
            return id != null && id.equalsIgnoreCase(arguments[0]);
        } catch (RuntimeException | LinkageError failure) {
            return false;
        }
    }

    @Override
    public final String getPrefix() {
        return this.prefix;
    }

    @Override
    public void clearCache() {
        this.itemCache.clear();
    }

    /**
     * Drops the provider binding together with its scoped cache segment, and the item cache.
     * Called when the provider is disabled/reloaded and when the engine stops.
     */
    public final void release() {
        this.dropBinding();
        this.itemCache.clear();
    }

    // ------------------------------------------------------------------
    // Per-provider contract, implemented by every concrete hook
    // ------------------------------------------------------------------

    /**
     * Resolves the provider's entry points into the binding and marks the binding usable
     * ({@link Binding#setUsable(boolean)}) only when every required class and member could be
     * resolved. A binding that stays unusable short-circuits every later call without
     * re-probing, so a provider with an incompatible API never spams resolution failures.
     */
    protected abstract void resolveEntryPoints(Binding binding);

    /** Resolves the configured id into an ItemStack, or {@code null} when the id is unknown. */
    protected abstract ItemStack loadItem(Binding binding, String id);

    /** Resolves the provider id of an ItemStack, or {@code null} when it is not a provider item. */
    protected abstract String resolveId(Binding binding, ItemStack item);

    // ------------------------------------------------------------------
    // Binding plumbing
    // ------------------------------------------------------------------

    /** Overridable provider lookup; tests substitute a fixed fake provider. */
    protected Plugin providerPlugin() {
        try {
            return Bukkit.getPluginManager().getPlugin(this.providerPluginName);
        } catch (RuntimeException | LinkageError unavailable) {
            return null;
        }
    }

    private Binding currentBinding() {
        return this.currentBindingInternal();
    }

    /** Binding resolution for subclasses that need direct access (viewer-dependent builds). */
    protected Binding binding() {
        return this.currentBindingInternal();
    }

    private Binding currentBindingInternal() {
        Plugin plugin = this.providerPlugin();
        if (plugin == null || !plugin.isEnabled()) {
            this.dropBinding();
            return null;
        }

        ClassLoader providerLoader = plugin.getClass().getClassLoader();
        Binding current = this.binding;
        if (current != null && current.loader == providerLoader) {
            return current;
        }
        if (current != null) {
            // the provider was reloaded: its old loader must not stay pinned by this hook
            current.close();
        }

        Binding built = new Binding(providerLoader, ReflectionCache.shared());
        try {
            this.resolveEntryPoints(built);
        } catch (RuntimeException | LinkageError broken) {
            this.debug("Failed to resolve the " + this.providerPluginName + " item API: " + broken.getClass().getSimpleName());
            built.setUsable(false);
        }
        this.binding = built;
        if (!built.usable) {
            this.debug("The " + this.providerPluginName + " item API does not expose the expected entry points; "
                + this.prefix + " items resolve to the stone fallback.");
        }
        return built;
    }

    private void dropBinding() {
        Binding current = this.binding;
        this.binding = null;
        if (current != null) {
            current.close();
        }
    }

    private void debug(String message) {
        if (this.debugSink != null) {
            this.debugSink.debug(message);
        }
    }

    private static ItemStack stone() {
        return new ItemStack(Material.STONE, 1);
    }

    /**
     * One provider class loader's resolved entry points. Entry classes are located through the
     * provider's scoped segment (weakly held, dies with the loader); accessors are cached in
     * the same segment, keyed by a role name of the concrete hook.
     */
    protected final class Binding {
        public final ClassLoader loader;
        private final ScopedReflectionCache scoped;
        private final Map<String, Class<?>> entryClasses = new ConcurrentHashMap<>();
        private final Map<String, MethodAccessor> accessors = new ConcurrentHashMap<>();
        private final Map<String, Optional<Object>> singletons = new ConcurrentHashMap<>();
        private volatile boolean usable;

        private Binding(final ClassLoader loader, final ReflectionCache cache) {
            this.loader = loader;
            this.scoped = cache.scoped(loader);
        }

        public boolean isUsable() {
            return this.usable;
        }

        public void setUsable(final boolean usable) {
            this.usable = usable;
        }

        /** Locates a provider class by binary name through the provider's scoped segment. */
        public Class<?> entryClass(final String binaryName) {
            if (binaryName == null) {
                return null;
            }
            Class<?> cached = this.entryClasses.get(binaryName);
            if (cached != null) {
                return cached;
            }
            net.zaminmc.zaminshop.platform.reflect.ResolutionResult<Class<?>> result =
                this.scoped.locateClass(binaryName, ClassLocator.forClassLoader(this.loader));
            Class<?> located = result.isResolved() ? result.getValue() : null;
            if (located != null) {
                this.entryClasses.put(binaryName, located);
            }
            return located;
        }

        /**
         * Probes a static method structurally (any visibility) and caches its accessor under
         * the given role, or stores nothing when the member is absent.
         */
        public MethodAccessor probeStatic(final Class<?> owner, final String role,
                                          final String methodName, final Class<?>... parameterTypes) {
            MethodAccessor accessor = this.probeAccessor(owner, methodName, parameterTypes);
            if (accessor != null) {
                this.accessors.put(role, accessor);
            }
            return accessor;
        }

        /** Probes an instance method structurally and caches it under the given role. */
        public MethodAccessor probeInstance(final Class<?> owner, final String role,
                                            final String methodName, final Class<?>... parameterTypes) {
            return this.probeStatic(owner, role, methodName, parameterTypes);
        }

        /**
         * Reads a public static field once (provider singletons such as Kotlin objects).
         * The value is cached under the given role; {@code null} when the field is absent.
         */
        public Object probeStaticField(final Class<?> owner, final String role, final String fieldName) {
            return this.singletons.computeIfAbsent(role, key -> Optional.ofNullable(this.readStaticField(owner, fieldName))).orElse(null);
        }

        private Object readStaticField(final Class<?> owner, final String fieldName) {
            try {
                net.zaminmc.zaminshop.platform.reflect.ResolutionResult<Field> field =
                    MemberFinder.findField(owner, FieldMatcher.newBuilder()
                        .requireName(fieldName)
                        .requireStatic()
                        .requireVisibilityAtLeast(net.zaminmc.zaminshop.platform.reflect.Visibility.PUBLIC)
                        .build(), net.zaminmc.zaminshop.platform.reflect.AccessPolicy.PUBLIC_ONLY);
                if (field.isResolved()) {
                    return this.scoped.fieldAccessor(field.getValue(), AccessorFactory.defaultFactory())
                        .getValue()
                        .get(null);
                }
            } catch (RuntimeException | LinkageError unavailable) {
                // singleton unavailable: recorded as absent and never re-probed
            }
            return null;
        }

        /** The accessor cached under a role, or {@code null}. */
        public MethodAccessor accessor(final String role) {
            return this.accessors.get(role);
        }

        /** The singleton cached under a role, or {@code null}. */
        public Object singleton(final String role) {
            Optional<Object> cached = this.singletons.get(role);
            return cached == null ? null : cached.orElse(null);
        }

        /** Stores a resolved value (for example the live type registry) under a role. */
        public void putSingleton(final String role, final Object value) {
            this.singletons.put(role, Optional.ofNullable(value));
        }

        /** True when an accessor was cached under the role (distinguishes absent from null-returning). */
        public boolean hasAccessor(final String role) {
            return this.accessors.containsKey(role);
        }

        /** Releases the provider's scoped cache segment; called on binding replacement/release. */
        private void close() {
            try {
                this.scoped.close();
            } catch (RuntimeException ignored) {
                // cache already gone (provider loader collected): nothing to release
            }
        }

        private MethodAccessor probeAccessor(final Class<?> owner, final String methodName, final Class<?>... parameterTypes) {
            if (owner == null) {
                return null;
            }
            Method resolved = this.findStructurally(owner, methodName, parameterTypes);
            if (resolved == null) {
                // fallback: plain public lookup, in case the structural walk reports a miss
                try {
                    resolved = owner.getMethod(methodName, parameterTypes);
                } catch (NoSuchMethodException | LinkageError absent) {
                    return null;
                }
            }
            net.zaminmc.zaminshop.platform.reflect.ResolutionResult<MethodAccessor> accessor =
                this.scoped.methodAccessor(resolved, AccessorFactory.defaultFactory());
            return accessor.isResolved() ? accessor.getValue() : null;
        }

        private Method findStructurally(final Class<?> owner, final String methodName, final Class<?>... parameterTypes) {
            try {
                MethodMatcher.Builder contract = MethodMatcher.newBuilder()
                    .requireName(methodName)
                    .parameterExactArray(parameterTypes);
                net.zaminmc.zaminshop.platform.reflect.ResolutionResult<Method> method =
                    MemberFinder.findMethod(owner, contract.build(), net.zaminmc.zaminshop.platform.reflect.AccessPolicy.FORCE_ACCESS);
                return method.isResolved() ? method.getValue() : null;
            } catch (RuntimeException | LinkageError walkFailed) {
                return null;
            }
        }
    }
}
