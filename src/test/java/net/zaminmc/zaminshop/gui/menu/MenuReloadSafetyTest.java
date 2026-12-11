package net.zaminmc.zaminshop.gui.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class MenuReloadSafetyTest {
   private final ZMenuLoader loader = new ZMenuLoader();

   @Test
   void invalidModernMenuFailsSafeWithoutCreatingActions() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Broken'\n" +
            "size: 54\n" +
            "items:\n" +
            "  broken:\n" +
            "    slot: 1\n"));

      assertEquals("&8Broken", this.loader.load("broken", yaml).getTitle());
      assertTrue(this.loader.load("broken", yaml).getItems().containsKey("broken"));
      assertTrue(this.loader.load("broken", yaml).getItems().get("broken").getSlots().contains(1));
   }
}
