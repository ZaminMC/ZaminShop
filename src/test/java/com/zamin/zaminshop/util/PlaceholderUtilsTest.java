package com.zamin.zaminshop.util;

import java.lang.reflect.Field;
import java.util.UUID;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.service.placeholder.PlaceholderContextService;
import org.bukkit.entity.Player;
import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlaceholderUtilsTest {
   @AfterEach
   void clearPluginInstance() throws Exception {
      setPluginInstance(null);
   }

   @Test
   void replacesKnownInternalSearchPlaceholdersWithoutMappedContext() throws Exception {
      Player player = mock(Player.class);
      when(player.getUniqueId()).thenReturn(UUID.randomUUID());
      when(player.getName()).thenReturn("Abasing");
      when(player.getDisplayName()).thenReturn("Abasing");
      World world = mock(World.class);
      when(world.getName()).thenReturn("world");
      when(player.getWorld()).thenReturn(world);

      PlaceholderContextService contextService = mock(PlaceholderContextService.class);
      when(contextService.getValue(player, "query")).thenReturn("");
      when(contextService.getValue(player, "search_query")).thenReturn("");
      when(contextService.getValue(player, "search_count")).thenReturn("0");
      when(contextService.getValue(player, "input")).thenReturn("");
      when(contextService.getValue(player, "search_input")).thenReturn("");
      when(contextService.getValue(player, "amount_input")).thenReturn("");
      when(contextService.getValue(player, "max")).thenReturn("");
      when(contextService.getValue(player, "max_buyable")).thenReturn("");
      when(contextService.getValue(player, "amount_max")).thenReturn("");
      when(contextService.getValue(player, "currency")).thenReturn("");
      when(contextService.getValue(player, "cost")).thenReturn("");

      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getPlaceholderContextService()).thenReturn(contextService);
      setPluginInstance(plugin);

      String rendered = PlaceholderUtils.apply(player, "Query:%query% Count:%zaminshop_search_count%");

      assertEquals("Query: Count:0", rendered);
   }

   private static void setPluginInstance(ZaminShopPlugin plugin) throws Exception {
      Field instanceField = ZaminShopPlugin.class.getDeclaredField("instance");
      instanceField.setAccessible(true);
      instanceField.set(null, plugin);
   }
}
