package net.zaminmc.zaminshop.service.currency;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.economy.EconomyType;
import net.zaminmc.zaminshop.hook.economy.InternalEconomyProvider;
import net.zaminmc.zaminshop.service.economy.EconomyManager;
import java.util.Collections;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CurrencyResolutionServiceTest {
   @Test
   void keepsInternalAliasAvailableAsFallbackProvider() {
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

      assertEquals(1, service.resolveAvailable(item, ShopManager.ShopAction.BUY).size());
      assertEquals("internal", service.resolveAvailable(item, ShopManager.ShopAction.BUY).get(0).getProviderId());
   }

   @Test
   void fallsBackToSelectedProviderWhenLegacyShopProviderIsDisabled() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      EconomyManager economyManager = mock(EconomyManager.class);
      InternalEconomyProvider essentials = mock(InternalEconomyProvider.class);
      Shop shop = mock(Shop.class);
      ShopItem item = mock(ShopItem.class);
      when(plugin.getEconomyManager()).thenReturn(economyManager);
      when(item.getShop()).thenReturn(shop);
      when(item.getCurrencyProviderId()).thenReturn("");
      when(shop.getCurrencyProviderIds()).thenReturn(Collections.<String>emptyList());
      when(shop.getEconomyType()).thenReturn(EconomyType.VAULT);
      when(economyManager.getProviderId(EconomyType.VAULT)).thenReturn("vault");
      when(economyManager.isProviderEnabled("vault")).thenReturn(false);
      when(economyManager.getSelectedProviderId()).thenReturn("essentials");
      when(economyManager.getEconomyProvider("essentials")).thenReturn(essentials);
      when(item.getBuyPrice("essentials")).thenReturn(10.0D);

      CurrencyResolutionService service = new CurrencyResolutionService(plugin);

      assertEquals(1, service.resolveAvailable(item, ShopManager.ShopAction.BUY).size());
      assertEquals("essentials", service.resolveAvailable(item, ShopManager.ShopAction.BUY).get(0).getProviderId());
   }
}
