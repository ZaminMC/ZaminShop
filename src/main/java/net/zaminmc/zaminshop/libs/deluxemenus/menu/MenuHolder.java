package net.zaminmc.zaminshop.libs.deluxemenus.menu;

import net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.options.MenuOptions;
import net.zaminmc.zaminshop.libs.deluxemenus.schedule.EngineSchedulers;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.StringUtils;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

public class MenuHolder implements InventoryHolder {

    private final DeluxeMenusEngine plugin;
    private final Player viewer;

    private Player placeholderPlayer;
    private String menuName;
    private Set<MenuItem> activeItems;
    // Repeating engine tasks are cancelled by handle (the engine is not a
    // Plugin, so Bukkit cannot cancel its tasks by owner); volatile because
    // the timers run on the async pool while open/close happen on the
    // viewer's region thread.
    private volatile EngineSchedulers.Cancelable updateTask = null;
    private volatile EngineSchedulers.Cancelable refreshTask = null;
    // Size snapshot taken when the inventory is set, so the async refresh
    // phase never reads Bukkit inventory state off the owning region thread.
    private volatile int inventorySize = 0;
    private Inventory inventory;
    private boolean updating;
    private boolean parsePlaceholdersInArguments;
    private boolean parsePlaceholdersAfterArguments;
    private Map<String, String> typedArgs;

    public MenuHolder(final @NotNull DeluxeMenusEngine plugin, final @NotNull Player viewer) {
        this.plugin = plugin;
        this.viewer = viewer;
    }

