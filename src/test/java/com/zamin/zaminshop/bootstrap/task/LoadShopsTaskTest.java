package com.zamin.zaminshop.bootstrap.task;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.service.item.ItemManager;
import org.junit.jupiter.api.Test;

class LoadShopsTaskTest {

   @Test
   void runSkipsLoadingWhenPluginIsDisabled() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.isEnabled()).thenReturn(false);

      new LoadShopsTask(plugin).run();

      verify(plugin, never()).getItemManager();
      verify(plugin, never()).loadAfterServerLoaded();
   }

   @Test
   void runLoadsImmediatelyWhenProvidersAreReady() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      ItemManager itemManager = mock(ItemManager.class);
      when(plugin.isEnabled()).thenReturn(true);
      when(plugin.getItemManager()).thenReturn(itemManager);
      when(itemManager.areAllProvidersReady()).thenReturn(true);

      new LoadShopsTask(plugin).run();

      verify(plugin).loadAfterServerLoaded();
   }

   @Test
   void runLoadsAfterTimeoutWhenProvidersStayUnavailable() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      ItemManager itemManager = mock(ItemManager.class);
      when(plugin.isEnabled()).thenReturn(true);
      when(plugin.getItemManager()).thenReturn(itemManager);
      when(itemManager.areAllProvidersReady()).thenReturn(false);

      LoadShopsTask task = new LoadShopsTask(plugin);
      for(int attempt = 0; attempt < 20; attempt++) {
         task.run();
      }

      verify(plugin, times(1)).loadAfterServerLoaded();
   }
}
