package net.zaminmc.zaminshop.config.settings;

public final class FormattingSettings {
   private final boolean autoMessagePrefix;
   private final String buyPriceForUnsellablePlaceholder;
   private final String sellPriceForUnsellablePlaceholder;
   private final String numberFormatDecimalSeparator;
   private final String numberFormatGroupingSeparator;
   private final int numberFormatMinimumIntegerDigits;
   private final int numberFormatMaximumIntegerDigits;
   private final int numberFormatMinimumFractionDigits;
   private final int numberFormatMaximumFractionDigits;
   private final boolean numberFormatHideFraction;
   private final boolean numberFormatEnableShortScale;
   private final int numberFormatShortScaleLimit;
   private final int numberFormatShortHandDecimalLimit;
   private final int numberFormatShortHandNumberLimit;
   private final boolean capitalizeItemNames;
   private final boolean displayPriceModifiersInPercents;

   public FormattingSettings(
      boolean autoMessagePrefix,
      String buyPriceForUnsellablePlaceholder,
      String sellPriceForUnsellablePlaceholder,
      String numberFormatDecimalSeparator,
      String numberFormatGroupingSeparator,
      int numberFormatMinimumIntegerDigits,
      int numberFormatMaximumIntegerDigits,
      int numberFormatMinimumFractionDigits,
      int numberFormatMaximumFractionDigits,
      boolean numberFormatHideFraction,
      boolean numberFormatEnableShortScale,
      int numberFormatShortScaleLimit,
      int numberFormatShortHandDecimalLimit,
      int numberFormatShortHandNumberLimit,
      boolean capitalizeItemNames,
      boolean displayPriceModifiersInPercents
   ) {
      this.autoMessagePrefix = autoMessagePrefix;
      this.buyPriceForUnsellablePlaceholder = buyPriceForUnsellablePlaceholder == null ? "-" : buyPriceForUnsellablePlaceholder;
      this.sellPriceForUnsellablePlaceholder = sellPriceForUnsellablePlaceholder == null ? "-" : sellPriceForUnsellablePlaceholder;
      this.numberFormatDecimalSeparator = numberFormatDecimalSeparator == null ? "." : numberFormatDecimalSeparator;
      this.numberFormatGroupingSeparator = numberFormatGroupingSeparator == null ? "," : numberFormatGroupingSeparator;
      this.numberFormatMinimumIntegerDigits = numberFormatMinimumIntegerDigits;
      this.numberFormatMaximumIntegerDigits = numberFormatMaximumIntegerDigits;
      this.numberFormatMinimumFractionDigits = numberFormatMinimumFractionDigits;
      this.numberFormatMaximumFractionDigits = numberFormatMaximumFractionDigits;
      this.numberFormatHideFraction = numberFormatHideFraction;
      this.numberFormatEnableShortScale = numberFormatEnableShortScale;
      this.numberFormatShortScaleLimit = numberFormatShortScaleLimit;
      this.numberFormatShortHandDecimalLimit = numberFormatShortHandDecimalLimit;
      this.numberFormatShortHandNumberLimit = numberFormatShortHandNumberLimit;
      this.capitalizeItemNames = capitalizeItemNames;
      this.displayPriceModifiersInPercents = displayPriceModifiersInPercents;
   }

   public boolean isAutoMessagePrefix() {
      return this.autoMessagePrefix;
   }

   public String getBuyPriceForUnsellablePlaceholder() {
      return this.buyPriceForUnsellablePlaceholder;
   }

   public String getSellPriceForUnsellablePlaceholder() {
      return this.sellPriceForUnsellablePlaceholder;
   }

   public String getNumberFormatDecimalSeparator() {
      return this.numberFormatDecimalSeparator;
   }

   public String getNumberFormatGroupingSeparator() {
      return this.numberFormatGroupingSeparator;
   }

   public int getNumberFormatMinimumIntegerDigits() {
      return this.numberFormatMinimumIntegerDigits;
   }

   public int getNumberFormatMaximumIntegerDigits() {
      return this.numberFormatMaximumIntegerDigits;
   }

   public int getNumberFormatMinimumFractionDigits() {
      return this.numberFormatMinimumFractionDigits;
   }

   public int getNumberFormatMaximumFractionDigits() {
      return this.numberFormatMaximumFractionDigits;
   }

   public boolean isNumberFormatHideFraction() {
      return this.numberFormatHideFraction;
   }

   public boolean isNumberFormatEnableShortScale() {
      return this.numberFormatEnableShortScale;
   }

   public int getNumberFormatShortScaleLimit() {
      return this.numberFormatShortScaleLimit;
   }

   public int getNumberFormatShortHandDecimalLimit() {
      return this.numberFormatShortHandDecimalLimit;
   }

   public int getNumberFormatShortHandNumberLimit() {
      return this.numberFormatShortHandNumberLimit;
   }

   public boolean isCapitalizeItemNames() {
      return this.capitalizeItemNames;
   }

   public boolean isDisplayPriceModifiersInPercents() {
      return this.displayPriceModifiersInPercents;
   }
}
