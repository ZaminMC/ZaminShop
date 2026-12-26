package net.zaminmc.zaminshop.config.settings;

public final class ShopDefaultsSettings {
   private final boolean enableBuyGui;
   private final boolean enableSellGui;
   private final boolean enableBulkBuyGui;
   private final boolean enableBulkSellGui;
   private final boolean enableSellAll;
   private final boolean openBulkGuiImmediately;

   public ShopDefaultsSettings(
      boolean enableBuyGui,
      boolean enableSellGui,
      boolean enableBulkBuyGui,
      boolean enableBulkSellGui,
      boolean enableSellAll,
      boolean openBulkGuiImmediately
   ) {
      this.enableBuyGui = enableBuyGui;
      this.enableSellGui = enableSellGui;
      this.enableBulkBuyGui = enableBulkBuyGui;
      this.enableBulkSellGui = enableBulkSellGui;
      this.enableSellAll = enableSellAll;
      this.openBulkGuiImmediately = openBulkGuiImmediately;
   }

   public boolean isEnableBuyGui() {
      return this.enableBuyGui;
   }

   public boolean isEnableSellGui() {
      return this.enableSellGui;
   }

   public boolean isEnableBulkBuyGui() {
      return this.enableBulkBuyGui;
   }

   public boolean isEnableBulkSellGui() {
      return this.enableBulkSellGui;
   }

   public boolean isEnableSellAll() {
      return this.enableSellAll;
   }

   public boolean isOpenBulkGuiImmediately() {
      return this.openBulkGuiImmediately;
   }
}
