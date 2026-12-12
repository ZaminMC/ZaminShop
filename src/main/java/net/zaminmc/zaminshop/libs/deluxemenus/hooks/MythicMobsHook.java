package net.zaminmc.zaminshop.libs.deluxemenus.hooks;

import net.zaminmc.zaminshop.platform.reflect.MethodAccessor;
import org.bukkit.inventory.ItemStack;

/**
 * MythicMobs item hook. This hook does not exist upstream (upstream DeluxeMenus has no
 * MythicMobs item hook); it is new, written for the ZaminShop embedding, and follows the
 * upstream item-hook contract exactly so it behaves like the other hooks: {@code getItem}
 * returns the resolved item or the stone fallback, {@code itemMatchesIdentifiers} compares
 * the MythicMobs internal id case-insensitively.
 * <p>
 * Entry points (structural contract, resolved against the MythicMobs plugin class loader —
 * the same surface ZaminShop's own {@code MythicMobsItemsItemProvider} uses):
 * <ul>
 *   <li>{@code io.lumine.mythic.bukkit.MythicBukkit} — required entry class.</li>
 *   <li>{@code MythicBukkit#inst()} — static singleton accessor.</li>
 *   <li>{@code MythicBukkit#getItemManager()} — instance; the item manager.</li>
 *   <li>{@code ItemManager#getItemStack(String)} — builds a MythicMobs item by internal id.</li>
 *   <li>{@code ItemManager#isMythicItem(ItemStack)} and
 *       {@code ItemManager#getMythicTypeFromItem(ItemStack)} — reverse lookup for matching.</li>
 * </ul>
 */
public class MythicMobsHook extends ReflectiveItemHook {

    static final String MYTHIC_BUKKIT_CLASS = "io.lumine.mythic.bukkit.MythicBukkit";

    public MythicMobsHook(final @org.jetbrains.annotations.NotNull DebugSink debugSink) {
        super("MythicMobs", "mythicmobs-", debugSink);
    }

    @Override
    protected void resolveEntryPoints(final Binding binding) {
        final Class<?> mythicBukkit = binding.entryClass(MYTHIC_BUKKIT_CLASS);
        if (mythicBukkit == null) {
            return;
        }

        binding.probeStatic(mythicBukkit, "inst", "inst");
        binding.probeInstance(mythicBukkit, "getItemManager", "getItemManager");

        binding.setUsable(binding.accessor("inst") != null
            && binding.accessor("getItemManager") != null);
    }

    @Override
    protected ItemStack loadItem(final Binding binding, final String id) {
        if (!binding.isUsable()) {
            return null;
        }

        final Object mythicBukkit = binding.accessor("inst").invoke(null);
        if (mythicBukkit == null) {
            return null;
        }
        final Object itemManager = binding.accessor("getItemManager").invoke(mythicBukkit);
        if (itemManager == null) {
            return null;
        }

        final MethodAccessor getItemStack = this.itemManagerLookup(binding, itemManager, "getItemStack", String.class);
        if (getItemStack == null) {
            return null;
        }
        final Object item = getItemStack.invoke(itemManager, id);
        return item instanceof ItemStack ? (ItemStack) item : null;
    }

    @Override
    protected String resolveId(final Binding binding, final ItemStack item) {
        if (!binding.isUsable()) {
            return null;
        }

        final Object mythicBukkit = binding.accessor("inst").invoke(null);
        if (mythicBukkit == null) {
            return null;
        }
        final Object itemManager = binding.accessor("getItemManager").invoke(mythicBukkit);
        if (itemManager == null) {
            return null;
        }

        final MethodAccessor isMythicItem = this.itemManagerLookup(binding, itemManager, "isMythicItem", ItemStack.class);
        final MethodAccessor getMythicType = this.itemManagerLookup(binding, itemManager, "getMythicTypeFromItem", ItemStack.class);
        if (isMythicItem == null || getMythicType == null) {
            return null;
        }

        final Object mythic = isMythicItem.invoke(itemManager, item);
        if (!Boolean.TRUE.equals(mythic)) {
            return null;
        }
        final Object type = getMythicType.invoke(itemManager, item);
        return type instanceof String ? (String) type : null;
    }

    /** Manager members live on a different runtime class than MythicBukkit; probed on first use. */
    private MethodAccessor itemManagerLookup(final Binding binding, final Object itemManager,
                                             final String role, final Class<?> parameterType) {
        MethodAccessor accessor = binding.accessor(role);
        if (accessor != null) {
            return accessor;
        }
        return binding.probeStatic(itemManager.getClass(), role, role, parameterType);
    }
}
