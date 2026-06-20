package com.zamin.zaminshop.bootstrap;

import com.google.gson.Gson;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import com.zamin.zaminshop.bootstrap.metrics.ZaminShopMetrics;
import com.zamin.zaminshop.command.DynamicShopCommandRegistrar;
import com.zamin.zaminshop.command.SellItemsCommand;
import com.zamin.zaminshop.command.ZaminShopCommand;
import com.zamin.zaminshop.command.ZaminShopTabCompleterService;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.config.ConfigSnapshot;
import com.zamin.zaminshop.config.canonical.ConfigMigrationService;
import com.zamin.zaminshop.common.support.BConfig;
import com.zamin.zaminshop.config.yaml.YamlLoadAssistant;
import com.zamin.zaminshop.data.DataManager;
import com.zamin.zaminshop.data.MySqlDataManager;
import com.zamin.zaminshop.data.SqliteDataManager;
import com.zamin.zaminshop.service.economy.EconomyManager;
import com.zamin.zaminshop.event.ZaminShopPostEnableEvent;
import com.zamin.zaminshop.service.favorite.FavoriteService;
import com.zamin.zaminshop.service.item.ItemManager;
import com.zamin.zaminshop.bootstrap.listener.PlayerListener;
import com.zamin.zaminshop.bootstrap.lifecycle.LifecycleTaskSupport;
import com.zamin.zaminshop.service.modifier.PriceModifierManager;
import com.zamin.zaminshop.service.language.LanguageManager;
import com.zamin.zaminshop.service.placeholder.PlaceholderContextService;
import com.zamin.zaminshop.service.player.PlayerManager;
import com.zamin.zaminshop.service.transaction.ShopTransactionService;
import com.zamin.zaminshop.service.risk.RiskGuardService;
import com.zamin.zaminshop.service.limit.SellLimitService;
import com.zamin.zaminshop.service.recent.RecentTransactionService;
import com.zamin.zaminshop.service.suspicious.SuspiciousTransactionService;
import com.zamin.zaminshop.gui.sell.SellGuiManager;
import com.zamin.zaminshop.gui.menu.GuiOwnedItemService;
import com.zamin.zaminshop.gui.menu.ZMenuRegistry;
import com.zamin.zaminshop.hook.placeholder.ZaminShopPlaceholderExpansion;
import com.zamin.zaminshop.hook.language.LanguageLanguageUtilsProvider;
import com.zamin.zaminshop.hook.language.LanguageProvider;
import com.zamin.zaminshop.libs.metrics.bukkit.Metrics;
import com.zamin.zaminshop.config.menu.MenuSettingsValidator;
import com.zamin.zaminshop.feature.shop.ShopFileManager;
import com.zamin.zaminshop.feature.shop.ShopManager;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import com.zamin.zaminshop.platform.item.ItemRuntimeSupport;
import com.zamin.zaminshop.service.sound.SoundManager;
import com.zamin.zaminshop.hook.spawner.SpawnerManager;
import com.zamin.zaminshop.bootstrap.task.LoadShopsTask;
import com.zamin.zaminshop.util.Constants;
import com.zamin.zaminshop.util.FileUtils;
import com.zamin.zaminshop.util.InventoryViewAccess;
import com.zamin.zaminshop.util.LogFormatter;
import com.zamin.zaminshop.util.PluginUtils;
import com.tcoded.folialib.FoliaLib;
import com.tcoded.folialib.impl.PlatformScheduler;
import com.tcoded.folialib.wrapper.task.WrappedTask;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class ZaminShopPlugin extends JavaPlugin {
   private static final int BSTATS_PLUGIN_ID = 31326;
   private static ZaminShopPlugin instance;
   private static FoliaLib foliaLib;
   private static PlatformScheduler scheduler;
   private BConfig configMain;
   private BConfig configLang;
   private BConfig configPriceModifiers;
   private BConfig configGuiSettings;
   private BConfig configShopDirectory;
   private BConfig configAmountSelector;
   private BConfig configBulkBuy;
   private BConfig configBulkSell;
   private BConfig configRecentMenu;
   private BConfig configFavoritesMenu;
   private BConfig configSearchMenu;
   private BConfig configSellGui;
   private BConfig configConfirmPurchaseMenu;
   private BConfig configPlayerSettingsMenu;
   private BConfig configAdminSettingsMenu;
   private SellItemsCommand sellCommand;
   private ZaminShopCommand shopCommand;
   private ZaminShopTabCompleterService shopTabCompleter;
   private DynamicShopCommandRegistrar dynamicShopCommandRegistrar;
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
   private RiskGuardService riskGuardService;
   private SellLimitService sellLimitService;
   private FavoriteService favoriteService;
   private RecentTransactionService recentTransactionService;
   private SellGuiManager sellGuiManager;
   private SuspiciousTransactionService suspiciousTransactionService;
   private PlaceholderContextService placeholderContextService;
   private LanguageManager languageManager;
   private MenuSettingsValidator menuSettingsValidator;
   private LanguageProvider languageProvider;
   private WrappedTask loadShopsTaskId;
   private Permission permissions;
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
   private boolean startupPhaseMode;
   private ConfigSnapshot activeConfigSnapshot;
   private ZMenuRegistry menuRegistry;
   private GuiOwnedItemService guiOwnedItemService;

   public static ZaminShopPlugin getInstance() {
      return instance;
   }

   public static FoliaLib foliaLib() {
      return foliaLib;
   }

   public static PlatformScheduler scheduler() {
      return scheduler;
   }

   public BConfig getConfigMain() {
      return this.configMain;
   }

   public BConfig getConfigLang() {
      return this.configLang;
   }

   public BConfig getConfigPriceModifiers() {
      return this.configPriceModifiers;
   }

   public BConfig getConfigGuiSettings() {
      return this.configGuiSettings;
   }

   public BConfig getConfigShopDirectory() {
      return this.configShopDirectory;
   }

   public BConfig getConfigAmountSelector() {
      return this.configAmountSelector;
   }

   public BConfig getConfigBulkBuy() {
      return this.configBulkBuy;
   }

   public BConfig getConfigBulkSell() {
      return this.configBulkSell;
   }

   public BConfig getConfigRecentMenu() {
      return this.configRecentMenu;
   }

   public BConfig getConfigFavoritesMenu() {
      return this.configFavoritesMenu;
   }

   public BConfig getConfigSearchMenu() {
      return this.configSearchMenu;
   }

   public BConfig getConfigSellGui() {
      return this.configSellGui;
   }

   public BConfig getConfigConfirmPurchaseMenu() {
      return this.configConfirmPurchaseMenu;
   }

   public BConfig getConfigPlayerSettingsMenu() {
      return this.configPlayerSettingsMenu;
   }

   public BConfig getConfigAdminSettingsMenu() {
      return this.configAdminSettingsMenu;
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

   public RiskGuardService getRiskGuardService() {
      return this.riskGuardService;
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

   public LanguageManager getLanguageManager() {
      return this.languageManager;
   }

   public LanguageProvider getLanguageProvider() {
      return this.languageProvider;
   }

   public Permission getPermissions() {
      return this.permissions;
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

   public ZMenuRegistry getMenuRegistry() {
      return this.menuRegistry;
   }

   public GuiOwnedItemService getGuiOwnedItemService() {
      return this.guiOwnedItemService;
   }

   public MenuSettingsValidator getMenuSettingsValidator() {
      return this.menuSettingsValidator;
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
      this.init();
      this.load();
      this.initLogger();
      switch (Settings.databaseType) {
         case MYSQL:
            this.dataManager = new MySqlDataManager(this);
            break;
         case SQLITE:
            this.dataManager = new SqliteDataManager(this);
            break;
         default:
            throw new IllegalStateException("Unsupported database type: " + Settings.databaseType);
      }

      this.dataManager.open();
      this.dataManager.setup();
      this.favoriteService.initialize();
      this.recentTransactionService.initialize();
      this.itemManager.registerDefaultItemProviders();
      Bukkit.getPluginManager().registerEvents(new PlayerListener(this), this);
      this.shopCommand = new ZaminShopCommand(this);
      this.shopTabCompleter = new ZaminShopTabCompleterService(this);
      this.refreshBuiltInCommands();
   }

   private void init() {
      this.shopFileManager = new ShopFileManager(this);
      this.shopManager = new ShopManager(this);
      this.dynamicShopCommandRegistrar = new DynamicShopCommandRegistrar(this);
      this.economyManager = new EconomyManager(this);
      this.itemManager = new ItemManager(this);
      this.playerManager = new PlayerManager(this);
      this.priceModifierManager = new PriceModifierManager(this);
      this.spawnerManager = new SpawnerManager(this);
      this.soundManager = new SoundManager(this);
      this.transactionService = new ShopTransactionService(this);
      this.riskGuardService = new RiskGuardService(this);
      this.sellLimitService = new SellLimitService(this);
      this.favoriteService = new FavoriteService(this);
      this.recentTransactionService = new RecentTransactionService(this);
      this.sellGuiManager = new SellGuiManager(this);
      this.suspiciousTransactionService = new SuspiciousTransactionService(this);
      this.placeholderContextService = new PlaceholderContextService(this);
      this.languageManager = new LanguageManager(this);
      this.guiOwnedItemService = new GuiOwnedItemService(this);
      Lang.setLanguageManager(this.languageManager);
      this.menuSettingsValidator = new MenuSettingsValidator(this);
   }

   public void load() {
      ItemRuntimeSupport.refresh();
      ConfigSnapshot snapshot = this.loadAndNormalizeConfigSnapshot();
      this.activateConfigSnapshot(snapshot);
      this.shopFileManager.loadDefaultShopConfigs();
      this.menuRegistry = ZMenuRegistry.load(this, this.menuRegistry);
      Settings.load();
      this.languageManager.reload(Settings.language);
      this.startupFailed = false;
      this.loadShopsTaskId = scheduler.runTimer(new LoadShopsTask(this), 1L, 20L);
   }

   public void loadAfterServerLoaded() {
      if (!this.isEnabled()) {
         return;
      }

      Bukkit.getPluginManager().callEvent(new ZaminShopPostEnableEvent());
      this.cancelShopsLoadTask();
      this.reloadPluginState(true);
   }

   public boolean reloadPluginState() {
      return this.reloadPluginState(false);
   }

   public boolean reloadPluginState(boolean startupPhase) {
      if (!this.isEnabled()) {
         this.startupFailed = true;
         return false;
      }

      this.beginStartupLogCycle();
      this.startupPhaseMode = startupPhase;
      ItemRuntimeSupport.refresh();
      this.debug("Loading runtime state");
      ConfigSnapshot previousSnapshot = this.activeConfigSnapshot;
      ZMenuRegistry previousMenuRegistry = this.menuRegistry;
      boolean hadStartupFailed = this.startupFailed;
      if (this.placeholderContextService != null) {
         this.placeholderContextService.clearAll();
      }

      try {
         if (!this.economyManager.setup()) {
            this.startupFailed = true;
            this.startupLogActive = false;
            this.startupPhaseMode = false;
            return false;
         } else {
            ConfigSnapshot snapshot = this.loadAndNormalizeConfigSnapshot();
            this.activateConfigSnapshot(snapshot);
            this.shopFileManager.loadDefaultShopConfigs();
            this.menuRegistry = ZMenuRegistry.load(this, previousMenuRegistry);
            Settings.load();
            this.languageManager.reload(Settings.language);
            this.refreshBuiltInCommands();
            this.setupPermissions();
            this.setupLanguage();
            this.refreshOptionalRuntimeHooks();
            this.itemManager.setup();
            this.spawnerManager.setup();
            Settings.loadItemStacks();
            if (!this.menuSettingsValidator.validateMenus()) {
               if (previousSnapshot != null && !startupPhase) {
                  this.restorePreviousSnapshot(previousSnapshot);
                  this.menuRegistry = previousMenuRegistry;
                  this.warning(Lang.WARN_RELOAD_VALIDATION_RESTORED.toString());
               }

               this.startupFailed = true;
               if (startupPhase) {
                  this.gracefullyDisablePlugin();
               }

               this.startupPhaseMode = false;
               return false;
            } else {
               this.shopFileManager.loadDefaultShopConfigs();
               this.shopManager.validateConfiguredShops();
               this.shopManager.load();
                if (this.dynamicShopCommandRegistrar != null && this.shopCommand != null && this.shopTabCompleter != null) {
                   this.dynamicShopCommandRegistrar.reload(this.shopManager.getShopPacksById(), this.menuRegistry, this.shopManager.shops, this.shopCommand, this.shopTabCompleter);
                }
               this.riskGuardService.analyze(this.shopManager);
               this.priceModifierManager.loadPriceModifiers();
               this.soundManager.loadSounds();
               this.auditCommandAliases();
               this.closeManagedMenusAndSanitizePlayers();
               ++this.configSnapshotVersion;
               this.activeConfigSnapshot = snapshot;
               this.startupFailed = false;
               this.logStartupSummary(startupPhase);
               this.startupLogActive = false;
               this.startupPhaseMode = false;
               return true;
            }
         }
      } catch (Throwable throwable) {
         boolean restoredPreviousSnapshot = false;
         if (previousSnapshot != null) {
            try {
               this.restorePreviousSnapshot(previousSnapshot);
               this.menuRegistry = previousMenuRegistry;
               this.startupFailed = hadStartupFailed;
               restoredPreviousSnapshot = true;
               this.warning(Lang.WARN_RELOAD_RUNTIME_RESTORED.toString());
            } catch (Throwable restoreFailure) {
               this.getLogger().log(java.util.logging.Level.SEVERE, "Failed to restore previous runtime snapshot", restoreFailure);
            }
         } else {
            this.startupFailed = hadStartupFailed;
         }

         if (!restoredPreviousSnapshot) {
            this.startupFailed = true;
            this.severe("Startup failed while loading shop data. ZaminShop will remain unavailable until the error is fixed and the plugin is reloaded.");
         } else {
            this.severe("Reload failed while loading new shop data. The previous runtime snapshot remains active.");
         }

         this.getLogger().log(java.util.logging.Level.SEVERE, "Unhandled startup exception", throwable);
         this.startupLogActive = false;
         this.startupPhaseMode = false;
         return false;
      }
   }

   public ShopLoadReport validateShopConfiguration() {
      ConfigSnapshot previousSnapshot = this.activeConfigSnapshot;
      ZMenuRegistry previousMenuRegistry = this.menuRegistry;
      try {
         ConfigSnapshot snapshot = this.loadAndNormalizeConfigSnapshot();
         this.activateConfigSnapshot(snapshot);
         this.shopFileManager.loadDefaultShopConfigs();
         this.menuRegistry = ZMenuRegistry.load(this, previousMenuRegistry);
         Settings.load();
         this.languageManager.reload(Settings.language);
         Settings.loadItemStacks();
         this.shopFileManager.loadDefaultShopConfigs();
         return this.shopManager.validateConfiguredShops();
      } finally {
         if (previousSnapshot != null) {
            this.activateConfigSnapshot(previousSnapshot);
            this.menuRegistry = previousMenuRegistry;
            Settings.load();
         }
      }
   }

   private void logStartupSummary(boolean startupPhase) {
      ShopLoadReport report = this.shopManager.getLastLoadReport();
      if (Settings.startupLogDebug && Settings.startupLogShowShopBreakdown) {
         this.shopManager.logShopBreakdown();
      }

      String action = startupPhase ? "enabled" : "reloaded";
      String serverLabel = this.describeServerLabel();
      String economyName = this.economyManager.getDefaultEconomyProvider().getName();
      String permissionsState = this.enablePermissions() ? "Enabled" : "Disabled";
      int skippedEntries = report.getSkippedShops() + report.getSkippedItems();
      double elapsedSeconds = (double)(System.nanoTime() - this.startupStartedAtNanos) / 1.0E9;
      if (startupPhase && Settings.startupLogBanner) {
         this.info("-------------------------------------");
         this.info("ZaminShop v" + this.getDescription().getVersion() + " " + action);
         this.info("Server: " + serverLabel + " | Java " + System.getProperty("java.version"));
         this.info("Economy: " + economyName);
         this.info("Permissions: " + permissionsState);
         this.info("Spawners: " + this.spawnerManager.getActiveProviderName());
         this.info("Shops: " + report.getLoadedShops() + " loaded | " + report.getLoadedItems() + " items | " + skippedEntries + " skipped");
         this.info("Price modifiers: " + this.priceModifierManager.getLoadedPermissionModifierCount());
         this.info("Sounds: " + this.soundManager.getLoadedSoundCount());
         this.info("Status: " + (this.startupFailed ? "Unavailable" : "Ready") + " in " + String.format(Locale.ROOT, "%.1fs", elapsedSeconds) + " | " + this.startupWarningCount + " warnings | " + this.startupErrorCount + " errors");
         this.info("Docs: " + Constants.PROJECT_URL);
         this.info("-------------------------------------");
      } else {
         this.info("ZaminShop v" + this.getDescription().getVersion() + " " + action + " | shops=" + report.getLoadedShops() + "/" + report.getLoadedItems() + " | warnings=" + this.startupWarningCount + " | errors=" + this.startupErrorCount);
      }
   }

   private void gracefullyDisablePlugin() {
      this.warning(Lang.WARN_STARTUP_VALIDATION_DISABLE.toString());
      Bukkit.getPluginManager().disablePlugin(this);
   }

   private ConfigSnapshot createConfigSnapshot() {
      String configResource = "config.yml";
      String guiResourceDirectory = "guis";
      BConfig mainConfig = new BConfig(this, "config.yml", configResource);
      return new ConfigSnapshot(configResource, guiResourceDirectory, mainConfig, null, new BConfig(this, "pricemodifiers.yml"), new BConfig(this, this.resolveGuiMenuPath(mainConfig, "gui-settings", "guis/gui-settings.yml"), guiResourceDirectory + "/gui-settings.yml"), null, new BConfig(this, this.resolveGuiMenuPath(mainConfig, "amount-selector", "guis/amount-selector.yml"), guiResourceDirectory + "/amount-selector.yml"), new BConfig(this, this.resolveGuiMenuPath(mainConfig, "bulk-buy", "guis/bulk-buy.yml"), guiResourceDirectory + "/bulk-buy.yml"), new BConfig(this, this.resolveGuiMenuPath(mainConfig, "bulk-sell", "guis/bulk-sell.yml"), guiResourceDirectory + "/bulk-sell.yml"), new BConfig(this, this.resolveGuiMenuPath(mainConfig, "recent", "guis/recent.yml"), guiResourceDirectory + "/recent.yml"), new BConfig(this, this.resolveGuiMenuPath(mainConfig, "favorites", "guis/favorites.yml"), guiResourceDirectory + "/favorites.yml"), new BConfig(this, this.resolveGuiMenuPath(mainConfig, "search", "guis/search.yml"), guiResourceDirectory + "/search.yml"), new BConfig(this, this.resolveGuiMenuPath(mainConfig, "sell", "guis/sell.yml"), guiResourceDirectory + "/sell.yml"), new BConfig(this, this.resolveGuiMenuPath(mainConfig, "confirm-purchase", "guis/confirm-purchase.yml"), guiResourceDirectory + "/confirm-purchase.yml"), new BConfig(this, this.resolveGuiMenuPath(mainConfig, "player-settings", "guis/player-settings.yml"), guiResourceDirectory + "/player-settings.yml"), new BConfig(this, this.resolveGuiMenuPath(mainConfig, "admin-settings", "guis/admin-settings.yml"), guiResourceDirectory + "/admin-settings.yml"));
   }

   private String resolveGuiMenuPath(BConfig mainConfig, String menuId, String defaultPath) {
      String configuredPath = mainConfig.getConfig().getString("gui_menus." + menuId + ".file", defaultPath);
      if (configuredPath == null || configuredPath.trim().isEmpty()) {
         return defaultPath;
      }

      String normalized = configuredPath.trim().replace('\\', '/');
      while(normalized.startsWith("/")) {
         normalized = normalized.substring(1);
      }

      if (normalized.contains("..")) {
         this.warning(Lang.WARN_GUI_INVALID_MENU_PATH.format("%menu%", menuId, "%path%", configuredPath, "%fallback%", defaultPath));
         return defaultPath;
      }

      return normalized;
   }

   private ConfigSnapshot loadAndNormalizeConfigSnapshot() {
      ConfigSnapshot snapshot = this.createConfigSnapshot();
      this.activateConfigSnapshot(snapshot);
      if ((new ConfigMigrationService(this)).migrateMainConfigIfNeeded()) {
         snapshot = this.createConfigSnapshot();
         this.activateConfigSnapshot(snapshot);
      }

      return snapshot;
   }

   private void activateConfigSnapshot(ConfigSnapshot snapshot) {
      this.activeConfigSnapshot = snapshot;
      this.bundledConfigProfile = snapshot.getBundledConfigProfile();
      this.bundledGuiProfile = snapshot.getBundledGuiProfile();
      this.configMain = snapshot.getConfigMain();
      this.configLang = snapshot.getConfigLang();
      this.configPriceModifiers = snapshot.getConfigPriceModifiers();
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
      this.configPlayerSettingsMenu = snapshot.getConfigPlayerSettingsMenu();
      this.configAdminSettingsMenu = snapshot.getConfigAdminSettingsMenu();
      Settings.setConfig(this.configMain);
      Settings.setGuiConfigs(this.configGuiSettings, this.configShopDirectory, this.configAmountSelector, this.configBulkBuy, this.configBulkSell);
   }

   private void restorePreviousSnapshot(ConfigSnapshot snapshot) {
      if (!this.isEnabled()) {
         return;
      }

      this.activateConfigSnapshot(snapshot);
      Settings.load();
      this.languageManager.reload(Settings.language);
      this.refreshBuiltInCommands();
      this.setupPermissions();
      this.setupLanguage();
      this.refreshOptionalRuntimeHooks();
      this.itemManager.setup();
      this.spawnerManager.setup();
      Settings.loadItemStacks();
      this.shopFileManager.loadDefaultShopConfigs();
      this.menuRegistry = ZMenuRegistry.load(this, this.menuRegistry);
      this.shopManager.load();
       if (this.dynamicShopCommandRegistrar != null && this.shopCommand != null && this.shopTabCompleter != null) {
          this.dynamicShopCommandRegistrar.reload(this.shopManager.getShopPacksById(), this.menuRegistry, this.shopManager.shops, this.shopCommand, this.shopTabCompleter);
       }
      this.riskGuardService.analyze(this.shopManager);
      this.priceModifierManager.loadPriceModifiers();
      this.soundManager.loadSounds();
      this.auditCommandAliases();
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
      this.cancelShopsLoadTask();

      if (this.metrics != null) {
         this.metrics.shutdown();
      }

      if (this.dynamicShopCommandRegistrar != null) {
         this.dynamicShopCommandRegistrar.unregisterAll();
      }

      this.teardownPlaceholderApi();

      if (this.transactionService != null) {
         this.transactionService.getLockService().clear();
      }

      if (this.sellGuiManager != null) {
         this.sellGuiManager.clearSessions();
      }

      this.closeManagedMenusAndSanitizePlayers();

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

   public void log(String message) {
      this.logger.info(message);
   }

   public void debug(String message) {
      if (Settings.startupLogDebug) {
         this.logger.info("Debug: " + message);
      }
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
      String providerName = "";
      if (this.getServer().getPluginManager().getPlugin(Constants.PLUGIN_LANGUTILS) != null) {
         providerName = Constants.PLUGIN_LANGUTILS;
         try {
            this.languageProvider = new LanguageLanguageUtilsProvider();
         } catch (RuntimeException | LinkageError exception) {
            this.warning(Lang.WARN_LANGUAGE_PROVIDER_UNAVAILABLE.format("%reason%", exception.getClass().getSimpleName()));
            this.languageProvider = null;
         }
      }

      if (this.enableLanguage()) {
         this.debug(providerName + " language support enabled.");
      }

   }

   public boolean enableLanguage() {
      return this.languageProvider != null;
   }

   private void setupPermissions() {
      RegisteredServiceProvider permissionProvider = this.getServer().getServicesManager().getRegistration(Permission.class);
      if (permissionProvider != null) {
         this.permissions = (Permission)permissionProvider.getProvider();
      }

      if (this.enablePermissions()) {
         this.debug("Permission integration is active.");
      } else {
         this.warning(Lang.WARN_PERMISSIONS_PROVIDER_MISSING.toString());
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
            this.placeholderExpansion = new ZaminShopPlaceholderExpansion(this);
            this.placeholderExpansion.register();
            this.debug("PlaceholderAPI expansion registered.");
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
         } catch (Throwable ignored) {
         }

         this.placeholderExpansion = null;
      }
   }

   private void refreshOptionalRuntimeHooks() {
      // Reload should rebuild optional hooks from current plugin state instead of
      // assuming the old registration is still valid after config and provider changes.
      this.teardownPlaceholderApi();
      this.setupPlaceholderApi();
   }

   private void cancelShopsLoadTask() {
      this.loadShopsTaskId = LifecycleTaskSupport.cancel(scheduler, this.loadShopsTaskId);
   }

   public void onEnable() {
      this.bootstrapPlugin();
   }

   private void refreshBuiltInCommands() {
      scheduler.runNextTick((task) -> this.applyBuiltInCommands());
   }

   private void applyBuiltInCommands() {
      bindShopRootCommand("shop");
      bindShopRootCommand("zaminshop");

      if (Settings.disableCommandSell) {
         this.sellCommand = null;
         PluginUtils.unregisterCommand(this, "sell", false);
         return;
      }

      if (this.sellCommand == null) {
         this.sellCommand = new SellItemsCommand(this);
      }

      PluginCommand sellRoot = PluginUtils.ensureCommandRegistered(this, "sell");
      if (sellRoot != null) {
         sellRoot.setExecutor(this.sellCommand);
      }
   }

   private void bindShopRootCommand(String commandName) {
      PluginCommand rootCommand = PluginUtils.ensureCommandRegistered(this, commandName);
      if (rootCommand != null) {
         rootCommand.setExecutor(this.shopCommand);
         rootCommand.setTabCompleter(this.shopTabCompleter);
      }
   }

   private String describeSchedulerMode() {
      if (foliaLib.isFolia()) {
         return "Folia";
      } else if (foliaLib.isPaper()) {
         return "Paper";
      } else if (foliaLib.isUnsupported()) {
         return "Legacy fallback";
      } else {
         return "Spigot";
      }
   }

   public String getSchedulerModeName() {
      return this.describeSchedulerMode();
   }

   private String describeServerLabel() {
      String serverVersion = Bukkit.getVersion();
      String minecraftVersion = this.extractMinecraftVersion(serverVersion);
      return this.detectServerBrand(serverVersion) + " " + minecraftVersion;
   }

   private String extractMinecraftVersion(String serverVersion) {
      int markerIndex = serverVersion.indexOf("(MC: ");
      if (markerIndex >= 0) {
         int closeIndex = serverVersion.indexOf(41, markerIndex);
         if (closeIndex > markerIndex) {
            return serverVersion.substring(markerIndex + 5, closeIndex).trim();
         }
      }

      String bukkitVersion = this.getServer().getBukkitVersion();
      int dashIndex = bukkitVersion.indexOf(45);
      return dashIndex >= 0 ? bukkitVersion.substring(0, dashIndex) : bukkitVersion;
   }

   private String detectServerBrand(String serverVersion) {
      if (serverVersion.contains("Purpur")) {
         return "Purpur";
      } else if (serverVersion.contains("Paper")) {
         return serverVersion.contains("PaperSpigot") ? "PaperSpigot" : "Paper";
      } else if (serverVersion.contains("Spigot")) {
         return "Spigot";
      } else {
         return Bukkit.getName();
      }
   }

   private void beginStartupLogCycle() {
      this.startupStartedAtNanos = System.nanoTime();
      this.startupWarningCount = 0;
      this.startupErrorCount = 0;
      this.startupLogActive = true;
   }

   private void auditCommandAliases() {
      File commandsFile = new File("commands.yml");
      if (!commandsFile.exists()) {
         return;
      }

      YamlLoadAssistant.Result loadResult = YamlLoadAssistant.load(commandsFile);
      for(String warning : loadResult.getWarnings()) {
         this.warning("Warning: commands.yml " + warning);
      }
      if (!loadResult.hasConfiguration()) {
         this.warning("Warning: commands.yml could not be checked for command alias problems. " + loadResult.getError());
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

   public void warnWithDetails(String message, String reason, String fix) {
      this.warning("Warning: " + message);
      this.info("Reason: " + reason);
      this.info("Fix: " + fix);
   }

   private void closeManagedMenusAndSanitizePlayers() {
      for(org.bukkit.entity.Player player : Bukkit.getOnlinePlayers()) {
         org.bukkit.inventory.Inventory topInventory = InventoryViewAccess.getTopInventory(player);
         if (this.sellGuiManager != null && this.sellGuiManager.isSellGui(topInventory)) {
            player.closeInventory();
         } else if (this.playerManager != null && this.playerManager.isPlayerLoaded(player)) {
            try {
               com.zamin.zaminshop.service.player.PlayerData playerData = this.playerManager.getPlayerData(player);
               if (playerData.hasOpenMenu()) {
                  playerData.getOpenMenu().markClosed();
                  playerData.resetOpenMenu();
                  player.closeInventory();
               }
            } catch (com.zamin.zaminshop.exception.player.PlayerDataNotLoadedException ignored) {
            }
         }

         if (this.guiOwnedItemService != null) {
            this.guiOwnedItemService.sanitizePlayerInventory(player);
         }
      }
   }
}



