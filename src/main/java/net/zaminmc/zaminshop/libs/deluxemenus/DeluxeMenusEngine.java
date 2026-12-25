package net.zaminmc.zaminshop.libs.deluxemenus;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.libs.deluxemenus.action.ZShopCommerceActions;
import net.zaminmc.zaminshop.libs.deluxemenus.cache.SimpleCache;
import net.zaminmc.zaminshop.libs.deluxemenus.config.DeluxeMenusConfig;
import net.zaminmc.zaminshop.libs.deluxemenus.config.GeneralConfig;
import net.zaminmc.zaminshop.libs.deluxemenus.cooldown.EphemeralCooldownManager;
import net.zaminmc.zaminshop.libs.deluxemenus.dupe.DupeFixer;
import net.zaminmc.zaminshop.libs.deluxemenus.dupe.MenuItemMarker;
import net.zaminmc.zaminshop.libs.deluxemenus.hooks.BaseHeadHook;
import net.zaminmc.zaminshop.libs.deluxemenus.hooks.HeadDatabaseHook;
import net.zaminmc.zaminshop.libs.deluxemenus.hooks.ItemHook;
import net.zaminmc.zaminshop.libs.deluxemenus.hooks.NexoHook;
import net.zaminmc.zaminshop.libs.deluxemenus.hooks.NamedHeadHook;
import net.zaminmc.zaminshop.libs.deluxemenus.hooks.OraxenHook;
import net.zaminmc.zaminshop.libs.deluxemenus.hooks.TextureHeadHook;
import net.zaminmc.zaminshop.libs.deluxemenus.hooks.VaultHook;
import net.zaminmc.zaminshop.libs.deluxemenus.listener.PlayerListener;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.Menu;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.options.HeadType;
import net.zaminmc.zaminshop.libs.deluxemenus.persistentmeta.PersistentMetaHandler;
import net.zaminmc.zaminshop.libs.deluxemenus.placeholder.EnginePlaceholderResolver;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.DebugLevel;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.Messages;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.VersionHelper;
import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.stream.Collectors;

/**
 * Embedded DeluxeMenus menu engine, relocated under
 * {@code net.zaminmc.zaminshop.libs.deluxemenus} and backported for ZaminShop.
 * <p>
 * Upstream drives this engine from a {@code JavaPlugin} subclass. Here it is a
 * plain managed object owned by {@link ZaminShopPlugin}: the host plugin supplies
 * the logger, server and data folder, the engine owns its own configuration file
 * ({@code gui/deluxemenus/config.yml} inside the host data folder) and loads its
 * menus from a caller-provided directory ({@code shops/menus/}).
 * <p>
 * Differences from upstream (see docs/third-party/deluxemenus-MODIFICATIONS.md):
 * <ul>
 *   <li>no {@code /dm} command tree, PAPI expansion, update checker or bStats
 *       (ZaminShop owns commands, updates and metrics);</li>
 *   <li>Adventure/MiniMessage removed in favor of legacy '&'-coded text;</li>
 *   <li>hooks limited to the dependencies available in ZaminShop's build
 *       (HeadDatabase, Nexo, Oraxen, Vault);</li>
 *   <li>PDC item marking / player meta are version-gated with an item-nbt-api
 *       fallback for the marker;</li>
 *   <li>PlaceholderAPI is optional; when it is absent placeholder strings are
 *       passed through untouched.</li>
 * </ul>
 */
public class DeluxeMenusEngine {

    public static final Map<String, Material> MATERIALS = Arrays.stream(Material.values()).collect(Collectors.toMap(Enum::name, Function.identity(), (a, b) -> a, java.util.LinkedHashMap::new));

    private static final DebugLevel STACKTRACE_PRINT_LEVEL = DebugLevel.MEDIUM;

    /**
     * Location of the engine-owned configuration file, relative to the host data folder.
     */
    private static final String CONFIG_FILE_PATH = "gui" + File.separator + "deluxemenus" + File.separator + "config.yml";

