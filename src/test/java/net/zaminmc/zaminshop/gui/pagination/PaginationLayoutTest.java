package net.zaminmc.zaminshop.gui.pagination;

import java.util.Arrays;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PaginationLayoutTest {
   @Test
   void simpleModeUsesSinglePageSlotsForEveryPage() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("pagination.favorite-item-slots.single-page", Arrays.asList("10-12"));

      PaginationLayout layout = PaginationLayout.from(config);

      assertEquals(Arrays.asList(10, 11, 12), layout.windowFor("favorite-item-slots", 0, 3, Arrays.asList(1, 2)).getSlots());
      assertEquals(Arrays.asList(10, 11, 12), layout.windowFor("favorite-item-slots", 1, 7, Arrays.asList(1, 2)).getSlots());
   }

   @Test
   void namedFamilyUsesEdgeAwareSlotFamilies() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("pagination.search-item-slots.single-page", Arrays.asList("10-12"));
      config.set("pagination.search-item-slots.first-page", Arrays.asList("10-11"));
      config.set("pagination.search-item-slots.middle-page", Arrays.asList("9-11"));
      config.set("pagination.search-item-slots.last-page", Arrays.asList("9-10"));

      PaginationLayout layout = PaginationLayout.from(config);

      assertEquals(Arrays.asList(10, 11, 12), layout.windowFor("search-item-slots", 0, 3, Arrays.asList(1, 2)).getSlots());
      assertEquals(Arrays.asList(10, 11), layout.windowFor("search-item-slots", 0, 7, Arrays.asList(1, 2)).getSlots());
      assertEquals(Arrays.asList(9, 11), Arrays.asList(layout.windowFor("search-item-slots", 1, 7, Arrays.asList(1, 2)).getSlots().get(0), layout.windowFor("search-item-slots", 1, 7, Arrays.asList(1, 2)).getSlots().get(2)));
      assertEquals(Arrays.asList(9, 10), layout.windowFor("search-item-slots", 2, 7, Arrays.asList(1, 2)).getSlots());
   }

   @Test
   void duplicateSlotsAreCollapsedInRenderOrder() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("pagination.recent-item-slots.single-page", Arrays.asList("10-12", 11));

      PaginationLayout layout = PaginationLayout.from(config);

      assertEquals(Arrays.asList(10, 11, 12), layout.windowFor("recent-item-slots", 0, 3, Arrays.asList()).getSlots());
   }

   @Test
   void twoPageLayoutsUseFirstAndLastWithoutMiddleFallback() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("pagination.shop-item-slots.single-page", Arrays.asList("10-12"));
      config.set("pagination.shop-item-slots.first-page", Arrays.asList("10-11"));
      config.set("pagination.shop-item-slots.middle-page", Arrays.asList("20-22"));
      config.set("pagination.shop-item-slots.last-page", Arrays.asList("30-32"));

      PaginationLayout layout = PaginationLayout.from(config);

      PaginationLayout.PageWindow firstPage = layout.windowFor("shop-item-slots", 0, 5, Arrays.asList());
      PaginationLayout.PageWindow lastPage = layout.windowFor("shop-item-slots", 1, 5, Arrays.asList());

      assertEquals(1, firstPage.getMaxPage());
      assertEquals(Arrays.asList(10, 11), firstPage.getSlots());
      assertEquals(Arrays.asList(30, 31, 32), lastPage.getSlots());
      assertEquals(2, lastPage.getStart());
      assertEquals(5, lastPage.getEnd());
   }

   @Test
   void multiPageLayoutsKeepMiddlePagesFullUntilFinalRemainder() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("pagination.shop-item-slots.single-page", Arrays.asList("10-16", "19-25", "30-32"));
      config.set("pagination.shop-item-slots.first-page", Arrays.asList("10-16", "19-25", "30-32"));
      config.set("pagination.shop-item-slots.middle-page", Arrays.asList("10-16", "19-25", "30-32"));
      config.set("pagination.shop-item-slots.last-page", Arrays.asList("10-16", "19-25", "30-32"));

      PaginationLayout layout = PaginationLayout.from(config);

      PaginationLayout.PageWindow pageFour = layout.windowFor("shop-item-slots", 3, 74, Arrays.asList());
      PaginationLayout.PageWindow pageFive = layout.windowFor("shop-item-slots", 4, 74, Arrays.asList());

      assertEquals(4, pageFour.getMaxPage());
      assertEquals(17, pageFour.getEnd() - pageFour.getStart());
      assertEquals(6, pageFive.getEnd() - pageFive.getStart());
      assertEquals(51, pageFour.getStart());
      assertEquals(68, pageFour.getEnd());
      assertEquals(68, pageFive.getStart());
      assertEquals(74, pageFive.getEnd());
   }
}
