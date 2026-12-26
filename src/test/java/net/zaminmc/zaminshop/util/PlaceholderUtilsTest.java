package net.zaminmc.zaminshop.util;

import java.lang.reflect.Field;
import java.util.UUID;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.service.language.LanguageManager;
import net.zaminmc.zaminshop.service.placeholder.PlaceholderContextService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Exercises placeholder resolution through the real context service so the
 * tests cover the same pipeline menus use in production.
 */
class PlaceholderUtilsTest {
   @AfterEach
   void clearPluginInstance() throws Exception {
      setPluginInstance(null);
   }

   private Player playerWithWorld() {
      Player player = mock(Player.class);
      when(player.getUniqueId()).thenReturn(UUID.randomUUID());
      when(player.getName()).thenReturn("Abasing");
      when(player.getDisplayName()).thenReturn("Abasing");
      World world = mock(World.class);
      when(world.getName()).thenReturn("world");
      when(player.getWorld()).thenReturn(world);
      return player;
   }

   private PlaceholderContextService realContextService(Player player, ZaminShopPlugin plugin) {
      PlaceholderContextService contextService = new PlaceholderContextService(plugin);
      when(plugin.getPlaceholderContextService()).thenReturn(contextService);
      return contextService;
   }

   @Test
   void replacesKnownInternalSearchPlaceholdersWithoutMappedContext() throws Exception {
      Player player = playerWithWorld();

      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlaceholderContextService contextService = this.realContextService(player, plugin);
      contextService.setPlayerValue(player, "query", "");
      setPluginInstance(plugin);

      String rendered = PlaceholderUtils.apply(player, "Query:%query% Count:%zaminshop-search-count%");

      // search-count has a zero default; query resolves from stored context.
      assertEquals("Query: Count:0", rendered);
   }

   @Test
   void replacesSelectedItemPlaceholderFromContext() throws Exception {
      Player player = playerWithWorld();

      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlaceholderContextService contextService = this.realContextService(player, plugin);
      contextService.setPlayerValue(player, "selected-item", "qa-crossbow:65");
      contextService.setPlayerValue(player, "selected-item-name", "Flamer");
      contextService.setPlayerValue(player, "selected-item-exact", "CROSSBOW");
      contextService.setPlayerValue(player, "amount-control-max", "64");
      contextService.setSelectedItemAt(player, new ItemStack(Material.GRASS_BLOCK), 64);
      this.mockEmptyInventory(player);
      setPluginInstance(plugin);

      String rendered = PlaceholderUtils.apply(player, "Material:%selected-item% Name:%selected-item-name% Exact:%selected-item-exact% Storage:%storage-buyable%");

      // 36 empty storage slots hold 64 stacks of a stackable block each.
      assertEquals("Material:qa-crossbow:65 Name:Flamer Exact:CROSSBOW Storage:2304", rendered);
   }

   @Test
   void replacesAmountControlMaxPlaceholderFromContext() throws Exception {
      Player player = playerWithWorld();

      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlaceholderContextService contextService = this.realContextService(player, plugin);
      contextService.setPlayerValue(player, "amount-control-max", "20");
      setPluginInstance(plugin);

      String rendered = PlaceholderUtils.apply(
         player,
         "Control:%amount-control-max% Zamin:%zaminshop-amount-control-max%"
      );

      assertEquals("Control:20 Zamin:20", rendered);
   }

   @Test
   void storageBuyableIsDynamicAndSnakeFormStaysPapiOnly() throws Exception {
      Player player = playerWithWorld();

      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlaceholderContextService contextService = this.realContextService(player, plugin);
      contextService.setSelectedItemAt(player, new ItemStack(Material.DIAMOND), 64);
      this.mockEmptyInventory(player);
      setPluginInstance(plugin);

      String rendered = PlaceholderUtils.apply(
         player,
         "Internal:%storage-buyable% Snake:%zaminshop_storage_buyable% Dashed:%zaminshop-storage-buyable%"
      );

      // The kebab forms compute live (both short and zaminshop-prefixed); the
      // snake key belongs to PlaceholderAPI and stays raw without PAPI installed.
      assertEquals("Internal:2304 Snake:%zaminshop_storage_buyable% Dashed:2304", rendered);
   }

   @Test
   void clearsStorageBuyableWhenNothingIsSelected() throws Exception {
      Player player = playerWithWorld();

      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlaceholderContextService contextService = this.realContextService(player, plugin);
      setPluginInstance(plugin);

      String rendered = PlaceholderUtils.apply(player, "Storage:%storage-buyable%");

      assertEquals("Storage:0", rendered);
   }

   @Test
   void resolvesBundledSellMenuLanguagePlaceholdersFromLanguageManager() throws Exception {
      Player player = playerWithWorld();

      LanguageManager languageManager = mock(LanguageManager.class);
      when(languageManager.getIfPresent("menus.placeholders.sell_summary_name")).thenReturn("&aSell Summary: %money%");
      when(languageManager.getIfPresent("menus.placeholders.sell_info_name")).thenReturn("&eSell Items");
      when(languageManager.getIfPresent("menus.placeholders.sell_info_lore_1")).thenReturn("&7First line");
      when(languageManager.getIfPresent("menus.placeholders.sell_info_lore_2")).thenReturn("&7Second line");

      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getLanguageManager()).thenReturn(languageManager);
      setPluginInstance(plugin);

      String rendered = PlaceholderUtils.apply(
         player,
         "%zaminshop-sell-summary-name% | %zaminshop-sell-info-name% | %zaminshop-sell-info-lore-1% | %zaminshop-sell-info-lore-2%",
         java.util.Collections.singletonMap("%money%", "$45.00")
      );

      assertEquals("&aSell Summary: $45.00 | &eSell Items | &7First line | &7Second line", rendered);
   }

   private void mockEmptyInventory(Player player) {
      PlayerInventory inventory = mock(PlayerInventory.class);
      when(inventory.getItem(anyInt())).thenReturn(null);
      when(player.getInventory()).thenReturn(inventory);
   }

   private static void setPluginInstance(ZaminShopPlugin plugin) throws Exception {
      Field instanceField = ZaminShopPlugin.class.getDeclaredField("instance");
      instanceField.setAccessible(true);
      instanceField.set(null, plugin);
   }
}
