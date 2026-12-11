package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemPermission;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.config.Settings;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ShopSearchServiceTest {
   private final ShopSearchService service = new ShopSearchService(null, new ShopPermissionService());

   @AfterEach
   void resetSearchMode() {
      try {
         Field snapshotField = Settings.class.getDeclaredField("activeSnapshot");
         snapshotField.setAccessible(true);
         snapshotField.set(null, null);
      } catch (Exception exception) {
         throw new RuntimeException(exception);
      }
      Settings.searchEnabled = true;
      Settings.searchMaxResults = 45;
      Settings.searchMode = Settings.SearchMode.SMART;
      Settings.searchFuzzy = true;
   }

   @Test
   void excludesUnpricedItemListingsFromSearchAndFavorites() {
      ShopItem item = this.item(ShopItemType.ITEM);
      when(item.getBuyPrice()).thenReturn(0.0D);
      when(item.getSellPrice()).thenReturn(0.0D);

      assertFalse(this.service.isSearchableItemType(item));
   }

   @Test
   void includesSellableItemListings() {
      ShopItem item = this.item(ShopItemType.ITEM);
      when(item.getBuyPrice()).thenReturn(0.0D);
      when(item.getSellPrice()).thenReturn(25.0D);

      assertTrue(this.service.isSearchableItemType(item));
   }

   @Test
   void excludesPermissionEntriesWithoutRealPurchasablePayload() {
      ShopItem permission = this.item(ShopItemType.PERMISSION);
      when(permission.getBuyPrice()).thenReturn(250.0D);
      when(permission.getPermissions()).thenReturn(Collections.emptyList());

      assertFalse(this.service.isSearchableItemType(permission));
   }

   @Test
   void includesPermissionItemsWithGrantedNodes() {
      ShopItem permission = this.item(ShopItemType.PERMISSION);
      when(permission.getBuyPrice()).thenReturn(250.0D);
      when(permission.getPermissions()).thenReturn(Collections.singletonList(mock(ShopItemPermission.class)));

      assertTrue(this.service.isSearchableItemType(permission));
   }

   @Test
   void exactModeDisablesFuzzyMatching() throws Exception {
      java.lang.reflect.Method fuzzyMethod = ShopSearchService.class.getDeclaredMethod("allowsFuzzyMatching", Settings.SearchMode.class);
      fuzzyMethod.setAccessible(true);

      assertFalse((Boolean)fuzzyMethod.invoke(this.service, Settings.SearchMode.EXACT));
      assertFalse((Boolean)fuzzyMethod.invoke(this.service, Settings.SearchMode.SIMPLE));
      assertTrue((Boolean)fuzzyMethod.invoke(this.service, Settings.SearchMode.FUZZY));
      assertTrue((Boolean)fuzzyMethod.invoke(this.service, Settings.SearchMode.SMART));
   }

   @Test
   void rebuildsIndexedCandidatesAndSearchesCategoryScopedEntries() {
      Settings.searchEnabled = true;
      Settings.searchMaxResults = 45;
      Settings.searchMode = Settings.SearchMode.SMART;
      Player player = mock(Player.class);
      World world = mock(World.class);
      when(world.getName()).thenReturn("world");
      when(player.getWorld()).thenReturn(world);

      Shop matchingShop = mock(Shop.class);
      when(matchingShop.getId()).thenReturn("survival:building_blocks");
      when(matchingShop.getLocalId()).thenReturn("building_blocks");
      when(matchingShop.getName()).thenReturn("Building Blocks");
      when(matchingShop.hasAccess(player)).thenReturn(true);
      when(matchingShop.getWorldsWhitelist()).thenReturn(Collections.emptyList());
      when(matchingShop.getWorldsBlacklist()).thenReturn(Collections.emptyList());

      Shop otherShop = mock(Shop.class);
      when(otherShop.getId()).thenReturn("survival:food");
      when(otherShop.getLocalId()).thenReturn("food");
      when(otherShop.getName()).thenReturn("Food");
      when(otherShop.hasAccess(player)).thenReturn(true);
      when(otherShop.getWorldsWhitelist()).thenReturn(Collections.emptyList());
      when(otherShop.getWorldsBlacklist()).thenReturn(Collections.emptyList());

      ShopItem diamond = this.item(ShopItemType.ITEM);
      when(diamond.getId()).thenReturn("diamond_block");
      when(diamond.getShop()).thenReturn(matchingShop);
      when(diamond.getBuyPrice()).thenReturn(25.0D);
      when(diamond.getSellPrice()).thenReturn(0.0D);
      when(diamond.getSourceProviderId()).thenReturn(null);
      when(diamond.getPage()).thenReturn(1);
      when(diamond.getSlot()).thenReturn(10);
      when(matchingShop.hasAccessToItem(player, diamond, false)).thenReturn(true);

      ShopItem bread = this.item(ShopItemType.ITEM);
      when(bread.getId()).thenReturn("bread");
      when(bread.getShop()).thenReturn(otherShop);
      when(bread.getBuyPrice()).thenReturn(10.0D);
      when(bread.getSellPrice()).thenReturn(0.0D);
      when(bread.getSourceProviderId()).thenReturn(null);
      when(bread.getPage()).thenReturn(1);
      when(bread.getSlot()).thenReturn(11);
      when(otherShop.hasAccessToItem(player, bread, false)).thenReturn(true);

      when(matchingShop.getShopItems()).thenReturn(Collections.singletonList(diamond));
      when(otherShop.getShopItems()).thenReturn(Collections.singletonList(bread));

      this.service.rebuildIndex(Arrays.asList(matchingShop, otherShop));

      assertEquals(2, this.service.getIndexedCandidateCount());
      ShopSearchService.SearchResponse response = this.service.search(player, Arrays.asList(matchingShop, otherShop), "#building_blocks diamond", null);
      List<ShopItem> results = response.getResults();

      assertTrue(response.isAccepted());
      assertEquals(1, results.size());
      assertEquals("diamond_block", results.get(0).getId());
   }

   @Test
   void recognizesCraftEngineProviderFilterAlias() throws Exception {
      java.lang.reflect.Method normalizeProviderFilter = ShopSearchService.class.getDeclaredMethod("normalizeProviderFilter", String.class);
      normalizeProviderFilter.setAccessible(true);

      assertEquals("craftengine", normalizeProviderFilter.invoke(null, "craftengine"));
      assertEquals("qualityarmory", normalizeProviderFilter.invoke(null, "qa"));
   }

   @Test
   void rejectsUnknownProviderFilter() {
      ShopSearchService.SearchResponse response = this.service.search(mock(Player.class), Collections.<Shop>emptyList(), "@notaprovider sofa", null);

      assertEquals(ShopSearchService.SearchStatus.INVALID_PROVIDER, response.getStatus());
   }

   @Test
   void findsItemsByNonLatinItemIds() {
      Settings.searchEnabled = true;
      Settings.searchMaxResults = 45;
      Settings.searchMode = Settings.SearchMode.SMART;
      Player player = mock(Player.class);
      World world = mock(World.class);
      when(world.getName()).thenReturn("world");
      when(player.getWorld()).thenReturn(world);

      Shop shop = mock(Shop.class);
      when(shop.getId()).thenReturn("survival:food");
      when(shop.getLocalId()).thenReturn("food");
      when(shop.getName()).thenReturn("Food");
      when(shop.hasAccess(player)).thenReturn(true);
      when(shop.getWorldsWhitelist()).thenReturn(Collections.emptyList());
      when(shop.getWorldsBlacklist()).thenReturn(Collections.emptyList());

      ShopItem bread = this.item(ShopItemType.ITEM);
      when(bread.getId()).thenReturn("хлеб_белый");
      when(bread.getShop()).thenReturn(shop);
      when(bread.getBuyPrice()).thenReturn(10.0D);
      when(bread.getSellPrice()).thenReturn(0.0D);
      when(bread.getSourceProviderId()).thenReturn(null);
      when(bread.getPage()).thenReturn(1);
      when(bread.getSlot()).thenReturn(11);
      when(shop.hasAccessToItem(player, bread, false)).thenReturn(true);
      when(shop.getShopItems()).thenReturn(Collections.singletonList(bread));

      this.service.rebuildIndex(Collections.singletonList(shop));

      ShopSearchService.SearchResponse response = this.service.search(player, Collections.singletonList(shop), "хлеб", null);
      assertTrue(response.isAccepted());
      assertEquals(1, response.getResults().size());
      assertEquals("хлеб_белый", response.getResults().get(0).getId());
   }

   @Test
   void findsItemsThroughTypoTolerantFuzzyMatching() {
      Settings.searchEnabled = true;
      Settings.searchMaxResults = 45;
      Settings.searchMode = Settings.SearchMode.FUZZY;
      Player player = mock(Player.class);
      World world = mock(World.class);
      when(world.getName()).thenReturn("world");
      when(player.getWorld()).thenReturn(world);

      Shop shop = mock(Shop.class);
      when(shop.getId()).thenReturn("survival:minerals");
      when(shop.getLocalId()).thenReturn("minerals");
      when(shop.getName()).thenReturn("Minerals");
      when(shop.hasAccess(player)).thenReturn(true);
      when(shop.getWorldsWhitelist()).thenReturn(Collections.emptyList());
      when(shop.getWorldsBlacklist()).thenReturn(Collections.emptyList());

      ShopItem diamond = this.item(ShopItemType.ITEM);
      when(diamond.getId()).thenReturn("diamond_block");
      when(diamond.getShop()).thenReturn(shop);
      when(diamond.getBuyPrice()).thenReturn(25.0D);
      when(diamond.getSellPrice()).thenReturn(0.0D);
      when(diamond.getSourceProviderId()).thenReturn(null);
      when(diamond.getPage()).thenReturn(1);
      when(diamond.getSlot()).thenReturn(11);
      when(shop.hasAccessToItem(player, diamond, false)).thenReturn(true);
      when(shop.getShopItems()).thenReturn(Collections.singletonList(diamond));

      this.service.rebuildIndex(Collections.singletonList(shop));

      ShopSearchService.SearchResponse response = this.service.search(player, Collections.singletonList(shop), "daimond", null);
      assertTrue(response.isAccepted());
      assertEquals(1, response.getResults().size());
      assertEquals("diamond_block", response.getResults().get(0).getId());
   }

   @Test
   void ranksItemNameMatchesAboveShopNameMatches() {
      Settings.searchEnabled = true;
      Settings.searchMaxResults = 45;
      Settings.searchMode = Settings.SearchMode.SMART;
      Player player = mock(Player.class);
      World world = mock(World.class);
      when(world.getName()).thenReturn("world");
      when(player.getWorld()).thenReturn(world);

      Shop foodShop = mock(Shop.class);
      when(foodShop.getId()).thenReturn("survival:food");
      when(foodShop.getLocalId()).thenReturn("food");
      when(foodShop.getName()).thenReturn("Food");
      when(foodShop.hasAccess(player)).thenReturn(true);
      when(foodShop.getWorldsWhitelist()).thenReturn(Collections.emptyList());
      when(foodShop.getWorldsBlacklist()).thenReturn(Collections.emptyList());

      Shop otherShop = mock(Shop.class);
      when(otherShop.getId()).thenReturn("survival:misc");
      when(otherShop.getLocalId()).thenReturn("misc");
      when(otherShop.getName()).thenReturn("Misc");
      when(otherShop.hasAccess(player)).thenReturn(true);
      when(otherShop.getWorldsWhitelist()).thenReturn(Collections.emptyList());
      when(otherShop.getWorldsBlacklist()).thenReturn(Collections.emptyList());

      ShopItem bread = this.item(ShopItemType.ITEM);
      when(bread.getId()).thenReturn("bread");
      when(bread.getShop()).thenReturn(foodShop);
      when(bread.getBuyPrice()).thenReturn(10.0D);
      when(bread.getSellPrice()).thenReturn(0.0D);
      when(bread.getSourceProviderId()).thenReturn(null);
      when(bread.getPage()).thenReturn(1);
      when(bread.getSlot()).thenReturn(11);
      when(foodShop.hasAccessToItem(player, bread, false)).thenReturn(true);

      ShopItem foodDish = this.item(ShopItemType.ITEM);
      when(foodDish.getId()).thenReturn("food_dish");
      when(foodDish.getShop()).thenReturn(otherShop);
      when(foodDish.getBuyPrice()).thenReturn(12.0D);
      when(foodDish.getSellPrice()).thenReturn(0.0D);
      when(foodDish.getSourceProviderId()).thenReturn(null);
      when(foodDish.getPage()).thenReturn(1);
      when(foodDish.getSlot()).thenReturn(12);
      when(otherShop.hasAccessToItem(player, foodDish, false)).thenReturn(true);

      when(foodShop.getShopItems()).thenReturn(Collections.singletonList(bread));
      when(otherShop.getShopItems()).thenReturn(Collections.singletonList(foodDish));

      this.service.rebuildIndex(Arrays.asList(foodShop, otherShop));

      ShopSearchService.SearchResponse response = this.service.search(player, Arrays.asList(foodShop, otherShop), "food", null);
      assertTrue(response.isAccepted());
      assertEquals(2, response.getResults().size());
      assertEquals("food_dish", response.getResults().get(0).getId());
   }

   private ShopItem item(ShopItemType type) {
      ShopItem item = mock(ShopItem.class);
      when(item.getType()).thenReturn(type);
      when(item.getItem()).thenReturn(new ItemStack(Material.STONE));
      return item;
   }
}
