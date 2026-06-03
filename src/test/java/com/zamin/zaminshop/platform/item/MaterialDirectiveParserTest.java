package com.zamin.zaminshop.platform.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class MaterialDirectiveParserTest {
   @Test
   void normalizesProviderMaterialDirectives() {
      ConfigurationSection section = this.createSection("material: oraxen-custom_sword\n");
      MaterialDirectiveParser.apply(section, section.getString("material"));
      assertEquals("custom_sword", section.getString("oraxen"));
      assertEquals("oraxen-custom_sword", section.getString("material"));

      section = this.createSection("material: itemsadder-zamin:gem\n");
      MaterialDirectiveParser.apply(section, section.getString("material"));
      assertEquals("zamin:gem", section.getString("itemsAdder"));

      section = this.createSection("material: mmoitems-SWORD:starter\n");
      MaterialDirectiveParser.apply(section, section.getString("material"));
      assertEquals("SWORD", section.getString("mmoItems.type"));
      assertEquals("starter", section.getString("mmoItems.id"));
   }

   @Test
   void normalizesBuiltinStructuredMaterials() {
      ConfigurationSection section = this.createSection("material: SPAWNER-ZOMBIE\n");
      MaterialDirectiveParser.apply(section, section.getString("material"));
      assertEquals("SPAWNER", section.getString("material"));
      assertEquals("ZOMBIE", section.getString("mob"));

      section = this.createSection("material: head-%player_name%\n");
      MaterialDirectiveParser.apply(section, section.getString("material"));
      assertEquals("PLAYER_HEAD", section.getString("material"));
      assertEquals("%player_name%", section.getString("owner"));

      section = this.createSection("material: basehead-abc123\n");
      MaterialDirectiveParser.apply(section, section.getString("material"));
      assertEquals("PLAYER_HEAD", section.getString("material"));
      assertEquals("abc123", section.getString("skin"));
   }

   @Test
   void validatesStructuredSyntax() {
      assertTrue(MaterialDirectiveParser.isSupportedStructuredMaterial("oraxen-item"));
      assertTrue(MaterialDirectiveParser.isSupportedStructuredMaterial("SPAWNER-ZOMBIE"));
      assertTrue(MaterialDirectiveParser.isSupportedStructuredMaterial("placeholder-%player_item_in_hand%"));
      assertEquals("MMOItems materials must use mmoitems-type:id.", MaterialDirectiveParser.validationMessage("mmoitems-broken"));
      assertEquals("ItemsAdder materials must use itemsadder-namespace:item.", MaterialDirectiveParser.validationMessage("itemsadder-broken"));
   }

   private ConfigurationSection createSection(String yamlText) {
      return YamlConfiguration.loadConfiguration(new StringReader(yamlText));
   }
}
