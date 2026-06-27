package com.zamin.zaminshop.service.economy;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.hook.economy.EconomyProvider;
import com.zamin.zaminshop.service.economy.EconomyType;
import java.util.LinkedHashMap;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

class EconomyManagerProviderIdTest {
   @AfterEach
   void resetSettings() {
      Settings.currencyProviderTypes.clear();
      Settings.currencyPrefixes.clear();
      Settings.currencySuffixes.clear();
      Settings.autoCurrencyProviderIds.clear();
   }

   @Test
   void keepsCustomProvidersDistinctByConfiguredId() {
      Settings.currencyProviderTypes = new LinkedHashMap<String, EconomyType>();
      Settings.currencyProviderTypes.put("credits", EconomyType.CUSTOM);
      Settings.currencyProviderTypes.put("gems", EconomyType.CUSTOM);
      Settings.currencyPrefixes.put("credits", "");
      Settings.currencyPrefixes.put("gems", "");
      Settings.currencySuffixes.put("credits", "");
      Settings.currencySuffixes.put("gems", "");

      EconomyManager manager = new EconomyManager(mock(ZaminShopPlugin.class));
      EconomyProvider credits = new TestProvider("Credits");
      EconomyProvider gems = new TestProvider("Gems");
      manager.registerCustomEconomyProvider("credits", credits);
      manager.registerCustomEconomyProvider("gems", gems);

      manager.loadEnabledProviders();

      assertSame(credits, manager.getEconomyProvider("credits"));
      assertSame(gems, manager.getEconomyProvider("gems"));
   }

   private static final class TestProvider extends EconomyProvider {
      private final String name;

      private TestProvider(String name) {
         this.name = name;
      }

      @Override
      public String getName() {
         return this.name;
      }

      @Override
      public double getBalance(Player player) {
         return 0.0D;
      }

      @Override
      protected void depositInternal(Player player, double amount) {
      }

      @Override
      protected void withdrawInternal(Player player, double amount) {
      }
   }
}
