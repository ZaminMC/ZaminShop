package com.zamin.zaminshop.gui.pagination;

import java.util.Arrays;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PaginationLayoutTest {
   @Test
   void simpleModeUsesSinglePageSlotsForEveryPage() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("pagination.mode", "Simple");
      config.set("pagination.item-slots.single-page", Arrays.asList("10-12"));

      PaginationLayout layout = PaginationLayout.from(config, Arrays.asList(1, 2));

      assertEquals(Arrays.asList(10, 11, 12), layout.windowFor(0, 3).getSlots());
      assertEquals(Arrays.asList(10, 11, 12), layout.windowFor(1, 7).getSlots());
   }

   @Test
   void fancyModeUsesEdgeAwareSlotFamilies() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("pagination.mode", "Fancy");
      config.set("pagination.item-slots.single-page", Arrays.asList("10-12"));
      config.set("pagination.item-slots.first-page", Arrays.asList("10-11"));
      config.set("pagination.item-slots.middle-page", Arrays.asList("9-11"));
      config.set("pagination.item-slots.last-page", Arrays.asList("9-10"));

      PaginationLayout layout = PaginationLayout.from(config, Arrays.asList(1, 2));

      assertEquals(Arrays.asList(10, 11, 12), layout.windowFor(0, 3).getSlots());
      assertEquals(Arrays.asList(10, 11), layout.windowFor(0, 7).getSlots());
      assertEquals(Arrays.asList(9, 11), Arrays.asList(layout.windowFor(1, 7).getSlots().get(0), layout.windowFor(1, 7).getSlots().get(2)));
      assertEquals(Arrays.asList(9, 10), layout.windowFor(2, 7).getSlots());
   }

   @Test
   void duplicateSlotsAreCollapsedInRenderOrder() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("pagination.mode", "Simple");
      config.set("pagination.item-slots.single-page", Arrays.asList("10-12", 11));

      PaginationLayout layout = PaginationLayout.from(config, Arrays.asList());

      assertEquals(Arrays.asList(10, 11, 12), layout.windowFor(0, 3).getSlots());
   }
}