    private final ZaminShopPlugin host;
    private final File menusDirectory;
    private final File configFile;
    private final net.zaminmc.zaminshop.libs.deluxemenus.schedule.EngineSchedulers schedulers;

    private PersistentMetaHandler persistentMetaHandler;
    private MenuItemMarker menuItemMarker;
    private EphemeralCooldownManager ephemeralCooldownManager;
    private DupeFixer dupeFixer;

    private VaultHook vaultHook;

    private ItemStack head;
    private Map<String, ItemHook> itemHooks;

    private final GeneralConfig generalConfig = new GeneralConfig(this);
    private DeluxeMenusConfig menuConfig;

    private PlayerListener playerListener;
    private NamedHeadHook namedHeadHook;

    private YamlConfiguration engineConfig;
    private ZShopCommerceActions zShopCommerce;
    private boolean started;

    public DeluxeMenusEngine(@NotNull final ZaminShopPlugin host, @NotNull final File menusDirectory) {
        this.host = host;
        this.menusDirectory = menusDirectory;
        this.configFile = new File(host.getDataFolder(), CONFIG_FILE_PATH);
        this.schedulers = new net.zaminmc.zaminshop.libs.deluxemenus.schedule.EngineSchedulers(host);
        if (this.schedulers.isFolia()) {
            this.host.getLogger().info("Folia regionized threading detected; the embedded DeluxeMenus engine routes menu and timer scheduling through the entity/global region schedulers.");
        }
    }

    /**
     * Starts the engine: loads the engine configuration, registers listeners and
     * scheduler tasks, sets up hooks and loads the menus from the menus directory.
     * <p>
     * A failure never disables ZaminShop; the caller only receives {@code false}
     * and the shop keeps running on its own ZMenu menu engine.
     *
     * @return true when the engine is up, false when startup failed
     */
    public boolean start() {
        if (this.started) {
            return true;
        }

        try {
            this.loadConfiguration();

            // PersistentDataContainer-backed meta is 1.14+ (has(NamespacedKey) needs 1.16);
            // ClickActionTask degrades gracefully when the handler is null.
            if (VersionHelper.IS_PDC_AVAILABLE) {
                this.persistentMetaHandler = new PersistentMetaHandler(this);
            }
            this.menuItemMarker = new MenuItemMarker(this);
            if (VersionHelper.hasPickupItemEvent()) {
                // EntityPickupItemEvent is 1.12+; registering a listener referencing it on 1.8.8
                // would throw NoClassDefFoundError while resolving handler parameters.
                this.dupeFixer = new DupeFixer(this, this.menuItemMarker);
                this.dupeFixer.register();
            }

            this.ephemeralCooldownManager = new EphemeralCooldownManager(this);
            this.ephemeralCooldownManager.startSweepTask();

            this.hookIntoVault();
            this.setUpItemHooks();

            this.menuConfig = new DeluxeMenusConfig(this, this.menusDirectory);
            if (this.menuConfig.loadDefConfig()) {
                int loadedMenus = this.menuConfig.loadMenusFromDirectory();
                // A gui_menus section in the engine config still wins (upstream layout).
                loadedMenus += this.menuConfig.loadGUIMenus();
                this.debug(DebugLevel.HIGHEST, Level.INFO, loadedMenus + " GUI menus loaded!");
            } else {
                this.debug(DebugLevel.HIGHEST, Level.WARNING, "Failed to load the DeluxeMenus engine config (" + this.configFile.getPath() + "). No engine menus were loaded.");
            }

            this.playerListener = new PlayerListener(this);
            this.playerListener.register();

            this.setUpBungeeCordMessaging();
        } catch (Throwable throwable) {
            this.host.getLogger().log(Level.SEVERE, "DeluxeMenus engine failed to start; shop menus will not open until it is fixed.", throwable);
            this.stop();
            return false;
        }

        this.started = true;
        return true;
    }

