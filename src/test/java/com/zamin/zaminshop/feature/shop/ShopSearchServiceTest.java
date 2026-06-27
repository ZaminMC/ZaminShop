package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemPermission;
import com.zamin.zaminshop.feature.shop.item.ShopItemType;
import com.zamin.zaminshop.config.Settings;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ShopSearchServiceTest {
   private final ShopSearchService service = new ShopSearchService(null, new ShopPermissionService());

   @AfterEach
   void resetSearchMode() {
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
   void keepsSellableRegularItemsSearchable() {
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
   void keepsProperPermissionEntriesSearchable() {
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

   private ShopItem item(ShopItemType type) {
      ShopItem item = mock(ShopItem.class);
      when(item.getType()).thenReturn(type);
      when(item.getItem()).thenReturn(new ItemStack(Material.STONE));
      return item;
   }
}
