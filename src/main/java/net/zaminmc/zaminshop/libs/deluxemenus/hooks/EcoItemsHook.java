package net.zaminmc.zaminshop.libs.deluxemenus.hooks;

import net.zaminmc.zaminshop.platform.reflect.MethodAccessor;
import org.bukkit.inventory.ItemStack;

/**
 * EcoItems item hook, rebuilt without a compile dependency. Upstream's {@code EcoItemsHook}
 * was already reflection-based (raw {@code Class.forName} + {@code getMethod} fields); this
 * implementation keeps the exact same structural contract but routes every resolution
 * through the provider's scoped reflection cache instead of leaking {@code Method} objects.
 * <p>
 * Entry points (structural contract, resolved against the EcoItems plugin class loader):
 * <ul>
 *   <li>{@code com.willfp.ecoitems.items.EcoItems} — Kotlin object; its public static
 *       {@code INSTANCE} field is read once per binding.</li>
 *   <li>{@code EcoItems#getByID(String)} — instance; resolves the configured id.</li>
 *   <li>{@code com.willfp.ecoitems.items.EcoItem#getItemStack()} /
 *       {@code EcoItem#getID()} — the item behind an EcoItem and its id.</li>
 *   <li>{@code com.willfp.ecoitems.items.EcoItemFinder} (Kotlin object {@code INSTANCE}) with
 *       {@code find(ItemStack)} — returns the list of EcoItems matching a stack (reverse
 *       lookup for matching).</li>
 * </ul>
 * Semantics mirror the upstream hook: stone fallback for unknown ids, per-id caching, and a
 * case-insensitive scan of the found EcoItems for {@code itemMatchesIdentifiers}.
 */
public class EcoItemsHook extends ReflectiveItemHook {

    static final String ECO_ITEMS_CLASS = "com.willfp.ecoitems.items.EcoItems";
    static final String ECO_ITEM_CLASS = "com.willfp.ecoitems.items.EcoItem";
    static final String ECO_ITEM_FINDER_CLASS = "com.willfp.ecoitems.items.EcoItemFinder";

    public EcoItemsHook(final @org.jetbrains.annotations.NotNull DebugSink debugSink) {
        super("EcoItems", "ecoitems-", debugSink);
    }

    @Override
    protected void resolveEntryPoints(final Binding binding) {
        final Class<?> ecoItems = binding.entryClass(ECO_ITEMS_CLASS);
        final Class<?> ecoItem = binding.entryClass(ECO_ITEM_CLASS);
        final Class<?> ecoItemFinder = binding.entryClass(ECO_ITEM_FINDER_CLASS);
        if (ecoItems == null || ecoItem == null || ecoItemFinder == null) {
            return;
        }

        binding.probeStaticField(ecoItems, "ecoItems", "INSTANCE");
        binding.probeStaticField(ecoItemFinder, "ecoItemFinder", "INSTANCE");
        binding.probeInstance(ecoItems, "getByID", "getByID", String.class);
        binding.probeInstance(ecoItem, "getItemStack", "getItemStack");
        binding.probeInstance(ecoItem, "getID", "getID");
        binding.probeInstance(ecoItemFinder, "find", "find", ItemStack.class);

        binding.setUsable(binding.singleton("ecoItems") != null
            && binding.singleton("ecoItemFinder") != null
            && binding.accessor("getByID") != null
            && binding.accessor("getItemStack") != null
            && binding.accessor("getID") != null
            && binding.accessor("find") != null);
    }

    @Override
    protected ItemStack loadItem(final Binding binding, final String id) {
        if (!binding.isUsable()) {
            return null;
        }

        final Object ecoItems = binding.singleton("ecoItems");
        final Object ecoItem = binding.accessor("getByID").invoke(ecoItems, id);
        if (ecoItem == null) {
            return null;
        }
        final Object item = binding.accessor("getItemStack").invoke(ecoItem);
        return item instanceof ItemStack ? (ItemStack) item : null;
    }

    @Override
    protected String resolveId(final Binding binding, final ItemStack item) {
        if (!binding.isUsable()) {
            return null;
        }

        final Object finder = binding.singleton("ecoItemFinder");
        final Object found = binding.accessor("find").invoke(finder, item);
        if (!(found instanceof Iterable)) {
            return null;
        }

        for (Object ecoItem : (Iterable<?>) found) {
            if (ecoItem == null) {
                continue;
            }
            final Object id = binding.accessor("getID").invoke(ecoItem);
            if (id instanceof String) {
                return (String) id;
            }
        }
        return null;
    }
}
