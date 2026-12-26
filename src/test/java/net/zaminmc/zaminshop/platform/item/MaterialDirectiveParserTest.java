package net.zaminmc.zaminshop.platform.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class MaterialDirectiveParserTest {
   @Test
   void normalizesProviderMaterialDirectives() {
      ConfigurationSection section = this.createSection("material: qa-crossbow:65\n");
      MaterialDirectiveParser.apply(section, section.getString("material"));
      assertEquals("qa-crossbow:65", section.getString("material"));
      assertEquals("CROSSBOW", section.getString("qualityArmoryMaterial"));
      assertEquals(65, section.getInt("qualityArmoryCustomModelData"));

      section = this.createSection("material: oraxen-custom_sword\n");
      MaterialDirectiveParser.apply(section, section.getString("material"));
      assertEquals("custom_sword", section.getString("oraxen"));
      assertEquals("oraxen-custom_sword", section.getString("material"));

      section = this.createSection("material: itemsadder-zamin:gem\n");
      MaterialDirectiveParser.apply(section, section.getString("material"));
      assertEquals("zamin:gem", section.getString("itemsAdder"));

      section = this.createSection("material: craftengine-default:sofa_inner\n");
      MaterialDirectiveParser.apply(section, section.getString("material"));
      assertEquals("default:sofa_inner", section.getString("craftEngine"));

      section = this.createSection("material: executableblocks-demo_block\n");
      MaterialDirectiveParser.apply(section, section.getString("material"));
      assertEquals("demo_block", section.getString("executableBlocks"));

      section = this.createSection("material: executableitems-demo_item\n");
      MaterialDirectiveParser.apply(section, section.getString("material"));
      assertEquals("demo_item", section.getString("executableItems"));

      section = this.createSection("material: brewery-Dwarven Stout:7\n");
      MaterialDirectiveParser.apply(section, section.getString("material"));
      assertEquals("Dwarven Stout", section.getString("brewery.recipe"));
      assertEquals(7, section.getInt("brewery.quality"));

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

      section = this.createSection("material: potion_of_healing\n");
      MaterialDirectiveParser.apply(section, section.getString("material"));
      assertEquals("POTION", section.getString("material"));
      assertEquals("INSTANT_HEAL", section.getString("potion.type"));

      section = this.createSection("material: splash_potion_of_strong_swiftness\n");
      MaterialDirectiveParser.apply(section, section.getString("material"));
      assertEquals("SPLASH_POTION", section.getString("material"));
      assertEquals("SPEED", section.getString("potion.type"));
      assertEquals(2, section.getInt("potion.level"));

      section = this.createSection("material: lingering_potion_of_long_fire_resistance\n");
      MaterialDirectiveParser.apply(section, section.getString("material"));
      assertEquals("LINGERING_POTION", section.getString("material"));
      assertEquals("FIRE_RESISTANCE", section.getString("potion.type"));
      assertTrue(section.getBoolean("potion.extended"));
   }

   @Test
   void validatesStructuredSyntax() {
      assertTrue(MaterialDirectiveParser.isSupportedStructuredMaterial("oraxen-item"));
      assertTrue(MaterialDirectiveParser.isSupportedStructuredMaterial("qa-crossbow:65"));
      assertTrue(MaterialDirectiveParser.isSupportedStructuredMaterial("SPAWNER-ZOMBIE"));
      assertTrue(MaterialDirectiveParser.isSupportedStructuredMaterial("placeholder-%player_item_in_hand%"));
      assertTrue(MaterialDirectiveParser.isSupportedStructuredMaterial("potion_of_healing"));
      assertTrue(MaterialDirectiveParser.isSupportedStructuredMaterial("splash_potion_of_strong_swiftness"));
      assertTrue(MaterialDirectiveParser.encodesCustomModelData("qa-crossbow:65"));
      assertEquals("QualityArmory materials must use qa-<material>:<custom-model-data>.", MaterialDirectiveParser.validationMessage("qa-crossbow"));
      assertEquals("CraftEngine materials must use craftengine-namespace:item.", MaterialDirectiveParser.validationMessage("craftengine-broken"));
      assertEquals("ExecutableBlocks materials must use executableblocks-<id>.", MaterialDirectiveParser.validationMessage("executableblocks-"));
      assertEquals("ExecutableItems materials must use executableitems-<id>.", MaterialDirectiveParser.validationMessage("executableitems-"));
      assertEquals("Brewery materials must use brewery-<recipe>:<quality>.", MaterialDirectiveParser.validationMessage("brewery-broken"));
      assertEquals("MMOItems materials must use mmoitems-type:id.", MaterialDirectiveParser.validationMessage("mmoitems-broken"));
      assertEquals("ItemsAdder materials must use itemsadder-namespace:item.", MaterialDirectiveParser.validationMessage("itemsadder-broken"));
      assertEquals("QualityArmory", MaterialDirectiveParser.requiredProvider("qa-crossbow:65"));
      assertEquals("CraftEngine", MaterialDirectiveParser.requiredProvider("craftengine-default:sofa_inner"));
      assertEquals("ExecutableBlocks", MaterialDirectiveParser.requiredProvider("executableblocks-demo_block"));
      assertEquals("ExecutableItems", MaterialDirectiveParser.requiredProvider("executableitems-demo_item"));
      assertEquals("BreweryX", MaterialDirectiveParser.requiredProvider("brewery-Dwarven Stout:7"));
      assertEquals("HeadDatabase", MaterialDirectiveParser.requiredProvider("hdb-1234"));
      assertEquals("Oraxen", MaterialDirectiveParser.requiredProvider("oraxen-ruby"));
      assertEquals("ItemsAdder", MaterialDirectiveParser.requiredProvider("itemsadder-zamin:ruby"));
      assertEquals(null, MaterialDirectiveParser.requiredProvider("SPAWNER-ZOMBIE"));
   }

   private ConfigurationSection createSection(String yamlText) {
      return YamlConfiguration.loadConfiguration(new StringReader(yamlText));
   }
}
