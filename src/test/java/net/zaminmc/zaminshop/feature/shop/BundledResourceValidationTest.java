package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.config.menu.MenuSchemaValidator;
import net.zaminmc.zaminshop.config.menu.MenuValidationDiagnostic;
import net.zaminmc.zaminshop.config.menu.MenuValidationReport;
import net.zaminmc.zaminshop.gui.menu.ZMenuLoader;
import net.zaminmc.zaminshop.platform.item.MaterialDirectiveParser;
import net.zaminmc.zaminshop.platform.item.MaterialNameResolver;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BundledResourceValidationTest {
   private static final List<String> BUNDLED_GUI_FILES = Arrays.asList(
      "shops/shared_menus/amount-selectors/default.yml",
      "shops/shared_menus/bulk-buy/default.yml",
      "shops/shared_menus/bulk-sell/default.yml",
      "shops/shared_menus/purchase-confirmation/default.yml",
      "menus/favorites_menu.yml",
      "menus/recent_menu.yml",
      "menus/search_menu.yml",
      "menus/sell_menu.yml"
   );
   private static final List<String> BUNDLED_CATEGORY_FILES = Arrays.asList(
      "shops/categories/building_blocks.yml",
      "shops/categories/colorful_blocks.yml",
      "shops/categories/food.yml",
      "shops/categories/minerals.yml",
      "shops/categories/miscellaneous.yml",
      "shops/categories/mob_drops.yml",
      "shops/categories/redstone_items.yml",
      "shops/categories/spawners.yml"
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

      this.validateGuiSettings(this.loadYaml("gui-settings.yml"), failures);
      this.validateNoLegacyRegistration(failures);
      this.validateBundledAmountSelector(this.loadYaml("shops/shared_menus/amount-selectors/default.yml"), failures);

      YamlConfiguration packMain = this.loadYaml("shops/main-menu.yml");
      this.collectMenuDiagnostics(failures, "shops/main-menu.yml", schemaValidator.validate("shops/main-menu.yml", packMain));
      this.assertPackRuntimeKeysMoved(packMain, failures);

      for(String categoryPath : BUNDLED_CATEGORY_FILES) {
         YamlConfiguration yaml = this.loadYaml(categoryPath);
         String categoryId = categoryPath.substring(categoryPath.lastIndexOf('/') + 1, categoryPath.length() - 4);
         categoryIds.add(categoryId.toLowerCase(Locale.ROOT));
         this.collectMenuDiagnostics(failures, categoryPath, schemaValidator.validate(categoryPath, yaml));
         this.validateShopCategoryFile(categoryPath, yaml, failures);
      }

      this.validateShopCategoryTargets(packMain, categoryIds, failures);
      this.validateRootCommands("shops/main-menu.yml", packMain, failures);

      assertTrue(failures.isEmpty(), String.join(System.lineSeparator(), failures));
   }

   @Test
   void bundledConfigContainsCurrentSafetyDefaults() {
      YamlConfiguration config = this.loadYaml("config.yml");
      YamlConfiguration currency = this.loadYaml("currency.yml");

      assertTrue(currency.isConfigurationSection("providers"));
      assertTrue(config.isConfigurationSection("safety.transactions.low-tps"));
      assertTrue(config.isSet("safety.transactions.click-cooldown-ms"));
      assertTrue(config.isSet("safety.transactions.low-tps.minimum-tps"));
      assertTrue(config.isSet("safety.transactions.low-tps.recovery-tps"));
   }

   @Test
   void bundledAmountSelectorUsesAmountControlMaxForClassicQuickControls() {
      YamlConfiguration yaml = this.loadYaml("shops/shared_menus/amount-selectors/default.yml");

      assertEquals("%amount-control-max%", yaml.getString("items.control-add-1.view-requirement.requirements.amount-below-control-max.output"));
      assertEquals("%amount-control-max%", yaml.getString("items.control-add-10.view-requirement.requirements.amount-below-control-max.output"));
      assertEquals("%amount-control-max%", yaml.getString("items.control-set-16.view-requirement.requirements.control-max-is-16.input"));
      assertEquals("%amount-control-max%", yaml.getString("items.control-set-64.view-requirement.requirements.control-max-is-64.input"));
   }

   private void validateShopCategoryTargets(YamlConfiguration packMain, Set<String> categoryIds, List<String> failures) {
      ConfigurationSection items = packMain.getConfigurationSection("items");
      if (items == null) {
         failures.add("shops/main-menu.yml: missing items section.");
         return;
      }

      for(String itemId : items.getKeys(false)) {
         ConfigurationSection item = items.getConfigurationSection(itemId);
         if (item == null || !"SHOP_CATEGORY".equalsIgnoreCase(item.getString("type", ""))) {
            continue;
         }

         String target = firstNonBlank(item.getString("shop"), item.getString("category"));
         if (target == null) {
            failures.add("shops/main-menu.yml -> items." + itemId + ": SHOP_CATEGORY is missing shop/category target.");
            continue;
         }

         if (!categoryIds.contains(target.trim().toLowerCase(Locale.ROOT))) {
            failures.add("shops/main-menu.yml -> items." + itemId + ": SHOP_CATEGORY target '" + target + "' does not match a bundled category.");
         }
      }
   }

   private void validateGuiSettings(YamlConfiguration yaml, List<String> failures) {
      if (yaml == null) {
         failures.add("gui-settings.yml: configuration did not load.");
         return;
      }

      if (!yaml.isConfigurationSection("click-actions")) {
         failures.add("gui-settings.yml: missing click-actions section.");
      }

      if (!yaml.isConfigurationSection("shop-item-lore-format")) {
         failures.add("gui-settings.yml: missing shop-item-lore-format section.");
      }

      if (!yaml.isConfigurationSection("sounds")) {
         failures.add("gui-settings.yml: missing sounds section.");
      }

      if (!yaml.isConfigurationSection("favorites")) {
         failures.add("gui-settings.yml: missing favorites section.");
      }

      if (!yaml.isConfigurationSection("recent")) {
         failures.add("gui-settings.yml: missing recent section.");
      }

      if (!yaml.isConfigurationSection("transaction-failure-feedback")) {
         failures.add("gui-settings.yml: missing transaction-failure-feedback section.");
      } else {
         if (yaml.getLong("transaction-failure-feedback.duration-ticks", 0L) < 1L) {
            failures.add("gui-settings.yml: transaction failure feedback duration must be positive.");
         }
         for(String failure : Arrays.asList("insufficient-funds", "insufficient-items", "inventory-full")) {
            String path = "transaction-failure-feedback.failures." + failure;
            if (!yaml.isConfigurationSection(path + ".item")) {
               failures.add("gui-settings.yml: missing " + path + ".item section.");
            }
            if (!yaml.isString(path + ".sound")) {
               failures.add("gui-settings.yml: missing " + path + ".sound.");
            }
         }
      }
   }

   /**
    * The single-shop layout ships no registration file; its presence would put
    * fresh installs back onto the legacy multi-pack path.
    */
   private void validateNoLegacyRegistration(List<String> failures) {
      if (this.loadYamlOrNull("shops_registration.yml") != null) {
         failures.add("shops_registration.yml must not be bundled in the single-shop layout.");
      }
   }

   private void assertPackRuntimeKeysMoved(YamlConfiguration yaml, List<String> failures) {
      for(String key : Arrays.asList("currencies", "amount-selector", "bulk-buy", "bulk-sell", "purchase-confirmation")) {
         if (yaml.isSet(key)) {
            failures.add("shops/main-menu.yml: '" + key + "' should not exist after registry ownership move.");
         }
      }
   }

   private void validateBundledAmountSelector(YamlConfiguration yaml, List<String> failures) {
      ConfigurationSection items = yaml == null ? null : yaml.getConfigurationSection("items");
      if (items == null) {
         failures.add("shops/shared_menus/amount-selectors/default.yml: missing items section.");
         return;
      }

      this.requireAmountControl(items, "SET", "1", failures);
      this.requireAmountControl(items, "SET", "16", failures);
      this.requireAmountControl(items, "SET", "64", failures);
      this.requireAmountControl(items, "REMOVE", "1", failures);
      this.requireAmountControl(items, "REMOVE", "10", failures);
      this.requireAmountControl(items, "ADD", "1", failures);
      this.requireAmountControl(items, "ADD", "10", failures);
   }

   private void requireAmountControl(ConfigurationSection items, String action, String value, List<String> failures) {
      for(String itemId : items.getKeys(false)) {
         ConfigurationSection item = items.getConfigurationSection(itemId);
         if (item == null) {
            continue;
         }

         // Amount controls are plain items whose behavior comes from an
         // [amount] set/add/remove click action.
         boolean found = false;
         java.util.List<String> actionLines = new java.util.ArrayList<>();
         if (item.isList("click_actions")) {
            actionLines.addAll(item.getStringList("click_actions"));
         }
         if (item.isList("click-actions")) {
            actionLines.addAll(item.getStringList("click-actions"));
         }
         for(String actionLine : actionLines) {
            String trimmed = actionLine == null ? "" : actionLine.trim();
            if (!trimmed.toLowerCase(java.util.Locale.ROOT).startsWith("[amount]")) {
               continue;
            }

            String[] parts = trimmed.substring("[amount]".length()).trim().split(" ");
            if (parts.length == 2
               && action.equalsIgnoreCase(parts[0].trim())
               && value.equalsIgnoreCase(parts[1].trim())) {
               found = true;
               break;
            }
         }

         if (found) {
            return;
         }
      }

      failures.add("shops/shared_menus/amount-selectors/default.yml: missing " + action.toLowerCase(Locale.ROOT) + ' ' + value + " amount control.");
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
      validateCommandList(filePath, "open_command", readStringList(yaml, "open_command", "open_commands"), false, failures);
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

   private YamlConfiguration loadYamlOrNull(String path) {
      InputStream stream = BundledResourceValidationTest.class.getClassLoader().getResourceAsStream(path);
      return stream == null ? null : YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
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
