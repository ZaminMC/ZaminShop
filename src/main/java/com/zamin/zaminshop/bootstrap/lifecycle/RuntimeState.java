package com.zamin.zaminshop.bootstrap.lifecycle;

import com.zamin.zaminshop.config.ConfigSnapshot;
import com.zamin.zaminshop.config.canonical.ConfigCompatibilityReport;
import com.zamin.zaminshop.config.settings.SettingsSnapshot;
import com.zamin.zaminshop.feature.shop.ShopReloadService;
import com.zamin.zaminshop.gui.menu.ZMenuRegistry;
import com.zamin.zaminshop.gui.sell.SellGuiConfig;
import com.zamin.zaminshop.service.currency.CurrencySelectionTemplate;

public final class RuntimeState {
   private final ConfigSnapshot snapshot;
   private final ZMenuRegistry menuRegistry;
   private final SellGuiConfig sellGuiRuntimeConfig;
   private final CurrencySelectionTemplate currencySelectionTemplate;
    private final SettingsSnapshot settingsSnapshot;
   private final ShopReloadService.PreparedShopRuntime shopRuntime;
   private final ConfigCompatibilityReport compatibilityReport;
   private final boolean shopRuntimeLoaded;

   public RuntimeState(
      ConfigSnapshot snapshot,
      ZMenuRegistry menuRegistry,
      SellGuiConfig sellGuiRuntimeConfig,
      CurrencySelectionTemplate currencySelectionTemplate,
      SettingsSnapshot settingsSnapshot,
      ShopReloadService.PreparedShopRuntime shopRuntime,
      ConfigCompatibilityReport compatibilityReport,
      boolean shopRuntimeLoaded
   ) {
      this.snapshot = snapshot;
      this.menuRegistry = menuRegistry;
      this.sellGuiRuntimeConfig = sellGuiRuntimeConfig;
      this.currencySelectionTemplate = currencySelectionTemplate;
      this.settingsSnapshot = settingsSnapshot;
      this.shopRuntime = shopRuntime;
      this.compatibilityReport = compatibilityReport;
      this.shopRuntimeLoaded = shopRuntimeLoaded;
   }

   public ConfigSnapshot getSnapshot() {
      return this.snapshot;
   }

   public ZMenuRegistry getMenuRegistry() {
      return this.menuRegistry;
   }

   public SellGuiConfig getSellGuiRuntimeConfig() {
      return this.sellGuiRuntimeConfig;
   }

   public CurrencySelectionTemplate getCurrencySelectionTemplate() {
      return this.currencySelectionTemplate;
   }

   public SettingsSnapshot getSettingsSnapshot() {
      return this.settingsSnapshot;
   }

   public ShopReloadService.PreparedShopRuntime getShopRuntime() {
      return this.shopRuntime;
   }

   public ConfigCompatibilityReport getCompatibilityReport() {
      return this.compatibilityReport;
   }

   public boolean isShopRuntimeLoaded() {
      return this.shopRuntimeLoaded;
   }

   public boolean hasRestorableShopRuntime() {
      return this.snapshot != null && this.shopRuntime != null && this.shopRuntimeLoaded;
   }
}
