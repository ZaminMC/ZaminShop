package net.zaminmc.zaminshop.service.placeholder;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.UUID;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.ShopPackDefinition;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlaceholderContextServiceTest {
   @Test
   void clearsPlayerAndGlobalContext() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlaceholderContextService service = new PlaceholderContextService(plugin);
      UUID playerId = UUID.randomUUID();
      Player player = mock(Player.class);
      when(player.getUniqueId()).thenReturn(playerId);

      service.setPlayerValue(player, "shop", "blocks");
      service.setGlobalValue("query", "diamond");
      assertEquals("blocks", service.getValue(player, "shop"));

      service.clearPlayer(playerId);
      assertEquals("", service.getValue(player, "shop"));

      service.clearAll();
      assertEquals("", service.getValue(player, "query"));
   }

   @Test
   void resolvesSearchPlaceholderDefaultsAndZeroValues() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlaceholderContextService service = new PlaceholderContextService(plugin);
      UUID playerId = UUID.randomUUID();
      Player player = mock(Player.class);
      when(player.getUniqueId()).thenReturn(playerId);

      service.setPlayerValue(player, "query", "");

      assertEquals("", service.getValue(player, "search-query"));
      assertEquals("0", service.getValue(player, "search-count"));

      service.setPlayerValue(player, "search-count", "0");

      assertEquals("0", service.getValue(player, "search-count"));
   }

   @Test
   void expiresValidationContext() throws Exception {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlaceholderContextService service = new PlaceholderContextService(plugin);
      service.setValidationSummary("9", "164", "0", "2", "2", "0");
      assertEquals("2", service.getValue(null, "warnings"));

      Field updatedAtField = PlaceholderContextService.class.getDeclaredField("validationUpdatedAtMillis");
      updatedAtField.setAccessible(true);
      updatedAtField.setLong(service, System.currentTimeMillis() - 120000L);

      assertEquals("", service.getValue(null, "warnings"));
      assertEquals("", service.getValue(null, "errors"));
   }

   @Test
   void pluginDescriptorKeepsPlaceholderApiOptional() throws Exception {
      String pluginYaml = new String(Files.readAllBytes(Paths.get("src/main/resources/plugin.yml")), StandardCharsets.UTF_8);
      assertTrue(pluginYaml.contains("softdepend:"));
      assertTrue(pluginYaml.contains("PlaceholderAPI"));
      assertTrue(pluginYaml.contains("ItemsAdder"));
      assertTrue(pluginYaml.contains("Oraxen"));
      assertTrue(pluginYaml.contains("Nexo"));
      assertTrue(pluginYaml.contains("MMOItems"));
      assertTrue(pluginYaml.contains("ExcellentEconomy"));
   }

   @Test
   void formatsCurrentCategoryContextFromCategoryId() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlaceholderContextService service = new PlaceholderContextService(plugin);
      UUID playerId = UUID.randomUUID();
      Player player = mock(Player.class);
      when(player.getUniqueId()).thenReturn(playerId);

      Shop shop = mock(Shop.class);
      when(shop.getId()).thenReturn("survival:building_blocks");
      when(shop.getPackId()).thenReturn("survival");
      when(shop.getLocalId()).thenReturn("building_blocks");
      when(shop.getName()).thenReturn("&8Blocks Shop Page %page%");

      ShopManager shopManager = mock(ShopManager.class);
      when(plugin.getShopManager()).thenReturn(shopManager);
      when(shopManager.getShopPack("survival")).thenReturn(new ShopPackDefinition("survival", "survival", "survival_shop", "main.yml", new java.io.File("survival_shop")));

      service.updateMenuContext(player, "SHOP", shop, 2, null);

      assertEquals("Building Blocks", service.getValue(player, "current-category"));
      assertEquals("building_blocks", service.getValue(player, "current-category-id"));
      assertEquals("Building Blocks", service.getValue(player, "category-name"));
      assertEquals("survival", service.getValue(player, "current-shop-pack"));
      assertEquals("survival", service.getValue(player, "current-shop-pack-name"));
      assertEquals("survival_shop", service.getValue(player, "current-shop-pack-id"));
   }
}