    /**
     * Stops the engine: closes open engine menus, unregisters its listeners,
     * cancels its scheduled tasks and clears caches.
     */
    public void stop() {
        this.started = false;
        // Remove the host placeholder resolver so a stopped engine never keeps
        // resolving placeholders against a stale host state.
        net.zaminmc.zaminshop.libs.deluxemenus.utils.StringUtils.setHostPlaceholderResolver(null);

        try {
            this.tearDownBungeeCordMessaging();
        } catch (Throwable throwable) {
            this.host.getLogger().log(Level.WARNING, "Failed to unregister the BungeeCord channel for the DeluxeMenus engine.", throwable);
        }

        if (this.ephemeralCooldownManager != null) {
            this.ephemeralCooldownManager.stopSweepTask();
            this.ephemeralCooldownManager.clearAll();
        }

        if (this.menuConfig != null) {
            Menu.unloadForShutdown(this);
        }

        if (this.itemHooks != null) {
            this.releaseReflectiveItemHooks();
            this.itemHooks.clear();
        }

        this.unregisterEngineListeners();

        this.playerListener = null;
        this.namedHeadHook = null;
        this.dupeFixer = null;
        this.menuConfig = null;
        this.ephemeralCooldownManager = null;
        this.persistentMetaHandler = null;
        this.menuItemMarker = null;
        this.vaultHook = null;
        this.head = null;
    }

    private void unregisterEngineListeners() {
        // The engine is not a Plugin, so Bukkit cannot unregister "its" listeners
        // by owner; every listener it registered is kept and removed by reference.
        for (Listener listener : this.collectEngineListeners()) {
            try {
                HandlerList.unregisterAll(listener);
            } catch (Throwable throwable) {
                this.host.getLogger().log(Level.WARNING, "Failed to unregister a DeluxeMenus engine listener.", throwable);
            }
        }
    }

    private List<Listener> collectEngineListeners() {
        java.util.List<Listener> listeners = new java.util.ArrayList<>();
        if (this.playerListener != null) listeners.add(this.playerListener);
        if (this.dupeFixer != null) listeners.add(this.dupeFixer);
        if (this.namedHeadHook != null) listeners.add(this.namedHeadHook);
        return listeners;
    }

    /**
     * Loads (or reloads) the engine-owned configuration file. Called by
     * {@link #start()} and by {@link #reload()}.
     */
    public void loadConfiguration() {
        this.engineConfig = new YamlConfiguration();

        if (!this.configFile.getParentFile().exists() && !this.configFile.getParentFile().mkdirs()) {
            this.debug(DebugLevel.HIGHEST, Level.WARNING, "Could not create the engine config directory: " + this.configFile.getParentFile().getPath());
        }

        if (this.configFile.isFile()) {
            try {
                this.engineConfig.load(this.configFile);
            } catch (IOException | org.bukkit.configuration.InvalidConfigurationException exception) {
                this.debug(DebugLevel.HIGHEST, Level.SEVERE, "Could not read the engine config: " + this.configFile.getPath());
                this.printStacktrace("Could not read the engine config: " + this.configFile.getPath(), exception);
            }
        }

        this.engineConfig.addDefault("debug", "LOW");
        this.engineConfig.addDefault("max_ephemeral_cooldown_seconds", -1);
        this.engineConfig.addDefault("suppress_default_italics", true);
        this.engineConfig.options().copyDefaults(true);
        this.saveConfiguration();
    }

    public void saveConfiguration() {
        try {
            this.engineConfig.save(this.configFile);
        } catch (IOException exception) {
            this.debug(DebugLevel.HIGHEST, Level.SEVERE, "Could not save the engine config: " + this.configFile.getPath());
            this.printStacktrace("Could not save the engine config: " + this.configFile.getPath(), exception);
        }
    }

    /**
     * Reloads the engine configuration and re-loads every engine menu.
     */
    public void reloadMenus() {
        if (!this.started) {
            return;
        }

        this.loadConfiguration();
        if (this.generalConfig != null) {
            this.generalConfig.load();
        }

        Menu.unload(this);
        if (this.menuConfig != null && this.menuConfig.loadDefConfig()) {
            int loadedMenus = this.menuConfig.loadMenusFromDirectory() + this.menuConfig.loadGUIMenus();
            this.debug(DebugLevel.HIGHEST, Level.INFO, loadedMenus + " GUI menus loaded!");
        }
    }

