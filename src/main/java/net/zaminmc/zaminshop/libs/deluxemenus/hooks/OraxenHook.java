package net.zaminmc.zaminshop.libs.deluxemenus.hooks;

import net.zaminmc.zaminshop.platform.reflect.MethodAccessor;
import org.bukkit.inventory.ItemStack;

/**
 * Oraxen item hook, rebuilt without a compile dependency (the compile-time hook imported
 * {@code io.th0rgal.oraxen.api.OraxenItems}, but the Oraxen API jar carries Java-21 class
 * files that the JDK 8/17 javac legs of the CI matrix cannot read). It follows the same
 * provider-classloader reflection contract as the other reflective hooks, with IDENTICAL
 * runtime behavior to the compile-time original.
 * <p>
 * Entry points (structural contract, resolved against the Oraxen plugin class loader):
 * <ul>
 *   <li>{@code io.th0rgal.oraxen.api.OraxenItems#getItemById(String)} — static; resolves the
 *       configured id into the provider's builder, or {@code null} for an unknown id.</li>
 *   <li>{@code io.th0rgal.oraxen.items.ItemBuilder#build()} — instance; the ItemStack behind
 *       the builder.</li>
 *   <li>{@code OraxenItems#getIdByItem(ItemStack)} — static; reverse lookup for matching.</li>
 * </ul>
 * Semantics mirror the compile-time hook: a per-id item cache, the stone fallback for unknown
 * ids and empty arguments, and an {@code equalsIgnoreCase} id match.
 */
public class OraxenHook extends ReflectiveItemHook {

    static final String ORAXEN_ITEMS_CLASS = "io.th0rgal.oraxen.api.OraxenItems";
    static final String ITEM_BUILDER_CLASS = "io.th0rgal.oraxen.items.ItemBuilder";

    public OraxenHook(final @org.jetbrains.annotations.NotNull DebugSink debugSink) {
        super("Oraxen", "oraxen-", debugSink);
    }

    @Override
    protected void resolveEntryPoints(final Binding binding) {
        final Class<?> oraxenItems = binding.entryClass(ORAXEN_ITEMS_CLASS);
        final Class<?> itemBuilder = binding.entryClass(ITEM_BUILDER_CLASS);
        if (oraxenItems == null || itemBuilder == null) {
            return;
        }

        binding.probeStatic(oraxenItems, "getItemById", "getItemById", String.class);
        binding.probeStatic(oraxenItems, "getIdByItem", "getIdByItem", ItemStack.class);
        binding.probeInstance(itemBuilder, "build", "build");

        binding.setUsable(binding.accessor("getItemById") != null
            && binding.accessor("getIdByItem") != null
            && binding.accessor("build") != null);
    }

    @Override
    protected ItemStack loadItem(final Binding binding, final String id) {
        if (!binding.isUsable()) {
            return null;
        }

        final Object builder = binding.accessor("getItemById").invoke(null, id);
        if (builder == null) {
            return null;
        }
        final Object item = binding.accessor("build").invoke(builder);
        return item instanceof ItemStack ? (ItemStack) item : null;
    }

    @Override
    protected String resolveId(final Binding binding, final ItemStack item) {
        if (!binding.isUsable()) {
            return null;
        }

        final Object id = binding.accessor("getIdByItem").invoke(null, item);
        return id instanceof String ? (String) id : null;
    }
}
