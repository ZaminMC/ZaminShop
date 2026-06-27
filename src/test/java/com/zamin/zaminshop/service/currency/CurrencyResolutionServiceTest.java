package com.zamin.zaminshop.service.currency;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.ShopManager;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.hook.economy.InternalEconomyProvider;
import com.zamin.zaminshop.service.economy.EconomyManager;
import java.util.Collections;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CurrencyResolutionServiceTest {
   @Test
   void excludesInternalProviderFromSynchronousShopTransactions() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      EconomyManager economyManager = mock(EconomyManager.class);
      InternalEconomyProvider internal = mock(InternalEconomyProvider.class);
      Shop shop = mock(Shop.class);
      ShopItem item = mock(ShopItem.class);
      when(plugin.getEconomyManager()).thenReturn(economyManager);
      when(item.getShop()).thenReturn(shop);
      when(item.getCurrencyProviderId()).thenReturn("internal");
      when(shop.getCurrencyProviderIds()).thenReturn(Collections.<String>emptyList());
      when(economyManager.getEconomyProvider("internal")).thenReturn(internal);
      when(item.getBuyPrice("internal")).thenReturn(10.0D);

      CurrencyResolutionService service = new CurrencyResolutionService(plugin);

      assertTrue(service.resolveAvailable(item, ShopManager.ShopAction.BUY).isEmpty());
   }
}