    private void hookIntoVault() {
        if (!host.getServer().getPluginManager().isPluginEnabled("Vault")) {
            return;
        }
        this.vaultHook = new VaultHook();

        if (this.vaultHook.hooked()) {
            this.debug(DebugLevel.HIGHEST, Level.INFO, "Successfully hooked into Vault!");
            return;
        }

        this.debug(DebugLevel.HIGHEST, Level.WARNING, "Could not hook into Vault!",
                "DeluxeMenus will continue to work but some features (such as the 'has money' requirement) may not be available.");
    }

    private void setUpItemHooks() {
        // Material.PLAYER_HEAD resolves on 1.13+ and the paper PlayerProfile API used by
        // SkullUtils needs 1.16.5+; skip head hooks entirely on older servers.
        if (VersionHelper.hasPaperProfileApi()) {
            this.head = new ItemStack(Material.PLAYER_HEAD, 1);
        } else {
            this.head = null;
        }

        this.itemHooks = new HashMap<>();

        if (VersionHelper.hasPaperProfileApi()) {
            this.namedHeadHook = new NamedHeadHook(this);
            final TextureHeadHook textureHeadHook = new TextureHeadHook(this);
            this.namedHeadHook.register();
            this.itemHooks.put(HeadType.NAMED.getHookName(), this.namedHeadHook);
            this.itemHooks.put(HeadType.BASE64.getHookName(), new BaseHeadHook(this));
            this.itemHooks.put(HeadType.TEXTURE.getHookName(), textureHeadHook);
        }

        if (this.head != null && host.getServer().getPluginManager().isPluginEnabled("HeadDatabase")) {
            try {
                Class.forName("me.arcaniax.hdb.api.HeadDatabaseAPI");
                this.itemHooks.put(HeadType.HDB.getHookName(), new HeadDatabaseHook(this));
            } catch (ClassNotFoundException ignored) {
                // We are looking for this specific class because we've had issues with other plugins being named HeadDatabase
                // in the past
            }
        }

        if (host.getServer().getPluginManager().isPluginEnabled("Nexo")) {
            this.itemHooks.put("nexo", new NexoHook());
        }

        if (host.getServer().getPluginManager().isPluginEnabled("Oraxen")) {
            this.itemHooks.put("oraxen", new OraxenHook());
        }

        // Reflection-based provider hooks re-added in phase E stage 2 (ItemsAdder, MMOItems,
        // MythicMobs, CraftEngine, EcoItems, ExecutableItems) — no compile-time dependencies;
        // they resolve provider APIs through the provider's own plugin class loader.
        net.zaminmc.zaminshop.libs.deluxemenus.hooks.ReflectiveItemHooks.registerAll(this, this.itemHooks);
    }

    /**
     * Debug channel used by the reflective item hooks. Routed through the engine debug
     * levels so hook diagnostics stay quiet unless debug output is enabled.
     */
    public void debugHookMessage(final @NotNull String message) {
        this.debug(DebugLevel.MEDIUM, Level.INFO, message);
    }

    /**
     * Re-runs item hook registration after a provider plugin enabled late or was reloaded.
     * Existing reflective hooks release their provider cache segments first so a reloaded
     * provider's old class loader is never kept alive by stale hook bindings.
     */
    public void refreshItemHooks() {
        if (!this.started) {
            return;
        }

        this.releaseReflectiveItemHooks();
        this.setUpItemHooks();
    }

    private void releaseReflectiveItemHooks() {
        if (this.itemHooks == null) {
            return;
        }
        for (final ItemHook hook : this.itemHooks.values()) {
            if (hook instanceof net.zaminmc.zaminshop.libs.deluxemenus.hooks.ReflectiveItemHook) {
                try {
                    ((net.zaminmc.zaminshop.libs.deluxemenus.hooks.ReflectiveItemHook) hook).release();
                } catch (Throwable throwable) {
                    this.getLogger().log(Level.WARNING, "Failed to release a reflective item hook binding.", throwable);
                }
            }
        }
    }

