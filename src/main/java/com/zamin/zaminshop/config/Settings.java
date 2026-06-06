package com.zamin.zaminshop.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.entry.ItemStackSizeLimitEntry;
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
   public static String playerIdentityMode;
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
   public static boolean disablePermissionCache;
   public static boolean numberFormatEnableShortScale;
   public static boolean hideShopLoadingSupportMessage;
   public static boolean disableCommandSell;
   public static boolean startupLogBanner;
   public static boolean startupLogDebug;
   public static boolean startupLogShowShopBreakdown;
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
   public static boolean transactionAuditEnabled;
   public static boolean transactionAuditLogSuccess;
   public static boolean transactionAuditLogFailures;
   public static boolean transactionAuditIncludeInventorySummary;
   public static boolean currencySafetyEnabled;
   public static boolean currencySafetyRejectPricesWithTooManyDecimals;
   public static boolean currencySafetyNormalizePlayerBalancesForChecks;
   public static boolean currencySafetyBlockNaNInfinity;
   public static boolean riskGuardEnabled;
   public static boolean riskGuardBlockCriticalShops;
   public static boolean riskGuardNotifyAdmins;
   public static boolean riskGuardRequireConfirmation;
   public static boolean riskGuardAllowSellHigherThanBuy;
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
   public static boolean playerSettingDefaultConfirmPurchases;
   public static boolean playerSettingDefaultReturnToShop;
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
   public static double currencySafetyMinimumTransactionValue;
   public static double currencySafetyMaxTransactionValue;
   public static double riskGuardMaxSellBuyRatio;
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
   public static List<GameMode> disableShopsInGamemodes = new ArrayList<>();
   public static Set<ItemStackSizeLimitEntry> itemStackSizeCappedAt = new LinkedHashSet<>();
   public static List<GuiSpecialElement> specialElements = new ArrayList<>();
   public static Map<String, String> databaseMySQLParameters = new HashMap<>();
   public static Map<String, String> currencyPrefixes = new HashMap<>();
   public static Map<String, String> currencySuffixes = new HashMap<>();
   public static GuiClickActions clickActions = new GuiClickActions();
   public static MenuWithItemSettings amountSelectionGUISettings;
   public static MenuSettings amountSelectionGUISettingsBulkBuy;
   public static MenuSettings amountSelectionGUISettingsBulkSell;
   public static DataManager.DatabaseType databaseType;
   public static RoundType priceRoundType;
   public static PriceModifierType priceModifiersType;
   public static ItemStack shopMenuFillItem;
   private static FileConfiguration config;
   private static FileConfiguration guiSettingsConfig;
   private static FileConfiguration shopDirectoryConfig;
   private static FileConfiguration amountSelectorConfig;
   private static FileConfiguration bulkBuyConfig;
   private static FileConfiguration bulkSellConfig;

   public static void setConfig(BConfig configFile) {
      config = configFile.getConfig();
   }

   public static void setGuiConfigs(BConfig guiSettings, BConfig shopDirectory, BConfig amountSelector, BConfig bulkBuy, BConfig bulkSell) {
      guiSettingsConfig = guiSettings.getConfig();
      shopDirectoryConfig = shopDirectory == null ? null : shopDirectory.getConfig();
      amountSelectorConfig = amountSelector.getConfig();
      bulkBuyConfig = bulkBuy.getConfig();
      bulkSellConfig = bulkSell.getConfig();
   }

   public static void loadItemStacks() {
      itemStackSizeCappedAt.clear();
      FileConfiguration guiConfiguration = getGuiSettingsConfig();
      FileConfiguration shopDirectoryConfiguration = getShopDirectoryConfig();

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

      amountSelectionGUISettings = new MenuWithItemSettings(getAmountSelectorConfig(), "amount-selector");
      amountSelectionGUISettingsBulkBuy = new MenuSettings(getBulkBuyConfig(), "bulk-buy");
      amountSelectionGUISettingsBulkSell = new MenuSettings(getBulkSellConfig(), "bulk-sell");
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
      databaseMySQLHost = config.getString("database.mySQLHost", "localhost");
      databaseMySQLDatabase = config.getString("database.mySQLDatabase", "db");
      databaseMySQLUser = config.getString("database.mySQLUser", "root");
      databaseMySQLPassword = config.getString("database.mySQLPassword", "");
      databaseTableNamePlayers = config.getString("database.tableNames.players", "players");
      playerIdentityMode = config.getString("player-identity.mode", "AUTO");
      shopMenuName = getShopDirectoryConfig().getString("menu_title", config.getString("shopMenuName", ""));
      buyPriceForUnsellablePlaceholder = getGuiSettingsConfig().getString("buyPriceForUnsellablePlaceholder", config.getString("buyPriceForUnsellablePlaceholder", "-"));
      sellPriceForUnsellablePlaceholder = getGuiSettingsConfig().getString("sellPriceForUnsellablePlaceholder", config.getString("sellPriceForUnsellablePlaceholder", "-"));
      logFormatDate = config.getString("log.formatDate", "yyyy/MM/dd HH:mm:ss");
      logFormatBuyCommand = config.getString("log.formatBuyCommand", "%player% purchased command '%command%' for %price% in %shop%");
      logFormatBuyEnchantment = config.getString("log.formatBuyEnchantment", "%player% purchased %enchantment% for %price% in %shop%");
      logFormatBuyPermission = config.getString("log.formatBuyPermission", "%player% purchased permission %permission% for %price% in %shop%");
      logFormatBuy = config.getString("log.formatBuy", "%player% purchased %amount% x %item% for %price% in %shop%");
      logFormatSell = config.getString("log.formatSell", "%player% sold %amount% x %item% for %price% in %shop%");
      logFormatSellAll = config.getString("log.formatSellAll", "%player% sold all matching %item% (%amount%) for %price% in %shop%");
      numberFormatDecimalSeparator = config.getString("numberFormat.decimalSeparator", ".");
      numberFormatGroupingSeparator = config.getString("numberFormat.groupingSeparator", ",");
      spawnerProvider = config.getString("spawnerProvider", "");
      language = config.getString("language", "en_US");
      enableSellAll = getGuiSettingsConfig().getBoolean("enableSellAll", config.getBoolean("enableSellAll", true));
      enableBuyGUI = getGuiSettingsConfig().getBoolean("enableBuyGUI", config.getBoolean("enableBuyGUI", true));
      enableSellGUI = getGuiSettingsConfig().getBoolean("enableSellGUI", config.getBoolean("enableSellGUI", true));
      enableBulkBuyGUI = getGuiSettingsConfig().getBoolean("enableBulkBuyGUI", config.getBoolean("enableBulkBuyGUI", true));
      enableBulkSellGUI = getGuiSettingsConfig().getBoolean("enableBulkSellGUI", config.getBoolean("enableBulkSellGUI", true));
      enableBuyMoreGUI = config.getBoolean("enableBuyMoreGUI", true);
      enableSellMoreGUI = config.getBoolean("enableSellMoreGUI", true);
      returnToShop = config.getBoolean("returnToShop", true);
      quickBuySell = config.getBoolean("quickBuySell", false);
      enableSellGUISellAll = getGuiSettingsConfig().getBoolean("enableSellGUISellAll", config.getBoolean("enableSellGUISellAll", true));
      hideBuyPriceForUnbuyable = getGuiSettingsConfig().getBoolean("hideBuyPriceForUnbuyable", config.getBoolean("hideBuyPriceForUnbuyable", true));
      hideSellPriceForUnsellable = getGuiSettingsConfig().getBoolean("hideSellPriceForUnsellable", config.getBoolean("hideSellPriceForUnsellable", true));
      logToConsole = config.getBoolean("log.toConsole", false);
      logToFile = config.getBoolean("log.toFile", false);
      enableAmountSelectionFix = config.getBoolean("enableAmountSelectionFix", false);
      allowAllSellAllStackSizes = config.getBoolean("allowAllSellAllStackSizes", false);
      disableMainMenu = config.getBoolean("disableMainMenu", false);
      useDifferentMessagesForFreeItems = config.getBoolean("useDifferentMessagesForFreeItems", false);
      limitEnchantmentLevelDiff = config.getBoolean("limitEnchantmentLevelDiff", false);
      numberFormatHideFraction = config.getBoolean("numberFormat.hideFraction", true);
      displayPriceModifiersInPercents = config.getBoolean("displayPriceModifiersInPercents", true);
      disableSudoWorldPermissionCheck = config.getBoolean("disableSudoWorldPermissionCheck", false);
      disableSudoShopPermissionCheck = config.getBoolean("disableSudoShopPermissionCheck", false);
      disableUnsafeEnchantmentCheck = config.getBoolean("disableUnsafeEnchantmentCheck", false);
      allowEnchantmentLevelIncrease = config.getBoolean("allowEnchantmentLevelIncrease", true);
      capitalizeItemNames = config.getBoolean("capitalizeItemNames", true);
      closeGuiAfterSellAll = config.getBoolean("closeGuiAfterSellAll", false);
      openBulkGuiImmediately = config.getBoolean("openBulkGuiImmediately", false);
      sudoAllowAllShopsAccess = config.getBoolean("sudoAllowAllShopsAccess", false);
      sellHandAllowAllQuantities = config.getBoolean("sellHand.allowAllQuantities", true);
      sellHandSellsAllItems = config.getBoolean("sellHand.sellsAllItems", false);
      sellHandExcludeFreeItems = config.getBoolean("sellHand.excludeFreeItems", true);
      sellHandExcludeArmorSlots = config.getBoolean("sellHand.excludeArmorSlots", true);
      sellHandExcludeOffHand = config.getBoolean("sellHand.excludeOffHand", false);
      sellAllDetailedSummary = config.getBoolean("sellAll.detailedSummary", false);
      sellAllFindMaxSellPrice = config.getBoolean("sellAll.findMaxSellPrice", true);
      sellAllExcludeFreeItems = config.getBoolean("sellAll.excludeFreeItems", true);
      sellAllExcludeArmorSlots = config.getBoolean("sellAll.excludeArmorSlots", true);
      sellAllExcludeOffHand = config.getBoolean("sellAll.excludeOffHand", false);
      defaultItemSettingsCompareMeta = config.getBoolean("defaultItemSettings.compareMeta", false);
      defaultItemSettingsStripItemMeta = config.getBoolean("defaultItemSettings.stripItemMeta", false);
      defaultItemSettingsCompareModel = config.getBoolean("defaultItemSettings.compareModel", true);
      defaultItemSettingsCompareDamage = config.getBoolean("defaultItemSettings.compareDamage", false);
      defaultItemSettingsCompareNbt = config.getBoolean("defaultItemSettings.compareNbt", false);
      defaultItemSettingsCompareRepairCost = config.getBoolean("defaultItemSettings.compareRepairCost", false);
      enforceDefaultStackSize = config.getBoolean("enforceDefaultStackSize", true);
      disablePermissionCache = config.getBoolean("disablePermissionCache", false);
      numberFormatEnableShortScale = config.getBoolean("numberFormat.shortScale.enableShortScaleNumbering", false);
      hideShopLoadingSupportMessage = config.getBoolean("hideShopLoadingSupportMessage", false);
      disableCommandSell = config.getBoolean("disableCommands.sell", false);
      startupLogBanner = config.getBoolean("startup-log.banner", true);
      startupLogDebug = config.getBoolean("startup-log.debug", false);
      startupLogShowShopBreakdown = config.getBoolean("startup-log.show-shop-breakdown", false);
      enableInventoryClickShortcuts = config.getBoolean("inventoryClickShortcuts.enabled", true);
      enableInventoryClickShortcutsInMainMenu = config.getBoolean("inventoryClickShortcuts.mainMenu", false);
      enableInventoryClickShortcutsInShopMenu = config.getBoolean("inventoryClickShortcuts.shopMenu", true);
      enableInventoryClickShortcutsInAmountSelector = config.getBoolean("inventoryClickShortcuts.amountSelector", false);
      enableInventoryClickShortcutsInBulkBuyMenu = config.getBoolean("inventoryClickShortcuts.bulkBuy", false);
      enableInventoryClickShortcutsInBulkSellMenu = config.getBoolean("inventoryClickShortcuts.bulkSell", false);
      transactionSafetyEnabled = config.getBoolean("transaction-safety.enabled", true);
      transactionSafetyPerPlayerLock = config.getBoolean("transaction-safety.per-player-lock", true);
      transactionSafetyBlockWhileInventoryOpen = config.getBoolean("transaction-safety.block-while-inventory-open", false);
      transactionSafetyDebugFailures = config.getBoolean("transaction-safety.debug-failures", false);
      transactionAuditEnabled = config.getBoolean("transaction-audit.enabled", false);
      transactionAuditLogSuccess = config.getBoolean("transaction-audit.log-success", false);
      transactionAuditLogFailures = config.getBoolean("transaction-audit.log-failures", true);
      transactionAuditIncludeInventorySummary = config.getBoolean("transaction-audit.include-inventory-summary", false);
      currencySafetyEnabled = config.getBoolean("currency-safety.enabled", true);
      currencySafetyRejectPricesWithTooManyDecimals = config.getBoolean("currency-safety.reject-prices-with-too-many-decimals", true);
      currencySafetyNormalizePlayerBalancesForChecks = config.getBoolean("currency-safety.normalize-player-balances-for-checks", true);
      currencySafetyBlockNaNInfinity = config.getBoolean("currency-safety.block-nan-infinity", true);
      riskGuardEnabled = config.getBoolean("risk-guard.enabled", true);
      riskGuardBlockCriticalShops = config.getBoolean("risk-guard.block-critical-shops", true);
      riskGuardNotifyAdmins = config.getBoolean("risk-guard.notify-admins", true);
      riskGuardRequireConfirmation = config.getBoolean("risk-guard.require-confirmation", true);
      riskGuardAllowSellHigherThanBuy = config.getBoolean("risk-guard.allow-sell-higher-than-buy", false);
      sellLimitsEnabled = config.getBoolean("sell-limits.enabled", false);
      sellLimitsDailyEnabled = config.getBoolean("sell-limits.daily.enabled", false);
      sellLimitsWeeklyEnabled = config.getBoolean("sell-limits.weekly.enabled", false);
      suspiciousTransactionsEnabled = config.getBoolean("suspicious-transactions.enabled", false);
      suspiciousTransactionsNotifyAdmins = config.getBoolean("suspicious-transactions.notify-admins", true);
      suspiciousTransactionsLogConsole = config.getBoolean("suspicious-transactions.log-console", true);
      suspiciousTransactionsWarnAdmins = config.getBoolean("suspicious-transactions.actions.warn-admins", true);
      suspiciousTransactionsTemporarilyBlockSelling = config.getBoolean("suspicious-transactions.actions.temporarily-block-selling", false);
      searchEnabled = config.getBoolean("search.enabled", true);
      searchMode = resolveSearchMode();
      searchFuzzy = searchMode == SearchMode.FUZZY || searchMode == SearchMode.SMART;
      searchOnUnknownShopCommand = config.getBoolean("search.search-on-unknown-shop-command", false);
      recentMenuEnabled = config.getBoolean("recent-menu.enabled", true);
      recentMenuShowBought = config.getBoolean("recent-menu.show-bought", true);
      recentMenuShowSold = config.getBoolean("recent-menu.show-sold", true);
      playerSettingDefaultConfirmPurchases = config.getBoolean("player-settings.defaults.confirm-purchases", false);
      playerSettingDefaultReturnToShop = config.getBoolean("player-settings.defaults.return-to-shop", returnToShop);
      databaseMySQLPort = config.getInt("database.mySQLPort", 3306);
      shopMenuSize = resolveShopMenuSize();
      maxEnchantments = config.getInt("maxEnchantments", -1);
      numberFormatMinimumIntegerDigits = config.getInt("numberFormat.minimumIntegerDigits", 1);
      numberFormatMaximumIntegerDigits = config.getInt("numberFormat.maximumIntegerDigits", 32);
      numberFormatMinimumFractionDigits = config.getInt("numberFormat.minimumFractionDigits", 0);
      numberFormatMaximumFractionDigits = config.getInt("numberFormat.maximumFractionDigits", 8);
      numberFormatShortHandDecimalLimit = config.getInt("numberFormat.shortScale.shortHandDecimalLimit", 2);
      numberFormatShortHandNumberLimit = config.getInt("numberFormat.shortScale.shortHandNumberLimit", 32);
      numberFormatShortScaleLimit = config.getInt("numberFormat.shortScale.shortScaleLimit", 1000000);
      currencySafetyDecimalPlaces = config.getInt("currency-safety.decimal-places", 2);
      guiClickCooldown = config.getLong("gui.clickCooldown", 250L);
      transactionSafetyLockTimeoutMs = config.getLong("transaction-safety.lock-timeout-ms", 5000L);
      currencySafetyMinimumTransactionValue = config.getDouble("currency-safety.minimum-transaction-value", 0.01D);
      currencySafetyMaxTransactionValue = config.getDouble("currency-safety.max-transaction-value", 1.0E12D);
      riskGuardMaxSellBuyRatio = config.getDouble("risk-guard.max-sell-buy-ratio", 0.8D);
      sellLimitsResetTimezone = config.getString("sell-limits.reset-timezone", "server");
      sellLimitsDailyMaxMoney = config.getDouble("sell-limits.daily.max-money", 50000.0D);
      sellLimitsWeeklyMaxMoney = config.getDouble("sell-limits.weekly.max-money", 500000.0D);
      sellLimitsDailyMaxItems = config.getInt("sell-limits.daily.max-items", 50000);
      sellLimitsWeeklyMaxItems = config.getInt("sell-limits.weekly.max-items", 500000);
      suspiciousTransactionsCooldownBetweenAlertsSeconds = config.getInt("suspicious-transactions.cooldown-between-alerts-seconds", 60);
      suspiciousTransactionsThresholdTransactionsPer10Seconds = config.getInt("suspicious-transactions.thresholds.transactions-per-10-seconds", 20);
      suspiciousTransactionsThresholdMoneyEarnedPerMinute = config.getDouble("suspicious-transactions.thresholds.money-earned-per-minute", 1000000.0D);
      suspiciousTransactionsThresholdItemsSoldPerMinute = config.getInt("suspicious-transactions.thresholds.items-sold-per-minute", 50000);
      suspiciousTransactionsThresholdSameItemSalesPer10Seconds = config.getInt("suspicious-transactions.thresholds.same-item-sales-per-10-seconds", 15);
      suspiciousTransactionsBlockDurationSeconds = config.getInt("suspicious-transactions.actions.block-duration-seconds", 30);
      searchMaxResults = Math.max(1, Math.min(45, config.getInt("search.max-results", 45)));
      recentMenuMaxRecordsPerPlayer = Math.max(1, Math.min(54, config.getInt("recent-menu.max-records-per-player", 20)));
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
      clickActions.clear();
      if (config.isString("economyType")) {
         economyTypes.add(EconomyType.valueOf(config.getString("economyType")));
      } else {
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

      if (config.getStringList("disableShopsInWorlds") != null) {
         disableShopsInWorlds = config.getStringList("disableShopsInWorlds");
      }

      if (getShopDirectoryConfig().isConfigurationSection("specialElements.balance.item") || getShopDirectoryConfig().isSet("specialElements.balance.item.material")) {
         loadGuiSpecialElement(GuiSpecialElementType.BALANCE);
      }
      if (config.getStringList("disableShopsInGamemodes") != null) {
         ArrayList<GameMode> disabledGamemodes = new ArrayList<>();

         for(String gamemodeName : config.getStringList("disableShopsInGamemodes")) {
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

      ConfigurationSection mysqlParametersSection = config.getConfigurationSection("database.mySQLParameters");
      if (mysqlParametersSection != null) {
         for(String parameterName : mysqlParametersSection.getKeys(false)) {
            databaseMySQLParameters.put(parameterName, mysqlParametersSection.getString(parameterName));
         }
      }

      currencyPrefixes.put(EconomyType.VAULT.name(), "$");
      currencySuffixes.put(EconomyType.EXP.name(), " exp");
      currencySuffixes.put(EconomyType.EXP_LEVELS.name(), " exp levels");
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
         priceRoundType = Settings.RoundType.valueOf(config.getString("roundPrices").toUpperCase());
      } catch (NullPointerException | IllegalArgumentException exception) {
         priceRoundType = Settings.RoundType.NONE;
      }

      try {
         priceModifiersType = PriceModifierType.valueOf(config.getString("priceModifiersType").toUpperCase());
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

   private static void warnConfigItemLoad(String path, Exception exception) {
      ConfigLog.warnItemLoad(path, exception);
   }

   private static void warnConfigValue(String path, String message) {
      ConfigLog.warn(path, message);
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

         configuredRows = config.getInt("shopMenuSize", 9);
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
      String configuredMode = config.getString("search.mode", "").trim();
      if (!configuredMode.isEmpty()) {
         try {
            return SearchMode.valueOf(configuredMode.toUpperCase(java.util.Locale.ROOT));
         } catch (IllegalArgumentException ignored) {
         }
      }

      return config.getBoolean("search.fuzzy", true) ? SearchMode.FUZZY : SearchMode.SIMPLE;
   }
}


