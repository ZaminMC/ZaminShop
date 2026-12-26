package net.zaminmc.zaminshop.config;

import net.zaminmc.zaminshop.common.support.ZaminConfig;

public class ConfigSnapshot {
   private final String bundledConfigProfile;
   private final String bundledGuiProfile;
   private final ZaminConfig configMain;
   private final ZaminConfig configLang;
   private final ZaminConfig configPriceModifiers;
   private final ZaminConfig configCurrency;
   private final ZaminConfig configOverwatcher;
   private final ZaminConfig configGuiSettings;
   private final ZaminConfig configShopDirectory;
   private final ZaminConfig configAmountSelector;
   private final ZaminConfig configBulkBuy;
   private final ZaminConfig configBulkSell;
   private final ZaminConfig configRecentMenu;
   private final ZaminConfig configFavoritesMenu;
   private final ZaminConfig configSearchMenu;
   private final ZaminConfig configSellGui;
   private final ZaminConfig configConfirmPurchaseMenu;
   private final ShopConfigBundle shopConfigs;

   public ConfigSnapshot(String bundledConfigProfile, String bundledGuiProfile, ZaminConfig configMain, ZaminConfig configLang, ZaminConfig configPriceModifiers, ZaminConfig configCurrency, ZaminConfig configOverwatcher, ZaminConfig configGuiSettings, ZaminConfig configShopDirectory, ZaminConfig configAmountSelector, ZaminConfig configBulkBuy, ZaminConfig configBulkSell, ZaminConfig configRecentMenu, ZaminConfig configFavoritesMenu, ZaminConfig configSearchMenu, ZaminConfig configSellGui, ZaminConfig configConfirmPurchaseMenu, ShopConfigBundle shopConfigs) {
      this.bundledConfigProfile = bundledConfigProfile;
      this.bundledGuiProfile = bundledGuiProfile;
      this.configMain = configMain;
      this.configLang = configLang;
      this.configPriceModifiers = configPriceModifiers;
      this.configCurrency = configCurrency;
      this.configOverwatcher = configOverwatcher;
      this.configGuiSettings = configGuiSettings;
      this.configShopDirectory = configShopDirectory;
      this.configAmountSelector = configAmountSelector;
      this.configBulkBuy = configBulkBuy;
      this.configBulkSell = configBulkSell;
      this.configRecentMenu = configRecentMenu;
      this.configFavoritesMenu = configFavoritesMenu;
      this.configSearchMenu = configSearchMenu;
      this.configSellGui = configSellGui;
      this.configConfirmPurchaseMenu = configConfirmPurchaseMenu;
      this.shopConfigs = shopConfigs;
   }

   public String getBundledConfigProfile() {
      return this.bundledConfigProfile;
   }

   public String getBundledGuiProfile() {
      return this.bundledGuiProfile;
   }

   public ZaminConfig getConfigMain() {
      return this.configMain;
   }

   public ZaminConfig getConfigLang() {
      return this.configLang;
   }

   public ZaminConfig getConfigPriceModifiers() {
      return this.configPriceModifiers;
   }

   public ZaminConfig getConfigCurrency() {
      return this.configCurrency;
   }

   public ZaminConfig getConfigOverwatcher() {
      return this.configOverwatcher;
   }

   public ZaminConfig getConfigGuiSettings() {
      return this.configGuiSettings;
   }

   public ZaminConfig getConfigShopDirectory() {
      return this.configShopDirectory;
   }

   public ZaminConfig getConfigAmountSelector() {
      return this.configAmountSelector;
   }

   public ZaminConfig getConfigBulkBuy() {
      return this.configBulkBuy;
   }

   public ZaminConfig getConfigBulkSell() {
      return this.configBulkSell;
   }

   public ZaminConfig getConfigRecentMenu() {
      return this.configRecentMenu;
   }

   public ZaminConfig getConfigFavoritesMenu() {
      return this.configFavoritesMenu;
   }

   public ZaminConfig getConfigSearchMenu() {
      return this.configSearchMenu;
   }

   public ZaminConfig getConfigSellGui() {
      return this.configSellGui;
   }

   public ZaminConfig getConfigConfirmPurchaseMenu() {
      return this.configConfirmPurchaseMenu;
   }

   public ShopConfigBundle getShopConfigs() {
      return this.shopConfigs;
   }
}