    private void setUpBungeeCordMessaging() {
        host.getServer().getMessenger().registerOutgoingPluginChannel(host, "BungeeCord");
    }

    private void tearDownBungeeCordMessaging() {
        host.getServer().getMessenger().unregisterOutgoingPluginChannel(host, "BungeeCord");
    }

    // ------------------------------------------------------------------
    // Host-provided environment (what JavaPlugin used to supply upstream)
    // ------------------------------------------------------------------

    /**
     * @return the owning ZaminShop plugin instance, also used as the Bukkit
     *         owner for schedulers, channels and plugin messaging
     */
    public @NotNull Plugin getHostPlugin() {
        return host;
    }

    // Scheduler helpers: the engine is not a Plugin, so every scheduled task is
    // owned by the host plugin and must be cancelled by stop() clearing menus
    // instead of Bukkit.getScheduler().cancelTasks(...) (which would also kill
    // ZaminShop's own tasks). All routing decisions go through the engine
    // scheduling facade: on Paper it delegates to the same global Bukkit
    // scheduler upstream used; on Folia it routes viewer-context work to the
    // viewer's region scheduler (see schedule/EngineSchedulers).
    public void runTask(@NotNull final Runnable runnable) {
        this.schedulers.runNextTick(runnable);
    }

    public void runTaskLater(@NotNull final Runnable runnable, final long delay) {
        this.schedulers.runLater(runnable, delay);
    }

    public void runTaskAsynchronously(@NotNull final Runnable runnable) {
        this.schedulers.runAsync(runnable);
    }

    public net.zaminmc.zaminshop.libs.deluxemenus.schedule.EngineSchedulers.Cancelable runTaskTimerAsynchronously(@NotNull final Runnable runnable, final long delay, final long period) {
        return this.schedulers.runAsyncTimer(runnable, delay, period);
    }

    /**
     * @return the engine scheduling facade (context-free primitives plus the
     *         viewer-context routing used by menus, click actions and timers)
     */
    public @NotNull net.zaminmc.zaminshop.libs.deluxemenus.schedule.EngineSchedulers schedulers() {
        return this.schedulers;
    }

    public @NotNull java.util.logging.Logger getLogger() {
        return host.getLogger();
    }

    public @NotNull Server getServer() {
        return host.getServer();
    }

    public @NotNull File getDataFolder() {
        return host.getDataFolder();
    }

    public @NotNull File getMenusDirectory() {
        return menusDirectory;
    }

    /**
     * @return the engine-owned configuration; unlike upstream this is not the
     *         host plugin's config.yml but the file under {@code gui/deluxemenus/}
     */
    public @NotNull FileConfiguration getConfig() {
        if (this.engineConfig == null) {
            this.loadConfiguration();
        }
        return this.engineConfig;
    }

    public void saveConfig() {
        if (this.engineConfig != null) {
            this.saveConfiguration();
        }
    }

    public void reloadConfig() {
        this.loadConfiguration();
    }

    /**
     * Reads a bundled resource from the ZaminShop jar (same jar the engine is
     * shaded into), replacing the upstream JavaPlugin#getResource access.
     */
    public @Nullable InputStream getResource(@NotNull final String path) {
        return getClass().getClassLoader().getResourceAsStream(path);
    }

    public @NotNull String getVersion() {
        return host.getDescription().getVersion();
    }

    public boolean isStarted() {
        return started;
    }

    // ------------------------------------------------------------------
    // ZaminShop commerce bridge
    // ------------------------------------------------------------------

