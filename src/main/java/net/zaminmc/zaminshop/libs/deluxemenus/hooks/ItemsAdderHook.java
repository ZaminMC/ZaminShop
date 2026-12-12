package net.zaminmc.zaminshop.libs.deluxemenus.hooks;

import net.zaminmc.zaminshop.platform.reflect.MethodAccessor;
import org.bukkit.inventory.ItemStack;

/**
 * ItemsAdder item hook, rebuilt without a compile dependency (the upstream hook imported
 * {@code dev.lone.itemsadder.api.CustomStack}, which is not on ZaminShop's classpath).
 * <p>
 * Entry points (structural contract, resolved against the ItemsAdder plugin class loader):
 * <ul>
 *   <li>{@code dev.lone.itemsadder.api.CustomStack#getInstance(String)} — static, the only
 *       entry class; required.</li>
 *   <li>{@code CustomStack#getItemStack()} — instance; the item behind a custom stack.</li>
 *   <li>{@code CustomStack#byItemStack(ItemStack)} — static; reverse lookup for matching.</li>
 *   <li>{@code CustomStack#getId()} — instance; the namespaced id used as the hook identifier.</li>
 * </ul>
 * Semantics mirror the upstream {@code ItemsAdderHook}: a per-id item cache, the stone
 * fallback for unknown ids and empty arguments, and an {@code equalsIgnoreCase} id match.
 */
public class ItemsAdderHook extends ReflectiveItemHook {

    static final String CUSTOM_STACK_CLASS = "dev.lone.itemsadder.api.CustomStack";

    public ItemsAdderHook(final @org.jetbrains.annotations.NotNull DebugSink debugSink) {
        super("ItemsAdder", "itemsadder-", debugSink);
    }

    @Override
    protected void resolveEntryPoints(final Binding binding) {
        final Class<?> customStack = binding.entryClass(CUSTOM_STACK_CLASS);
        if (customStack == null) {
            return;
        }

        binding.probeStatic(customStack, "getInstance", "getInstance", String.class);
        binding.probeInstance(customStack, "getItemStack", "getItemStack");
        binding.probeStatic(customStack, "byItemStack", "byItemStack", ItemStack.class);
        binding.probeInstance(customStack, "getId", "getId");

        binding.setUsable(binding.accessor("getInstance") != null
            && binding.accessor("getItemStack") != null
            && binding.accessor("byItemStack") != null
            && binding.accessor("getId") != null);
    }

    @Override
    protected ItemStack loadItem(final Binding binding, final String id) {
        if (!binding.isUsable()) {
            return null;
        }

        final Object customStack = binding.accessor("getInstance").invoke(null, id);
        if (customStack == null) {
            return null;
        }
        final Object item = binding.accessor("getItemStack").invoke(customStack);
        return item instanceof ItemStack ? (ItemStack) item : null;
    }

    @Override
    protected String resolveId(final Binding binding, final ItemStack item) {
        if (!binding.isUsable()) {
            return null;
        }

        final Object customStack = binding.accessor("byItemStack").invoke(null, item);
        if (customStack == null) {
            return null;
        }
        final Object id = binding.accessor("getId").invoke(customStack);
        return id instanceof String ? (String) id : null;
    }
}
