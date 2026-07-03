package com.zamin.zaminshop.config;

import com.zamin.zaminshop.common.support.BConfig;

public class ConfigSnapshot {
   private final String bundledConfigProfile;
   private final String bundledGuiProfile;
   private final BConfig configMain;
   private final BConfig configLang;
   private final BConfig configPriceModifiers;
   private final BConfig configCurrency;
   private final BConfig configOverwatcher;
   private final BConfig configGuiSettings;
   private final BConfig configShopDirectory;
   private final BConfig configAmountSelector;
   private final BConfig configBulkBuy;
   private final BConfig configBulkSell;
   private final BConfig configRecentMenu;
   private final BConfig configFavoritesMenu;
   private final BConfig configSearchMenu;
   private final BConfig configSellGui;
   private final BConfig configConfirmPurchaseMenu;
   private final ShopConfigBundle shopConfigs;

   public ConfigSnapshot(String bundledConfigProfile, String bundledGuiProfile, BConfig configMain, BConfig configLang, BConfig configPriceModifiers, BConfig configCurrency, BConfig configOverwatcher, BConfig configGuiSettings, BConfig configShopDirectory, BConfig configAmountSelector, BConfig configBulkBuy, BConfig configBulkSell, BConfig configRecentMenu, BConfig configFavoritesMenu, BConfig configSearchMenu, BConfig configSellGui, BConfig configConfirmPurchaseMenu, ShopConfigBundle shopConfigs) {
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

   public BConfig getConfigMain() {
      return this.configMain;
   }

   public BConfig getConfigLang() {
      return this.configLang;
   }

   public BConfig getConfigPriceModifiers() {
      return this.configPriceModifiers;
   }

   public BConfig getConfigCurrency() {
      return this.configCurrency;
   }

   public BConfig getConfigOverwatcher() {
      return this.configOverwatcher;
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

   public ShopConfigBundle getShopConfigs() {
      return this.shopConfigs;
   }
}