    /**
     * Installs (or removes) the host placeholder resolver used by
     * {@code StringUtils#replacePlaceholders}. ZaminShop sets its own resolver
     * after {@link #start()} so its internal context and {@code %zshop_*%}
     * menu placeholders resolve inside engine menus even without
     * PlaceholderAPI; {@code null} restores the engine's plain PlaceholderAPI
     * behavior.
     *
     * @param resolver the resolver, or {@code null} to clear it
     */
    public void setHostPlaceholderResolver(@Nullable final EnginePlaceholderResolver resolver) {
        net.zaminmc.zaminshop.libs.deluxemenus.utils.StringUtils.setHostPlaceholderResolver(resolver);
    }

    /**
     * Returns the bridge that runs the {@code [zshop_*]} click actions against
     * ZaminShop's own shop services. Built lazily so the engine can start before
     * the shop manager finished loading shops.
     */
    public @Nullable ZShopCommerceActions getZShopCommerce() {
        if (this.zShopCommerce == null) {
            ShopManager shopManager = host.getShopManager();
            if (shopManager == null) {
                return null;
            }
            this.zShopCommerce = new ZShopCommerceActions(host, shopManager);
        }
        return this.zShopCommerce;
    }

    // ------------------------------------------------------------------
    // Engine services (upstream API surface)
    // ------------------------------------------------------------------

    public Optional<ItemHook> getItemHook(String id) {
        return itemHooks == null ? Optional.empty() : Optional.ofNullable(itemHooks.get(id));
    }

    public Map<String, ItemHook> getItemHooks() {
        return itemHooks == null ? new HashMap<>() : itemHooks;
    }

    public ItemStack getHead() {
        return head != null ? head : new ItemStack(Material.DIRT, 1);
    }

    public boolean shouldPrintStackTrace() {
        return generalConfig.debugLevel().getPriority() <= STACKTRACE_PRINT_LEVEL.getPriority();
    }

    public void printStacktrace(final String message, final Throwable throwable) {
        if (!shouldPrintStackTrace()) return;

        this.getLogger().log(Level.SEVERE, message, throwable);
    }

    public void connect(Player p, String server) {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();

        try {
            out.writeUTF("Connect");
            out.writeUTF(server);
        } catch (Exception e) {
            debug(DebugLevel.HIGHEST, Level.SEVERE, "There was a problem attempting to send " + p.getName() + " to server " + server + "!");

            printStacktrace("There was a problem attempting to send " + p.getName() + " to server " + server + "!", e);
        }

        p.sendPluginMessage(host, "BungeeCord", out.toByteArray());
    }

    public void sms(CommandSender s, String msg) {
        s.sendMessage(msg);
    }

    public void sms(CommandSender s, Messages msg) {
        s.sendMessage(msg.message());
    }

    public void debug(@NotNull final DebugLevel messageDebugLevel, @NotNull final Level level, @NotNull final String... messages) {
        this.debug(generalConfig.debugLevel(), messageDebugLevel, level, messages);
    }

    public void debug(@NotNull final DebugLevel generalDebugLevel, @NotNull final DebugLevel messageDebugLevel, @NotNull final Level level, @NotNull final String... messages) {
        if (generalDebugLevel.getPriority() > messageDebugLevel.getPriority()) return;

        this.getLogger().log(level, String.join(System.lineSeparator(), messages));
    }

    public MenuItemMarker getMenuItemMarker() {
        return menuItemMarker;
    }

    public DeluxeMenusConfig getConfiguration() {
        return menuConfig;
    }

    public VaultHook getVault() {
        return vaultHook;
    }

    public PersistentMetaHandler getPersistentMetaHandler() {
        return persistentMetaHandler;
    }

    public EphemeralCooldownManager getEphemeralCooldownManager() {
        return ephemeralCooldownManager;
    }

    public void clearCaches() {
        if (itemHooks == null) return;
        itemHooks.values().stream().filter(Objects::nonNull).filter(hook -> hook instanceof SimpleCache).map(hook -> (SimpleCache) hook).forEach(SimpleCache::clearCache);
    }

    public void reload() {
        this.reloadMenus();
    }

    public GeneralConfig getGeneralConfig() {
        return generalConfig;
    }
}
