package net.zaminmc.zaminshop.libs.deluxemenus.hooks;

import org.bukkit.entity.Player;
import net.zaminmc.zaminshop.platform.reflect.MethodAccessor;
import org.bukkit.inventory.ItemStack;

/**
 * CraftEngine item hook, rebuilt without a compile dependency (the upstream hook imported
 * {@code net.momirealms.craftengine.bukkit.api.CraftEngineItems} and
 * {@code net.momirealms.craftengine.bukkit.item.BukkitItemDefinition}).
 * <p>
 * Entry points (structural contract, resolved against the CraftEngine plugin class loader).
 * CraftEngine changed its {@code byId} parameter between releases, so this hook keeps a
 * tiny documented alias ladder and uses whichever shape the runtime exposes:
 * <ul>
 *   <li>{@code net.momirealms.craftengine.bukkit.api.CraftEngineItems} — required entry
 *       class with the static lookups {@code byItemStack(ItemStack)} and
 *       {@code getCustomItemId(ItemStack)} (the latter is the reverse-id call ZaminShop's
 *       own provider layer uses).</li>
 *   <li>Ladder A (upstream): static {@code byId(String)} → definition, then
 *       {@code definition.buildBukkitItem()} (or {@code buildBukkitItem(Player)} when a
 *       viewer is available).</li>
 *   <li>Ladder B (CraftEngine builds with typed keys): static
 *       {@code net.momirealms.craftengine.core.util.Key#of(String, String)} plus static
 *       {@code byId(Key)} → definition, then {@code definition.buildItemStack()}.</li>
 * </ul>
 * Both ladders produce the same result semantics (an ItemStack or the stone fallback); the
 * argument is {@code namespace:id} and is split only for the Key-based ladder.
 */
public class CraftEngineHook extends ReflectiveItemHook {

    static final String ITEMS_CLASS = "net.momirealms.craftengine.bukkit.api.CraftEngineItems";
    static final String KEY_CLASS = "net.momirealms.craftengine.core.util.Key";

    public CraftEngineHook(final @org.jetbrains.annotations.NotNull DebugSink debugSink) {
        super("CraftEngine", "craftengine-", debugSink);
    }

    @Override
    protected void resolveEntryPoints(final Binding binding) {
        final Class<?> items = binding.entryClass(ITEMS_CLASS);
        if (items == null) {
            return;
        }

        binding.probeStatic(items, "byItemStack", "byItemStack", ItemStack.class);
        binding.probeStatic(items, "getCustomItemId", "getCustomItemId", ItemStack.class);
        binding.probeStatic(items, "byIdString", "byId", String.class);
        binding.probeStatic(items, "byIdKey", "byId", binding.entryClass(KEY_CLASS));

        binding.setUsable(binding.accessor("byItemStack") != null || binding.accessor("getCustomItemId") != null);
    }

    @Override
    public ItemStack getItem(final @org.jetbrains.annotations.NotNull Player holder,
                             final @org.jetbrains.annotations.NotNull String... arguments) {
        // Upstream resolves viewer-dependent items without touching the cache; the holder
        // overload is only honored when the definition exposes a Player-aware build method.
        if (arguments != null && arguments.length > 0 && this.holderBuildAvailable()) {
            Binding binding = this.binding();
            if (binding != null && binding.isUsable()) {
                try {
                    ItemStack item = this.buildFromDefinition(binding, arguments[0], holder);
                    if (item != null) {
                        return item;
                    }
                } catch (RuntimeException | LinkageError failure) {
                    // fall through to the cached, holder-independent path
                }
            }
        }
        return super.getItem(arguments);
    }

    @Override
    protected ItemStack loadItem(final Binding binding, final String id) {
        if (!binding.isUsable()) {
            return null;
        }
        return this.buildFromDefinition(binding, id, null);
    }

    private ItemStack buildFromDefinition(final Binding binding, final String id, final Player holder) {
        final Object definition = this.definitionFor(binding, id);
        if (definition == null) {
            return null;
        }

        ItemStack built = this.buildVia(binding, definition, holder);
        if (built == null) {
            built = this.buildVia(binding, definition, null);
        }
        return built;
    }

    private Object definitionFor(final Binding binding, final String id) {
        MethodAccessor byIdKey = binding.accessor("byIdKey");
        if (byIdKey != null) {
            final Class<?> keyClass = binding.entryClass(KEY_CLASS);
            if (keyClass != null) {
                MethodAccessor keyOf = binding.accessor("keyOf");
                if (keyOf == null) {
                    keyOf = binding.probeStatic(keyClass, "keyOf", "of", String.class, String.class);
                }
                if (keyOf != null && id.contains(":")) {
                    final String[] parts = id.split(":", 2);
                    return byIdKey.invoke(null, keyOf.invoke(null, parts[0], parts[1]));
                }
            }
        }

        MethodAccessor byIdString = binding.accessor("byIdString");
        return byIdString == null ? null : byIdString.invoke(null, id);
    }

    private ItemStack buildVia(final Binding binding, final Object definition, final Player holder) {
        final Class<?> definitionClass = definition.getClass();
        MethodAccessor build;
        if (holder != null) {
            build = binding.accessor("buildItemHolder");
            if (build == null) {
                build = binding.probeStatic(definitionClass, "buildItemHolder", "buildBukkitItem", Player.class);
            }
            if (build != null) {
                final Object item = build.invoke(definition, holder);
                if (item instanceof ItemStack) {
                    return (ItemStack) item;
                }
            }
            return null;
        }

        build = binding.accessor("buildItem");
        if (build == null) {
            build = binding.probeStatic(definitionClass, "buildItem", "buildBukkitItem");
        }
        if (build != null) {
            final Object item = build.invoke(definition);
            if (item instanceof ItemStack) {
                return (ItemStack) item;
            }
        }

        build = binding.accessor("buildItemStack");
        if (build == null) {
            build = binding.probeStatic(definitionClass, "buildItemStack", "buildItemStack");
        }
        if (build != null) {
            final Object item = build.invoke(definition);
            if (item instanceof ItemStack) {
                return (ItemStack) item;
            }
        }
        return null;
    }

    private boolean holderBuildAvailable() {
        Binding binding = this.binding();
        return binding != null && binding.isUsable();
    }

    @Override
    protected String resolveId(final Binding binding, final ItemStack item) {
        if (!binding.isUsable()) {
            return null;
        }

        final MethodAccessor getCustomItemId = binding.accessor("getCustomItemId");
        if (getCustomItemId != null) {
            final Object id = getCustomItemId.invoke(null, item);
            if (id instanceof String) {
                return (String) id;
            }
        }

        final MethodAccessor byItemStack = binding.accessor("byItemStack");
        if (byItemStack == null) {
            return null;
        }
        final Object definition = byItemStack.invoke(null, item);
        if (definition == null) {
            return null;
        }

        // upstream: definition.id().asString()
        final Object key = this.invokeNoArgs(binding, definition, "id");
        if (key != null) {
            final Object asString = this.invokeNoArgs(binding, key, "asString");
            if (asString instanceof String) {
                return (String) asString;
            }
        }
        return null;
    }

    private Object invokeNoArgs(final Binding binding, final Object target, final String role) {
        MethodAccessor accessor = binding.accessor(role);
        if (accessor == null) {
            accessor = binding.probeStatic(target.getClass(), role, role);
        }
        return accessor == null ? null : accessor.invoke(target);
    }
}
