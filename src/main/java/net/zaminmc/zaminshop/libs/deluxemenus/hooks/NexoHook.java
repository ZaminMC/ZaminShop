package net.zaminmc.zaminshop.libs.deluxemenus.hooks;

import net.zaminmc.zaminshop.platform.reflect.MethodAccessor;
import org.bukkit.inventory.ItemStack;

/**
 * Nexo item hook, rebuilt without a compile dependency (the compile-time hook imported
 * {@code com.nexomc.nexo.api.NexoItems}, but the Nexo API jar carries Java-21 class files
 * that the JDK 8/17 javac legs of the CI matrix cannot read). It follows the same
 * provider-classloader reflection contract as the other reflective hooks, with IDENTICAL
 * runtime behavior to the compile-time original.
 * <p>
 * Entry points (structural contract, resolved against the Nexo plugin class loader):
 * <ul>
 *   <li>{@code com.nexomc.nexo.api.NexoItems#itemFromId(String)} — static (the Kotlin object
 *       exposes a JvmStatic bridge); resolves the configured id into the provider's builder,
 *       or {@code null} for an unknown id.</li>
 *   <li>{@code com.nexomc.nexo.items.ItemBuilder#build()} — instance; the ItemStack behind
 *       the builder.</li>
 *   <li>{@code NexoItems#idFromItem(ItemStack)} — static; reverse lookup for matching.</li>
 * </ul>
 * Semantics mirror the compile-time hook: a per-id item cache, the stone fallback for unknown
 * ids and empty arguments, and an {@code equalsIgnoreCase} id match.
 */
public class NexoHook extends ReflectiveItemHook {

    static final String NEXO_ITEMS_CLASS = "com.nexomc.nexo.api.NexoItems";
    static final String ITEM_BUILDER_CLASS = "com.nexomc.nexo.items.ItemBuilder";

    public NexoHook(final @org.jetbrains.annotations.NotNull DebugSink debugSink) {
        super("Nexo", "nexo-", debugSink);
    }

    @Override
    protected void resolveEntryPoints(final Binding binding) {
        final Class<?> nexoItems = binding.entryClass(NEXO_ITEMS_CLASS);
        final Class<?> itemBuilder = binding.entryClass(ITEM_BUILDER_CLASS);
        if (nexoItems == null || itemBuilder == null) {
            return;
        }

        binding.probeStatic(nexoItems, "itemFromId", "itemFromId", String.class);
        binding.probeStatic(nexoItems, "idFromItem", "idFromItem", ItemStack.class);
        binding.probeInstance(itemBuilder, "build", "build");

        binding.setUsable(binding.accessor("itemFromId") != null
            && binding.accessor("idFromItem") != null
            && binding.accessor("build") != null);
    }

    @Override
    protected ItemStack loadItem(final Binding binding, final String id) {
        if (!binding.isUsable()) {
            return null;
        }

        final Object builder = binding.accessor("itemFromId").invoke(null, id);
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

        final Object id = binding.accessor("idFromItem").invoke(null, item);
        return id instanceof String ? (String) id : null;
    }
}
