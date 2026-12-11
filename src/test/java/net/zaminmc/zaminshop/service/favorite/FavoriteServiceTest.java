package net.zaminmc.zaminshop.service.favorite;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FavoriteServiceTest {
   @TempDir
   Path tempDir;

   @Test
   void parsesPackScopedFavoriteKeysUsingTheFinalSeparator() {
      ZaminShopPlugin plugin = this.mockPlugin();
      FavoriteService service = new FavoriteService(plugin);
      Shop shop = mock(Shop.class);
      ShopItem item = mock(ShopItem.class);
      org.bukkit.entity.Player player = mock(org.bukkit.entity.Player.class);
      when(shop.getId()).thenReturn("survival_shop:building_blocks");
      when(item.getShop()).thenReturn(shop);
      when(item.getId()).thenReturn("diamond_block");
      UUID playerId = UUID.randomUUID();
      when(player.getUniqueId()).thenReturn(playerId);

      service.toggle(player, item);

      List<FavoriteEntry> entries = service.getEntries(playerId);
      service.shutdown();

      assertEquals(1, entries.size());
      assertEquals("survival_shop:building_blocks", entries.get(0).getShopId());
      assertEquals("diamond_block", entries.get(0).getItemId());
   }

   private ZaminShopPlugin mockPlugin() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getDataFolder()).thenReturn(this.tempDir.toFile());
      when(plugin.getLogger()).thenReturn(Logger.getLogger("FavoriteServiceTest"));
      return plugin;
   }
}
