package net.zaminmc.zaminshop.libs.deluxemenus.hooks;

import net.zaminmc.zaminshop.platform.reflect.MethodAccessor;
import org.bukkit.inventory.ItemStack;

/**
 * MMOItems item hook, rebuilt without a compile dependency (the upstream hook imported
 * {@code net.Indyuce.mmoitems.MMOItems} / {@code net.Indyuce.mmoitems.api.Type}).
 * <p>
 * Entry points (structural contract, resolved against the MMOItems plugin class loader):
 * <ul>
 *   <li>{@code net.Indyuce.mmoitems.MMOItems} — required entry class.</li>
 *   <li>{@code MMOItems#plugin} — public static field holding the plugin instance.</li>
 *   <li>{@code MMOItems#getTypes()} then {@code get(String)} (fallback {@code get(Object)},
 *       MMOItems versions differ) on the returned registry — resolves the configured item
 *       type. The registry and its lookup are resolved eagerly at bind time, so a registry
 *       without a usable lookup degrades to the stone fallback with one debug line instead
 *       of failing per item.</li>
 *   <li>{@code getItem(Type, String)} — instance method on the plugin object; the
 *       {@code Type} parameter type is taken from the resolved type instance's runtime
 *       class, probed on first use and cached per binding.</li>
 *   <li>{@code MMOItems#getTypeName(ItemStack)} / {@code MMOItems#getID(ItemStack)} — static
 *       reverse lookups used for matching (same calls the upstream hook makes).</li>
 * </ul>
 * Semantics mirror the upstream {@code MMOItemsHook}: arguments are {@code type:id}, unknown
 * types/ids fall back to stone, and matching compares type and id case-insensitively.
 * Unlike upstream, no {@code callSyncMethod} wrapper is needed: ZaminShop resolves hook
 * items only on the main thread (menu building and click handling).
 */
public class MMOItemsHook extends ReflectiveItemHook {

    static final String MMOITEMS_CLASS = "net.Indyuce.mmoitems.MMOItems";

    private static final String ROLE_PLUGIN = "plugin";
    private static final String ROLE_TYPES = "types";
    private static final String ROLE_GET_TYPE = "getType";
    private static final String ROLE_GET_ITEM = "getItem";
    private static final String ROLE_GET_TYPES = "getTypes";
    private static final String ROLE_TYPE_NAME = "getTypeName";
    private static final String ROLE_GET_ID = "getID";

    public MMOItemsHook(final @org.jetbrains.annotations.NotNull DebugSink debugSink) {
        super("MMOItems", "mmoitems-", debugSink);
    }

    @Override
    protected void resolveEntryPoints(final Binding binding) {
        final Class<?> mmoItems = binding.entryClass(MMOITEMS_CLASS);
        if (mmoItems == null) {
            return;
        }

        binding.probeStaticField(mmoItems, ROLE_PLUGIN, "plugin");
        binding.probeStatic(mmoItems, ROLE_GET_TYPES, "getTypes");
        binding.probeStatic(mmoItems, ROLE_TYPE_NAME, "getTypeName", ItemStack.class);
        binding.probeStatic(mmoItems, ROLE_GET_ID, "getID", ItemStack.class);

        final Object plugin = binding.singleton(ROLE_PLUGIN);
        if (plugin == null || binding.accessor(ROLE_GET_TYPES) == null) {
            return;
        }

        final Object types;
        try {
            types = binding.accessor(ROLE_GET_TYPES).invoke(plugin);
        } catch (RuntimeException | LinkageError broken) {
            return;
        }
        if (types == null) {
            return;
        }
        binding.putSingleton(ROLE_TYPES, types);

        MethodAccessor getType = binding.probeStatic(types.getClass(), ROLE_GET_TYPE, "get", String.class);
        if (getType == null) {
            getType = binding.probeStatic(types.getClass(), ROLE_GET_TYPE, "get", Object.class);
        }
        binding.setUsable(getType != null
            && binding.accessor(ROLE_TYPE_NAME) != null
            && binding.accessor(ROLE_GET_ID) != null);
    }

    @Override
    protected ItemStack loadItem(final Binding binding, final String id) {
        if (!binding.isUsable()) {
            return null;
        }

        final String[] split = id.split(":", 2);
        if (split.length != 2) {
            return null;
        }

        final Object type = binding.accessor(ROLE_GET_TYPE).invoke(binding.singleton(ROLE_TYPES), split[0]);
        if (type == null) {
            return null;
        }

        final Object plugin = binding.singleton(ROLE_PLUGIN);
        MethodAccessor getItem = binding.accessor(ROLE_GET_ITEM);
        if (getItem == null) {
            // the Type parameter class only becomes known once a type instance exists
            getItem = binding.probeStatic(plugin.getClass(), ROLE_GET_ITEM, "getItem", type.getClass(), String.class);
        }
        if (getItem == null) {
            return null;
        }

        final Object item = getItem.invoke(plugin, type, split[1]);
        return item instanceof ItemStack ? (ItemStack) item : null;
    }

    @Override
    protected String resolveId(final Binding binding, final ItemStack item) {
        if (!binding.isUsable()) {
            return null;
        }

        final Object typeName = binding.accessor(ROLE_TYPE_NAME).invoke(null, item);
        final Object itemId = binding.accessor(ROLE_GET_ID).invoke(null, item);
        if (!(typeName instanceof String) || !(itemId instanceof String)) {
            return null;
        }
        return typeName + ":" + itemId;
    }
}
