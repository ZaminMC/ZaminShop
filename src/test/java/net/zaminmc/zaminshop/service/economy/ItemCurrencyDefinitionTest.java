package net.zaminmc.zaminshop.service.economy;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.StringReader;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ItemCurrencyDefinitionTest {
   @Test
   void acceptsValidDenominationsWithAtomicUnit() {
      assertDoesNotThrow(() -> ItemCurrencyDefinition.validateConfiguration(load(
         "providers:\n"
            + "  item:\n"
            + "    decimal-places: 2\n"
            + "    denominations:\n"
            + "      coin:\n"
            + "        value: 0.01\n"
            + "        item:\n"
            + "          material: EMERALD\n"
      )));
   }

   @Test
   void rejectsCurrencyWithoutAtomicDenomination() {
      assertThrows(IllegalArgumentException.class, () -> ItemCurrencyDefinition.validateConfiguration(load(
         "providers:\n"
            + "  item:\n"
            + "    decimal-places: 0\n"
            + "    denominations:\n"
            + "      block:\n"
            + "        value: 9\n"
            + "        item:\n"
            + "          material: EMERALD_BLOCK\n"
      )));
   }

   @Test
   void rejectsDenominationWithExcessPrecision() {
      assertThrows(IllegalArgumentException.class, () -> ItemCurrencyDefinition.validateConfiguration(load(
         "providers:\n"
            + "  item:\n"
            + "    decimal-places: 1\n"
            + "    denominations:\n"
            + "      coin:\n"
            + "        value: 0.01\n"
            + "        item:\n"
            + "          material: EMERALD\n"
      )));
   }

   private static YamlConfiguration load(String yaml) {
      return YamlConfiguration.loadConfiguration(new StringReader(yaml));
   }
}
