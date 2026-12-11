package net.zaminmc.zaminshop.gui.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition;
import java.io.StringReader;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ConfiguredMenuActionResolverTest {
   private final ZMenuLoader loader = new ZMenuLoader();

   @Test
   void amountItemsDoNotReceiveImplicitChangeAmountActions() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Amount'\n" +
            "size: 27\n" +
            "items:\n" +
            "  amount:\n" +
            "    type: AMOUNT_INPUT\n" +
            "    material: PAPER\n" +
            "    slot: 13\n"));

      ZMenuDefinition definition = this.loader.load("amount-selector", yaml);
      ZMenuItemDefinition item = definition.getItems().get("amount");

      Map<String, List<String>> actions = ConfiguredMenuActionResolver.resolve(null, null, "amount-selector", item, null, new MenuDiagnostics(null));

      assertTrue(actions.isEmpty(), "Amount items should be handled by the amount selector session, not implicit click actions");
   }

   @Test
   void searchItemsStillReceiveImplicitSearchActions() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Search'\n" +
            "size: 27\n" +
            "items:\n" +
            "  search:\n" +
            "    type: SEARCH\n" +
            "    input-mode: CHAT\n" +
            "    material: PAPER\n" +
            "    slot: 13\n"));

      ZMenuDefinition definition = this.loader.load("search", yaml);
      ZMenuItemDefinition item = definition.getItems().get("search");

      Map<String, List<String>> actions = ConfiguredMenuActionResolver.resolve(null, null, "search", item, null, new MenuDiagnostics(null));

      assertEquals(Collections.singletonList("[search] CHAT"), actions.get("left"));
   }

   @Test
   void shopCategoryItemsUseRegistryAwareCategoryActionWhenPackContextExists() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Shop'\n" +
            "size: 54\n" +
            "items:\n" +
            "  category_building_blocks:\n" +
            "    type: SHOP_CATEGORY\n" +
            "    material: GRASS_BLOCK\n" +
            "    slot: 21\n" +
            "    shop: building_blocks\n"));

      ZMenuDefinition definition = this.loader.load("survival_shop/main", yaml);
      ZMenuItemDefinition item = definition.getItems().get("category_building_blocks");
      CustomMenuSession session = new CustomMenuSession(null, null, "survival_shop/main", null);
      session.setShopPackId("survival_shop");

      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      ShopManager shopManager = mock(ShopManager.class);
      Shop shop = mock(Shop.class);
      when(plugin.getShopManager()).thenReturn(shopManager);
      when(shopManager.resolveShop("building_blocks", "survival_shop")).thenReturn(shop);

      Map<String, List<String>> actions = ConfiguredMenuActionResolver.resolve(plugin, null, "survival_shop/main", item, session, new MenuDiagnostics(null));

      assertEquals(Collections.singletonList("[openshopcategory] survival_shop building_blocks"), actions.get("left"));
   }
}
