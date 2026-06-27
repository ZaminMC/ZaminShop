package com.zamin.zaminshop.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.entry.ItemStackSizeLimitEntry;
import com.zamin.zaminshop.config.settings.CommandSettings;
import com.zamin.zaminshop.config.settings.LanguageSettings;
import com.zamin.zaminshop.config.settings.SettingsLoadResult;
import com.zamin.zaminshop.config.settings.SettingsLoader;
import com.zamin.zaminshop.config.settings.SettingsSearchMode;
import com.zamin.zaminshop.config.settings.SettingsSnapshot;
import com.zamin.zaminshop.common.support.BConfig;
import com.zamin.zaminshop.data.DataManager;
import com.zamin.zaminshop.service.economy.EconomyType;
import com.zamin.zaminshop.exception.item.InvalidMaterialException;
import com.zamin.zaminshop.exception.item.ItemLoadException;
import com.zamin.zaminshop.gui.click.GuiClickActions;
import com.zamin.zaminshop.gui.element.button.GuiButton;
import com.zamin.zaminshop.gui.element.special.GuiSpecialElement;
import com.zamin.zaminshop.gui.element.special.GuiSpecialElementType;
import com.zamin.zaminshop.service.modifier.PriceModifierType;
import com.zamin.zaminshop.config.menu.MenuSettings;
import com.zamin.zaminshop.config.menu.MenuWithItemSettings;
import com.zamin.zaminshop.platform.item.ItemRuntimeSupport;
import com.zamin.zaminshop.platform.item.RuntimeMaterialMatcher;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.ConfigLog;
import com.zamin.zaminshop.util.ItemUtils;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;

public class Settings {
   public static String databaseMySQLHost;
   public static String databaseMySQLDatabase;
   public static String databaseMySQLUser;
   public static String databaseMySQLPassword;
   public static String databaseTableNamePlayers;
   public static String shopMenuName;
   public static String buyPriceForUnsellablePlaceholder;
   public static String sellPriceForUnsellablePlaceholder;
   public static String logFormatDate;
   public static String logFormatBuyCommand;
   public static String logFormatBuyEnchantment;
   public static String logFormatBuyPermission;
   public static String logFormatBuy;
   public static String logFormatSell;
   public static String logFormatSellAll;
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
   public static boolean quickBuySell;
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
   public static boolean sellAllDetailedSummary;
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
   public static boolean pasteEnabled;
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
   public static boolean transactionSafetyBlockWhileInventoryOpen;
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
   public static boolean overwatcherRequireConfirmation;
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
   public static int pasteTimeoutMs;
   public static int pasteMaxChars;
   public static GuiButton buttonGoBack;
   public static GuiButton buttonPreviousPage;
   public static GuiButton buttonNextPage;
   public static Set<EconomyType> economyTypes = new LinkedHashSet();
   public static List<String> shopItemLoreFormatItem = new ArrayList<>();
   public static List<String> shopItemLoreFormatItemBuyGUI = new ArrayList<>();
   public static List<String> shopItemLoreFormatItemSellGUI = new ArrayList<>();
   public static List<String> shopItemLoreFormatItemSellGUISellAll = new ArrayList<>();
   public static List<String> shopItemLoreFormatPermission = new ArrayList<>();
   public static List<String> shopItemLoreFormatEnchantment = new ArrayList<>();
   public static List<String> shopItemLoreFormatCommand = new ArrayList<>();
   public static List<String> disableShopsInWorlds = new ArrayList<>();
   public static List<String> disabledHardcodedCommands = new ArrayList<>();
   public static List<String> worthCommandLabels = new ArrayList<>();
   public static List<String> sellCommandLabels = new ArrayList<>();
   public static List<String> sellAllCommandAliases = new ArrayList<>();
   public static List<String> sellHandCommandAliases = new ArrayList<>();
   public static List<String> sellHandAllCommandAliases = new ArrayList<>();
   public static List<GameMode> disableShopsInGamemodes = new ArrayList<>();
   public static Set<ItemStackSizeLimitEntry> itemStackSizeCappedAt = new LinkedHashSet<>();
   public static List<GuiSpecialElement> specialElements = new ArrayList<>();
   public static Map<String, String> databaseMySQLParameters = new HashMap<>();
   public static Map<String, String> currencyPrefixes = new HashMap<>();
   public static Map<String, String> currencySuffixes = new HashMap<>();
   public static Map<String, EconomyType> currencyProviderTypes = new LinkedHashMap<>();
   public static Set<String> autoCurrencyProviderIds = new LinkedHashSet<>();
   public static String defaultCurrencyProviderId = "vault";
   public static boolean currencySelectionEnabled;
   public static boolean currencySelectionBeforeAmountSelector;
   public static boolean currencySelectionRememberLastProvider;
   public static GuiClickActions clickActions = new GuiClickActions();
   public static MenuWithItemSettings amountSelectionGUISettings;
   public static MenuSettings amountSelectionGUISettingsBulkBuy;
   public static MenuSettings amountSelectionGUISettingsBulkSell;
   public static TransactionFailureFeedbackSettings transactionFailureFeedback;
   public static DataManager.DatabaseType databaseType;
   public static RoundType priceRoundType;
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

