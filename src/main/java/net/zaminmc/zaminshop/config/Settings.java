package net.zaminmc.zaminshop.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.entry.ItemStackSizeLimitEntry;
import net.zaminmc.zaminshop.config.settings.CommandSettings;
import net.zaminmc.zaminshop.config.settings.LanguageSettings;
import net.zaminmc.zaminshop.config.settings.SettingsLoadResult;
import net.zaminmc.zaminshop.config.settings.SettingsLoader;
import net.zaminmc.zaminshop.config.settings.SettingsSearchMode;
import net.zaminmc.zaminshop.config.settings.SettingsSnapshot;
import net.zaminmc.zaminshop.config.yaml.YamlLoader;
import net.zaminmc.zaminshop.common.support.ZaminConfig;
import net.zaminmc.zaminshop.data.DataManager;
import net.zaminmc.zaminshop.service.economy.EconomyProviderIds;
import net.zaminmc.zaminshop.service.economy.EconomyType;
import net.zaminmc.zaminshop.exception.item.InvalidMaterialException;
import net.zaminmc.zaminshop.exception.item.ItemLoadException;
import net.zaminmc.zaminshop.exception.item.MissingItemDefinitionException;
import net.zaminmc.zaminshop.gui.click.GuiClickActions;
import net.zaminmc.zaminshop.gui.element.button.GuiButton;
import net.zaminmc.zaminshop.gui.element.special.GuiSpecialElement;
import net.zaminmc.zaminshop.gui.element.special.GuiSpecialElementType;
import net.zaminmc.zaminshop.service.modifier.PriceModifierType;
import net.zaminmc.zaminshop.config.menu.MenuSettings;
import net.zaminmc.zaminshop.config.menu.MenuWithItemSettings;
import net.zaminmc.zaminshop.platform.item.ItemRuntimeSupport;
import net.zaminmc.zaminshop.platform.item.RuntimeMaterialMatcher;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.ConfigLog;
import net.zaminmc.zaminshop.util.ItemUtils;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class Settings {
   private static volatile long numberFormatStamp;

   public static String databaseMySQLHost;
   public static String databaseMySQLDatabase;
   public static String databaseMySQLUser;
   public static String databaseMySQLPassword;
   public static String databaseTableNamePlayers;
   public static String shopMenuName;
   public static String buyPriceForUnsellablePlaceholder;
   public static String sellPriceForUnsellablePlaceholder;
   public static String logFormatDate;
   private static String logFormatBuyCommand;
   private static String logFormatBuyEnchantment;
   private static String logFormatBuyPermission;
   private static String logFormatBuy;
   private static String logFormatSell;
   private static String logFormatSellAll;
   public static String numberFormatDecimalSeparator;
   public static String numberFormatGroupingSeparator;
   public static String spawnerProvider;
   public static String language;
   public static boolean debug;
   public static boolean enableSellAll;
   public static boolean enableBuyGUI;
   public static boolean enableSellGUI;
   public static boolean enableBulkBuyGUI;
   public static boolean enableBulkSellGUI;
   public static boolean enableBuyMoreGUI;
   public static boolean enableSellMoreGUI;
   public static boolean returnToShop;
   public static boolean enableSellGUISellAll;
   public static boolean hideBuyPriceForUnbuyable;
   public static boolean hideSellPriceForUnsellable;
   public static boolean logToConsole;
   public static boolean logToFile;
   public static boolean enableAmountSelectionFix;
   public static boolean allowAllSellAllStackSizes;
   public static boolean disableMainMenu;
   public static boolean useDifferentMessagesForFreeItems;
   public static boolean limitEnchantmentLevelDiff;
   public static boolean numberFormatHideFraction;
   public static boolean displayPriceModifiersInPercents;
   public static boolean disableSudoWorldPermissionCheck;
   public static boolean disableSudoShopPermissionCheck;
   public static boolean disableUnsafeEnchantmentCheck;
   public static boolean allowEnchantmentLevelIncrease;
   public static boolean capitalizeItemNames;
   public static boolean closeGuiAfterSellAll;
   public static boolean openBulkGuiImmediately;
   public static boolean sudoAllowAllShopsAccess;
   public static boolean sellHandAllowAllQuantities;
   public static boolean sellHandSellsAllItems;
   public static boolean sellHandExcludeFreeItems;
   public static boolean sellHandExcludeArmorSlots;
   public static boolean sellHandExcludeOffHand;
   private static boolean sellAllDetailedSummary;
   public static boolean sellAllFindMaxSellPrice;
   public static boolean sellAllExcludeFreeItems;
   public static boolean sellAllExcludeArmorSlots;
   public static boolean sellAllExcludeOffHand;
   public static boolean defaultItemSettingsCompareMeta;
   public static boolean defaultItemSettingsStripItemMeta;
   public static boolean defaultItemSettingsCompareModel;
   public static boolean defaultItemSettingsCompareDamage;
   public static boolean defaultItemSettingsCompareNbt;
   public static boolean defaultItemSettingsCompareRepairCost;
   public static boolean enforceDefaultStackSize;
   public static boolean numberFormatEnableShortScale;
   public static boolean hideShopLoadingSupportMessage;
   public static boolean disableCommandSell;
   public static boolean worthCommandEnabled;
   public static boolean autoMessagePrefix;
   public static boolean startupLogBanner;
   public static boolean startupLogShowShopBreakdown;
   public static boolean guiSecurityLogSuspiciousClicks;
   public static boolean guiSecurityCloseOnInvalidSession;
   public static boolean guiSecurityStrictHolderValidation;
   public static boolean guiSecurityStrictInventoryReferenceValidation;
   public static boolean enableInventoryClickShortcuts;
   public static boolean enableInventoryClickShortcutsInMainMenu;
   public static boolean enableInventoryClickShortcutsInShopMenu;
   public static boolean enableInventoryClickShortcutsInAmountSelector;
   public static boolean enableInventoryClickShortcutsInBulkBuyMenu;
   public static boolean enableInventoryClickShortcutsInBulkSellMenu;
   public static boolean transactionSafetyEnabled;
   public static boolean transactionSafetyPerPlayerLock;
   private static boolean transactionSafetyBlockWhileInventoryOpen;
   public static boolean transactionSafetyDebugFailures;
   public static boolean transactionSafetyLowTpsEnabled;
   public static boolean transactionAuditEnabled;
   public static boolean transactionAuditLogSuccess;
   public static boolean transactionAuditLogFailures;
   public static boolean transactionAuditIncludeInventorySummary;
   public static boolean currencySafetyEnabled;
   public static boolean currencySafetyRejectPricesWithTooManyDecimals;
   public static boolean currencySafetyNormalizePlayerBalancesForChecks;
   public static boolean currencySafetyBlockNaNInfinity;
   public static boolean overwatcherEnabled;
   public static boolean overwatcherBlockCriticalShops;
   public static boolean overwatcherNotifyAdmins;
   private static boolean overwatcherRequireConfirmation;
   public static boolean overwatcherAllowSellHigherThanBuy;
   public static boolean sellLimitsEnabled;
   public static boolean sellLimitsDailyEnabled;
   public static boolean sellLimitsWeeklyEnabled;
   public static boolean suspiciousTransactionsEnabled;
   public static boolean suspiciousTransactionsNotifyAdmins;
   public static boolean suspiciousTransactionsLogConsole;
   public static boolean suspiciousTransactionsWarnAdmins;
   public static boolean suspiciousTransactionsTemporarilyBlockSelling;
   public static boolean searchEnabled;
   public static boolean searchFuzzy;
   public static SearchMode searchMode;
   public static boolean searchOnUnknownShopCommand;
   public static boolean recentMenuEnabled;
   public static boolean recentMenuShowBought;
   public static boolean recentMenuShowSold;
   public static boolean recentMenuMergeDuplicates;
   public static boolean playerSettingDefaultConfirmPurchases;
   public static boolean playerSettingDefaultReturnToShop;
   public static boolean notificationThrottleEnabled;
   public static int databaseMySQLPort;
   public static int shopMenuSize;
   public static int maxEnchantments;
   public static int numberFormatMinimumIntegerDigits;
   public static int numberFormatMaximumIntegerDigits;
   public static int numberFormatMinimumFractionDigits;
   public static int numberFormatMaximumFractionDigits;
   public static int numberFormatShortScaleLimit;
   public static int numberFormatShortHandDecimalLimit;
   public static int numberFormatShortHandNumberLimit;
   public static int currencySafetyDecimalPlaces;
   public static long guiClickCooldown;
   public static long transactionSafetyLockTimeoutMs;
   public static long notificationThrottleDefaultCooldownMillis;
   public static double currencySafetyMinimumTransactionValue;
   public static double currencySafetyMaxTransactionValue;
   public static double transactionSafetyMinimumTps;
   public static double transactionSafetyTpsRecoveryThreshold;
   public static double transactionSafetyTpsSmoothingFactor;
   public static double overwatcherMaxSellBuyRatio;
   public static double sellLimitsDailyMaxMoney;
   public static double sellLimitsWeeklyMaxMoney;
   public static String sellLimitsResetTimezone;
   public static int sellLimitsDailyMaxItems;
   public static int sellLimitsWeeklyMaxItems;
   public static int suspiciousTransactionsCooldownBetweenAlertsSeconds;
   public static int suspiciousTransactionsThresholdTransactionsPer10Seconds;
   public static double suspiciousTransactionsThresholdMoneyEarnedPerMinute;
   public static int suspiciousTransactionsThresholdItemsSoldPerMinute;
   public static int suspiciousTransactionsThresholdSameItemSalesPer10Seconds;
   public static int suspiciousTransactionsBlockDurationSeconds;
   public static int searchMaxResults;
   public static int recentMenuMaxRecordsPerPlayer;
   public static int favoriteMenuMaxRecordsPerPlayer;
   public static int pasteTimeoutMs;
   public static int pasteMaxChars;
   public static String yamlErrorStyle;
   public static int yamlErrorContextLines;
   public static boolean yamlErrorShowFixedPreview;
   public static boolean yamlErrorShowVisibleSpaces;
   private static GuiButton buttonGoBack;
   private static GuiButton buttonPreviousPage;
   private static GuiButton buttonNextPage;
   private static Set<EconomyType> economyTypes = new LinkedHashSet();
   public static List<String> shopItemLoreFormatItem = new ArrayList<>();
   public static List<String> shopItemLoreFormatItemBuyGUI = new ArrayList<>();
   public static List<String> shopItemLoreFormatItemSellGUI = new ArrayList<>();
   public static List<String> shopItemLoreFormatItemSellGUISellAll = new ArrayList<>();
   public static List<String> shopItemLoreFormatPermission = new ArrayList<>();
   public static List<String> shopItemLoreFormatEnchantment = new ArrayList<>();
   public static List<String> shopItemLoreFormatCommand = new ArrayList<>();
   public static String favoriteMenuItemDisplayName = "&e%zaminshop-item%";
   public static List<String> favoriteMenuItemLore = new ArrayList<>();
   public static String recentMenuItemDisplayName = "&e%zaminshop-item%";
   public static List<String> recentMenuItemLore = new ArrayList<>();
   public static String favoritesLimitBypassPermission = "zaminshop.player.favorite.unlimited";
   private static String recentLimitBypassPermission = "zaminshop.player.recent.unlimited";
   private static String recentMenuLimitBehavior = "ROLLING";
   public static List<String> disableShopsInWorlds = new ArrayList<>();
   public static List<String> disabledHardcodedCommands = new ArrayList<>();
   public static List<String> worthCommandLabels = new ArrayList<>();
   public static List<String> sellCommandLabels = new ArrayList<>();
   public static List<String> sellAllCommandAliases = new ArrayList<>();
   public static List<String> sellHandCommandAliases = new ArrayList<>();
   public static List<String> sellHandAllCommandAliases = new ArrayList<>();
   public static List<GameMode> disableShopsInGamemodes = new ArrayList<>();
   public static Set<ItemStackSizeLimitEntry> itemStackSizeCappedAt = new LinkedHashSet<>();
   private static List<GuiSpecialElement> specialElements = new ArrayList<>();
   public static Map<String, String> databaseMySQLParameters = new HashMap<>();
   public static Map<String, String> currencyPrefixes = new HashMap<>();
   public static Map<String, String> currencySuffixes = new HashMap<>();
   private static Map<String, Integer> favoriteMenuPermissionLimits = new LinkedHashMap<>();
   private static Map<String, Integer> recentMenuPermissionLimits = new LinkedHashMap<>();
   public static Map<String, EconomyType> currencyProviderTypes = new LinkedHashMap<>();
   public static Set<String> disabledCurrencyProviderIds = new LinkedHashSet<>();
   public static Set<String> autoCurrencyProviderIds = new LinkedHashSet<>();
   public static List<String> currencyProviderPriority = new ArrayList<>();
   public static String defaultCurrencyProviderId = EconomyProviderIds.VAULT;
   public static boolean currencySelectionEnabled;
   public static boolean currencySelectionBeforeAmountSelector;
   public static boolean currencySelectionRememberLastProvider;
   public static boolean backOnCloseEnabled;
   public static boolean backOnCloseDebug;
   public static int backOnCloseMaxDepth;
   public static GuiClickActions clickActions = new GuiClickActions();
   private static MenuWithItemSettings amountSelectionGUISettings;
   private static MenuSettings amountSelectionGUISettingsBulkBuy;
   private static MenuSettings amountSelectionGUISettingsBulkSell;
   public static TransactionFailureFeedbackSettings transactionFailureFeedback;
   public static DataManager.DatabaseType databaseType;
   private static RoundType priceRoundType;
   public static PriceModifierType priceModifiersType;
   public static ItemStack shopMenuFillItem;
   private static FileConfiguration config;
   private static FileConfiguration currencyConfig;
   private static FileConfiguration guiSettingsConfig;
   private static FileConfiguration shopDirectoryConfig;
   private static FileConfiguration amountSelectorConfig;
   private static FileConfiguration bulkBuyConfig;
   private static FileConfiguration bulkSellConfig;
   private static SettingsSnapshot activeSnapshot;
   private static SettingsLoadResult lastLoadResult;

   public static void setConfig(ZaminConfig configFile) {
      config = configFile.getConfig();
   }

   public static void setFeatureConfigs(ZaminConfig currencyFile) {
      currencyConfig = currencyFile.getConfig();
   }

   public static void setGuiConfigs(ZaminConfig guiSettings, ZaminConfig shopDirectory, ZaminConfig amountSelector, ZaminConfig bulkBuy, ZaminConfig bulkSell) {
      guiSettingsConfig = guiSettings.getConfig();
      shopDirectoryConfig = shopDirectory == null ? null : shopDirectory.getConfig();
      amountSelectorConfig = amountSelector.getConfig();
      bulkBuyConfig = bulkBuy.getConfig();
      bulkSellConfig = bulkSell.getConfig();
   }

   public static SettingsSnapshot getSnapshot() {
      return activeSnapshot;
   }

   public static SettingsLoadResult getLastLoadResult() {
      return lastLoadResult;
   }

   public static SettingsLoadResult loadSnapshot() {
      return SettingsLoader.load(config, currencyConfig, guiSettingsConfig, shopDirectoryConfig, null);
   }

   public static SettingsLoadResult loadSnapshot(ConfigSnapshot snapshot) {
      return SettingsLoader.load(snapshot);
   }

   public static void load(SettingsSnapshot snapshot) {
      activateSnapshot(snapshot);
      syncLegacyFacadeValues();
   }

   public static void activateSnapshot(SettingsSnapshot snapshot) {
      numberFormatStamp++;
      activeSnapshot = snapshot;
      if (snapshot == null) {
         return;
      }

      CommandSettings commandSettings = snapshot.getCommandSettings();
      if (commandSettings != null) {
         disabledHardcodedCommands = new ArrayList<String>(commandSettings.getDisabledHardcodedCommands());
         worthCommandEnabled = commandSettings.isWorthCommandEnabled();
         worthCommandLabels = new ArrayList<String>(commandSettings.getWorthCommandLabels());
         sellCommandLabels = new ArrayList<String>(commandSettings.getSellCommandLabels());
         sellAllCommandAliases = new ArrayList<String>(commandSettings.getSellAllCommandAliases());
         sellHandCommandAliases = new ArrayList<String>(commandSettings.getSellHandCommandAliases());
         sellHandAllCommandAliases = new ArrayList<String>(commandSettings.getSellHandAllCommandAliases());
         disableCommandSell = !commandSettings.isSellCommandEnabled();
      }

      net.zaminmc.zaminshop.config.settings.MenuSettings menuSettings = snapshot.getMenuSettings();
      if (menuSettings != null) {
         disableMainMenu = menuSettings.isDisableMainMenu();
         searchEnabled = menuSettings.isSearchEnabled();
         searchMode = toLegacySearchMode(menuSettings.getSearchMode());
         searchFuzzy = searchMode == SearchMode.FUZZY || searchMode == SearchMode.SMART;
         searchOnUnknownShopCommand = menuSettings.isSearchOnUnknownShopCommand();
         searchMaxResults = menuSettings.getSearchMaxResults();
         recentMenuEnabled = menuSettings.isRecentMenuEnabled();
         recentMenuShowBought = menuSettings.isRecentMenuShowBought();
         recentMenuShowSold = menuSettings.isRecentMenuShowSold();
         recentMenuMergeDuplicates = menuSettings.isRecentMenuMergeDuplicates();
         recentMenuMaxRecordsPerPlayer = menuSettings.getRecentMenuMaxRecordsPerPlayer();
         returnToShop = menuSettings.isReturnToShop();
      }

      net.zaminmc.zaminshop.config.settings.ShopDefaultsSettings shopDefaultsSettings = snapshot.getShopDefaultsSettings();
      if (shopDefaultsSettings != null) {
         enableBuyGUI = shopDefaultsSettings.isEnableBuyGui();
         enableSellGUI = shopDefaultsSettings.isEnableSellGui();
         enableBulkBuyGUI = shopDefaultsSettings.isEnableBulkBuyGui();
         enableBulkSellGUI = shopDefaultsSettings.isEnableBulkSellGui();
         enableSellAll = shopDefaultsSettings.isEnableSellAll();
         openBulkGuiImmediately = shopDefaultsSettings.isOpenBulkGuiImmediately();
      }

      net.zaminmc.zaminshop.config.settings.SafetySettings safetySettings = snapshot.getSafetySettings();
      if (safetySettings != null) {
         transactionSafetyEnabled = safetySettings.isTransactionSafetyEnabled();
         transactionSafetyPerPlayerLock = safetySettings.isTransactionSafetyPerPlayerLock();
         transactionSafetyLockTimeoutMs = safetySettings.getTransactionSafetyLockTimeoutMs();
         transactionSafetyDebugFailures = safetySettings.isTransactionSafetyDebugFailures();
         transactionSafetyLowTpsEnabled = safetySettings.isTransactionSafetyLowTpsEnabled();
         guiSecurityLogSuspiciousClicks = safetySettings.isGuiSecurityLogSuspiciousClicks();
         guiSecurityCloseOnInvalidSession = safetySettings.isGuiSecurityCloseOnInvalidSession();
         guiSecurityStrictHolderValidation = safetySettings.isGuiSecurityStrictHolderValidation();
         guiSecurityStrictInventoryReferenceValidation = safetySettings.isGuiSecurityStrictInventoryReferenceValidation();
         overwatcherEnabled = safetySettings.isPriceProtectionEnabled();
         overwatcherBlockCriticalShops = safetySettings.isPriceProtectionBlockUnsafeShopItems();
      }

      net.zaminmc.zaminshop.config.settings.EconomySettings economySettings = snapshot.getEconomySettings();
      if (economySettings != null) {
         defaultCurrencyProviderId = economySettings.getDefaultCurrencyProviderId();
         currencySelectionEnabled = economySettings.isCurrencySelectionEnabled();
         currencySelectionBeforeAmountSelector = economySettings.isCurrencySelectionBeforeAmountSelector();
         currencySelectionRememberLastProvider = economySettings.isCurrencySelectionRememberLastProvider();
      }

      net.zaminmc.zaminshop.config.settings.DatabaseSettings databaseSettings = snapshot.getDatabaseSettings();
      if (databaseSettings != null) {
         databaseType = databaseSettings.getDatabaseType();
         databaseMySQLHost = databaseSettings.getMysqlHost();
         databaseMySQLPort = databaseSettings.getMysqlPort();
         databaseMySQLDatabase = databaseSettings.getMysqlDatabase();
         databaseMySQLUser = databaseSettings.getMysqlUser();
         databaseMySQLPassword = databaseSettings.getMysqlPassword();
         databaseTableNamePlayers = databaseSettings.getPlayersTableName();
         databaseMySQLParameters = new LinkedHashMap<String, String>(databaseSettings.getMysqlParameters());
      }

      net.zaminmc.zaminshop.config.settings.FormattingSettings formattingSettings = snapshot.getFormattingSettings();
      if (formattingSettings != null) {
         autoMessagePrefix = formattingSettings.isAutoMessagePrefix();
         buyPriceForUnsellablePlaceholder = formattingSettings.getBuyPriceForUnsellablePlaceholder();
         sellPriceForUnsellablePlaceholder = formattingSettings.getSellPriceForUnsellablePlaceholder();
         numberFormatDecimalSeparator = formattingSettings.getNumberFormatDecimalSeparator();
         numberFormatGroupingSeparator = formattingSettings.getNumberFormatGroupingSeparator();
         numberFormatMinimumIntegerDigits = formattingSettings.getNumberFormatMinimumIntegerDigits();
         numberFormatMaximumIntegerDigits = formattingSettings.getNumberFormatMaximumIntegerDigits();
         numberFormatMinimumFractionDigits = formattingSettings.getNumberFormatMinimumFractionDigits();
         numberFormatMaximumFractionDigits = formattingSettings.getNumberFormatMaximumFractionDigits();
         numberFormatHideFraction = formattingSettings.isNumberFormatHideFraction();
         numberFormatEnableShortScale = formattingSettings.isNumberFormatEnableShortScale();
         numberFormatShortScaleLimit = formattingSettings.getNumberFormatShortScaleLimit();
         numberFormatShortHandDecimalLimit = formattingSettings.getNumberFormatShortHandDecimalLimit();
         numberFormatShortHandNumberLimit = formattingSettings.getNumberFormatShortHandNumberLimit();
         capitalizeItemNames = formattingSettings.isCapitalizeItemNames();
         displayPriceModifiersInPercents = formattingSettings.isDisplayPriceModifiersInPercents();
      }

      net.zaminmc.zaminshop.config.settings.LoggingSettings loggingSettings = snapshot.getLoggingSettings();
      if (loggingSettings != null) {
         logToConsole = loggingSettings.isLogToConsole();
         logToFile = loggingSettings.isLogToFile();
         transactionAuditEnabled = loggingSettings.isTransactionAuditEnabled();
         transactionAuditLogSuccess = loggingSettings.isTransactionAuditLogSuccess();
         transactionAuditLogFailures = loggingSettings.isTransactionAuditLogFailures();
         transactionAuditIncludeInventorySummary = loggingSettings.isTransactionAuditIncludeInventorySummary();
         logFormatDate = loggingSettings.getDateFormat();
         logFormatBuyCommand = loggingSettings.getBuyCommandFormat();
         logFormatBuyEnchantment = loggingSettings.getBuyEnchantmentFormat();
         logFormatBuyPermission = loggingSettings.getBuyPermissionFormat();
         logFormatBuy = loggingSettings.getBuyItemFormat();
         logFormatSell = loggingSettings.getSellItemFormat();
         logFormatSellAll = loggingSettings.getSellAllFormat();
      }

      net.zaminmc.zaminshop.config.settings.DiagnosticsSettings diagnosticsSettings = snapshot.getDiagnosticsSettings();
      if (diagnosticsSettings != null) {
         pasteTimeoutMs = diagnosticsSettings.getPasteTimeoutMs();
         pasteMaxChars = diagnosticsSettings.getPasteMaxChars();
         yamlErrorStyle = diagnosticsSettings.getYamlErrorStyle();
         yamlErrorContextLines = diagnosticsSettings.getYamlErrorContextLines();
         yamlErrorShowFixedPreview = diagnosticsSettings.isYamlErrorShowFixedPreview();
         yamlErrorShowVisibleSpaces = diagnosticsSettings.isYamlErrorShowVisibleSpaces();
         YamlLoader.configure(yamlErrorStyle, yamlErrorContextLines, yamlErrorShowFixedPreview, yamlErrorShowVisibleSpaces);
      }

      net.zaminmc.zaminshop.config.settings.ItemMatchingSettings itemMatchingSettings = snapshot.getItemMatchingSettings();
      if (itemMatchingSettings != null) {
         defaultItemSettingsCompareMeta = itemMatchingSettings.isDefaultCompareMeta();
         defaultItemSettingsStripItemMeta = itemMatchingSettings.isDefaultStripItemMeta();
         defaultItemSettingsCompareModel = itemMatchingSettings.isDefaultCompareModel();
         defaultItemSettingsCompareDamage = itemMatchingSettings.isDefaultCompareDamage();
         defaultItemSettingsCompareNbt = itemMatchingSettings.isDefaultCompareNbt();
         defaultItemSettingsCompareRepairCost = itemMatchingSettings.isDefaultCompareRepairCost();
         enforceDefaultStackSize = itemMatchingSettings.isEnforceDefaultStackSize();
         disableUnsafeEnchantmentCheck = itemMatchingSettings.isDisableUnsafeEnchantmentCheck();
         limitEnchantmentLevelDiff = itemMatchingSettings.isLimitEnchantmentLevelDiff();
         allowEnchantmentLevelIncrease = itemMatchingSettings.isAllowEnchantmentLevelIncrease();
         maxEnchantments = itemMatchingSettings.getMaxEnchantments();
      }

      LanguageSettings languageSettings = snapshot.getLanguageSettings();
      if (languageSettings != null) {
         language = languageSettings.getLanguageCode();
      }

      net.zaminmc.zaminshop.config.settings.BlockLinkSettings blockLinkSettings = snapshot.getBlockLinkSettings();
      if (blockLinkSettings != null) {
         // The current block link service still reads directly from config on reload.
         // Mirroring the snapshot here keeps simple command/runtime checks aligned
         // until the service itself is moved fully onto immutable settings.
      }

      net.zaminmc.zaminshop.config.settings.IntegrationSettings integrationSettings = snapshot.getIntegrationSettings();
      if (integrationSettings != null) {
         spawnerProvider = integrationSettings.getSpawnerProvider();
      }

      net.zaminmc.zaminshop.config.settings.DebugSettings debugSettings = snapshot.getDebugSettings();
      if (debugSettings != null) {
         debug = debugSettings.isDebug();
         startupLogBanner = debugSettings.isStartupLogBanner();
         startupLogShowShopBreakdown = debugSettings.isStartupLogShowShopBreakdown();
         hideShopLoadingSupportMessage = debugSettings.isHideShopLoadingSupportMessage();
      }
   }

   public static void loadItemStacks() {
      loadItemStacks(getGuiSettingsConfig(), getShopDirectoryConfig(), getAmountSelectorConfig(), getBulkBuyConfig(), getBulkSellConfig());
   }

   public static void loadItemStacks(ConfigSnapshot snapshot) {
      if (snapshot == null) {
         loadItemStacks();
         return;
      }
      loadItemStacks(
         snapshot.getConfigGuiSettings() == null ? getGuiSettingsConfig() : snapshot.getConfigGuiSettings().getConfig(),
         snapshot.getConfigShopDirectory() == null ? getShopDirectoryConfig() : snapshot.getConfigShopDirectory().getConfig(),
         snapshot.getConfigAmountSelector() == null ? getAmountSelectorConfig() : snapshot.getConfigAmountSelector().getConfig(),
         snapshot.getConfigBulkBuy() == null ? getBulkBuyConfig() : snapshot.getConfigBulkBuy().getConfig(),
         snapshot.getConfigBulkSell() == null ? getBulkSellConfig() : snapshot.getConfigBulkSell().getConfig()
      );
   }

   private static void loadItemStacks(
      FileConfiguration guiConfiguration,
      FileConfiguration shopDirectoryConfiguration,
      FileConfiguration amountSelectorConfiguration,
      FileConfiguration bulkBuyConfiguration,
      FileConfiguration bulkSellConfiguration
   ) {
      buttonGoBack = null;
      buttonPreviousPage = null;
      buttonNextPage = null;
      itemStackSizeCappedAt.clear();
      itemStackSizeCappedAt.addAll(StackSizeLimitSettingsLoader.load(guiConfiguration));
      MenuRuntimeSettingsLoadResult runtimeSettings = MenuRuntimeSettingsLoader.load(
         guiConfiguration,
         amountSelectorConfiguration,
         bulkBuyConfiguration,
         bulkSellConfiguration
      );
      amountSelectionGUISettings = runtimeSettings.getAmountSelectorSettings();
      amountSelectionGUISettingsBulkBuy = runtimeSettings.getBulkBuySettings();
      amountSelectionGUISettingsBulkSell = runtimeSettings.getBulkSellSettings();
      transactionFailureFeedback = runtimeSettings.getTransactionFailureFeedback();
      shopMenuFillItem = runtimeSettings.getShopMenuFillItem();
   }

   public static void load() {
      lastLoadResult = loadSnapshot();
      activateSnapshot(lastLoadResult.getSnapshot());
      syncLegacyFacadeValues();
   }

   /**
    * Keep the old static Settings facade in sync while the rest of the plugin
    * still reads these fields directly.
    */
   private static void syncLegacyFacadeValues() {
      net.zaminmc.zaminshop.config.settings.DatabaseSettings databaseSettings = activeSnapshot == null ? null : activeSnapshot.getDatabaseSettings();
      net.zaminmc.zaminshop.config.settings.FormattingSettings formattingSettings = activeSnapshot == null ? null : activeSnapshot.getFormattingSettings();
      net.zaminmc.zaminshop.config.settings.LoggingSettings loggingSettings = activeSnapshot == null ? null : activeSnapshot.getLoggingSettings();
      net.zaminmc.zaminshop.config.settings.DiagnosticsSettings diagnosticsSettings = activeSnapshot == null ? null : activeSnapshot.getDiagnosticsSettings();
      net.zaminmc.zaminshop.config.settings.ItemMatchingSettings itemMatchingSettings = activeSnapshot == null ? null : activeSnapshot.getItemMatchingSettings();

      databaseMySQLHost = databaseSettings == null ? config.getString("database.mysql.host", "localhost") : databaseSettings.getMysqlHost();
      databaseMySQLDatabase = databaseSettings == null ? config.getString("database.mysql.name", "db") : databaseSettings.getMysqlDatabase();
      databaseMySQLUser = databaseSettings == null ? config.getString("database.mysql.user", "root") : databaseSettings.getMysqlUser();
      databaseMySQLPassword = databaseSettings == null ? config.getString("database.mysql.password", "") : databaseSettings.getMysqlPassword();
      databaseTableNamePlayers = databaseSettings == null ? config.getString("database.tables.players", "players") : databaseSettings.getPlayersTableName();
      shopMenuName = getShopDirectoryConfig().getString("menu_title", config.getString("shopMenuName", ""));
      buyPriceForUnsellablePlaceholder = formattingSettings == null ? getGuiSettingsConfig().getString("buy-price-for-unsellable-placeholder", "-") : formattingSettings.getBuyPriceForUnsellablePlaceholder();
      sellPriceForUnsellablePlaceholder = formattingSettings == null ? getGuiSettingsConfig().getString("sell-price-for-unsellable-placeholder", "-") : formattingSettings.getSellPriceForUnsellablePlaceholder();
      logFormatDate = loggingSettings == null ? config.getString("logging.date-format", "yyyy/MM/dd HH:mm:ss") : loggingSettings.getDateFormat();
      numberFormatDecimalSeparator = formattingSettings == null ? config.getString("formatting.number.decimal-separator", ".") : formattingSettings.getNumberFormatDecimalSeparator();
      numberFormatGroupingSeparator = formattingSettings == null ? config.getString("formatting.number.grouping-separator", ",") : formattingSettings.getNumberFormatGroupingSeparator();
      spawnerProvider = config.getString("integrations.spawner-provider", "");
      language = config.getString("language", "en_US");
      enableSellAll = getGuiSettingsConfig().getBoolean("enable-sell-all", true);
      enableBuyGUI = getGuiSettingsConfig().getBoolean("enable-buy-gui", true);
      enableSellGUI = getGuiSettingsConfig().getBoolean("enable-sell-gui", true);
      enableBulkBuyGUI = getGuiSettingsConfig().getBoolean("enable-bulk-buy-gui", true);
      enableBulkSellGUI = getGuiSettingsConfig().getBoolean("enable-bulk-sell-gui", true);
      enableBuyMoreGUI = config.getBoolean("buying.buy-more.enabled", true);
      enableSellMoreGUI = config.getBoolean("selling.sell-more.enabled", true);
      returnToShop = getGuiSettingsConfig().getBoolean("return-to-shop", true);
      enableSellGUISellAll = getGuiSettingsConfig().getBoolean("enable-sell-gui-sell-all", true);
      hideBuyPriceForUnbuyable = getGuiSettingsConfig().getBoolean("hide-buy-price-for-unbuyable", true);
      hideSellPriceForUnsellable = getGuiSettingsConfig().getBoolean("hide-sell-price-for-unsellable", true);
      autoMessagePrefix = formattingSettings == null || formattingSettings.isAutoMessagePrefix();
      logToConsole = loggingSettings != null && loggingSettings.isLogToConsole();
      logToFile = loggingSettings != null && loggingSettings.isLogToFile();
      enableAmountSelectionFix = false;
      allowAllSellAllStackSizes = config.getBoolean("selling.commands.sell-all.allow-any-stack-size", false);
      disableMainMenu = false;
      useDifferentMessagesForFreeItems = config.getBoolean("pricing.use-different-messages-for-free-items", false);
      limitEnchantmentLevelDiff = itemMatchingSettings != null && itemMatchingSettings.isLimitEnchantmentLevelDiff();
      numberFormatHideFraction = formattingSettings == null || formattingSettings.isNumberFormatHideFraction();
      displayPriceModifiersInPercents = formattingSettings == null || formattingSettings.isDisplayPriceModifiersInPercents();
      disableSudoWorldPermissionCheck = config.getBoolean("access.open-other.bypass-world-permission", false);
      disableSudoShopPermissionCheck = config.getBoolean("access.open-other.bypass-shop-permission", false);
      disableUnsafeEnchantmentCheck = itemMatchingSettings != null && itemMatchingSettings.isDisableUnsafeEnchantmentCheck();
      allowEnchantmentLevelIncrease = itemMatchingSettings == null || itemMatchingSettings.isAllowEnchantmentLevelIncrease();
      capitalizeItemNames = formattingSettings == null || formattingSettings.isCapitalizeItemNames();
      closeGuiAfterSellAll = config.getBoolean("selling.gui.close-after-sell-all", false);
      openBulkGuiImmediately = false;
      sudoAllowAllShopsAccess = config.getBoolean("access.open-other.allow-all-shops", false);
      sellHandAllowAllQuantities = config.getBoolean("selling.commands.sell-hand.allow-all-quantities", true);
      sellHandSellsAllItems = config.getBoolean("selling.commands.sell-hand.sell-all-items", false);
      sellHandExcludeFreeItems = config.getBoolean("selling.commands.sell-hand.exclude-free-items", true);
      sellHandExcludeArmorSlots = config.getBoolean("selling.commands.sell-hand.exclude-armor-slots", true);
      sellHandExcludeOffHand = config.getBoolean("selling.commands.sell-hand.exclude-off-hand", false);
      sellAllDetailedSummary = config.getBoolean("selling.commands.sell-all.detailed-summary", false);
      sellAllFindMaxSellPrice = config.getBoolean("selling.commands.sell-all.find-best-price", true);
      sellAllExcludeFreeItems = config.getBoolean("selling.commands.sell-all.exclude-free-items", true);
      sellAllExcludeArmorSlots = config.getBoolean("selling.commands.sell-all.exclude-armor-slots", true);
      sellAllExcludeOffHand = config.getBoolean("selling.commands.sell-all.exclude-off-hand", false);
      defaultItemSettingsCompareMeta = itemMatchingSettings != null && itemMatchingSettings.isDefaultCompareMeta();
      defaultItemSettingsStripItemMeta = itemMatchingSettings != null && itemMatchingSettings.isDefaultStripItemMeta();
      defaultItemSettingsCompareModel = itemMatchingSettings == null || itemMatchingSettings.isDefaultCompareModel();
      defaultItemSettingsCompareDamage = itemMatchingSettings != null && itemMatchingSettings.isDefaultCompareDamage();
      defaultItemSettingsCompareNbt = itemMatchingSettings != null && itemMatchingSettings.isDefaultCompareNbt();
      defaultItemSettingsCompareRepairCost = itemMatchingSettings != null && itemMatchingSettings.isDefaultCompareRepairCost();
      enforceDefaultStackSize = itemMatchingSettings == null || itemMatchingSettings.isEnforceDefaultStackSize();
      numberFormatEnableShortScale = formattingSettings != null && formattingSettings.isNumberFormatEnableShortScale();
      hideShopLoadingSupportMessage = config.getBoolean("startup.hide-shop-loading-support-message", false);
      disabledHardcodedCommands = normalizeCommands(config.getStringList("commands.disabled-hardcoded"));
      worthCommandEnabled = config.getBoolean("commands.worth.enabled", true);
      worthCommandLabels = normalizeCommands(config.getStringList("commands.worth.labels"));
      if (worthCommandLabels.isEmpty() && worthCommandEnabled) {
         worthCommandLabels.add("worth");
      }
      sellCommandLabels = normalizeCommands(config.getStringList("commands.sell.labels"));
      if (sellCommandLabels.isEmpty()) {
         sellCommandLabels.add("sell");
      }
      sellAllCommandAliases = normalizeCommands(config.getStringList("commands.sell.subcommands.all.aliases"));
      if (sellAllCommandAliases.isEmpty()) {
         sellAllCommandAliases.add("all");
         sellAllCommandAliases.add("a");
      }
      sellHandCommandAliases = normalizeCommands(config.getStringList("commands.sell.subcommands.hand.aliases"));
      if (sellHandCommandAliases.isEmpty()) {
         sellHandCommandAliases.add("hand");
         sellHandCommandAliases.add("h");
      }
      sellHandAllCommandAliases = normalizeCommands(config.getStringList("commands.sell.subcommands.hand-all.aliases"));
      if (sellHandAllCommandAliases.isEmpty()) {
         sellHandAllCommandAliases = normalizeCommands(config.getStringList("commands.sell.subcommands.handall.aliases"));
      }
      if (sellHandAllCommandAliases.isEmpty()) {
         sellHandAllCommandAliases.add("handall");
         sellHandAllCommandAliases.add("ha");
      }
      disableCommandSell = !config.getBoolean("commands.sell.enabled", true) || sellCommandLabels.isEmpty();
      pasteTimeoutMs = diagnosticsSettings == null ? Math.max(1000, config.getInt("advanced.paste.timeout-ms", 15000)) : diagnosticsSettings.getPasteTimeoutMs();
      pasteMaxChars = diagnosticsSettings == null ? Math.max(1000, config.getInt("advanced.paste.max-chars", 100000)) : diagnosticsSettings.getPasteMaxChars();
      yamlErrorStyle = diagnosticsSettings == null ? config.getString("diagnostics.yaml-errors.style", "detailed") : diagnosticsSettings.getYamlErrorStyle();
      yamlErrorContextLines = diagnosticsSettings == null ? Math.max(0, config.getInt("diagnostics.yaml-errors.show-context-lines", 2)) : diagnosticsSettings.getYamlErrorContextLines();
      yamlErrorShowFixedPreview = diagnosticsSettings == null
         ? config.getBoolean("diagnostics.yaml-errors.show-suggested-fix", config.getBoolean("diagnostics.yaml-errors.show-fixed-preview", true))
         : diagnosticsSettings.isYamlErrorShowFixedPreview();
      yamlErrorShowVisibleSpaces = diagnosticsSettings == null || diagnosticsSettings.isYamlErrorShowVisibleSpaces();
      YamlLoader.configure(yamlErrorStyle, yamlErrorContextLines, yamlErrorShowFixedPreview, yamlErrorShowVisibleSpaces);
      debug = config.getBoolean("debug", false);
      startupLogBanner = config.getBoolean("startup.logging.banner", true);
      startupLogShowShopBreakdown = config.getBoolean("startup.logging.show-shop-breakdown", false);
      guiSecurityLogSuspiciousClicks = true;
      guiSecurityCloseOnInvalidSession = config.getBoolean("safety.gui.close-on-invalid-session", true);
      guiSecurityStrictHolderValidation = true;
      guiSecurityStrictInventoryReferenceValidation = true;
      enableInventoryClickShortcuts = config.getBoolean("advanced.inventory-click-shortcuts.enabled", true);
      enableInventoryClickShortcutsInMainMenu = config.getBoolean("advanced.inventory-click-shortcuts.main-menu", false);
      enableInventoryClickShortcutsInShopMenu = config.getBoolean("advanced.inventory-click-shortcuts.shop-menu", true);
      enableInventoryClickShortcutsInAmountSelector = config.getBoolean("advanced.inventory-click-shortcuts.amount-selector", false);
      enableInventoryClickShortcutsInBulkBuyMenu = config.getBoolean("advanced.inventory-click-shortcuts.bulk-buy", false);
      enableInventoryClickShortcutsInBulkSellMenu = config.getBoolean("advanced.inventory-click-shortcuts.bulk-sell", false);
      transactionSafetyEnabled = config.getBoolean("safety.transactions.enabled", true);
      transactionSafetyPerPlayerLock = config.getBoolean("safety.transactions.per-player-lock", true);
      transactionSafetyBlockWhileInventoryOpen = config.getBoolean("safety.transactions.block-while-inventory-open", false);
      transactionSafetyDebugFailures = config.getBoolean("safety.transactions.debug-failures", false);
      transactionSafetyLowTpsEnabled = config.getBoolean("safety.transactions.low-tps.enabled", false);
      transactionAuditEnabled = loggingSettings != null && loggingSettings.isTransactionAuditEnabled();
      transactionAuditLogSuccess = loggingSettings != null && loggingSettings.isTransactionAuditLogSuccess();
      transactionAuditLogFailures = loggingSettings == null || loggingSettings.isTransactionAuditLogFailures();
      transactionAuditIncludeInventorySummary = loggingSettings != null && loggingSettings.isTransactionAuditIncludeInventorySummary();
      FileConfiguration currencies = currencyConfig == null ? config : currencyConfig;
      currencySafetyEnabled = currencies.getBoolean("safety.enabled", true);
      currencySafetyRejectPricesWithTooManyDecimals = currencies.getBoolean("safety.reject-prices-with-too-many-decimals", true);
      currencySafetyNormalizePlayerBalancesForChecks = currencies.getBoolean("safety.normalize-player-balances-for-checks", true);
      currencySafetyBlockNaNInfinity = currencies.getBoolean("safety.block-nan-infinity", true);
      currencySelectionEnabled = currencies.getBoolean("currency-selection.enabled", true);
      currencySelectionBeforeAmountSelector = currencies.getBoolean("currency-selection.open-before-amount-selector", true);
      currencySelectionRememberLastProvider = currencies.getBoolean("currency-selection.remember-last-provider", true);
      defaultCurrencyProviderId = EconomyProviderIds.normalize(currencies.getString("default-provider", EconomyProviderIds.VAULT));
      overwatcherEnabled = config.getBoolean("safety.price-protection.enabled", true);
      overwatcherBlockCriticalShops = config.getBoolean("safety.price-protection.block-unsafe-shop-items", true);
      overwatcherNotifyAdmins = config.getBoolean("safety.price-protection.notify-admins", true);
      overwatcherRequireConfirmation = config.getBoolean("safety.price-protection.require-confirmation", true);
      overwatcherAllowSellHigherThanBuy = config.getBoolean("safety.price-protection.allow-sell-higher-than-buy", false);
      sellLimitsEnabled = config.getBoolean("limits.sell.enabled", false);
      sellLimitsDailyEnabled = config.getBoolean("limits.sell.daily.enabled", false);
      sellLimitsWeeklyEnabled = config.getBoolean("limits.sell.weekly.enabled", false);
      suspiciousTransactionsEnabled = config.getBoolean("safety.suspicious-transactions.enabled", false);
      suspiciousTransactionsNotifyAdmins = config.getBoolean("safety.suspicious-transactions.notify-admins", true);
      suspiciousTransactionsLogConsole = config.getBoolean("safety.suspicious-transactions.log-console", true);
      suspiciousTransactionsWarnAdmins = config.getBoolean("safety.suspicious-transactions.actions.warn-admins", true);
      suspiciousTransactionsTemporarilyBlockSelling = config.getBoolean("safety.suspicious-transactions.actions.temporarily-block-selling", false);
      searchEnabled = config.getBoolean("shops.search.enabled", true);
      searchMode = resolveSearchMode();
      searchFuzzy = searchMode == SearchMode.FUZZY || searchMode == SearchMode.SMART;
      searchOnUnknownShopCommand = config.getBoolean("shops.search.on-unknown-shop-command", false);
      recentMenuEnabled = config.getBoolean("shops.recent.enabled", true);
      recentMenuShowBought = config.getBoolean("shops.recent.show-bought", true);
      recentMenuShowSold = config.getBoolean("shops.recent.show-sold", true);
      recentMenuMergeDuplicates = config.getBoolean("shops.recent.merge-duplicate-items", true);
      playerSettingDefaultConfirmPurchases = false;
      playerSettingDefaultReturnToShop = returnToShop;
      notificationThrottleEnabled = true;
      databaseMySQLPort = databaseSettings == null ? config.getInt("database.mysql.port", 3306) : databaseSettings.getMysqlPort();
      shopMenuSize = resolveShopMenuSize();
      maxEnchantments = itemMatchingSettings == null ? config.getInt("enchantments.max-enchantments", -1) : itemMatchingSettings.getMaxEnchantments();
      numberFormatMinimumIntegerDigits = formattingSettings == null ? config.getInt("formatting.number.minimum-integer-digits", 1) : formattingSettings.getNumberFormatMinimumIntegerDigits();
      numberFormatMaximumIntegerDigits = formattingSettings == null ? config.getInt("formatting.number.maximum-integer-digits", 32) : formattingSettings.getNumberFormatMaximumIntegerDigits();
      numberFormatMinimumFractionDigits = formattingSettings == null ? config.getInt("formatting.number.minimum-fraction-digits", 0) : formattingSettings.getNumberFormatMinimumFractionDigits();
      numberFormatMaximumFractionDigits = formattingSettings == null ? config.getInt("formatting.number.maximum-fraction-digits", 8) : formattingSettings.getNumberFormatMaximumFractionDigits();
      numberFormatShortHandDecimalLimit = formattingSettings == null ? config.getInt("formatting.number.short-scale.decimal-limit", 2) : formattingSettings.getNumberFormatShortHandDecimalLimit();
      numberFormatShortHandNumberLimit = formattingSettings == null ? config.getInt("formatting.number.short-scale.number-limit", 32) : formattingSettings.getNumberFormatShortHandNumberLimit();
      numberFormatShortScaleLimit = formattingSettings == null ? config.getInt("formatting.number.short-scale.start-at", 1000000) : formattingSettings.getNumberFormatShortScaleLimit();
      currencySafetyDecimalPlaces = currencies.getInt("safety.decimal-places", 2);
      guiClickCooldown = config.getLong("safety.transactions.click-cooldown-ms", 250L);
      transactionSafetyLockTimeoutMs = config.getLong("safety.transactions.lock-timeout-ms", 5000L);
      notificationThrottleDefaultCooldownMillis = Math.max(0L, config.getLong("advanced.notifications.throttling.default-cooldown-ms", 2500L));
      transactionSafetyMinimumTps = clamp(config.getDouble("safety.transactions.low-tps.minimum-tps", 17.0D), 1.0D, 20.0D);
      transactionSafetyTpsRecoveryThreshold = clamp(config.getDouble("safety.transactions.low-tps.recovery-tps", 18.5D), transactionSafetyMinimumTps, 20.0D);
      transactionSafetyTpsSmoothingFactor = clamp(config.getDouble("safety.transactions.low-tps.smoothing-factor", 0.35D), 0.05D, 1.0D);
      currencySafetyMinimumTransactionValue = currencies.getDouble("safety.minimum-transaction-value", 0.01D);
      currencySafetyMaxTransactionValue = currencies.getDouble("safety.max-transaction-value", 1.0E12D);
      overwatcherMaxSellBuyRatio = config.getDouble("safety.price-protection.max-sell-buy-ratio", 0.8D);
      sellLimitsResetTimezone = config.getString("limits.sell.reset-timezone", "server");
      sellLimitsDailyMaxMoney = config.getDouble("limits.sell.daily.max-money", 50000.0D);
      sellLimitsWeeklyMaxMoney = config.getDouble("limits.sell.weekly.max-money", 500000.0D);
      sellLimitsDailyMaxItems = config.getInt("limits.sell.daily.max-items", 50000);
      sellLimitsWeeklyMaxItems = config.getInt("limits.sell.weekly.max-items", 500000);
      suspiciousTransactionsCooldownBetweenAlertsSeconds = config.getInt("safety.suspicious-transactions.cooldown-between-alerts-seconds", 60);
      suspiciousTransactionsThresholdTransactionsPer10Seconds = config.getInt("safety.suspicious-transactions.thresholds.transactions-per-10-seconds", 20);
      suspiciousTransactionsThresholdMoneyEarnedPerMinute = config.getDouble("safety.suspicious-transactions.thresholds.money-earned-per-minute", 1000000.0D);
      suspiciousTransactionsThresholdItemsSoldPerMinute = config.getInt("safety.suspicious-transactions.thresholds.items-sold-per-minute", 50000);
      suspiciousTransactionsThresholdSameItemSalesPer10Seconds = config.getInt("safety.suspicious-transactions.thresholds.same-item-sales-per-10-seconds", 15);
      suspiciousTransactionsBlockDurationSeconds = config.getInt("safety.suspicious-transactions.actions.block-duration-seconds", 30);
      searchMaxResults = Math.max(1, Math.min(45, config.getInt("shops.search.max-results", 45)));
      recentMenuMaxRecordsPerPlayer = Math.max(1, Math.min(54, getGuiSettingsConfig().getInt("recent.max-per-player", config.getInt("shops.recent.max-records-per-player", 20))));
      favoriteMenuMaxRecordsPerPlayer = Math.max(1, Math.min(54, getGuiSettingsConfig().getInt("favorites.max-per-player", 27)));
      backOnCloseEnabled = config.getBoolean("menu-navigation.back-on-close.enabled", true);
      backOnCloseMaxDepth = Math.max(1, config.getInt("menu-navigation.back-on-close.max-depth", 5));
      backOnCloseDebug = config.getBoolean("menu-navigation.back-on-close.debug", false);
      economyTypes.clear();
      shopItemLoreFormatItem.clear();
      shopItemLoreFormatItemBuyGUI.clear();
      shopItemLoreFormatItemSellGUI.clear();
      shopItemLoreFormatItemSellGUISellAll.clear();
      shopItemLoreFormatPermission.clear();
      shopItemLoreFormatEnchantment.clear();
      shopItemLoreFormatCommand.clear();
      favoriteMenuItemLore.clear();
      recentMenuItemLore.clear();
      disableShopsInWorlds.clear();
      disableShopsInGamemodes.clear();
      specialElements.clear();
      databaseMySQLParameters.clear();
      currencyPrefixes.clear();
      currencySuffixes.clear();
      favoriteMenuPermissionLimits.clear();
      recentMenuPermissionLimits.clear();
      currencyProviderTypes.clear();
      disabledCurrencyProviderIds.clear();
      autoCurrencyProviderIds.clear();
      currencyProviderPriority.clear();
      clickActions.clear();
      ConfigurationSection providers = currencies.getConfigurationSection("providers");
      if (providers != null) {
         for(String providerId : providers.getKeys(false)) {
            String normalizedId = EconomyProviderIds.normalize(providerId);
            Object enabledValue = providers.get(providerId + ".enabled");
            boolean automatic = enabledValue instanceof String && "auto".equalsIgnoreCase(((String)enabledValue).trim());
            if (!automatic && !providers.getBoolean(providerId + ".enabled", false)) {
               disabledCurrencyProviderIds.add(normalizedId);
               continue;
            }
            EconomyType economyType = EconomyType.parse(providers.getString(providerId + ".type", providerId));
            if (economyType != null) {
               currencyProviderTypes.put(normalizedId, economyType);
               if (automatic) {
                  autoCurrencyProviderIds.add(normalizedId);
               }
               economyTypes.add(economyType);
               currencyPrefixes.put(normalizedId, providers.getString(providerId + ".prefix", ""));
               currencySuffixes.put(normalizedId, providers.getString(providerId + ".suffix", ""));
            }
         }
      }
      List<String> configuredProviderPriority = currencies.getStringList("provider-priority");
      if (configuredProviderPriority == null || configuredProviderPriority.isEmpty()) {
         currencyProviderPriority.addAll(EconomyProviderIds.DEFAULT_PRIORITY);
      } else {
         for (String providerId : configuredProviderPriority) {
            String normalizedId = EconomyProviderIds.normalize(providerId);
            if (!normalizedId.isEmpty() && !currencyProviderPriority.contains(normalizedId)) {
               currencyProviderPriority.add(normalizedId);
            }
         }
      }
      clickActions.load(getGuiSettingsConfig().getConfigurationSection("click-actions"), true);
      if (getGuiSettingsConfig().getStringList("shop-item-lore-format.item") != null) {
         shopItemLoreFormatItem = getGuiSettingsConfig().getStringList("shop-item-lore-format.item");
      }

      if (getGuiSettingsConfig().getStringList("shop-item-lore-format.item-buy-gui") != null) {
         shopItemLoreFormatItemBuyGUI = getGuiSettingsConfig().getStringList("shop-item-lore-format.item-buy-gui");
      }

      if (getGuiSettingsConfig().getStringList("shop-item-lore-format.item-sell-gui") != null) {
         shopItemLoreFormatItemSellGUI = getGuiSettingsConfig().getStringList("shop-item-lore-format.item-sell-gui");
      }

      if (getGuiSettingsConfig().getStringList("shop-item-lore-format.item-sell-gui-sell-all") != null) {
         shopItemLoreFormatItemSellGUISellAll = getGuiSettingsConfig().getStringList("shop-item-lore-format.item-sell-gui-sell-all");
      }

      if (getGuiSettingsConfig().getStringList("shop-item-lore-format.permission") != null) {
         shopItemLoreFormatPermission = getGuiSettingsConfig().getStringList("shop-item-lore-format.permission");
      }

      if (getGuiSettingsConfig().getStringList("shop-item-lore-format.enchantment") != null) {
         shopItemLoreFormatEnchantment = getGuiSettingsConfig().getStringList("shop-item-lore-format.enchantment");
      }

      if (getGuiSettingsConfig().getStringList("shop-item-lore-format.command") != null) {
         shopItemLoreFormatCommand = getGuiSettingsConfig().getStringList("shop-item-lore-format.command");
      }

      favoriteMenuItemDisplayName = getGuiSettingsConfig().getString("favorites.item-format.display-name", "&e%zaminshop-item%");
      favoriteMenuItemLore.addAll(getGuiSettingsConfig().getStringList("favorites.item-format.lore"));
      recentMenuItemDisplayName = getGuiSettingsConfig().getString("recent.item-format.display-name", "&e%zaminshop-item%");
      recentMenuItemLore.addAll(getGuiSettingsConfig().getStringList("recent.item-format.lore"));
      favoritesLimitBypassPermission = getGuiSettingsConfig().getString("favorites.bypass-permission", "zaminshop.player.favorite.unlimited");
      recentLimitBypassPermission = getGuiSettingsConfig().getString("recent.bypass-permission", "zaminshop.player.recent.unlimited");
      recentMenuLimitBehavior = getGuiSettingsConfig().getString("recent.limit-behavior", "ROLLING");
      loadPermissionLimits(getGuiSettingsConfig().getConfigurationSection("favorites.permission-limits"), favoriteMenuPermissionLimits);
      loadPermissionLimits(getGuiSettingsConfig().getConfigurationSection("recent.permission-limits"), recentMenuPermissionLimits);

      if (config.getStringList("access.disabled-worlds") != null) {
         disableShopsInWorlds = config.getStringList("access.disabled-worlds");
      }

      if (getShopDirectoryConfig().isConfigurationSection("specialElements.balance.item") || getShopDirectoryConfig().isSet("specialElements.balance.item.material")) {
         loadGuiSpecialElement(GuiSpecialElementType.BALANCE);
      }
      if (config.getStringList("access.disabled-gamemodes") != null) {
         ArrayList<GameMode> disabledGamemodes = new ArrayList<>();

         for(String gamemodeName : config.getStringList("access.disabled-gamemodes")) {
            GameMode gamemode;
            try {
               gamemode = GameMode.valueOf(gamemodeName.toUpperCase());
            } catch (IllegalArgumentException exception) {
               continue;
            }

            disabledGamemodes.add(gamemode);
         }

         disableShopsInGamemodes = disabledGamemodes;
      }

      if (databaseSettings != null) {
         databaseMySQLParameters.putAll(databaseSettings.getMysqlParameters());
      } else {
         ConfigurationSection mysqlParametersSection = config.getConfigurationSection("database.mysql.parameters");
         if (mysqlParametersSection != null) {
            for(String parameterName : mysqlParametersSection.getKeys(false)) {
               databaseMySQLParameters.put(parameterName, mysqlParametersSection.getString(parameterName));
            }
         }
      }

      currencyPrefixes.putIfAbsent(EconomyType.VAULT.name(), "$");
      currencySuffixes.put(EconomyType.EXP.name(), " exp");
      currencySuffixes.put(EconomyType.EXP_LEVELS.name(), " exp levels");
      currencySuffixes.put(EconomyType.EXCELLENT_ECONOMY.name(), " coins");
      currencySuffixes.putIfAbsent(EconomyType.ITEM.name(), " " + currencies.getString("providers.item.display-name", "Coins"));
      currencySuffixes.put(EconomyType.MYSQL_TOKENS.name(), " tokens");
      currencySuffixes.put(EconomyType.PLAYER_POINTS.name(), " points");
      currencySuffixes.put(EconomyType.TOKEN_ENCHANT.name(), " tokens");
      currencySuffixes.put(EconomyType.TOKEN_MANAGER.name(), " tokens");
      currencySuffixes.put(EconomyType.VOTING_PLUGIN.name(), " points");

      databaseType = databaseSettings == null ? parseDatabaseType() : databaseSettings.getDatabaseType();

      try {
         priceRoundType = Settings.RoundType.valueOf(config.getString("pricing.rounding").toUpperCase());
      } catch (NullPointerException | IllegalArgumentException exception) {
         priceRoundType = Settings.RoundType.NONE;
      }

      try {
         priceModifiersType = PriceModifierType.valueOf(config.getString("pricing.modifiers.type").toUpperCase());
      } catch (NullPointerException | IllegalArgumentException exception) {
         priceModifiersType = PriceModifierType.BOTH;
      }
   }

   /** Bumped whenever number-format settings reload so cached formatters rebuild. */
   public static long getNumberFormatStamp() {
      return numberFormatStamp;
   }

   public static double parsePrice(double price) {
      double roundedPrice;
      RoundType roundType = priceRoundType == null ? RoundType.NONE : priceRoundType;
      switch (roundType) {
         case DOWN:
            roundedPrice = Math.floor(price);
            break;
         case NEAREST:
            roundedPrice = (double)Math.round(price);
            break;
         case UP:
            roundedPrice = Math.ceil(price);
            break;
         case NONE:
         default:
            roundedPrice = price;
      }

      return roundedPrice;
   }

   public static int getMaxStackSize(ItemStack itemStack) {
      ItemStackSizeLimitEntry matchingLimit = null;
      if (usesPotionMetaComparison(itemStack)) {
         for(ItemStackSizeLimitEntry limitEntry : itemStackSizeCappedAt) {
            if (ItemUtils.compareItemStacks(itemStack, limitEntry.getItemStack(), false, false, false, false, true, false)) {
               matchingLimit = limitEntry;
            }
         }
      }

      if (matchingLimit == null) {
         for(ItemStackSizeLimitEntry limitEntry : itemStackSizeCappedAt) {
            if (ItemUtils.compareItemStacks(itemStack, limitEntry.getItemStack(), false, false, false, false, limitEntry.isComparePotion(), false)) {
               matchingLimit = limitEntry;
            }
         }
      }

      if (matchingLimit != null) {
         return matchingLimit.getLimit();
      } else {
         return enforceDefaultStackSize ? itemStack.getMaxStackSize() : 64;
      }
   }

   public static String formatModifierString(double modifier) {
      return displayPriceModifiersInPercents ? ChatUtils.formatDoubleString(modifier * (double)100.0F) + "%" : ChatUtils.formatDoubleString(modifier);
   }

   private static void loadGuiSpecialElement(GuiSpecialElementType type) {
      ItemStack itemStack;
      try {
         itemStack = ItemUtils.loadItemStackFromConfig(getShopDirectoryConfig(), "specialElements." + type.toString().toLowerCase() + ".item");
      } catch (ItemLoadException exception) {
         warnConfigItemLoad("specialElements." + type.toString().toLowerCase() + ".item", exception);
         return;
      }

      specialElements.add(new GuiSpecialElement(type, itemStack));
   }

   public static GuiSpecialElement getGuiSpecialElement(GuiSpecialElementType type) {
      for(GuiSpecialElement element : specialElements) {
         if (element.getType() == type) {
            return element;
         }
      }

      return null;
   }

   public static String getCurrencyPrefix(EconomyType economyType) {
      return ChatUtils.fixColors((String)currencyPrefixes.get(economyType.name()));
   }

   public static String getCurrencySuffix(EconomyType economyType) {
      return ChatUtils.fixColors((String)currencySuffixes.get(economyType.name()));
   }

   public static String getCurrencyPrefix(String providerId, EconomyType economyType) {
      String value = currencyPrefixes.get(providerId);
      return value == null ? getCurrencyPrefix(economyType) : value.isEmpty() ? "" : ChatUtils.fixColors(value);
   }

   public static String getCurrencySuffix(String providerId, EconomyType economyType) {
      String value = currencySuffixes.get(providerId);
      return value == null ? getCurrencySuffix(economyType) : value.isEmpty() ? "" : ChatUtils.fixColors(value);
   }

   private static void warnConfigItemLoad(String path, Exception exception) {
      ConfigLog.warnItemLoad(path, exception);
   }

   static ItemStack loadOptionalConfigItem(ConfigurationSection rootConfig, String path, ItemStack fallback) {
      if (!hasConfiguredItem(rootConfig, path)) {
         return fallback;
      }

      try {
         return ItemUtils.loadItemStackFromConfig(rootConfig, path);
      } catch (MissingItemDefinitionException ignored) {
         return fallback;
      } catch (ItemLoadException exception) {
         warnConfigItemLoad(path, exception);
         return fallback;
      }
   }

   static boolean hasConfiguredItem(ConfigurationSection rootConfig, String path) {
      if (rootConfig == null || path == null || path.trim().isEmpty()) {
         return false;
      }

      ConfigurationSection section = rootConfig.getConfigurationSection(path);
      if (section != null) {
         return true;
      }

      return rootConfig.isSet(path + ".material")
         || rootConfig.isSet(path + ".item")
         || rootConfig.isSet(path + ".name")
         || rootConfig.isSet(path + ".display-name");
   }

   private static void warnConfigValue(String path, String message) {
      ConfigLog.warn(path, message);
   }

   private static void loadPermissionLimits(ConfigurationSection section, Map<String, Integer> target) {
      if (section == null || target == null) {
         return;
      }

      for (String permission : section.getKeys(false)) {
         if (permission == null || permission.trim().isEmpty()) {
            continue;
         }

         if (!section.isInt(permission)) {
            continue;
         }

         int limit = Math.max(1, section.getInt(permission, -1));
         if (limit > 0) {
            target.put(permission.trim(), limit);
         }
      }
   }

   public static int resolveFavoriteMenuLimit(Player player) {
      return resolvePlayerLimit(player, favoriteMenuMaxRecordsPerPlayer, favoritesLimitBypassPermission, favoriteMenuPermissionLimits);
   }

   public static int resolveRecentMenuLimit(Player player) {
      return resolvePlayerLimit(player, recentMenuMaxRecordsPerPlayer, recentLimitBypassPermission, recentMenuPermissionLimits);
   }

   public static boolean shouldClearRecentHistoryOnLimit() {
      return "CLEAR_ALL".equalsIgnoreCase(recentMenuLimitBehavior);
   }

   public static String formatLimit(int value) {
      return value >= Integer.MAX_VALUE ? "Unlimited" : String.valueOf(Math.max(0, value));
   }

   private static int resolvePlayerLimit(Player player, int baseLimit, String bypassPermission, Map<String, Integer> permissionLimits) {
      if (player != null && bypassPermission != null && !bypassPermission.trim().isEmpty() && player.hasPermission(bypassPermission.trim())) {
         return Integer.MAX_VALUE;
      }

      int resolved = Math.max(1, baseLimit);
      if (player != null && permissionLimits != null && !permissionLimits.isEmpty()) {
         for (Map.Entry<String, Integer> entry : permissionLimits.entrySet()) {
            if (entry.getKey() != null && !entry.getKey().trim().isEmpty() && player.hasPermission(entry.getKey().trim())) {
               resolved = Math.max(resolved, Math.max(1, entry.getValue()));
            }
         }
      }

      return resolved;
   }

   private static double clamp(double value, double minimum, double maximum) {
      if (!Double.isFinite(value)) {
         return minimum;
      }
      return Math.max(minimum, Math.min(maximum, value));
   }

   private static DataManager.DatabaseType parseDatabaseType() {
      try {
         return DataManager.DatabaseType.valueOf(config.getString("database.type").toUpperCase());
      } catch (IllegalArgumentException | NullPointerException exception) {
         return DataManager.DatabaseType.SQLITE;
      }
   }

   public static boolean isHardcodedCommandDisabled(String alias) {
      if (alias == null || alias.trim().isEmpty()) {
         return false;
      }
      return disabledHardcodedCommands.contains(alias.trim().toLowerCase(java.util.Locale.ROOT));
   }

   private static List<String> normalizeCommands(List<String> values) {
      List<String> normalized = new ArrayList<String>();
      if (values == null) {
         return normalized;
      }

      for (String value : values) {
         if (value == null) {
            continue;
         }
         String command = value.trim().toLowerCase(java.util.Locale.ROOT);
         if (command.startsWith("/")) {
            command = command.substring(1);
         }
         if (!command.isEmpty() && !normalized.contains(command)) {
            normalized.add(command);
         }
      }
      return normalized;
   }

   public static FileConfiguration getGuiSettingsConfig() {
      return guiSettingsConfig == null ? config : guiSettingsConfig;
   }

   public static FileConfiguration getShopDirectoryConfig() {
      return shopDirectoryConfig == null ? getGuiSettingsConfig() : shopDirectoryConfig;
   }

   public static FileConfiguration getAmountSelectorConfig() {
      return amountSelectorConfig == null ? getGuiSettingsConfig() : amountSelectorConfig;
   }

   public static FileConfiguration getBulkBuyConfig() {
      return bulkBuyConfig == null ? getGuiSettingsConfig() : bulkBuyConfig;
   }

   public static FileConfiguration getBulkSellConfig() {
      return bulkSellConfig == null ? getGuiSettingsConfig() : bulkSellConfig;
   }

   private static int resolveShopMenuSize() {
      FileConfiguration shopDirectoryConfig = getShopDirectoryConfig();
      int configuredSize = shopDirectoryConfig.getInt("size", 0);
      if (configuredSize > 0) {
         return configuredSize;
      } else {
         int configuredRows = shopDirectoryConfig.getInt("rows", 0);
         if (configuredRows > 0) {
            return configuredRows * 9;
         }

         return 54;
      }
   }

   private static boolean usesPotionMetaComparison(ItemStack itemStack) {
      if (itemStack == null || !ItemRuntimeSupport.current().supportsPotionMeta() || !itemStack.hasItemMeta()) {
         return false;
      }

      // Potion meta comparisons are only meaningful for items that can actually carry potion data.
      return RuntimeMaterialMatcher.isType(itemStack, "POTION", "LINGERING_POTION", "SPLASH_POTION");
   }

   public static enum RoundType {
      DOWN,
      NEAREST,
      NONE,
      UP
   }

   public static enum SearchMode {
      EXACT,
      SIMPLE,
      FUZZY,
      SMART
   }

   private static SearchMode resolveSearchMode() {
      String configuredMode = config.getString("shops.search.mode", "").trim();
      if (!configuredMode.isEmpty()) {
         try {
            return SearchMode.valueOf(configuredMode.toUpperCase(java.util.Locale.ROOT));
         } catch (IllegalArgumentException ignored) {
         }
      }

      return config.getBoolean("shops.search.fuzzy", true) ? SearchMode.FUZZY : SearchMode.SIMPLE;
   }

   private static SearchMode toLegacySearchMode(SettingsSearchMode mode) {
      if (mode == null) {
         return SearchMode.FUZZY;
      }

      switch(mode) {
      case EXACT:
         return SearchMode.EXACT;
      case SIMPLE:
         return SearchMode.SIMPLE;
      case SMART:
         return SearchMode.SMART;
      case FUZZY:
      default:
         return SearchMode.FUZZY;
      }
   }
}