    public MenuHolder(final @NotNull DeluxeMenusEngine plugin, final @NotNull Player viewer, final @NotNull String menuName,
                      final @NotNull Set<@NotNull MenuItem> activeItems, final @NotNull Inventory inventory) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.menuName = menuName;
        this.activeItems = activeItems;
        this.inventory = inventory;
        this.inventorySize = inventory.getSize();
    }

    public String getViewerName() {
        return viewer.getName();
    }

    public EngineSchedulers.Cancelable getUpdateTask() {
        return updateTask;
    }

    public Player getViewer() {
        return viewer;
    }

    public String getMenuName() {
        return menuName;
    }

    public void setMenuName(String menuName) {
        this.menuName = menuName;
    }

    public Set<MenuItem> getActiveItems() {
        return activeItems;
    }

    public void setActiveItems(Set<MenuItem> items) {
        this.activeItems = items;
    }

    public MenuHolder getHolder() {
        return this;
    }

    public MenuItem getItem(int slot) {
        for (MenuItem item : activeItems) {
            if (item.options().slot() == slot) {
                return item;
            }
        }
        return null;
    }

    public Optional<Menu> getMenu() {
        return Menu.getMenuByName(menuName);
    }

    public @NotNull String setPlaceholdersAndArguments(final @NotNull String string) {
        if (parsePlaceholdersAfterArguments) {
            return setPlaceholders(setArguments(string));
        }
        return setArguments(setPlaceholders(string));
    }

    public @NotNull String setPlaceholders(final @NotNull String string) {
        final Player player = this.placeholderPlayer != null ? this.placeholderPlayer : this.getViewer();
        if (player == null) {
            return string;
        }

        return StringUtils.replacePlaceholders(string, player);
    }

    public @NotNull String setArguments(final @NotNull String string) {
        final Player player = this.placeholderPlayer != null ? this.placeholderPlayer : this.getViewer();

        return StringUtils.replaceArguments(
                string,
                this.typedArgs,
                player,
                this.parsePlaceholdersInArguments
        );
    }

    public void refreshMenu() {

        Optional<Menu> optionalMenu = getMenu();
        if (!optionalMenu.isPresent()) {
            return;
        }

        Menu menu = optionalMenu.get();

        if (menu.getMenuItems().isEmpty()) {
            return;
        }

        setUpdating(true);

        // Phase 1 (async pool): pure evaluation — which slots stay active and
        // which must be cleared. Reads no Bukkit state: the inventory size comes
        // from the snapshot taken in setInventory().
        final int size = this.inventorySize;

        this.plugin.schedulers().runAsync(() -> {

            final Set<MenuItem> active = new HashSet<>();
            final List<Integer> slotsToClear = new ArrayList<>();

            for (int i = 0; i < size; i++) {
                TreeMap<Integer, MenuItem> e = menu.getMenuItems().get(i);

                if (e == null) {
                    slotsToClear.add(i);
                    continue;
                }

                boolean m = false;
                for (MenuItem item : e.values()) {

                    if (item.options().viewRequirements().isPresent()) {

                        if (item.options().viewRequirements().get().evaluate(this)) {
                            m = true;
                            active.add(item);
                            break;
                        }
                    } else {
                        m = true;
                        active.add(item);
                        break;
                    }
                }

                if (!m) {
                    slotsToClear.add(i);
                }
            }

            if (active.isEmpty()) {
                // Nothing qualifies for any slot: close the menu (close handlers
                // run and the close itself hops to the viewer's region thread).
                Menu.closeMenu(plugin, getViewer(), true);
                stopPlaceholderUpdate();
                setUpdating(false);
                return;
            }

            // Phase 2 (viewer's region thread): build the items and write them
            // into the open inventory. On Paper this is the same main-thread hop
            // upstream used; on Folia the inventory belongs to the viewer's
            // region, so the write must happen there.
            this.plugin.schedulers().runAtEntity(getViewer(), () -> {

                if (Menu.getMenuHolder(getViewer()).orElse(null) != this) {
                    // The menu was closed while the refresh was in flight.
                    stopPlaceholderUpdate();
                    setUpdating(false);
                    return;
                }

                for (int slot : slotsToClear) {
                    getInventory().setItem(slot, null);
                }

                boolean update = false;

                for (MenuItem item : active) {

                    ItemStack iStack = item.getItemStack(this);

                    if (iStack == null) {
                        continue;
                    }

                    iStack = plugin.getMenuItemMarker().mark(iStack);

                    int slot = item.options().slot();

                    if (slot >= menu.options().size()) {
                        continue;
                    }

                    if (item.options().updatePlaceholders()) {
                        update = true;
                    }

                    getInventory().setItem(item.options().slot(), iStack);
                }

                setActiveItems(active);

                if (update && updateTask == null) {
                    startUpdatePlaceholdersTask();
                } else if(!update && updateTask != null) {
                    stopPlaceholderUpdate();
                }

                setUpdating(false);
            });
        });
    }

    public void stopPlaceholderUpdate() {
        if (updateTask != null) {
            try {
                updateTask.cancel();
            } catch (Exception ignored) {
            }
            updateTask = null;
        }
    }

    public void stopRefreshTask() {
        if(refreshTask != null) {
            try {
                refreshTask.cancel();
            } catch (Exception ignored) {
            }
            refreshTask = null;
        }
    }

    public void startRefreshTask() {
        if(refreshTask != null) {
            stopRefreshTask();
        }

        // Menu refresh evaluates view requirements off-thread on every platform;
        // the writes hop to the viewer's region thread inside refreshMenu().
        refreshTask = plugin.schedulers().runAsyncTimer(this::refreshMenu, 20L,
                20L * Menu.getMenuByName(menuName)
                        .map(Menu::options)
                        .map(MenuOptions::refreshInterval)
                        .orElse(10));
    }

    public void startUpdatePlaceholdersTask() {

        if (updateTask != null) {
            stopPlaceholderUpdate();
        }

        updateTask = plugin.schedulers().runMenuUpdateTimer(getViewer(), () -> {

                if (updating) {
                    return;
                }

                Set<MenuItem> items = getActiveItems();

                if (items == null) {
                    return;
                }

                for (MenuItem item : items) {

                    if (item.options().updatePlaceholders()) {

                        ItemStack i = inventory.getItem(item.options().slot());

                        if (i == null) {
                            continue;
                        }

                        int amt = i.getAmount();

                        if (item.options().dynamicAmount().isPresent()) {
                            try {
                                amt = Integer.parseInt(setPlaceholdersAndArguments(item.options().dynamicAmount().get()));
                                if (amt <= 0) {
                                    amt = 1;
                                }
                            } catch (Exception exception) {
                                plugin.printStacktrace(
                                        "Something went wrong while updating item in slot " + item.options().slot() +
                                                ". Invalid dynamic amount: " + setPlaceholdersAndArguments(item.options().dynamicAmount().get()),
                                        exception
                                );
                            }
                        }

                        ItemMeta meta = i.getItemMeta();

                        if (item.options().displayNameHasPlaceholders() && item.options().displayName().isPresent()) {
                            meta.setDisplayName(StringUtils.colorItemText(setPlaceholdersAndArguments(item.options().displayName().get()), plugin.getGeneralConfig().suppressDefaultItalics()));
                        }

                        if (item.options().loreHasPlaceholders()) {
                            meta.setLore(item.getMenuItemLore(getHolder(), item.options().lore()));
                        }

                        i.setItemMeta(meta);
                        i.setAmount(amt);
                    }
                }
            }, 20L,
                20L * Menu.getMenuByName(menuName)
                        .map(Menu::options)
                        .map(MenuOptions::updateInterval)
                        .orElse(10));
    }

    public boolean isUpdating() {
        return updating;
    }

    public void setUpdating(boolean updating) {
        this.updating = updating;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return this.inventory;
    }

    public void setInventory(Inventory i) {
        this.inventory = i;
        this.inventorySize = i == null ? 0 : i.getSize();
    }

    public Map<String, String> getTypedArgs() {
        return typedArgs;
    }

    public void setTypedArgs(Map<String, String> typedArgs) {
        this.typedArgs = typedArgs;
    }

    public void parsePlaceholdersInArguments(final boolean parsePlaceholdersInArguments) {
        this.parsePlaceholdersInArguments = parsePlaceholdersInArguments;
    }

    public void parsePlaceholdersAfterArguments(final boolean parsePlaceholdersAfterArguments) {
        this.parsePlaceholdersAfterArguments = parsePlaceholdersAfterArguments;
    }

    public boolean parsePlaceholdersInArguments() {
        return parsePlaceholdersInArguments;
    }

    public boolean parsePlaceholdersAfterArguments() {
        return parsePlaceholdersAfterArguments;
    }

    public void setPlaceholderPlayer(Player placeholderPlayer) {
        this.placeholderPlayer = placeholderPlayer;
    }

    public Player getPlaceholderPlayer() {
        return placeholderPlayer;
    }

    public @NotNull DeluxeMenusEngine getPlugin() {
        return plugin;
    }
}
