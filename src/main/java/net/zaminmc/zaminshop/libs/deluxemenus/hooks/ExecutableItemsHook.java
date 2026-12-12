package net.zaminmc.zaminshop.libs.deluxemenus.hooks;

import java.util.Optional;
import net.zaminmc.zaminshop.platform.reflect.MethodAccessor;
import org.bukkit.inventory.ItemStack;

/**
 * ExecutableItems item hook, rebuilt without a compile dependency (the upstream hook
 * imported the SCore {@code com.ssomar.score.api.executableitems} API).
 * <p>
 * Entry points (structural contract, resolved against the ExecutableItems plugin class
 * loader — the same surface ZaminShop's own {@code ExecutableItemsItemProvider} uses):
 * <ul>
 *   <li>{@code com.ssomar.score.api.executableitems.ExecutableItemsAPI} — required entry
 *       class with the static {@code getExecutableItemsManager()}.</li>
 *   <li>{@code manager.getExecutableItem(String)} / {@code manager.getExecutableItem(ItemStack)}
 *       — both return provider {@code Optional}s, flattened before use.</li>
 *   <li>{@code ExecutableItemInterface#buildItem(int, Optional)} — builds the item
 *       ({@code 1, Optional.empty()}, exactly the upstream call).</li>
 *   <li>{@code ExecutableItemInterface#getId()} — the identifier used for matching.</li>
 * </ul>
 * The manager and executable-item members live on provider runtime classes that are only
 * known once an instance exists, so they are probed lazily per binding and cached under
 * stable role names.
 * <p>
 * Semantics mirror the upstream hook: stone fallback for unknown ids, per-id caching, and
 * {@code itemMatchesIdentifiers} resolving the item both by id and by ItemStack and
 * comparing the resulting executable items with {@code equals}.
 */
public class ExecutableItemsHook extends ReflectiveItemHook {

    static final String API_CLASS = "com.ssomar.score.api.executableitems.ExecutableItemsAPI";

    private static final String ROLE_MANAGER = "getManager";
    private static final String ROLE_BY_ID = "getExecutableItem(String)";
    private static final String ROLE_BY_ITEM = "getExecutableItem(ItemStack)";
    private static final String ROLE_BUILD_ITEM = "buildItem";
    private static final String ROLE_GET_ID = "getId";

    public ExecutableItemsHook(final @org.jetbrains.annotations.NotNull DebugSink debugSink) {
        super("ExecutableItems", "executableitems-", debugSink);
    }

    @Override
    protected void resolveEntryPoints(final Binding binding) {
        final Class<?> api = binding.entryClass(API_CLASS);
        if (api == null) {
            return;
        }

        binding.probeStatic(api, ROLE_MANAGER, "getExecutableItemsManager");
        binding.setUsable(binding.accessor(ROLE_MANAGER) != null);
    }

    @Override
    protected ItemStack loadItem(final Binding binding, final String id) {
        if (!binding.isUsable()) {
            return null;
        }

        final Object manager = binding.accessor(ROLE_MANAGER).invoke(null);
        if (manager == null) {
            return null;
        }

        final Object executableItem = this.lookupById(binding, manager, id);
        if (executableItem == null) {
            return null;
        }

        final MethodAccessor buildItem = this.probeExecutableItemMember(binding, executableItem, ROLE_BUILD_ITEM,
            "buildItem", Integer.TYPE, Optional.class);
        if (buildItem == null) {
            return null;
        }
        final Object item = buildItem.invoke(executableItem, 1, Optional.empty());
        return item instanceof ItemStack ? (ItemStack) item : null;
    }

    @Override
    protected String resolveId(final Binding binding, final ItemStack item) {
        if (!binding.isUsable()) {
            return null;
        }

        final Object manager = binding.accessor(ROLE_MANAGER).invoke(null);
        if (manager == null) {
            return null;
        }

        final Object executableItem = this.lookupByItem(binding, manager, item);
        if (executableItem == null) {
            return null;
        }

        final MethodAccessor getId = this.probeExecutableItemMember(binding, executableItem, ROLE_GET_ID, "getId");
        if (getId == null) {
            return null;
        }
        final Object id = getId.invoke(executableItem);
        return id instanceof String ? (String) id : null;
    }

    private Object lookupById(final Binding binding, final Object manager, final String id) {
        final MethodAccessor byId = binding.accessor(ROLE_BY_ID) != null
            ? binding.accessor(ROLE_BY_ID)
            : binding.probeStatic(manager.getClass(), ROLE_BY_ID, "getExecutableItem", String.class);
        return byId == null ? null : unwrap(byId.invoke(manager, id));
    }

    private Object lookupByItem(final Binding binding, final Object manager, final ItemStack item) {
        final MethodAccessor byItem = binding.accessor(ROLE_BY_ITEM) != null
            ? binding.accessor(ROLE_BY_ITEM)
            : binding.probeStatic(manager.getClass(), ROLE_BY_ITEM, "getExecutableItem", ItemStack.class);
        return byItem == null ? null : unwrap(byItem.invoke(manager, item));
    }

    private MethodAccessor probeExecutableItemMember(final Binding binding, final Object executableItem,
                                                     final String role, final String methodName,
                                                     final Class<?>... parameterTypes) {
        final MethodAccessor cached = binding.accessor(role);
        if (cached != null) {
            return cached;
        }
        return binding.probeStatic(executableItem.getClass(), role, methodName, parameterTypes);
    }

    private Object unwrap(final Object value) {
        return value instanceof Optional ? ((Optional<?>) value).orElse(null) : value;
    }
}
