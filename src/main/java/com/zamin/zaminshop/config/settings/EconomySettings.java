package com.zamin.zaminshop.config.settings;

public final class EconomySettings {
   private final String defaultCurrencyProviderId;
   private final boolean currencySelectionEnabled;
   private final boolean currencySelectionBeforeAmountSelector;
   private final boolean currencySelectionRememberLastProvider;

   public EconomySettings(
      String defaultCurrencyProviderId,
      boolean currencySelectionEnabled,
      boolean currencySelectionBeforeAmountSelector,
      boolean currencySelectionRememberLastProvider
   ) {
      this.defaultCurrencyProviderId = defaultCurrencyProviderId == null ? "vault" : defaultCurrencyProviderId;
      this.currencySelectionEnabled = currencySelectionEnabled;
      this.currencySelectionBeforeAmountSelector = currencySelectionBeforeAmountSelector;
      this.currencySelectionRememberLastProvider = currencySelectionRememberLastProvider;
   }

   public String getDefaultCurrencyProviderId() {
      return this.defaultCurrencyProviderId;
   }

   public boolean isCurrencySelectionEnabled() {
      return this.currencySelectionEnabled;
   }

   public boolean isCurrencySelectionBeforeAmountSelector() {
      return this.currencySelectionBeforeAmountSelector;
   }

   public boolean isCurrencySelectionRememberLastProvider() {
      return this.currencySelectionRememberLastProvider;
   }
}
