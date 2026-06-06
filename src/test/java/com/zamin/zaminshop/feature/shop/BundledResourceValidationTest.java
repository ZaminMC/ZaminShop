package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.config.menu.MenuSchemaValidator;
import com.zamin.zaminshop.config.menu.MenuValidationDiagnostic;
import com.zamin.zaminshop.config.menu.MenuValidationReport;
import com.zamin.zaminshop.gui.menu.ZMenuLoader;
import com.zamin.zaminshop.platform.item.MaterialDirectiveParser;
import com.zamin.zaminshop.platform.item.MaterialNameResolver;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BundledResourceValidationTest {
   private static final List<String> BUNDLED_GUI_FILES = Arrays.asList(
      "guis/amount-selector.yml",
      "guis/bulk-buy.yml",
      "guis/bulk-sell.yml",
      "guis/favorites.yml",
      "guis/recent.yml",
      "guis/search.yml",
      "guis/sell.yml"
   );
   private static final List<String> BUNDLED_CATEGORY_FILES = Arrays.asList(
      "shops/building_blocks.yml",
      "shops/colorful_blocks.yml",
      "shops/food.yml",
      "shops/minerals.yml",
      "shops/miscellaneous.yml",
      "shops/mob_drops.yml",
      "shops/redstone_items.yml",
      "shops/spawners.yml"
   );

   @Test
   void bundledMenusAndShopsValidateCleanly() {
      MenuSchemaValidator schemaValidator = new MenuSchemaValidator();
      List<String> failures = new ArrayList<String>();
      Set<String> categoryIds = new LinkedHashSet<String>();

      for(String guiPath : BUNDLED_GUI_FILES) {
         YamlConfiguration yaml = this.loadYaml(guiPath);
         this.collectMenuDiagnostics(failures, guiPath, schemaValidator.validate(guiPath, yaml));
      }

      this.validateGuiSettings(this.loadYaml("guis/gui-settings.yml"), failures);

      YamlConfiguration packMain = this.loadYaml("survival_shop/main.yml");
      this.collectMenuDiagnostics(failures, "survival_shop/main.yml", schemaValidator.validate("survival_shop/main.yml", packMain));

      for(String categoryPath : BUNDLED_CATEGORY_FILES) {
         YamlConfiguration yaml = this.loadYaml(categoryPath);
         String categoryId = categoryPath.substring(categoryPath.lastIndexOf('/') + 1, categoryPath.length() - 4);
         categoryIds.add(categoryId.toLowerCase(Locale.ROOT));
         this.collectMenuDiagnostics(failures, categoryPath, schemaValidator.validate(categoryPath, yaml));
         this.validateShopCategoryFile(categoryPath, yaml, failures);
      }

      this.validateShopCategoryTargets(packMain, categoryIds, failures);
      this.validateRootCommands("survival_shop/main.yml", packMain, failures);

      assertTrue(failures.isEmpty(), String.join(System.lineSeparator(), failures));
   }

   private void validateShopCategoryTargets(YamlConfiguration packMain, Set<String> categoryIds, List<String> failures) {
      ConfigurationSection items = packMain.getConfigurationSection("items");
      if (items == null) {
         failures.add("survival_shop/main.yml: missing items section.");
         return;
      }

      for(String itemId : items.getKeys(false)) {
         ConfigurationSection item = items.getConfigurationSection(itemId);
         if (item == null || !"SHOP_CATEGORY".equalsIgnoreCase(item.getString("type", ""))) {
            continue;
         }

         String target = firstNonBlank(item.getString("shop"), item.getString("category"));
         if (target == null) {
            failures.add("survival_shop/main.yml -> items." + itemId + ": SHOP_CATEGORY is missing shop/category target.");
            continue;
         }

         if (!categoryIds.contains(target.trim().toLowerCase(Locale.ROOT))) {
            failures.add("survival_shop/main.yml -> items." + itemId + ": SHOP_CATEGORY target '" + target + "' does not match a bundled category.");
         }
      }
   }

   private void validateGuiSettings(YamlConfiguration yaml, List<String> failures) {
      if (yaml == null) {
         failures.add("guis/gui-settings.yml: configuration did not load.");
         return;
      }

      if (!yaml.isConfigurationSection("clickActions")) {
         failures.add("guis/gui-settings.yml: missing clickActions section.");
      }

      if (!yaml.isConfigurationSection("shopItemLoreFormat")) {
         failures.add("guis/gui-settings.yml: missing shopItemLoreFormat section.");
      }

      if (!yaml.isConfigurationSection("sounds")) {
         failures.add("guis/gui-settings.yml: missing sounds section.");
      }
   }

   private void validateShopCategoryFile(String filePath, YamlConfiguration yaml, List<String> failures) {
      validateRootCommands(filePath, yaml, failures);
      ConfigurationSection items = yaml.getConfigurationSection("items");
      if (items == null) {
         failures.add(filePath + ": missing items section.");
         return;
      }

      Set<String> normalizedItemIds = new LinkedHashSet<String>();
      for(String itemId : items.getKeys(false)) {
         ConfigurationSection item = items.getConfigurationSection(itemId);
         if (item == null || "filler".equalsIgnoreCase(itemId)) {
            continue;
         }

         String normalizedItemId = itemId.toLowerCase(Locale.ROOT);
         if (!normalizedItemIds.add(normalizedItemId)) {
            failures.add(filePath + " -> duplicate item id '" + itemId + "'.");
         }

         if (itemId.matches("\\d+")) {
            failures.add(filePath + " -> items." + itemId + ": numeric item IDs are not allowed.");
         }

         String type = item.getString("type", "").trim().toUpperCase(Locale.ROOT);
         if ("SHOP_ITEM".equals(type)) {
            this.validateShopItem(filePath, itemId, item, failures);
         }
      }
   }

   private void validateShopItem(String filePath, String itemId, ConfigurationSection item, List<String> failures) {
      String material = item.getString("material");
      if (material == null || material.trim().isEmpty()) {
         failures.add(filePath + " -> items." + itemId + ".material: missing material.");
      } else {
         String validationMessage = MaterialDirectiveParser.validationMessage(material);
         if (validationMessage != null) {
            failures.add(filePath + " -> items." + itemId + ".material: " + validationMessage);
         } else if (!MaterialDirectiveParser.isStructuredMaterial(material)) {
            try {
               MaterialNameResolver.resolve(material, item.getString("damage", item.getString("data", "0")));
            } catch (RuntimeException exception) {
               failures.add(filePath + " -> items." + itemId + ".material: " + exception.getMessage());
            }
         }
      }

      this.validatePrice(filePath, itemId, item, "buy-price", failures);
      this.validatePrice(filePath, itemId, item, "sell-price", failures);

      List<Integer> slots = ZMenuLoader.parseSlots(item);
      if (slots.isEmpty() && !this.usesPaginatedLayout(item.getRoot())) {
         failures.add(filePath + " -> items." + itemId + ": missing slot or slots.");
      }
   }

   private boolean usesPaginatedLayout(ConfigurationSection root) {
      if (root == null) {
         return false;
      }

      ConfigurationSection pagination = root.getConfigurationSection("pagination");
      return pagination != null && !pagination.getKeys(false).isEmpty();
   }

   private void validatePrice(String filePath, String itemId, ConfigurationSection item, String key, List<String> failures) {
      String alternateKey = key.replace('-', '_');
      if (!item.isSet(key) && !item.isSet(alternateKey)) {
         return;
      }

      String resolvedKey = item.isSet(key) ? key : alternateKey;
      double price = item.getDouble(resolvedKey);
      if (!Double.isFinite(price) || price < 0.0D) {
         failures.add(filePath + " -> items." + itemId + "." + resolvedKey + ": invalid price '" + item.get(resolvedKey) + "'.");
      }
   }

   private void validateRootCommands(String filePath, YamlConfiguration yaml, List<String> failures) {
      validateCommandList(filePath, "open_command", readStringList(yaml, "open_command"), false, failures);
      validateCommandList(filePath, "open_sub_command", readStringList(yaml, "open_sub_command", "open_sub_commands"), true, failures);
   }

   private void validateCommandList(String filePath, String key, List<String> commands, boolean singleTokenOnly, List<String> failures) {
      Set<String> normalizedCommands = new LinkedHashSet<String>();
      for(String command : commands) {
         String normalized = normalizeCommand(command);
         if (normalized.isEmpty()) {
            failures.add(filePath + " -> " + key + ": empty command entry is not allowed.");
            continue;
         }

         if (singleTokenOnly && normalized.contains(" ")) {
            failures.add(filePath + " -> " + key + ": '" + command + "' must be a single subcommand token.");
            continue;
         }

         if (!normalizedCommands.add(normalized)) {
            failures.add(filePath + " -> " + key + ": duplicate command '" + normalized + "'.");
         }
      }
   }

   private void collectMenuDiagnostics(List<String> failures, String filePath, MenuValidationReport report) {
      for(MenuValidationDiagnostic diagnostic : report.getDiagnostics()) {
         failures.add(filePath + ": " + diagnostic.format());
      }
   }

   private YamlConfiguration loadYaml(String path) {
      InputStream stream = BundledResourceValidationTest.class.getClassLoader().getResourceAsStream(path);
      assertNotNull(stream, path + " must be bundled");
      return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
   }

   private static List<String> readStringList(ConfigurationSection section, String... keys) {
      List<String> values = new ArrayList<String>();
      for(String key : keys) {
         if (section.isList(key)) {
            values.addAll(section.getStringList(key));
         } else if (section.isString(key)) {
            values.add(section.getString(key));
         }
      }

      return values;
   }

   private static String normalizeCommand(String value) {
      return value == null ? "" : value.trim().replaceFirst("^/", "").replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
   }

   private static String firstNonBlank(String... values) {
      for(String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            return value;
         }
      }

      return null;
   }
}