   public static void setConfig(BConfig configFile) {
      config = configFile.getConfig();
   }

   public static void setFeatureConfigs(BConfig currencyFile, BConfig overwatcherFile) {
      currencyConfig = currencyFile.getConfig();
   }

   public static void setGuiConfigs(BConfig guiSettings, BConfig shopDirectory, BConfig amountSelector, BConfig bulkBuy, BConfig bulkSell) {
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
      loadLegacyValues();
   }

   public static void activateSnapshot(SettingsSnapshot snapshot) {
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

      com.zamin.zaminshop.config.settings.MenuSettings menuSettings = snapshot.getMenuSettings();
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

      com.zamin.zaminshop.config.settings.ShopDefaultsSettings shopDefaultsSettings = snapshot.getShopDefaultsSettings();
      if (shopDefaultsSettings != null) {
         enableBuyGUI = shopDefaultsSettings.isEnableBuyGui();
         enableSellGUI = shopDefaultsSettings.isEnableSellGui();
         enableBulkBuyGUI = shopDefaultsSettings.isEnableBulkBuyGui();
         enableBulkSellGUI = shopDefaultsSettings.isEnableBulkSellGui();
         enableSellAll = shopDefaultsSettings.isEnableSellAll();
         openBulkGuiImmediately = shopDefaultsSettings.isOpenBulkGuiImmediately();
      }

      com.zamin.zaminshop.config.settings.SafetySettings safetySettings = snapshot.getSafetySettings();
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

      com.zamin.zaminshop.config.settings.EconomySettings economySettings = snapshot.getEconomySettings();
      if (economySettings != null) {
         defaultCurrencyProviderId = economySettings.getDefaultCurrencyProviderId();
         currencySelectionEnabled = economySettings.isCurrencySelectionEnabled();
         currencySelectionBeforeAmountSelector = economySettings.isCurrencySelectionBeforeAmountSelector();
         currencySelectionRememberLastProvider = economySettings.isCurrencySelectionRememberLastProvider();
      }

      LanguageSettings languageSettings = snapshot.getLanguageSettings();
      if (languageSettings != null) {
         language = languageSettings.getLanguageCode();
      }

      com.zamin.zaminshop.config.settings.BlockLinkSettings blockLinkSettings = snapshot.getBlockLinkSettings();
      if (blockLinkSettings != null) {
         // The current block link service still reads directly from config on reload.
         // Mirroring the snapshot here keeps simple command/runtime checks aligned
         // until the service itself is moved fully onto immutable settings.
      }

      com.zamin.zaminshop.config.settings.IntegrationSettings integrationSettings = snapshot.getIntegrationSettings();
      if (integrationSettings != null) {
         spawnerProvider = integrationSettings.getSpawnerProvider();
      }

      com.zamin.zaminshop.config.settings.DebugSettings debugSettings = snapshot.getDebugSettings();
      if (debugSettings != null) {
         debug = debugSettings.isDebug();
         startupLogBanner = debugSettings.isStartupLogBanner();
         startupLogShowShopBreakdown = debugSettings.isStartupLogShowShopBreakdown();
         hideShopLoadingSupportMessage = debugSettings.isHideShopLoadingSupportMessage();
         pasteEnabled = debugSettings.isPasteEnabled();
         pasteTimeoutMs = debugSettings.getPasteTimeoutMs();
         pasteMaxChars = debugSettings.getPasteMaxChars();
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
      itemStackSizeCappedAt.clear();

      ItemStack goBackItem;
      try {
         goBackItem = ItemUtils.loadItemStackFromConfig(guiConfiguration, "buttons.goBack.item");
      } catch (ItemLoadException exception) {
         warnConfigItemLoad("buttons.goBack.item", exception);
         goBackItem = new ItemStack(Material.NETHER_STAR, 1);
      }

      ItemStack previousPageItem;
      try {
         previousPageItem = ItemUtils.loadItemStackFromConfig(guiConfiguration, "buttons.previousPage.item");
      } catch (ItemLoadException exception) {
         warnConfigItemLoad("buttons.previousPage.item", exception);
         previousPageItem = new ItemStack(Material.PAPER, 1);
      }

      ItemStack nextPageItem;
      try {
         nextPageItem = ItemUtils.loadItemStackFromConfig(guiConfiguration, "buttons.nextPage.item");
      } catch (ItemLoadException exception) {
         warnConfigItemLoad("buttons.nextPage.item", exception);
         nextPageItem = new ItemStack(Material.PAPER, 1);
      }

      if (guiConfiguration.get("buttons.goBack.slots") != null) {
         List<Integer> slots = guiConfiguration.getIntegerList("buttons.goBack.slots");
         buttonGoBack = new GuiButton("goBack", goBackItem, slots);
      } else if (guiConfiguration.get("buttons.goBack.slot") != null) {
         int slot = guiConfiguration.getInt("buttons.goBack.slot");
         buttonGoBack = new GuiButton("goBack", goBackItem, slot);
      }

      if (guiConfiguration.get("buttons.previousPage.slots") != null) {
         List<Integer> slots = guiConfiguration.getIntegerList("buttons.previousPage.slots");
         buttonPreviousPage = new GuiButton("previousPage", previousPageItem, slots);
      } else if (guiConfiguration.get("buttons.previousPage.slot") != null) {
         int slot = guiConfiguration.getInt("buttons.previousPage.slot");
         buttonPreviousPage = new GuiButton("previousPage", previousPageItem, slot);
      }

      if (guiConfiguration.get("buttons.nextPage.slots") != null) {
         List<Integer> slots = guiConfiguration.getIntegerList("buttons.nextPage.slots");
         buttonNextPage = new GuiButton("nextPage", nextPageItem, slots);
      } else if (guiConfiguration.get("buttons.nextPage.slot") != null) {
         int slot = guiConfiguration.getInt("buttons.nextPage.slot");
         buttonNextPage = new GuiButton("nextPage", nextPageItem, slot);
      }

      if (guiConfiguration.getStringList("itemsStackSizeCappedAt16") != null) {
         for(String materialName : guiConfiguration.getStringList("itemsStackSizeCappedAt16")) {
            ItemStack itemStack;
            boolean comparePotion = false;

            try {
               itemStack = ItemUtils.loadSimpleItemStack(materialName);
            } catch (InvalidMaterialException exception) {
               warnConfigValue("itemsStackSizeCappedAt16." + materialName, exception.getMessage());
               continue;
            }

            if (usesPotionMetaComparison(itemStack)) {
               comparePotion = true;
            }

            itemStackSizeCappedAt.add(new ItemStackSizeLimitEntry(itemStack, 16, comparePotion));
         }
      }

      ConfigurationSection stackLimitSection = guiConfiguration.getConfigurationSection("itemStackSizeCappedAt");
      if (stackLimitSection != null) {
         for(String entryId : stackLimitSection.getKeys(false)) {
            boolean comparePotion = false;
            ItemStack itemStack;

            try {
               itemStack = ItemUtils.loadItemStackFromConfig(stackLimitSection, entryId);
            } catch (ItemLoadException exception) {
               warnConfigItemLoad("itemStackSizeCappedAt." + entryId, exception);
               continue;
            }

            if (usesPotionMetaComparison(itemStack)) {
               comparePotion = true;
            }

            int limit = stackLimitSection.getInt(entryId + ".size");
            if (limit > 0) {
               itemStackSizeCappedAt.add(new ItemStackSizeLimitEntry(itemStack, limit, comparePotion));
            }
         }
      }

      amountSelectionGUISettings = new MenuWithItemSettings(amountSelectorConfiguration, "amount-selector");
      amountSelectionGUISettingsBulkBuy = new MenuSettings(bulkBuyConfiguration, "bulk-buy");
      amountSelectionGUISettingsBulkSell = new MenuSettings(bulkSellConfiguration, "bulk-sell");
      transactionFailureFeedback = TransactionFailureFeedbackSettings.load(guiConfiguration);
      shopMenuFillItem = new ItemStack(Material.AIR, 1);
      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (plugin != null && plugin.getMenuRegistry() != null && plugin.getMenuRegistry().get("shop-directory") != null && plugin.getMenuRegistry().get("shop-directory").getItems().get("filler") != null && plugin.getMenuRegistry().get("shop-directory").getItems().get("filler").getItemSpec() != null) {
         try {
            org.bukkit.configuration.file.YamlConfiguration yaml = new org.bukkit.configuration.file.YamlConfiguration();
            org.bukkit.configuration.ConfigurationSection section = yaml.createSection("item");
            com.zamin.zaminshop.gui.menu.model.ZMenuItemDefinition filler = plugin.getMenuRegistry().get("shop-directory").getItems().get("filler");
            section.set("material", filler.getItemSpec().getMaterial());
            section.set("damage", filler.getItemSpec().getDamage());
            section.set("quantity", filler.getItemSpec().getQuantity());
            section.set("name", filler.getItemSpec().getName());
            section.set("lore", filler.getItemSpec().getLore());
            section.set("glow", filler.getItemSpec().isGlow());
            section.set("item_flags", filler.getItemSpec().getFlags());
            if (filler.getItemSpec().getCustomModelData() != null) {
               section.set("custom-model-data", filler.getItemSpec().getCustomModelData());
            }

            shopMenuFillItem = ItemUtils.loadItemStackFromConfig(yaml, "item");
         } catch (ItemLoadException exception) {
            warnConfigItemLoad("items.filler", exception);
         }
      }

   }

   public static void load() {
      lastLoadResult = loadSnapshot();
      activateSnapshot(lastLoadResult.getSnapshot());
      loadLegacyValues();
   }

   private static void loadLegacyValues() {
      databaseMySQLHost = config.getString("database.mysql.host", "localhost");
      databaseMySQLDatabase = config.getString("database.mysql.name", "db");
      databaseMySQLUser = config.getString("database.mysql.user", "root");
      databaseMySQLPassword = config.getString("database.mysql.password", "");
      databaseTableNamePlayers = config.getString("database.tables.players", "players");
      shopMenuName = getShopDirectoryConfig().getString("menu_title", config.getString("shopMenuName", ""));
      buyPriceForUnsellablePlaceholder = getGuiSettingsConfig().getString("buyPriceForUnsellablePlaceholder", config.getString("buyPriceForUnsellablePlaceholder", "-"));
      sellPriceForUnsellablePlaceholder = getGuiSettingsConfig().getString("sellPriceForUnsellablePlaceholder", config.getString("sellPriceForUnsellablePlaceholder", "-"));
      logFormatDate = config.getString("logging.date-format", "yyyy/MM/dd HH:mm:ss");
      numberFormatDecimalSeparator = config.getString("formatting.number.decimal-separator", ".");
      numberFormatGroupingSeparator = config.getString("formatting.number.grouping-separator", ",");
      spawnerProvider = config.getString("integrations.spawner-provider", "");
      language = config.getString("language", "en_US");
      enableSellAll = getGuiSettingsConfig().getBoolean("enableSellAll", config.getBoolean("selling.commands.sell-all.enabled", true));
      enableBuyGUI = getGuiSettingsConfig().getBoolean("enableBuyGUI", config.getBoolean("buying.gui.enabled", true));
      enableSellGUI = getGuiSettingsConfig().getBoolean("enableSellGUI", config.getBoolean("selling.gui.enabled", true));
      enableBulkBuyGUI = getGuiSettingsConfig().getBoolean("enableBulkBuyGUI", config.getBoolean("buying.bulk.enabled", true));
      enableBulkSellGUI = getGuiSettingsConfig().getBoolean("enableBulkSellGUI", config.getBoolean("selling.bulk.enabled", true));
      enableBuyMoreGUI = config.getBoolean("buying.buy-more.enabled", true);
      enableSellMoreGUI = config.getBoolean("selling.sell-more.enabled", true);
      returnToShop = getGuiSettingsConfig().getBoolean("returnToShop", true);
      quickBuySell = getGuiSettingsConfig().getBoolean("quickBuySell", config.getBoolean("quickBuySell", false));
      enableSellGUISellAll = getGuiSettingsConfig().getBoolean("enableSellGUISellAll", config.getBoolean("selling.gui.sell-all-button", true));
      hideBuyPriceForUnbuyable = getGuiSettingsConfig().getBoolean("hideBuyPriceForUnbuyable", config.getBoolean("hideBuyPriceForUnbuyable", true));
      hideSellPriceForUnsellable = getGuiSettingsConfig().getBoolean("hideSellPriceForUnsellable", config.getBoolean("hideSellPriceForUnsellable", true));
      logToConsole = config.getBoolean("logging.transactions.to-console", false);
      logToFile = config.getBoolean("logging.transactions.to-file", false);
      enableAmountSelectionFix = config.getBoolean("advanced.amount-selector.double-click-fix", false);
      allowAllSellAllStackSizes = config.getBoolean("selling.commands.sell-all.allow-any-stack-size", false);
      disableMainMenu = config.getBoolean("shops.directory.disable-main-menu", false);
      useDifferentMessagesForFreeItems = config.getBoolean("pricing.use-different-messages-for-free-items", false);
      limitEnchantmentLevelDiff = config.getBoolean("enchantments.limit-level-difference", false);
      numberFormatHideFraction = config.getBoolean("formatting.number.hide-fraction", true);
      displayPriceModifiersInPercents = config.getBoolean("pricing.modifiers.display-as-percent", true);
      disableSudoWorldPermissionCheck = config.getBoolean("access.open-other.bypass-world-permission", false);
      disableSudoShopPermissionCheck = config.getBoolean("access.open-other.bypass-shop-permission", false);
      disableUnsafeEnchantmentCheck = config.getBoolean("enchantments.disable-unsafe-check", false);
      allowEnchantmentLevelIncrease = config.getBoolean("enchantments.allow-level-increase", true);
      capitalizeItemNames = config.getBoolean("formatting.item-names.capitalize", true);
      closeGuiAfterSellAll = config.getBoolean("selling.gui.close-after-sell-all", false);
      openBulkGuiImmediately = config.getBoolean("shops.amount-selector.open-bulk-gui-immediately", false);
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
      defaultItemSettingsCompareMeta = config.getBoolean("item-matching.defaults.compare-meta", false);
      defaultItemSettingsStripItemMeta = config.getBoolean("item-matching.defaults.strip-item-meta", false);
      defaultItemSettingsCompareModel = config.getBoolean("item-matching.defaults.compare-model", true);
      defaultItemSettingsCompareDamage = config.getBoolean("item-matching.defaults.compare-damage", false);
      defaultItemSettingsCompareNbt = config.getBoolean("item-matching.defaults.compare-nbt", false);
      defaultItemSettingsCompareRepairCost = config.getBoolean("item-matching.defaults.compare-repair-cost", false);
      enforceDefaultStackSize = config.getBoolean("item-matching.enforce-default-stack-size", true);
      numberFormatEnableShortScale = config.getBoolean("formatting.number.short-scale.enabled", false);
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
      sellHandAllCommandAliases = normalizeCommands(config.getStringList("commands.sell.subcommands.handall.aliases"));
      if (sellHandAllCommandAliases.isEmpty()) {
         sellHandAllCommandAliases.add("handall");
         sellHandAllCommandAliases.add("ha");
      }
      disableCommandSell = !config.getBoolean("commands.sell.enabled", true) || sellCommandLabels.isEmpty();
      pasteEnabled = config.getBoolean("advanced.paste.enabled", true);
      pasteTimeoutMs = Math.max(1000, config.getInt("advanced.paste.timeout-ms", 15000));
      pasteMaxChars = Math.max(1000, config.getInt("advanced.paste.max-chars", 100000));
      debug = config.getBoolean("debug", false);
      startupLogBanner = config.getBoolean("startup.logging.banner", true);
      startupLogShowShopBreakdown = config.getBoolean("startup.logging.show-shop-breakdown", false);
      guiSecurityLogSuspiciousClicks = config.getBoolean("safety.gui.log-suspicious-clicks", true);
      guiSecurityCloseOnInvalidSession = config.getBoolean("safety.gui.close-on-invalid-session", true);
      guiSecurityStrictHolderValidation = config.getBoolean("safety.gui.strict-holder-validation", true);
      guiSecurityStrictInventoryReferenceValidation = config.getBoolean("safety.gui.strict-inventory-reference-validation", true);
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
      transactionAuditEnabled = config.getBoolean("logging.transaction-audit.enabled", false);
      transactionAuditLogSuccess = config.getBoolean("logging.transaction-audit.log-success", false);
      transactionAuditLogFailures = config.getBoolean("logging.transaction-audit.log-failures", true);
      transactionAuditIncludeInventorySummary = config.getBoolean("logging.transaction-audit.include-inventory-summary", false);
      FileConfiguration currencies = currencyConfig == null ? config : currencyConfig;
      currencySafetyEnabled = currencies.getBoolean("safety.enabled", true);
      currencySafetyRejectPricesWithTooManyDecimals = currencies.getBoolean("safety.reject-prices-with-too-many-decimals", true);
      currencySafetyNormalizePlayerBalancesForChecks = currencies.getBoolean("safety.normalize-player-balances-for-checks", true);
      currencySafetyBlockNaNInfinity = currencies.getBoolean("safety.block-nan-infinity", true);
      currencySelectionEnabled = currencies.getBoolean("currency-selection.enabled", true);
      currencySelectionBeforeAmountSelector = currencies.getBoolean("currency-selection.open-before-amount-selector", true);
      currencySelectionRememberLastProvider = currencies.getBoolean("currency-selection.remember-last-provider", true);
      defaultCurrencyProviderId = currencies.getString("default-provider", "vault").trim().toLowerCase(java.util.Locale.ROOT);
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
      notificationThrottleEnabled = config.getBoolean("advanced.notifications.throttling.enabled", true);
      databaseMySQLPort = config.getInt("database.mysql.port", 3306);
      shopMenuSize = resolveShopMenuSize();
      maxEnchantments = config.getInt("enchantments.max-enchantments", -1);
      numberFormatMinimumIntegerDigits = config.getInt("formatting.number.minimum-integer-digits", 1);
      numberFormatMaximumIntegerDigits = config.getInt("formatting.number.maximum-integer-digits", 32);
      numberFormatMinimumFractionDigits = config.getInt("formatting.number.minimum-fraction-digits", 0);
      numberFormatMaximumFractionDigits = config.getInt("formatting.number.maximum-fraction-digits", 8);
      numberFormatShortHandDecimalLimit = config.getInt("formatting.number.short-scale.decimal-limit", 2);
      numberFormatShortHandNumberLimit = config.getInt("formatting.number.short-scale.number-limit", 32);
      numberFormatShortScaleLimit = config.getInt("formatting.number.short-scale.start-at", 1000000);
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
      recentMenuMaxRecordsPerPlayer = Math.max(1, Math.min(54, config.getInt("shops.recent.max-records-per-player", 20)));
      economyTypes.clear();
      shopItemLoreFormatItem.clear();
      shopItemLoreFormatItemBuyGUI.clear();
      shopItemLoreFormatItemSellGUI.clear();
      shopItemLoreFormatItemSellGUISellAll.clear();
      shopItemLoreFormatPermission.clear();
      shopItemLoreFormatEnchantment.clear();
      shopItemLoreFormatCommand.clear();
      disableShopsInWorlds.clear();
      disableShopsInGamemodes.clear();
      specialElements.clear();
      databaseMySQLParameters.clear();
      currencyPrefixes.clear();
      currencySuffixes.clear();
      currencyProviderTypes.clear();
      autoCurrencyProviderIds.clear();
      clickActions.clear();
      ConfigurationSection providers = currencies.getConfigurationSection("providers");
      if (providers != null) {
         for(String providerId : providers.getKeys(false)) {
            Object enabledValue = providers.get(providerId + ".enabled");
            boolean automatic = enabledValue instanceof String && "auto".equalsIgnoreCase(((String)enabledValue).trim());
            if (!automatic && !providers.getBoolean(providerId + ".enabled", false)) {
               continue;
            }
            EconomyType economyType = EconomyType.parse(providers.getString(providerId + ".type", providerId));
            if (economyType != null) {
               String normalizedId = providerId.toLowerCase(java.util.Locale.ROOT);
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
      if (economyTypes.isEmpty() && config.isString("economyType")) {
         economyTypes.add(EconomyType.valueOf(config.getString("economyType")));
      } else if (economyTypes.isEmpty()) {
         List<String> configuredEconomyTypes = config.getStringList("economyTypes");
         if (configuredEconomyTypes != null) {
            for(String economyTypeName : configuredEconomyTypes) {
               EconomyType economyType;
               try {
                  economyType = EconomyType.valueOf(economyTypeName);
               } catch (IllegalArgumentException exception) {
                  continue;
               }

               economyTypes.add(economyType);
            }
         }
      }

      clickActions.load(getGuiSettingsConfig().isConfigurationSection("clickActions") ? getGuiSettingsConfig().getConfigurationSection("clickActions") : config.getConfigurationSection("clickActions"), true);
      if (getGuiSettingsConfig().getStringList("shopItemLoreFormat.item") != null) {
         shopItemLoreFormatItem = getGuiSettingsConfig().getStringList("shopItemLoreFormat.item");
      }

      if (getGuiSettingsConfig().getStringList("shopItemLoreFormat.itemBuyGUI") != null) {
         shopItemLoreFormatItemBuyGUI = getGuiSettingsConfig().getStringList("shopItemLoreFormat.itemBuyGUI");
      }

      if (getGuiSettingsConfig().getStringList("shopItemLoreFormat.itemSellGUI") != null) {
         shopItemLoreFormatItemSellGUI = getGuiSettingsConfig().getStringList("shopItemLoreFormat.itemSellGUI");
      }

      if (getGuiSettingsConfig().getStringList("shopItemLoreFormat.itemSellGUISellAll") != null) {
         shopItemLoreFormatItemSellGUISellAll = getGuiSettingsConfig().getStringList("shopItemLoreFormat.itemSellGUISellAll");
      }

      if (getGuiSettingsConfig().getStringList("shopItemLoreFormat.permission") != null) {
         shopItemLoreFormatPermission = getGuiSettingsConfig().getStringList("shopItemLoreFormat.permission");
      }

      if (getGuiSettingsConfig().getStringList("shopItemLoreFormat.enchantment") != null) {
         shopItemLoreFormatEnchantment = getGuiSettingsConfig().getStringList("shopItemLoreFormat.enchantment");
      }

      if (getGuiSettingsConfig().getStringList("shopItemLoreFormat.command") != null) {
         shopItemLoreFormatCommand = getGuiSettingsConfig().getStringList("shopItemLoreFormat.command");
      }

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

      ConfigurationSection mysqlParametersSection = config.getConfigurationSection("database.mysql.parameters");
      if (mysqlParametersSection != null) {
         for(String parameterName : mysqlParametersSection.getKeys(false)) {
            databaseMySQLParameters.put(parameterName, mysqlParametersSection.getString(parameterName));
         }
      }

      currencyPrefixes.putIfAbsent(EconomyType.VAULT.name(), "$");
      currencySuffixes.put(EconomyType.EXP.name(), " exp");
      currencySuffixes.put(EconomyType.EXP_LEVELS.name(), " exp levels");
      currencySuffixes.put(EconomyType.EXCELLENT_ECONOMY.name(), " coins");
      currencySuffixes.putIfAbsent(EconomyType.ITEM.name(), " " + currencies.getString("providers.item.display-name", config.getString("item-currency.display-name", "Coins")));
      currencySuffixes.put(EconomyType.MYSQL_TOKENS.name(), " tokens");
      currencySuffixes.put(EconomyType.PLAYER_POINTS.name(), " points");
      currencySuffixes.put(EconomyType.TOKEN_ENCHANT.name(), " tokens");
      currencySuffixes.put(EconomyType.TOKEN_MANAGER.name(), " tokens");
      currencySuffixes.put(EconomyType.VOTING_PLUGIN.name(), " points");
      ConfigurationSection currencyPrefixesSection = config.getConfigurationSection("currencies.prefixes");
      if (currencyPrefixesSection != null) {
         for(String currencyName : currencyPrefixesSection.getKeys(false)) {
            currencyPrefixes.put(currencyName, currencyPrefixesSection.getString(currencyName));
         }
      }

      ConfigurationSection currencySuffixesSection = config.getConfigurationSection("currencies.suffixes");
      if (currencySuffixesSection != null) {
         for(String currencyName : currencySuffixesSection.getKeys(false)) {
            currencySuffixes.put(currencyName, currencySuffixesSection.getString(currencyName));
         }
      }

      try {
         databaseType = DataManager.DatabaseType.valueOf(config.getString("database.type").toUpperCase());
      } catch (IllegalArgumentException | NullPointerException exception) {
         databaseType = DataManager.DatabaseType.SQLITE;
      }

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

   private static void warnConfigValue(String path, String message) {
      ConfigLog.warn(path, message);
   }

   private static double clamp(double value, double minimum, double maximum) {
      if (!Double.isFinite(value)) {
         return minimum;
      }
      return Math.max(minimum, Math.min(maximum, value));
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

         configuredRows = config.getInt("shops.directory.rows", 9);
         return configuredRows > 0 ? configuredRows : 9;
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
