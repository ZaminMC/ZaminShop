package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.feature.shop.loading.ShopConfigSource;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadDiagnostic;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import net.zaminmc.zaminshop.gui.click.GuiClickActions;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition;
import net.zaminmc.zaminshop.gui.pagination.PaginationLayout;
import net.zaminmc.zaminshop.service.item.ItemManager;
import java.io.StringReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.mockito.MockedStatic;

class ShopItemLoaderTest {
   private ZaminShopPlugin plugin;

   @BeforeEach
   void setUp() throws Exception {
      this.plugin = mock(ZaminShopPlugin.class);
      ItemManager itemManager = mock(ItemManager.class);
      when(this.plugin.getItemManager()).thenReturn(itemManager);
      when(itemManager.loadItem(any())).thenAnswer(invocation -> {
         ConfigurationSection itemConfig = invocation.getArgument(0);
         Material material = Material.matchMaterial(itemConfig.getString("material", "STONE"));
         return material == null ? null : new ItemStack(material, 1);
      });
      setPluginInstance(this.plugin);
   }

   @AfterEach
   void tearDown() throws Exception {
      setPluginInstance(null);
   }

   @Test
   void missingSellPriceDisablesSellingWithoutNegativeConfigValue() throws Exception {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "buy-price: 50\n"));
      Method method = ShopItemLoader.class.getDeclaredMethod("readOptionalPrice", org.bukkit.configuration.ConfigurationSection.class, String.class, String.class, ShopLoadReport.class);
      method.setAccessible(true);

      Double buyPrice = (Double)method.invoke(new ShopItemLoader(this.plugin), yaml, "buy-price", "buy-price", new ShopLoadReport());
      Double sellPrice = (Double)method.invoke(new ShopItemLoader(this.plugin), yaml, "sell-price", "sell-price", new ShopLoadReport());

      assertEquals(50.0D, buyPrice);
      assertEquals(0.0D, sellPrice);
   }

   @Test
   void numericItemIdsAreRejected() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Blocks'\n" +
            "items:\n" +
            "  1:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: STONE\n" +
            "    amount: 1\n" +
            "    buy-price: 10\n" +
            "    slot: 10\n"));
      Shop shop = newShop("blocks");
      ShopLoadStats stats = new ShopItemLoader(this.plugin).loadShopItems(shop, source(yaml), new ShopLoadReport(), Collections.singleton(shop));

      assertEquals(0, stats.getLoadedItems());
      assertEquals(1, stats.getSkippedItems());
   }

   @Test
   void priceScalingUsesConfiguredQuantityNotDisplayAmount() {
      Shop shop = newShop("blocks");
      ShopItem item = new ShopItem(shop, "stone", ShopItemType.ITEM, new ItemStack(Material.STONE, 1), false, false, 1, 50.0D, 10.0D, 64);

      assertEquals(50.0D, item.getBuyPriceForAmount(64));
      assertEquals(25.0D, item.getBuyPriceForAmount(32));
      assertEquals(10.0D, item.getSellPriceForAmount(64));
      assertEquals(5.0D, item.getSellPriceForAmount(32));
   }

   @Test
   void menuOnlyCategoryControlsAreIgnoredByTransactionalShopItemLoader() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Blocks'\n" +
            "items:\n" +
            "  back:\n" +
            "    type: BACK\n" +
            "    material: BARRIER\n" +
            "    slot: 49\n" +
            "  next-page:\n" +
            "    type: NEXT_PAGE\n" +
            "    material: ARROW\n" +
            "    slot: 50\n"));
      Shop shop = newShop("blocks");
      ShopLoadStats stats = new ShopItemLoader(this.plugin).loadShopItems(shop, source(yaml), new ShopLoadReport(), Collections.singleton(shop));

      assertEquals(0, stats.getLoadedItems());
      assertEquals(0, stats.getSkippedItems());
      assertTrue(shop.getShopItems().isEmpty());
   }

   @Test
   void clickActionNavigationEntriesWithoutTypeAreIgnoredByTransactionalShopItemLoader() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Blocks'\n" +
            "items:\n" +
            "  previous-page:\n" +
            "    material: ARROW\n" +
            "    slot: 48\n" +
            "    click_actions:\n" +
            "      - \"[PREVIOUS]\"\n" +
            "  back:\n" +
            "    material: BARRIER\n" +
            "    slot: 49\n" +
            "    click_actions:\n" +
            "      - \"[BACK]\"\n" +
            "  next-page:\n" +
            "    material: ARROW\n" +
            "    slot: 50\n" +
            "    click_actions:\n" +
            "      - \"[NEXT]\"\n"));
      Shop shop = newShop("blocks");
      ShopLoadReport report = new ShopLoadReport();
      ShopLoadStats stats = new ShopItemLoader(this.plugin).loadShopItems(shop, source(yaml), report, Collections.singleton(shop));

      assertEquals(0, stats.getLoadedItems());
      assertEquals(0, stats.getSkippedItems());
      assertTrue(shop.getShopItems().isEmpty());
      assertFalse(report.hasWarnings());
   }

   @Test
   void staticDecorativeEntriesWithoutTypeAreIgnoredByTransactionalShopItemLoader() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Blocks'\n" +
            "items:\n" +
            "  spacer:\n" +
            "    material: GRAY_STAINED_GLASS_PANE\n" +
            "    slot: 4\n" +
            "    display-name: ' '\n"));
      Shop shop = newShop("blocks");
      ShopLoadReport report = new ShopLoadReport();
      ShopLoadStats stats = new ShopItemLoader(this.plugin).loadShopItems(shop, source(yaml), report, Collections.singleton(shop));

      assertEquals(0, stats.getLoadedItems());
      assertEquals(0, stats.getSkippedItems());
      assertTrue(shop.getShopItems().isEmpty());
      assertFalse(report.hasWarnings());
   }

   @Test
   void pricedEntriesStillWarnWhenTypeIsMissing() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Blocks'\n" +
            "items:\n" +
            "  stone:\n" +
            "    material: STONE\n" +
            "    slot: 10\n" +
            "    buy-price: 10\n"));
      Shop shop = newShop("blocks");
      ShopLoadReport report = new ShopLoadReport();
      ShopLoadStats stats = new ShopItemLoader(this.plugin).loadShopItems(shop, source(yaml), report, Collections.singleton(shop));

      assertEquals(0, stats.getLoadedItems());
      assertEquals(0, stats.getSkippedItems());
      assertTrue(report.hasWarnings());
      assertTrue(report.getDiagnostics().stream().map(ShopLoadDiagnostic::getMessage).anyMatch(message -> message.contains("invalid or missing item type")));
   }

   @Test
   void shopItemsUsePaginationSlotFamilyInsteadOfLegacyPageAssignments() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Blocks'\n" +
            "size: 54\n" +
            "pagination:\n" +
            "  shop-item-slots:\n" +
            "    first-page:\n" +
            "      - '10-11'\n" +
            "    middle-page:\n" +
            "      - '19-20'\n" +
            "    last-page:\n" +
            "      - '28-29'\n" +
            "items:\n" +
            "  first:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: STONE\n" +
            "    amount: 1\n" +
            "    buy-price: 10\n" +
            "    sell-price: 2\n" +
            "  second:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: DIRT\n" +
            "    amount: 1\n" +
            "    buy-price: 10\n" +
            "    sell-price: 2\n" +
            "  third:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: COBBLESTONE\n" +
            "    amount: 1\n" +
            "    buy-price: 10\n" +
            "    sell-price: 2\n" +
            "  fourth:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: SAND\n" +
            "    amount: 1\n" +
            "    buy-price: 10\n" +
            "    sell-price: 2\n" +
            "  fifth:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: GLASS\n" +
            "    amount: 1\n" +
            "    buy-price: 10\n" +
            "    sell-price: 2\n" +
            "  sixth:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: CLAY\n" +
            "    amount: 1\n" +
            "    buy-price: 10\n" +
            "    sell-price: 2\n"));
      Shop shop = newShop("blocks");
      shop.setMenuDefinition(new ZMenuDefinition("blocks", "&8Blocks", 54, 0, Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), null, Collections.emptyMap(), PaginationLayout.from(yaml)));

      ShopLoadStats stats;
      try (MockedStatic<ShopConfigItemStackReader> itemReader = org.mockito.Mockito.mockStatic(ShopConfigItemStackReader.class)) {
         itemReader.when(() -> ShopConfigItemStackReader.load(any())).thenAnswer(invocation -> {
            ConfigurationSection itemConfig = invocation.getArgument(0);
            Material material = Material.matchMaterial(itemConfig.getString("material", "STONE"));
            return new ItemStack(material == null ? Material.STONE : material, 1);
         });
         stats = new ShopItemLoader(this.plugin).loadShopItems(shop, source(yaml), new ShopLoadReport(), Collections.singleton(shop));
      }

      assertEquals(6, stats.getLoadedItems());
      assertEquals(3, shop.getPages());
      assertNotNull(shop.getShopItem(1, 10));
      assertNotNull(shop.getShopItem(1, 11));
      assertNotNull(shop.getShopItem(2, 19));
      assertNotNull(shop.getShopItem(2, 20));
      assertNotNull(shop.getShopItem(3, 28));
      assertNotNull(shop.getShopItem(3, 29));
      assertEquals(Arrays.asList(10, 11), Arrays.asList(shop.getShopItem(1, 10).getSlot(), shop.getShopItem(1, 11).getSlot()));
      assertEquals(Arrays.asList(19, 20), Arrays.asList(shop.getShopItem(2, 19).getSlot(), shop.getShopItem(2, 20).getSlot()));
      assertEquals(Arrays.asList(28, 29), Arrays.asList(shop.getShopItem(3, 28).getSlot(), shop.getShopItem(3, 29).getSlot()));
   }

   @Test
   void paginatedShopItemsKeepDefinitionOrderAcrossSlots() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Blocks'\n" +
            "size: 54\n" +
            "pagination:\n" +
            "  shop-item-slots:\n" +
            "    - '10-12'\n" +
            "items:\n" +
            "  emerald:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: EMERALD\n" +
            "    buy-price: 10\n" +
            "    sell-price: 2\n" +
            "  stone:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: STONE\n" +
            "    buy-price: 10\n" +
            "    sell-price: 2\n" +
            "  clay:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: CLAY\n" +
            "    buy-price: 10\n" +
            "    sell-price: 2\n"));
      Shop shop = newShop("blocks");
      shop.setMenuDefinition(new ZMenuDefinition("blocks", "&8Blocks", 54, 0, Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), null, Collections.emptyMap(), PaginationLayout.from(yaml)));

      ShopLoadStats stats;
      try (MockedStatic<ShopConfigItemStackReader> itemReader = org.mockito.Mockito.mockStatic(ShopConfigItemStackReader.class)) {
         itemReader.when(() -> ShopConfigItemStackReader.load(any())).thenAnswer(invocation -> {
            ConfigurationSection itemConfig = invocation.getArgument(0);
            Material material = Material.matchMaterial(itemConfig.getString("material", "STONE"));
            return new ItemStack(material == null ? Material.STONE : material, 1);
         });
         stats = new ShopItemLoader(this.plugin).loadShopItems(shop, source(yaml), new ShopLoadReport(), Collections.singleton(shop));
      }

      assertEquals(3, stats.getLoadedItems());
      assertEquals("emerald", shop.getShopItem(1, 10).getId());
      assertEquals("stone", shop.getShopItem(1, 11).getId());
      assertEquals("clay", shop.getShopItem(1, 12).getId());
   }

   @Test
   void shopItemsAutoEnableMetaDamageAndPermissionLoreFromConfig() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "items:\n" +
            "  custom_sword:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: DIAMOND_SWORD\n" +
            "    slot: 10\n" +
            "    buy-price: 50\n" +
            "    display-name: '&bCustom Sword'\n" +
            "    damage: 12\n" +
            "    enchantments:\n" +
            "      sharpness: 2\n" +
            "    required-permissions:\n" +
            "      - zaminshop.items.custom\n" +
            "    permission_denied_lore:\n" +
            "      - '&cLocked'\n"));
      Shop shop = newShop("weapons");
      ShopLoadStats stats;
      try (MockedStatic<ShopConfigItemStackReader> itemReader = org.mockito.Mockito.mockStatic(ShopConfigItemStackReader.class)) {
         itemReader.when(() -> ShopConfigItemStackReader.load(any())).thenReturn(new ItemStack(Material.DIAMOND_SWORD, 1));
         stats = new ShopItemLoader(this.plugin).loadShopItems(shop, source(yaml), new ShopLoadReport(), Collections.singleton(shop));
      }

      assertEquals(1, stats.getLoadedItems());
      ShopItem item = shop.getShopItem("custom_sword");
      assertNotNull(item);
      assertTrue(item.isCompareMeta());
      assertTrue(item.isCompareDamage());
      assertFalse(item.getRequiredPermissions().isEmpty());
      assertEquals(Collections.singletonList("zaminshop.items.custom"), item.getRequiredPermissions());
      assertEquals(Collections.singletonList("&cLocked"), item.getPermissionDeniedLore());
   }

   @Test
   void legacyDataDrivenAliasesDefaultToDamageComparison() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "items:\n" +
            "  lapis_lazuli:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: LAPIS_LAZULI\n" +
            "    slot: 10\n" +
            "    buy-price: 50\n" +
            "    sell-price: 10\n"));
      Shop shop = newShop("dyes");
      ShopLoadStats stats;
      try (MockedStatic<ShopConfigItemStackReader> itemReader = org.mockito.Mockito.mockStatic(ShopConfigItemStackReader.class)) {
         ItemStack configuredStack = mock(ItemStack.class);
         Material legacyInkSack = Material.matchMaterial("LEGACY_INK_SACK");
         if (legacyInkSack == null) {
            legacyInkSack = Material.matchMaterial("INK_SACK");
         }
         assertNotNull(legacyInkSack);
         when(configuredStack.getType()).thenReturn(legacyInkSack);
         when(configuredStack.getDurability()).thenReturn((short)4);
         itemReader.when(() -> ShopConfigItemStackReader.load(any())).thenReturn(configuredStack);
         stats = new ShopItemLoader(this.plugin).loadShopItems(shop, source(yaml), new ShopLoadReport(), Collections.singleton(shop));
      }

      assertEquals(1, stats.getLoadedItems());
      ShopItem item = shop.getShopItem("lapis_lazuli");
      assertNotNull(item);
      assertTrue(item.isCompareDamage());
   }

   private static Shop newShop(String id) {
      return new Shop(id, id, 54, null, Collections.emptyList(), Collections.emptyList());
   }

   private static ShopConfigSource source(YamlConfiguration yaml) {
      return new ShopConfigSource(null, "shops/test.yml", "", yaml, "test");
   }

   private static void setPluginInstance(ZaminShopPlugin plugin) throws Exception {
      Field instanceField = ZaminShopPlugin.class.getDeclaredField("instance");
      instanceField.setAccessible(true);
      instanceField.set(null, plugin);
   }
}
