package net.zaminmc.zaminshop.libs.deluxemenus.hooks;

import java.util.Map;
import net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.DebugLevel;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

/**
 * Registers the reflection-based provider item hooks that were deleted during the DeluxeMenus
 * embedding because their compile dependencies are not part of ZaminShop's build. They are
 * re-added WITHOUT compile-time dependencies: every hook resolves the provider's API classes
 * through the provider's registered plugin class loader and the scoped reflection cache
 * (see {@link ReflectiveItemHook}).
 * <p>
 * Registration follows the upstream {@code setUpItemHooks} pattern exactly: a hook is
 * registered only when its provider plugin is enabled at engine start. Hooks for providers
 * that enable later are (re-)registered by {@link DeluxeMenusEngine#refreshItemHooks()},
 * which the host calls from its late-load hook refresh. When a provider is present but its
 * API does not match the expected structural contract, the hook stays registered and
 * degrades to the upstream failure semantics (stone fallback / no match) instead of
 * crashing menu resolution.
 * <p>
 * Hook identifiers match upstream ({@code itemsadder}, {@code mmoitems}, {@code craftengine},
 * {@code ecoitems}, {@code executableitems}, {@code nexo}, {@code oraxen}); {@code mythicmobs}
 * is new (no upstream hook existed) and follows the same contract. {@code nexo} and
 * {@code oraxen} used to be compile-time hooks, but their API jars carry Java-21 class files
 * that the JDK 8/17 javac CI legs cannot read, so they join the reflective pattern here.
 */
public final class ReflectiveItemHooks {

    private ReflectiveItemHooks() {
    }

    public static void registerAll(final @NotNull DeluxeMenusEngine engine, final @NotNull Map<String, ItemHook> itemHooks) {
        register(engine, itemHooks, "CraftEngine", "craftengine", () -> new CraftEngineHook(engine::debugHookMessage));
        register(engine, itemHooks, "ItemsAdder", "itemsadder", () -> new ItemsAdderHook(engine::debugHookMessage));
        register(engine, itemHooks, "EcoItems", "ecoitems", () -> new EcoItemsHook(engine::debugHookMessage));
        register(engine, itemHooks, "MMOItems", "mmoitems", () -> new MMOItemsHook(engine::debugHookMessage));
        register(engine, itemHooks, "MythicMobs", "mythicmobs", () -> new MythicMobsHook(engine::debugHookMessage));
        register(engine, itemHooks, "ExecutableItems", "executableitems", () -> new ExecutableItemsHook(engine::debugHookMessage));
        register(engine, itemHooks, "Nexo", "nexo", () -> new NexoHook(engine::debugHookMessage));
        register(engine, itemHooks, "Oraxen", "oraxen", () -> new OraxenHook(engine::debugHookMessage));
    }

    private static void register(final DeluxeMenusEngine engine, final Map<String, ItemHook> itemHooks,
                                 final String providerName, final String hookId, final ItemHookFactory factory) {
        try {
            final Plugin provider = engine.getServer().getPluginManager().getPlugin(providerName);
            if (provider == null || !provider.isEnabled()) {
                return;
            }

            itemHooks.put(hookId, factory.create());
            engine.debugHookMessage("Hooked into " + providerName + " (" + hookId + "- items resolve through the provider class loader).");
        } catch (Throwable throwable) {
            // a broken provider must never break engine startup
            engine.debugHookMessage("Failed to register the " + providerName + " item hook: " + throwable.getClass().getSimpleName());
        }
    }

    private interface ItemHookFactory {
        ItemHook create();
    }
}
