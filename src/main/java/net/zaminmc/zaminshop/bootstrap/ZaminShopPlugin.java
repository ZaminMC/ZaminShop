package net.zaminmc.zaminshop.bootstrap;

import com.google.gson.Gson;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.zaminmc.zaminshop.bootstrap.metrics.ZaminShopMetrics;
import net.zaminmc.zaminshop.bootstrap.lifecycle.ReloadResult;
import net.zaminmc.zaminshop.bootstrap.lifecycle.RuntimePreparationException;
import net.zaminmc.zaminshop.bootstrap.lifecycle.RuntimeState;
import net.zaminmc.zaminshop.bootstrap.lifecycle.ZaminShopLifecycle;
import net.zaminmc.zaminshop.command.ConfigurableRootCommandRegistrar;
import net.zaminmc.zaminshop.command.DynamicShopCommandRegistrar;
import net.zaminmc.zaminshop.command.SellItemsCommand;
import net.zaminmc.zaminshop.command.WorthCommand;
import net.zaminmc.zaminshop.command.ZaminShopCommand;
import net.zaminmc.zaminshop.command.ZaminShopTabCompleterService;
import net.zaminmc.zaminshop.webhook.ShopWebhookRepository;
import net.zaminmc.zaminshop.webhook.ShopWebhookService;
import net.zaminmc.zaminshop.webhook.HttpWebhookTransport;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.config.ConfigSnapshot;
import net.zaminmc.zaminshop.config.ShopConfigBundle;
import net.zaminmc.zaminshop.config.canonical.ConfigCompatibilityReport;
import net.zaminmc.zaminshop.config.canonical.ConfigCompatibilityValidator;
import net.zaminmc.zaminshop.config.settings.CommandSettings;
import net.zaminmc.zaminshop.config.settings.SettingsSnapshot;
import net.zaminmc.zaminshop.common.support.ZaminConfig;
import net.zaminmc.zaminshop.config.yaml.YamlLoader;
import net.zaminmc.zaminshop.data.DataManager;
import net.zaminmc.zaminshop.data.MySqlDataManager;
import net.zaminmc.zaminshop.data.SqliteDataManager;
import net.zaminmc.zaminshop.service.economy.EconomyManager;
import net.zaminmc.zaminshop.event.ZaminShopPostEnableEvent;
import net.zaminmc.zaminshop.service.favorite.FavoriteService;
import net.zaminmc.zaminshop.service.item.ItemManager;
import net.zaminmc.zaminshop.bootstrap.listener.EconomyServiceListener;
import net.zaminmc.zaminshop.bootstrap.listener.PlayerListener;
import net.zaminmc.zaminshop.service.modifier.PriceModifierManager;
import net.zaminmc.zaminshop.service.language.LanguageManager;
import net.zaminmc.zaminshop.service.notification.NotificationService;
import net.zaminmc.zaminshop.service.placeholder.PlaceholderContextService;
import net.zaminmc.zaminshop.service.placeholder.PlaceholderService;
import net.zaminmc.zaminshop.service.placeholder.ShopPlaceholderRegistry;
import net.zaminmc.zaminshop.service.player.PlayerManager;
import net.zaminmc.zaminshop.service.permission.PermissionProviderBridge;
import net.zaminmc.zaminshop.service.paste.HelpChatPasteService;
import net.zaminmc.zaminshop.service.transaction.ShopTransactionService;
import net.zaminmc.zaminshop.service.transaction.ServerLoadMonitor;
import net.zaminmc.zaminshop.service.overwatcher.OverwatcherService;
import net.zaminmc.zaminshop.service.blocklink.BlockLinkService;
import net.zaminmc.zaminshop.service.currency.CurrencySelectionService;
import net.zaminmc.zaminshop.service.currency.CurrencySelectionTemplate;
import net.zaminmc.zaminshop.service.input.MenuInputService;
import net.zaminmc.zaminshop.service.limit.SellLimitService;
import net.zaminmc.zaminshop.service.recent.RecentTransactionService;
import net.zaminmc.zaminshop.service.suspicious.SuspiciousTransactionService;
import net.zaminmc.zaminshop.gui.sell.SellGuiConfig;
import net.zaminmc.zaminshop.gui.sell.SellGuiManager;
import net.zaminmc.zaminshop.gui.menu.GuiOwnedItemService;
import net.zaminmc.zaminshop.gui.menu.MenuNavigationService;
import net.zaminmc.zaminshop.gui.menu.ZMenuRegistry;
import net.zaminmc.zaminshop.hook.placeholder.ZaminShopPlaceholderExpansion;
import net.zaminmc.zaminshop.hook.language.LanguageLanguageUtilsProvider;
import net.zaminmc.zaminshop.hook.language.LanguageProvider;
import org.bstats.bukkit.Metrics;
import net.zaminmc.zaminshop.config.menu.MenuSettingsValidator;
import net.zaminmc.zaminshop.config.menu.MenuValidationReport;
import net.zaminmc.zaminshop.feature.shop.ShopFileManager;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.ShopReloadService;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import net.zaminmc.zaminshop.platform.item.ItemRuntimeSupport;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilityDetector;
import net.zaminmc.zaminshop.service.sound.SoundManager;
import net.zaminmc.zaminshop.hook.spawner.SpawnerManager;
import net.zaminmc.zaminshop.bootstrap.task.LoadShopsTask;
import net.zaminmc.zaminshop.util.Constants;
import net.zaminmc.zaminshop.util.FileUtils;
import net.zaminmc.zaminshop.util.InventoryViewAccess;
import net.zaminmc.zaminshop.util.LogFormatter;
import net.zaminmc.zaminshop.util.PluginUtils;
import com.tcoded.folialib.FoliaLib;
import com.tcoded.folialib.impl.PlatformScheduler;
import com.tcoded.folialib.wrapper.task.WrappedTask;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public class ZaminShopPlugin extends JavaPlugin {
   private static final int BSTATS_PLUGIN_ID = 31326;
   private static ZaminShopPlugin instance;
   private static FoliaLib foliaLib;
   private static PlatformScheduler scheduler;
   private ZaminConfig configMain;
   private ZaminConfig configLang;
   private ZaminConfig configPriceModifiers;
   private ZaminConfig configCurrency;
   private ZaminConfig configOverwatcher;
   private ZaminConfig configGuiSettings;
   private ZaminConfig configShopDirectory;
   private ZaminConfig configAmountSelector;
   private ZaminConfig configBulkBuy;
   private ZaminConfig configBulkSell;
   private ZaminConfig configRecentMenu;
   private ZaminConfig configFavoritesMenu;
   private ZaminConfig configSearchMenu;
   private ZaminConfig configSellGui;
   private ZaminConfig configConfirmPurchaseMenu;
   private SellItemsCommand sellCommand;
   private WorthCommand worthCommand;
   private ZaminShopCommand shopCommand;
   private ZaminShopTabCompleterService shopTabCompleter;
   private DynamicShopCommandRegistrar dynamicShopCommandRegistrar;
   private ConfigurableRootCommandRegistrar configurableRootCommandRegistrar;
   private DataManager dataManager;
   private EconomyManager economyManager;
   private ItemManager itemManager;
   private PlayerManager playerManager;
   private PriceModifierManager priceModifierManager;
   private ShopFileManager shopFileManager;
   private ShopManager shopManager;
   private SpawnerManager spawnerManager;
   private SoundManager soundManager;
   private ShopTransactionService transactionService;
   private ServerLoadMonitor serverLoadMonitor;
   private OverwatcherService overwatcherService;
   private BlockLinkService blockLinkService;
   private CurrencySelectionService currencySelectionService;
   private SellLimitService sellLimitService;
   private FavoriteService favoriteService;
   private RecentTransactionService recentTransactionService;
   private SellGuiManager sellGuiManager;
   private SuspiciousTransactionService suspiciousTransactionService;
   private PlaceholderContextService placeholderContextService;
   private ShopPlaceholderRegistry shopPlaceholderRegistry;
   private PlaceholderService placeholderService;
   private LanguageManager languageManager;
   private NotificationService notificationService;
   private MenuSettingsValidator menuSettingsValidator;
   private LanguageProvider languageProvider;
   private WrappedTask webhookDrainTask;
   private PermissionProviderBridge permissions;
   private Logger logger;
   private Logger fileLogger;
   private FileHandler handler;
   private Gson gson;
   private String bundledConfigProfile = "config.yml";
   private String bundledGuiProfile = "guis";
   private boolean startupFailed;
   private Metrics metrics;
   private ZaminShopPlaceholderExpansion placeholderExpansion;
   private boolean startupLogActive;
   private long startupStartedAtNanos;
   private int startupWarningCount;
   private int startupErrorCount;
   private long configSnapshotVersion;
   private long menuRuntimeGeneration;
   private boolean startupPhaseMode;
   private ConfigSnapshot activeConfigSnapshot;
   private ZMenuRegistry menuRegistry;
   private SellGuiConfig sellGuiRuntimeConfig;
   private CurrencySelectionTemplate currencySelectionTemplate;
   private ZaminShopLifecycle lifecycle;
   private GuiOwnedItemService guiOwnedItemService;
   private MenuNavigationService menuNavigationService;
   private MenuInputService menuInputService;
   private LifecycleAuditReporter lifecycleAuditReporter;
   private ZaminShopStartupReporter startupReporter;
   private ZaminShopTaskManager taskManager;
   private ShopConfigBundle shopConfigs;
   private ShopWebhookService webhookService;
   private HelpChatPasteService pasteService;
   private EconomyManager.State economyStateBeforeReload;
   private net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine deluxeMenusEngine;
   private final Set<String> announcedHooks = new HashSet<String>();
   private final ThreadLocal<ConfigSnapshot> preparationConfigSnapshot = new ThreadLocal<ConfigSnapshot>();
   private final ThreadLocal<ZMenuRegistry> preparationMenuRegistry = new ThreadLocal<ZMenuRegistry>();

   public static ZaminShopPlugin getInstance() {
      return instance;
   }

   public static FoliaLib foliaLib() {
      return foliaLib;
   }

   public static PlatformScheduler scheduler() {
      return scheduler;
   }

   public ZaminConfig getConfigMain() {
      ConfigSnapshot override = this.preparationConfigSnapshot.get();
      return override == null ? this.configMain : override.getConfigMain();
   }

   public ZaminConfig getConfigLang() {
      ConfigSnapshot override = this.preparationConfigSnapshot.get();
      return override == null ? this.configLang : override.getConfigLang();
   }

   public ZaminConfig getConfigPriceModifiers() {
      ConfigSnapshot override = this.preparationConfigSnapshot.get();
      return override == null ? this.configPriceModifiers : override.getConfigPriceModifiers();
   }

   public ZaminConfig getConfigCurrency() {
      ConfigSnapshot override = this.preparationConfigSnapshot.get();
      return override == null ? this.configCurrency : override.getConfigCurrency();
   }

   public ZaminConfig getConfigOverwatcher() {
      ConfigSnapshot override = this.preparationConfigSnapshot.get();
      return override == null ? this.configOverwatcher : override.getConfigOverwatcher();
   }

   public ZaminConfig getConfigGuiSettings() {
      ConfigSnapshot override = this.preparationConfigSnapshot.get();
      return override == null ? this.configGuiSettings : override.getConfigGuiSettings();
   }

   public ZaminConfig getConfigShopDirectory() {
      ConfigSnapshot override = this.preparationConfigSnapshot.get();
      return override == null ? this.configShopDirectory : override.getConfigShopDirectory();
   }

   public ZaminConfig getConfigAmountSelector() {
      ConfigSnapshot override = this.preparationConfigSnapshot.get();
      return override == null ? this.configAmountSelector : override.getConfigAmountSelector();
   }

   public ZaminConfig getConfigBulkBuy() {
      ConfigSnapshot override = this.preparationConfigSnapshot.get();
      return override == null ? this.configBulkBuy : override.getConfigBulkBuy();
   }

   public ZaminConfig getConfigBulkSell() {
      ConfigSnapshot override = this.preparationConfigSnapshot.get();
      return override == null ? this.configBulkSell : override.getConfigBulkSell();
   }

   public ZaminConfig getConfigRecentMenu() {
      ConfigSnapshot override = this.preparationConfigSnapshot.get();
      return override == null ? this.configRecentMenu : override.getConfigRecentMenu();
   }

   public ZaminConfig getConfigFavoritesMenu() {
      ConfigSnapshot override = this.preparationConfigSnapshot.get();
      return override == null ? this.configFavoritesMenu : override.getConfigFavoritesMenu();
   }

   public ZaminConfig getConfigSearchMenu() {
      ConfigSnapshot override = this.preparationConfigSnapshot.get();
      return override == null ? this.configSearchMenu : override.getConfigSearchMenu();
   }

   public ZaminConfig getConfigSellGui() {
      ConfigSnapshot override = this.preparationConfigSnapshot.get();
      return override == null ? this.configSellGui : override.getConfigSellGui();
   }

   public ZaminConfig getConfigConfirmPurchaseMenu() {
      ConfigSnapshot override = this.preparationConfigSnapshot.get();
      return override == null ? this.configConfirmPurchaseMenu : override.getConfigConfirmPurchaseMenu();
   }

   public SellItemsCommand getSellCommand() {
      return this.sellCommand;
   }

   public ZaminShopCommand getShopCommand() {
      return this.shopCommand;
   }

   public DataManager getDataManager() {
      return this.dataManager;
   }

   public ShopConfigBundle getShopConfigs() {
      ConfigSnapshot override = this.preparationConfigSnapshot.get();
      return override == null ? this.shopConfigs : override.getShopConfigs();
   }

   public ShopWebhookService getShopWebhookService() {
      return this.webhookService;
   }

   public HelpChatPasteService getPasteService() {
      return this.pasteService;
   }

   public EconomyManager getEconomyManager() {
      return this.economyManager;
   }

   public ItemManager getItemManager() {
      return this.itemManager;
   }

   public PlayerManager getPlayerManager() {
      return this.playerManager;
   }

   public PriceModifierManager getPriceModifierManager() {
      return this.priceModifierManager;
   }

   public ShopFileManager getShopFileManager() {
      return this.shopFileManager;
   }

   public ShopManager getShopManager() {
      return this.shopManager;
   }

   public SpawnerManager getSpawnerManager() {
      return this.spawnerManager;
   }

   public SoundManager getSoundManager() {
      return this.soundManager;
   }

    public ShopTransactionService getTransactionService() {
      return this.transactionService;
   }

   /**
    * Returns the server load monitor used to gate new transactions during sustained lag.
    *
    * @return the active load monitor
    */
   public ServerLoadMonitor getServerLoadMonitor() {
      return this.serverLoadMonitor;
   }

   public OverwatcherService getOverwatcherService() {
      return this.overwatcherService;
   }

   public BlockLinkService getBlockLinkService() {
      return this.blockLinkService;
   }

   public CurrencySelectionService getCurrencySelectionService() {
      return this.currencySelectionService;
   }

   public SellLimitService getSellLimitService() {
      return this.sellLimitService;
   }

   public SuspiciousTransactionService getSuspiciousTransactionService() {
      return this.suspiciousTransactionService;
   }

   public RecentTransactionService getRecentTransactionService() {
      return this.recentTransactionService;
   }

   public SellGuiManager getSellGuiManager() {
      return this.sellGuiManager;
   }

   public FavoriteService getFavoriteService() {
      return this.favoriteService;
   }

   public PlaceholderContextService getPlaceholderContextService() {
      return this.placeholderContextService;
   }

   public ShopPlaceholderRegistry getShopPlaceholderRegistry() {
      if (this.shopPlaceholderRegistry == null) {
         this.shopPlaceholderRegistry = new ShopPlaceholderRegistry(this);
      }

      return this.shopPlaceholderRegistry;
   }

   public PlaceholderService getPlaceholderService() {
      if (this.placeholderService == null) {
         this.placeholderService = new PlaceholderService(this);
      }

      return this.placeholderService;
   }

   public LanguageManager getLanguageManager() {
      return this.languageManager;
   }

   /**
    * Returns the central player notification service.
    *
    * @return notification service used by commands, menus, and transactions
    */
   public NotificationService getNotificationService() {
      return this.notificationService;
   }

   public LanguageProvider getLanguageProvider() {
      return this.languageProvider;
   }

   public PermissionProviderBridge getPermissions() {
      return this.permissions;
   }

   public boolean hasPlaceholderExpansion() {
      return this.placeholderExpansion != null;
   }

   public ZaminShopPlaceholderExpansion getPlaceholderExpansion() {
      return this.placeholderExpansion;
   }

   public Gson getGson() {
      return this.gson;
   }

   public Metrics getMetrics() {
      return this.metrics;
   }

   public long getConfigSnapshotVersion() {
      return this.configSnapshotVersion;
   }

   public long getMenuRuntimeGeneration() {
      return this.menuRuntimeGeneration;
   }

   public ZMenuRegistry getMenuRegistry() {
      ZMenuRegistry override = this.preparationMenuRegistry.get();
      return override == null ? this.menuRegistry : override;
   }

   public void setMenuRegistry(ZMenuRegistry menuRegistry) {
      this.menuRegistry = menuRegistry;
   }

   public void replaceMenuRuntime(ZMenuRegistry menuRegistry) {
      SellGuiConfig preparedSellGuiConfig = SellGuiConfig.load(this, menuRegistry == null ? null : menuRegistry.get("sell"));
      CurrencySelectionTemplate preparedCurrencySelectionTemplate = CurrencySelectionTemplate.load(this.configCurrency == null ? null : this.configCurrency.getConfig());
      this.activateMenuRuntime(menuRegistry, preparedSellGuiConfig, preparedCurrencySelectionTemplate, false);
   }

   public void bumpMenuRuntimeGeneration() {
      ++this.menuRuntimeGeneration;
   }

   public SellGuiConfig getSellGuiRuntimeConfig() {
      return this.sellGuiRuntimeConfig;
   }

   public CurrencySelectionTemplate getCurrencySelectionTemplate() {
      return this.currencySelectionTemplate;
   }

   public ZaminShopLifecycle getLifecycle() {
      return this.lifecycle;
   }

   public GuiOwnedItemService getGuiOwnedItemService() {
      return this.guiOwnedItemService;
   }

   public MenuInputService getMenuInputService() {
      return this.menuInputService;
   }

   public MenuNavigationService getMenuNavigationService() {
      return this.menuNavigationService;
   }

   public MenuSettingsValidator getMenuSettingsValidator() {
      return this.menuSettingsValidator;
   }

   /**
    * Returns the embedded DeluxeMenus engine, or {@code null} before it was
    * started. Menus from {@code shops/menus/} only resolve while the engine is
    * up; a failed engine start never disables the shop itself.
    *
    * @return the managed engine instance, if present
    */
   public net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine getDeluxeMenusEngine() {
      return this.deluxeMenusEngine;
   }

   public String getBundledConfigProfile() {
      return this.bundledConfigProfile;
   }

   public boolean hasStartupFailed() {
      return this.startupFailed;
   }

   private void bootstrapPlugin() {
      instance = this;
      ZaminShopRuntime.setPlugin(this);
      foliaLib = new FoliaLib(this);
      scheduler = foliaLib.getScheduler();
      this.logger = this.getLogger();
      this.fileLogger = Logger.getLogger(Constants.LOGGER_FILE_NAME);
      this.gson = new Gson();
      this.metrics = new Metrics(this, BSTATS_PLUGIN_ID);
      ZaminShopMetrics.registerCharts(this.metrics, this);
      this.beginStartupLogCycle();
      this.createServices();
      this.load();
      this.initLogger();
      this.openDataStore();
      this.webhookService = new ShopWebhookService(
         this,
         new ShopWebhookRepository(this.dataManager),
         new HttpWebhookTransport(),
         this.gson
      );
      this.startWebhookDrainTask();
      this.favoriteService.initialize();
      this.recentTransactionService.initialize();
      this.itemManager.registerDefaultItemProviders();
      this.registerCoreListeners();
      this.registerMainCommand();
      this.reloadSellCommandRegistration();
      this.reloadWorthCommand();
   }

   private void createServices() {
      this.shopFileManager = new ShopFileManager(this);
      this.shopManager = new ShopManager(this);
      this.dynamicShopCommandRegistrar = new DynamicShopCommandRegistrar(this);
      this.configurableRootCommandRegistrar = new ConfigurableRootCommandRegistrar(this);
      this.economyManager = new EconomyManager(this);
      this.itemManager = new ItemManager(this);
      this.playerManager = new PlayerManager(this);
      this.pasteService = new HelpChatPasteService(this);
      this.priceModifierManager = new PriceModifierManager(this);
      this.spawnerManager = new SpawnerManager(this);
      this.soundManager = new SoundManager(this);
      this.serverLoadMonitor = new ServerLoadMonitor(this);
      this.transactionService = new ShopTransactionService(this);
      this.overwatcherService = new OverwatcherService(this);
      this.blockLinkService = new BlockLinkService(this);
      this.currencySelectionService = new CurrencySelectionService(this);
      this.sellLimitService = new SellLimitService(this);
      this.favoriteService = new FavoriteService(this);
      this.recentTransactionService = new RecentTransactionService(this);
      this.sellGuiManager = new SellGuiManager(this);
      this.suspiciousTransactionService = new SuspiciousTransactionService(this);
      this.placeholderContextService = new PlaceholderContextService(this);
      this.notificationService = new NotificationService();
      this.languageManager = new LanguageManager(this);
      this.guiOwnedItemService = new GuiOwnedItemService(this);
      this.menuNavigationService = new MenuNavigationService(this);
      this.menuInputService = new MenuInputService(this);
      this.lifecycleAuditReporter = new LifecycleAuditReporter(this);
      this.startupReporter = new ZaminShopStartupReporter(this);
      this.taskManager = new ZaminShopTaskManager(this);
      this.lifecycle = new ZaminShopLifecycle(this);
      Lang.setLanguageManager(this.languageManager);
      this.menuSettingsValidator = new MenuSettingsValidator(this);
   }

   private void openDataStore() {
      switch (Settings.databaseType) {
         case MYSQL:
            this.dataManager = new MySqlDataManager(this);
            break;
         case SQLITE:
            this.dataManager = new SqliteDataManager(this);
            break;
         default:
            throw new IllegalStateException("Unsupported database type in settings: " + Settings.databaseType);
      }

      this.dataManager.open();
      this.dataManager.setup();
   }

   private void startWebhookDrainTask() {
      this.webhookDrainTask = scheduler.runTimer(() -> {
         if (this.webhookService != null) {
            this.webhookService.drain();
         }
      }, 100L, 100L);
   }

   private void registerCoreListeners() {
      Bukkit.getPluginManager().registerEvents(new PlayerListener(this), this);
      Bukkit.getPluginManager().registerEvents(new EconomyServiceListener(this), this);
      if (net.zaminmc.zaminshop.bootstrap.listener.ModernItemPickupListener.isSupported()) {
         // 1.12+ fires the modern pickup event; the legacy event stays as a
         // fallback for 1.8-1.11 servers.
         Bukkit.getPluginManager().registerEvents(new net.zaminmc.zaminshop.bootstrap.listener.ModernItemPickupListener(this), this);
      }
      Bukkit.getPluginManager().registerEvents(new net.zaminmc.zaminshop.bootstrap.listener.HookLateLoadListener(this), this);
   }

   /**
    * Whether an enabling plugin is one ZaminShop integrates with, so the
    * late-load listener can trigger a hook refresh for it.
    */
   public boolean isHookedPluginName(String pluginName) {
      if (pluginName == null || pluginName.isEmpty()) {
         return false;
      }

      if (this.itemManager != null) {
         for (net.zaminmc.zaminshop.hook.item.ItemProvider provider : this.itemManager.getItemProviders()) {
            if (pluginName.equals(provider.getName())) {
               return true;
            }
         }
      }

      return net.zaminmc.zaminshop.util.HookedPluginNames.ECONOMY_PLUGINS.contains(pluginName);
   }

   /**
    * Re-runs hook setup after a hooked plugin enabled late. Each step is cheap
    * and no-ops when the hook is already active.
    */
   public void refreshHooksForLatePlugin(String pluginName) {
      if (!this.isEnabled()) {
         return;
      }

      if (this.itemManager != null) {
         this.itemManager.refreshProviderStatuses();
      }

      if (this.economyManager != null) {
         if (this.economyManager.hasPendingVaultRegistration()) {
            this.economyManager.refreshVaultProviderState();
         }

         this.economyManager.refreshLateLoadedProviders();
      }

      if ("PlaceholderAPI".equals(pluginName)) {
         this.setupPlaceholderApi();
      }

      if ("floodgate".equals(pluginName) && this.menuInputService != null) {
         this.menuInputService.rebuildFloodgateBridge();
      }

      if (this.spawnerManager != null && net.zaminmc.zaminshop.util.HookedPluginNames.SPAWNER_PLUGINS.contains(pluginName)) {
         this.spawnerManager.setup();
      }
   }

   private void registerMainCommand() {
      this.shopCommand = new ZaminShopCommand(this);
      this.shopTabCompleter = new ZaminShopTabCompleterService(this);
      scheduler.runNextTick((task) -> {
         if (this.getCommand("zaminshop") != null) {
            this.getCommand("zaminshop").setExecutor(this.shopCommand);
            this.getCommand("zaminshop").setTabCompleter(this.shopTabCompleter);
         }
      });
   }

   public void load() {
      ItemRuntimeSupport.refresh();
      ConfigSnapshot snapshot = this.loadAndNormalizeConfigSnapshot();
      this.activateConfigSnapshot(snapshot);
      this.shopFileManager.loadDefaultShopConfigs();
      ZMenuRegistry preparedMenuRegistry = ZMenuRegistry.load(this, this.menuRegistry);
      SellGuiConfig preparedSellGuiConfig = SellGuiConfig.load(this, preparedMenuRegistry == null ? null : preparedMenuRegistry.get("sell"));
      CurrencySelectionTemplate preparedCurrencySelectionTemplate = CurrencySelectionTemplate.load(this.configCurrency == null ? null : this.configCurrency.getConfig());
      this.activateMenuRuntime(preparedMenuRegistry, preparedSellGuiConfig, preparedCurrencySelectionTemplate, true);
      Settings.load();
      this.languageManager.reload(Settings.language);
      this.startDeluxeMenusEngine();
      this.startupFailed = false;
      this.taskManager.scheduleInitialShopsLoad();
   }

   public void loadAfterServerLoaded() {
      if (!this.isEnabled()) {
         return;
      }

      Bukkit.getPluginManager().callEvent(new ZaminShopPostEnableEvent());
      this.taskManager.cancelShopsLoadTask();
      this.reloadPluginState(true);
   }

   /**
    * Starts the embedded DeluxeMenus engine after settings and the ZMenu menu
    * registry are active. A failed engine start is logged but never disables
    * ZaminShop: the shop keeps running on its own ZMenu engine, and DeluxeMenus
    * menus only resolve while the engine is up.
    */
   private void startDeluxeMenusEngine() {
      try {
         File engineMenusDirectory = new File(this.getDataFolder(), "shops" + File.separator + "menus");
         if (this.deluxeMenusEngine == null) {
            this.deluxeMenusEngine = new net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine(this, engineMenusDirectory);
         }

         if (!this.deluxeMenusEngine.isStarted() && !this.deluxeMenusEngine.start()) {
            this.severe("The embedded DeluxeMenus engine failed to start; ZaminShop keeps running on its own menu engine.");
         }
      } catch (Throwable exception) {
         this.getLogger().log(Level.SEVERE, "Unexpected error while starting the embedded DeluxeMenus engine; ZaminShop keeps running on its own menu engine.", exception);
         this.deluxeMenusEngine = null;
      }
   }

   private void stopDeluxeMenusEngine() {
      if (this.deluxeMenusEngine == null) {
         return;
      }

      try {
         this.deluxeMenusEngine.stop();
      } catch (Throwable exception) {
         this.getLogger().log(Level.WARNING, "Failed to stop the embedded DeluxeMenus engine cleanly.", exception);
      }
      this.deluxeMenusEngine = null;
   }

   private void reloadSellCommandRegistration() {
      if (this.configurableRootCommandRegistrar == null) {
         return;
      }

      SettingsSnapshot settingsSnapshot = Settings.getSnapshot();
      CommandSettings commandSettings = settingsSnapshot == null ? null : settingsSnapshot.getCommandSettings();
      this.configurableRootCommandRegistrar.unregister("sell");
      if (commandSettings == null ? Settings.disableCommandSell : !commandSettings.isSellCommandEnabled()) {
         this.sellCommand = null;
         return;
      }

      List<String> labels = commandSettings == null ? Settings.sellCommandLabels : commandSettings.getSellCommandLabels();
      this.sellCommand = new SellItemsCommand(this);
      this.configurableRootCommandRegistrar.reload(
         "sell",
         labels,
         "Sell items through ZaminShop",
         "/" + (labels.isEmpty() ? "sell" : labels.get(0)) + " <hand|all>",
         this.sellCommand,
         this.sellCommand
      );
   }

   private void reloadWorthCommand() {
      if (this.configurableRootCommandRegistrar == null) {
         return;
      }

      SettingsSnapshot settingsSnapshot = Settings.getSnapshot();
      CommandSettings commandSettings = settingsSnapshot == null ? null : settingsSnapshot.getCommandSettings();
      this.configurableRootCommandRegistrar.unregister("worth");
      List<String> labels = commandSettings == null ? Settings.worthCommandLabels : commandSettings.getWorthCommandLabels();
      boolean enabled = commandSettings == null ? Settings.worthCommandEnabled : commandSettings.isWorthCommandEnabled();
      if (!enabled || labels.isEmpty() || this.shopCommand == null) {
         this.worthCommand = null;
         return;
      }

      this.worthCommand = new WorthCommand();
      this.configurableRootCommandRegistrar.reload(
         "worth",
         labels,
         "Check item worth through ZaminShop",
         "/" + labels.get(0),
         this.worthCommand,
         this.worthCommand
      );
   }

   public boolean reloadPluginState() {
      return this.reloadPluginState(false);
   }

   public boolean reloadPluginState(boolean startupPhase) {
      ReloadResult result = this.lifecycle.reloadFull(startupPhase);
      if (result != null && result.isSuccess()) {
         this.taskManager.schedulePendingVaultRefresh();
      } else {
         this.taskManager.cancelPendingVaultRefresh();
      }
      return result != null && result.isSuccess();
   }

   private void logStartupSummary(boolean startupPhase) {
      this.startupReporter.logStartupSummary(startupPhase);
   }

   private void gracefullyDisablePlugin() {
      this.warning(Lang.WARN_STARTUP_VALIDATION_DISABLE.toString());
      Bukkit.getPluginManager().disablePlugin(this);
   }

   private ConfigSnapshot createConfigSnapshot() {
      String configResource = "config.yml";
      String guiResourceDirectory = "shops";
      ZaminConfig mainConfig = new ZaminConfig(this, "config.yml", configResource);
      return new ConfigSnapshot(
         configResource,
         guiResourceDirectory,
         mainConfig,
         null,
         new ZaminConfig(this, "pricemodifiers.yml"),
         new ZaminConfig(this, "currency.yml"),
         null,
         new ZaminConfig(this, "gui-settings.yml", "gui-settings.yml"),
         null,
         new ZaminConfig(this, "shops/shared_menus/amount-selectors/default.yml", "shops/shared_menus/amount-selectors/default.yml"),
         new ZaminConfig(this, "shops/shared_menus/bulk-buy/default.yml", "shops/shared_menus/bulk-buy/default.yml"),
         new ZaminConfig(this, "shops/shared_menus/bulk-sell/default.yml", "shops/shared_menus/bulk-sell/default.yml"),
         new ZaminConfig(this, "menus/recent_menu.yml", "menus/recent_menu.yml"),
         new ZaminConfig(this, "menus/favorites_menu.yml", "menus/favorites_menu.yml"),
         new ZaminConfig(this, "menus/search_menu.yml", "menus/search_menu.yml"),
         new ZaminConfig(this, "menus/sell_menu.yml", "menus/sell_menu.yml"),
         new ZaminConfig(this, "shops/shared_menus/purchase-confirmation/default.yml", "shops/shared_menus/purchase-confirmation/default.yml"),
         new ShopConfigBundle(this, mainConfig)
      );
   }

   private ConfigSnapshot loadAndNormalizeConfigSnapshot() {
      return this.createConfigSnapshot();
   }

   public void beginLifecycleReload(boolean startupPhase) {
      this.beginStartupLogCycle();
      this.startupPhaseMode = startupPhase;
      if (startupPhase) {
         this.information("Loading configuration...");
      }

      this.economyStateBeforeReload = this.economyManager == null ? null : this.economyManager.captureState();
      ItemRuntimeSupport.refresh();
      if (this.placeholderContextService != null) {
         this.placeholderContextService.clearAll();
      }

      if (this.notificationService != null) {
         this.notificationService.clearAll();
      }
       if (this.menuInputService != null) {
          this.menuInputService.shutdown();
       }
   }

   public void finishLifecycleReload() {
      this.startupLogActive = false;
      this.startupPhaseMode = false;
   }

   public boolean prepareEconomyForReload() {
      boolean ready = this.economyManager.setup();
      if (!ready) {
         this.restoreEconomyReloadState();
      }
      return ready;
   }

   public void markStartupFailed(boolean startupFailed) {
      this.startupFailed = startupFailed;
   }

   public RuntimeState captureRuntimeState() {
      return new RuntimeState(
         this.activeConfigSnapshot,
         this.menuRegistry,
         this.sellGuiRuntimeConfig,
         this.currencySelectionTemplate,
         Settings.getSnapshot(),
         this.shopManager == null ? null : this.shopManager.getReloadService().captureCurrentRuntime(),
         null,
         this.shopManager != null && this.shopManager.areShopsLoaded()
      );
   }

   public RuntimeState prepareFullRuntime(RuntimeState previousRuntime) {
      ConfigSnapshot snapshot = this.loadAndNormalizeConfigSnapshot();
      RuntimeState activeRuntime = previousRuntime == null ? this.captureRuntimeState() : previousRuntime;
      SettingsSnapshot preparedSettingsSnapshot = Settings.loadSnapshot(snapshot).getSnapshot();
      return this.withCandidatePreparationState(snapshot, preparedSettingsSnapshot, () -> {
         this.shopFileManager.loadDefaultShopConfigs();
         ZMenuRegistry previousMenuRegistry = activeRuntime == null ? this.menuRegistry : activeRuntime.getMenuRegistry();
         ZMenuRegistry preparedMenuRegistry = ZMenuRegistry.load(this, previousMenuRegistry);
         return this.withCandidateMenuRegistry(preparedMenuRegistry, () -> {
            SellGuiConfig preparedSellGuiConfig = SellGuiConfig.load(this, preparedMenuRegistry == null ? null : preparedMenuRegistry.get("sell"));
            CurrencySelectionTemplate preparedCurrencySelectionTemplate = CurrencySelectionTemplate.load(this.getConfigCurrency() == null ? null : this.getConfigCurrency().getConfig());
            this.itemManager.setup();
            this.spawnerManager.setup();
            Settings.loadItemStacks(snapshot);
            ServerCapabilities capabilities = new ServerCapabilityDetector().detect();
            ConfigCompatibilityReport compatibilityReport = new ConfigCompatibilityValidator(this, capabilities).validate();
            if (!this.menuSettingsValidator.validateMenus()) {
               MenuValidationReport menuReport = this.menuSettingsValidator.getLastReport();
               this.lifecycleAuditReporter.report(
                  compatibilityReport,
                  menuReport,
                  null,
                  java.util.Collections.<net.zaminmc.zaminshop.service.overwatcher.OverwatcherFinding>emptyList()
               );
               throw new RuntimePreparationException("Menu validation failed.", null, menuReport, null);
            }

            ShopReloadService.PreparedShopRuntime preparedShopRuntime = this.shopManager.getReloadService().prepareFullRuntime();
            if (preparedShopRuntime.getReport().hasErrors()) {
               throw new RuntimePreparationException("Shop runtime preparation failed.", preparedShopRuntime.getReport(), null, null);
            }

            return new RuntimeState(
               snapshot,
               preparedMenuRegistry,
               preparedSellGuiConfig,
               preparedCurrencySelectionTemplate,
               preparedSettingsSnapshot,
               preparedShopRuntime,
               compatibilityReport,
               true
            );
         });
      });
   }

   public void activatePreparedRuntime(RuntimeState runtimeState, boolean startupPhase) {
      if (runtimeState == null) {
         throw new IllegalArgumentException("runtimeState");
      }

      this.activateConfigSnapshot(runtimeState.getSnapshot());
      Settings.load(runtimeState.getSettingsSnapshot());
      this.serverLoadMonitor.start();
      this.setupPermissions();
      this.setupLanguage();
      this.setupPlaceholderApi();
      this.activateMenuRuntime(runtimeState.getMenuRegistry(), runtimeState.getSellGuiRuntimeConfig(), runtimeState.getCurrencySelectionTemplate(), false);
      this.shopManager.getReloadService().activateFullRuntime(runtimeState.getShopRuntime());
      this.refreshAfterScopedReload();
      this.reloadSellCommandRegistration();
      this.reloadWorthCommand();
      this.overwatcherService.analyze(this.shopManager);
      this.lifecycleAuditReporter.report(
         runtimeState.getCompatibilityReport(),
         this.menuSettingsValidator.getLastReport(),
         this.shopManager.getLastLoadReport(),
         this.overwatcherService.getFindings()
      );
      this.priceModifierManager.loadPriceModifiers();
      this.soundManager.loadSounds();
      this.auditCommandAliases();
      this.closeManagedMenusAndSanitizePlayers();
      ++this.menuRuntimeGeneration;
      ++this.configSnapshotVersion;
      this.activeConfigSnapshot = runtimeState.getSnapshot();
      this.logStartupSummary(startupPhase);
      this.schedulePendingVaultRefresh();
      this.economyStateBeforeReload = null;
   }

   public void restoreRuntimeState(RuntimeState runtimeState, boolean hadStartupFailed) {
      this.restoreEconomyReloadState();
      if (runtimeState == null || runtimeState.getSnapshot() == null) {
         this.startupFailed = hadStartupFailed;
         return;
      }

      this.restorePreviousSnapshot(runtimeState.getSnapshot());
      this.restoreMenuRuntime(runtimeState.getMenuRegistry(), runtimeState.getSellGuiRuntimeConfig(), runtimeState.getCurrencySelectionTemplate());
      if (runtimeState.getShopRuntime() != null) {
         this.shopManager.getReloadService().activateFullRuntime(runtimeState.getShopRuntime());
      }
      this.refreshAfterScopedReload();
      this.reloadSellCommandRegistration();
      this.reloadWorthCommand();
      this.overwatcherService.analyze(this.shopManager);
      this.priceModifierManager.loadPriceModifiers();
      this.soundManager.loadSounds();
      this.auditCommandAliases();
      this.startupFailed = hadStartupFailed;
   }

   private void restoreEconomyReloadState() {
      if (this.economyManager != null && this.economyStateBeforeReload != null) {
         this.economyManager.restoreState(this.economyStateBeforeReload);
      }
      this.economyStateBeforeReload = null;
   }

   public void refreshAfterScopedReload() {
      this.blockLinkService.reload();
      this.currencySelectionService.clearAll();
      if (this.dynamicShopCommandRegistrar != null && this.shopCommand != null && this.shopTabCompleter != null) {
         this.dynamicShopCommandRegistrar.reload(this.shopManager.getShopCatalog(), this.menuRegistry, this.shopManager.shops, this.shopCommand, this.shopTabCompleter);
      }
   }

   private void activateConfigSnapshot(ConfigSnapshot snapshot) {
      this.activeConfigSnapshot = snapshot;
      this.bundledConfigProfile = snapshot.getBundledConfigProfile();
      this.bundledGuiProfile = snapshot.getBundledGuiProfile();
      this.configMain = snapshot.getConfigMain();
      this.configLang = snapshot.getConfigLang();
      this.configPriceModifiers = snapshot.getConfigPriceModifiers();
      this.configCurrency = snapshot.getConfigCurrency();
      this.configOverwatcher = snapshot.getConfigOverwatcher();
      this.configGuiSettings = snapshot.getConfigGuiSettings();
      this.configShopDirectory = snapshot.getConfigShopDirectory();
      this.configAmountSelector = snapshot.getConfigAmountSelector();
      this.configBulkBuy = snapshot.getConfigBulkBuy();
      this.configBulkSell = snapshot.getConfigBulkSell();
      this.configRecentMenu = snapshot.getConfigRecentMenu();
      this.configFavoritesMenu = snapshot.getConfigFavoritesMenu();
      this.configSearchMenu = snapshot.getConfigSearchMenu();
      this.configSellGui = snapshot.getConfigSellGui();
      this.configConfirmPurchaseMenu = snapshot.getConfigConfirmPurchaseMenu();
      this.shopConfigs = snapshot.getShopConfigs();
      this.applySettingsFiles(snapshot);
   }

   // Candidate preparation must be able to read the staged config bundle without
   // leaking it into the active runtime after validation fails.
   private <T> T withCandidatePreparationState(ConfigSnapshot snapshot, SettingsSnapshot settingsSnapshot, java.util.concurrent.Callable<T> action) {
      RuntimeState previousRuntime = this.captureRuntimeState();
      try {
         this.preparationConfigSnapshot.set(snapshot);
         Settings.load(settingsSnapshot);
         return action.call();
      } catch (RuntimeException exception) {
         throw exception;
      } catch (Exception exception) {
         throw new RuntimePreparationException("Failed to prepare candidate runtime state.", null, null, exception);
      } finally {
         this.preparationConfigSnapshot.remove();
         this.restorePreparationState(previousRuntime);
      }
   }

   private <T> T withCandidateMenuRegistry(ZMenuRegistry candidateMenuRegistry, java.util.concurrent.Callable<T> action) {
      try {
         this.preparationMenuRegistry.set(candidateMenuRegistry);
         return action.call();
      } catch (RuntimeException exception) {
         throw exception;
      } catch (Exception exception) {
         throw new RuntimePreparationException("Failed to prepare candidate menu runtime.", null, null, exception);
      } finally {
         this.preparationMenuRegistry.remove();
      }
   }

   private void restorePreparationState(RuntimeState runtimeState) {
      if (runtimeState == null || runtimeState.getSnapshot() == null) {
         return;
      }

      this.applySettingsFiles(runtimeState.getSnapshot());
      if (runtimeState.getSettingsSnapshot() != null) {
         Settings.load(runtimeState.getSettingsSnapshot());
      } else {
         Settings.load();
      }
   }

   private void activateMenuRuntime(ZMenuRegistry menuRegistry, SellGuiConfig sellGuiRuntimeConfig, CurrencySelectionTemplate currencySelectionTemplate, boolean incrementGeneration) {
      this.menuRegistry = menuRegistry;
      this.sellGuiRuntimeConfig = sellGuiRuntimeConfig;
      this.currencySelectionTemplate = currencySelectionTemplate;
      if (incrementGeneration) {
         ++this.menuRuntimeGeneration;
      }
   }

   private void restoreMenuRuntime(ZMenuRegistry menuRegistry, SellGuiConfig sellGuiRuntimeConfig, CurrencySelectionTemplate currencySelectionTemplate) {
      this.activateMenuRuntime(menuRegistry, sellGuiRuntimeConfig, currencySelectionTemplate, false);
   }

   private void restorePreviousSnapshot(ConfigSnapshot snapshot) {
      if (!this.isEnabled()) {
         return;
      }

      this.activateConfigSnapshot(snapshot);
      Settings.load();
      this.languageManager.reload(Settings.language);
      this.setupPermissions();
      this.setupLanguage();
      this.setupPlaceholderApi();
      this.itemManager.setup();
      this.spawnerManager.setup();
      Settings.loadItemStacks();
      this.shopFileManager.loadDefaultShopConfigs();
      this.startupFailed = false;
   }

   public void initLogger() {
      if (Settings.logToFile) {
         File logFile = FileUtils.loadFile("shop.log");
         FileHandler fileHandler = null;

         try {
            fileHandler = new FileHandler(logFile.getAbsolutePath(), true);
         } catch (IOException exception) {
            this.getLogger().log(Level.WARNING, "Failed to initialize transaction file logger: " + logFile.getAbsolutePath(), exception);
            return;
         }

         fileHandler.setFormatter(new LogFormatter());
         this.handler = fileHandler;
         this.fileLogger.addHandler(fileHandler);
         this.fileLogger.setUseParentHandlers(false);
         this.debug("File transaction logging enabled: " + logFile.getAbsolutePath());
      }

   }

   public void onDisable() {
      if (this.logger != null) {
         this.information("Shutdown", "stopping runtime services");
      }

      this.stopDeluxeMenusEngine();

      // bStats 3.x metrics stop with the server; there is no explicit shutdown hook.

      if (this.dynamicShopCommandRegistrar != null) {
         this.dynamicShopCommandRegistrar.unregisterAll();
      }
      if (this.configurableRootCommandRegistrar != null) {
         this.configurableRootCommandRegistrar.unregisterAll();
      }

      this.teardownPlaceholderApi();

      if (this.transactionService != null) {
         this.transactionService.getLockService().clear();
      }

      if (this.webhookDrainTask != null) {
         scheduler.cancelTask(this.webhookDrainTask);
         this.webhookDrainTask = null;
      }
      this.cancelPendingVaultRefresh();
      if (this.webhookService != null) {
         this.webhookService.shutdown();
      }
      if (this.pasteService != null) {
         this.pasteService.shutdown();
      }

      if (this.blockLinkService != null) {
         this.blockLinkService.clearAllPending();
      }
      if (this.currencySelectionService != null) {
         this.currencySelectionService.clearAll();
      }
      if (this.menuInputService != null) {
         this.menuInputService.clearAll();
      }
      if (this.menuNavigationService != null) {
         this.menuNavigationService.clearAll();
      }

      if (this.serverLoadMonitor != null) {
         this.serverLoadMonitor.stop();
      }

      this.closeManagedMenusAndSanitizePlayers();

      if (this.sellGuiManager != null) {
         this.sellGuiManager.clearSessions();
      }

      if (this.spawnerManager != null) {
         this.spawnerManager.shutdown();
      }

      if (this.sellLimitService != null) {
         this.sellLimitService.shutdown();
      }

      if (this.favoriteService != null) {
         this.favoriteService.shutdown();
      }

      if (this.recentTransactionService != null) {
         this.recentTransactionService.shutdown();
      }

      if (this.suspiciousTransactionService != null) {
         this.suspiciousTransactionService.clearAll();
      }

      if (this.placeholderContextService != null) {
         this.placeholderContextService.clearAll();
      }

      if (this.dataManager != null) {
         this.dataManager.shutdown();
      }

      if (this.handler != null) {
         for(Handler handler : this.fileLogger.getHandlers()) {
            handler.close();
            this.fileLogger.removeHandler(handler);
         }
      }

      if (this.logger != null) {
         this.success("Shutdown", "ZaminShop stopped");
      }

   }

   public void severe(String message) {
      if (this.startupLogActive) {
         ++this.startupErrorCount;
      }

      this.logger.severe(message);
   }

   public void warning(String message) {
      if (this.startupLogActive) {
         ++this.startupWarningCount;
      }

      this.logger.warning(message);
   }

   public void info(String message) {
      this.logger.info(message);
   }

   public void success(String component, String message) {
      this.success(this.joinLogParts(component, message));
   }

   public void success(String message) {
      this.logger.info(message);
   }

   public void information(String component, String message) {
      this.information(this.joinLogParts(component, message));
   }

   public void information(String message) {
      this.logger.info(message);
   }

   public void warningStatus(String component, String message) {
      this.warningStatus(this.joinLogParts(component, message));
   }

   public void warningStatus(String message) {
      if (this.startupLogActive) {
         ++this.startupWarningCount;
      }
      this.logger.warning(message);
   }

   public void failure(String component, String message) {
      this.failure(this.joinLogParts(component, message));
   }

   public void failure(String message) {
      if (this.startupLogActive) {
         ++this.startupErrorCount;
      }
      this.logger.severe(message);
   }

   public void log(String message) {
      this.logger.info(message);
   }

   public void debug(String message) {
      if (Settings.debug) {
         this.logger.info(message);
      }
   }

   private void phase(String phase, String detail) {
      if (this.startupPhaseMode) {
         this.information(this.joinLogParts(phase, detail));
      } else {
         this.debug(phase + " | " + detail);
      }
   }

   private int countReadyItemProviders() {
      int count = 0;
      if (this.itemManager != null) {
         for (net.zaminmc.zaminshop.hook.item.ItemProvider provider : this.itemManager.getItemProviders()) {
            if (provider != null && provider.isReady()) {
               count++;
            }
         }
      }
      return count;
   }

   private String joinLogParts(String component, String message) {
      String safeComponent = component == null || component.trim().isEmpty() ? "ZaminShop" : component.trim();
      String safeMessage = message == null ? "" : message.trim();
      if (safeMessage.isEmpty()) {
         return safeComponent;
      }
      return safeComponent + ": " + safeMessage;
   }

   private String describeWebhookStatus() {
      if (this.shopConfigs == null) {
         return "not loaded";
      }

      java.util.List<String> services = new java.util.ArrayList<String>();
      services.add("shop on");
      services.add("webhooks " + enabledLabel(this.shopConfigs.getWebhooks().getConfig().getBoolean("enabled", false)));
      return String.join(" | ", services);
   }

   private static String enabledLabel(boolean enabled) {
      return enabled ? "on" : "off";
   }

   /**
    * Builds a live bounded health report for administrative diagnostics.
    *
    * @return formatted diagnostic lines
    */
   public List<String> buildDiagnosticsReport() {
      List<String> lines = new ArrayList<>();
      ShopLoadReport shops = this.shopManager == null ? null : this.shopManager.getLastLoadReport();
      LifecycleHealthReport health = this.lifecycleAuditReporter == null
         ? new LifecycleHealthReport(0, 0, 0, 0)
         : this.lifecycleAuditReporter.getLastReport();
      lines.add("ZaminShop " + this.getDescription().getVersion() + " diagnostics");
      lines.add("Status: " + (this.startupFailed ? "UNAVAILABLE" : "READY")
         + " | snapshot " + this.configSnapshotVersion);
      lines.add("Platform: " + this.describeServerLabel() + " | Java " + System.getProperty("java.version")
         + " | scheduler " + this.describeSchedulerMode());
      String economy = this.economyManager == null || this.economyManager.getEnabledEconomyProviders().isEmpty()
         ? "none"
         : this.economyManager.getDefaultEconomyProvider().getName();
      String permission = this.permissions == null ? "Bukkit" : this.permissions.getProviderName();
      lines.add("Providers: economy " + economy + " | permissions " + permission
         + " | placeholders " + (this.placeholderExpansion == null ? "inactive" : "active")
         + " | items " + this.countReadyItemProviders());
      if (shops != null) {
         lines.add("Content: " + net.zaminmc.zaminshop.util.StringUtils.pluralize(this.shopManager.shops.size(), "category") + " | "
            + net.zaminmc.zaminshop.util.StringUtils.pluralize(shops.getLoadedShops(), "shop") + " | " + net.zaminmc.zaminshop.util.StringUtils.pluralize(shops.getLoadedItems(), "item") + " | "
            + net.zaminmc.zaminshop.util.StringUtils.pluralize(shops.getSkippedShops() + shops.getSkippedItems(), "skipped entry"));
      }
      lines.add("Configuration: " + net.zaminmc.zaminshop.util.StringUtils.pluralize(health.getValidationErrors(), "error") + ", "
         + net.zaminmc.zaminshop.util.StringUtils.pluralize(health.getValidationWarnings(), "warning"));
      lines.add("Price safety: " + (Settings.overwatcherEnabled ? "enabled" : "disabled")
         + " | " + net.zaminmc.zaminshop.util.StringUtils.pluralize(health.getCriticalFindings(), "critical finding") + ", "
         + net.zaminmc.zaminshop.util.StringUtils.pluralize(health.getOverwatcherWarnings(), "warning"));
      int activeTransactions = this.transactionService == null
         ? 0
         : this.transactionService.getLockService().getActiveLockCount();
      lines.add("Runtime: " + net.zaminmc.zaminshop.util.StringUtils.pluralize(activeTransactions, "active transaction") + " | debug "
         + (Settings.debug ? "enabled" : "disabled"));
      return lines;
   }

   public boolean isStartupPhaseMode() {
      return this.startupPhaseMode;
   }

   public void logTransaction(String message) {
      if (Settings.logToFile) {
         this.fileLogger.info(message);
      }

      if (Settings.logToConsole) {
         this.logger.info(message);
      }

   }

   private void setupLanguage() {
      if (PluginUtils.isPluginInstalledAndEnabled(Constants.PLUGIN_LANGUTILS)) {
         try {
            this.languageProvider = new LanguageLanguageUtilsProvider();
            this.announceHook("LangUtils", "localized item names enabled");
         } catch (RuntimeException | LinkageError exception) {
            this.warning(Lang.WARN_LANGUAGE_PROVIDER_UNAVAILABLE.format("%reason%", exception.getClass().getSimpleName()));
            this.languageProvider = null;
         }
      } else {
         this.languageProvider = null;
      }
   }

   public boolean enableLanguage() {
      return this.languageProvider != null;
   }

   private void setupPermissions() {
      this.permissions = PermissionProviderBridge.detect(this.getServer());

      if (this.enablePermissions()) {
         this.announceHook(this.permissions.getProviderName(), "permission service enabled");
      }

   }

   public boolean enablePermissions() {
      return this.permissions != null;
   }

   private void setupPlaceholderApi() {
      if (this.placeholderExpansion != null) {
         return;
      }

      if (PluginUtils.isPluginInstalledAndEnabled(Constants.PLUGIN_PLACEHOLDERAPI)) {
         try {
            ZaminShopPlaceholderExpansion expansion = new ZaminShopPlaceholderExpansion(this);
            if (!expansion.register()) {
               this.warning(Lang.WARN_PLACEHOLDER_REGISTRATION_FAILED.toString());
               return;
            }
            this.placeholderExpansion = expansion;
            this.announceHook("PlaceholderAPI", "ZaminShop placeholders enabled");
         } catch (Throwable exception) {
            this.placeholderExpansion = null;
            this.warning(Lang.WARN_PLACEHOLDER_REGISTRATION_FAILED.toString());
            this.getLogger().log(java.util.logging.Level.SEVERE, "Failed to register PlaceholderAPI expansion", exception);
         }
      }
   }

   private void teardownPlaceholderApi() {
      if (this.placeholderExpansion != null) {
         try {
            this.placeholderExpansion.unregister();
         } catch (Throwable ex) {
            // Unregistering PlaceholderAPI expansion is best-effort during teardown
            if (Settings.debug) {
               this.getLogger().log(Level.FINE, "Failed to unregister PlaceholderAPI expansion cleanly", ex);
            }
         }

         this.placeholderExpansion = null;
      }
   }

   private void announceHook(String providerName, String capability) {
      String key = providerName + ':' + capability;
      if (this.announcedHooks.add(key)) {
         this.debug("Integration | " + providerName + ": " + capability);
      }
   }

   private void cancelShopsLoadTask() {
      if (this.taskManager != null) {
         this.taskManager.cancelShopsLoadTask();
      }
   }

   public void refreshVaultEconomyProvider() {
      if (this.taskManager != null) {
         this.taskManager.refreshVaultEconomyProvider();
      }
   }

   private void schedulePendingVaultRefresh() {
      if (this.taskManager != null) {
         this.taskManager.schedulePendingVaultRefresh();
      }
   }

   private void cancelPendingVaultRefresh() {
      if (this.taskManager != null) {
         this.taskManager.cancelPendingVaultRefresh();
      }
   }

   public void onEnable() {
      this.bootstrapPlugin();
   }

   private String describeSchedulerMode() {
      return this.startupReporter.describeSchedulerMode();
   }

   public String getSchedulerModeName() {
      return this.startupReporter == null ? "Unknown" : this.startupReporter.getSchedulerModeName();
   }

   private String describeServerLabel() {
      return this.startupReporter.describeServerLabel();
   }

   private void beginStartupLogCycle() {
      this.startupStartedAtNanos = System.nanoTime();
      this.startupWarningCount = 0;
      this.startupErrorCount = 0;
      this.startupLogActive = true;
   }

   long getStartupStartedAtNanos() {
      return this.startupStartedAtNanos;
   }

   int getStartupWarningCount() {
      return this.startupWarningCount;
   }

   int getStartupErrorCount() {
      return this.startupErrorCount;
   }

   private String buildStartupSummaryCounts() {
      return this.startupReporter == null ? "" : this.startupReporter.buildStartupSummaryCounts();
   }

   public int getPendingVaultRefreshTaskCount() {
      return this.taskManager == null ? 0 : this.taskManager.getPendingVaultRefreshTaskCount();
   }

   private void auditCommandAliases() {
      File commandsFile = new File("commands.yml");
      if (!commandsFile.exists()) {
         return;
      }

      YamlLoader.Result loadResult = YamlLoader.load(commandsFile);
      for(String warning : loadResult.getWarnings()) {
         this.warning("commands.yml: " + warning);
      }
      if (!loadResult.hasConfiguration()) {
         this.warning("commands.yml could not be checked for command alias problems. " + loadResult.getError());
         return;
      }

      YamlConfiguration commandsConfig = loadResult.getConfiguration();
      ConfigurationSection aliasesSection = commandsConfig.getConfigurationSection("aliases");
      if (aliasesSection == null) {
         return;
      }

      for(String alias : aliasesSection.getKeys(false)) {
         Object rawAliasValue = aliasesSection.get(alias);
         if (rawAliasValue != null) {
            List<String> configuredCommands = new ArrayList<>();
            if (rawAliasValue instanceof String) {
               configuredCommands.add((String)rawAliasValue);
            } else if (rawAliasValue instanceof List) {
               for(Object commandValue : (List)rawAliasValue) {
                  if (commandValue != null) {
                     configuredCommands.add(String.valueOf(commandValue));
                  }
               }
            }

            List<String> missingCommands = new ArrayList<>();

            for(String configuredCommand : configuredCommands) {
               String commandName = configuredCommand == null ? "" : configuredCommand.trim();
               if (!commandName.isEmpty()) {
                  int spaceIndex = commandName.indexOf(32);
                  if (spaceIndex >= 0) {
                     commandName = commandName.substring(0, spaceIndex);
                  }

                  if (!PluginUtils.isCommandRegistered(commandName)) {
                     missingCommands.add(commandName);
                  }
               }
            }

            if (!missingCommands.isEmpty()) {
               this.warnWithDetails("command alias '" + alias + "' was not registered.", "missing command " + (missingCommands.size() == 1 ? "'" + (String)missingCommands.get(0) + "'" : missingCommands.toString()), "install the plugin providing the missing command or remove this alias from commands.yml.");
            }
         }
      }

   }

   private void applySettingsFiles(ConfigSnapshot snapshot) {
      Settings.setConfig(snapshot.getConfigMain());
      Settings.setFeatureConfigs(snapshot.getConfigCurrency());
      Settings.setGuiConfigs(
         snapshot.getConfigGuiSettings(),
         snapshot.getConfigShopDirectory(),
         snapshot.getConfigAmountSelector(),
         snapshot.getConfigBulkBuy(),
         snapshot.getConfigBulkSell()
      );
   }

   public void warnWithDetails(String message, String reason, String fix) {
      this.warningStatus("Configuration", message + " | cause: " + reason + " | fix: " + fix);
   }

   private void closeManagedMenusAndSanitizePlayers() {
      for(org.bukkit.entity.Player player : Bukkit.getOnlinePlayers()) {
         org.bukkit.inventory.Inventory topInventory = InventoryViewAccess.getTopInventory(player);
         if (this.sellGuiManager != null && this.sellGuiManager.isSellGui(topInventory)) {
            player.closeInventory();
         } else if (this.playerManager != null && this.playerManager.isPlayerLoaded(player)) {
            try {
               net.zaminmc.zaminshop.service.player.PlayerData playerData = this.playerManager.getPlayerData(player);
               if (playerData.hasOpenMenu()) {
                  playerData.getOpenMenu().markClosed();
                  playerData.resetOpenMenu();
                  player.closeInventory();
               }
            } catch (net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException ignored) {
            }
         }

         if (this.guiOwnedItemService != null) {
            this.guiOwnedItemService.sanitizePlayerInventory(player);
         }
      }
   }
}

