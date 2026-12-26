package net.zaminmc.zaminshop.config.settings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.zaminmc.zaminshop.service.economy.EconomyProviderIds;

public final class EconomySettings {
   private final String defaultCurrencyProviderId;
   private final List<String> providerPriority;
   private final boolean currencySelectionEnabled;
   private final boolean currencySelectionBeforeAmountSelector;
   private final boolean currencySelectionRememberLastProvider;

   public EconomySettings(
      String defaultCurrencyProviderId,
      List<String> providerPriority,
      boolean currencySelectionEnabled,
      boolean currencySelectionBeforeAmountSelector,
      boolean currencySelectionRememberLastProvider
   ) {
      this.defaultCurrencyProviderId = defaultCurrencyProviderId == null ? EconomyProviderIds.VAULT : defaultCurrencyProviderId;
      this.providerPriority = providerPriority == null
         ? EconomyProviderIds.DEFAULT_PRIORITY
         : Collections.unmodifiableList(new ArrayList<String>(providerPriority));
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

   public List<String> getProviderPriority() {
      return this.providerPriority;
   }
}
