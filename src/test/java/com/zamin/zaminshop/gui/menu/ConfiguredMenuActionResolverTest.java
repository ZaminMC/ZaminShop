package com.zamin.zaminshop.gui.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.zamin.zaminshop.gui.menu.model.ZMenuDefinition;
import com.zamin.zaminshop.gui.menu.model.ZMenuItemDefinition;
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
}
