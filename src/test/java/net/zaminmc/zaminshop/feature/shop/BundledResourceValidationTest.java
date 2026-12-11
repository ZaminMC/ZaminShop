package net.zaminmc.zaminshop.feature.shop;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.zaminmc.zaminshop.common.TestBukkit;
import net.zaminmc.zaminshop.gui.pagination.PaginationLayout;
import net.zaminmc.zaminshop.libs.deluxemenus.action.ActionType;
import net.zaminmc.zaminshop.platform.item.MaterialDirectiveParser;
import net.zaminmc.zaminshop.platform.item.MaterialNameResolver;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Validates the bundled resources of the engine-only menu layout: engine
 * menus under shops/menus, the sell GUI layout and the category files. */
class BundledResourceValidationTest {
   private static final List<String> BUNDLED_ENGINE_MENUS = Arrays.asList(
      "shops/menus/shop-main.yml",
      "shops/menus/category.yml",
      "shops/menus/favorites.yml",
      "shops/menus/recent.yml",
      "shops/menus/search.yml",
      "shops/menus/amount-selector.yml",
      "shops/menus/bulk-buy.yml",
      "shops/menus/bulk-sell.yml",
      "shops/menus/purchase-confirmation.yml",
      "shops/menus/example-menu.yml"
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
      TestBukkit.install();
      List<String> failures = new ArrayList<String>();

      for (String menuPath : BUNDLED_ENGINE_MENUS) {
         YamlConfiguration yaml = this.loadYaml(menuPath);
         this.validateEngineMenu(menuPath, yaml, failures);
      }

      this.validateSellGuiLayout(this.loadYaml("sell-gui.yml"), failures);

      for (String categoryPath : BUNDLED_CATEGORY_FILES) {
         YamlConfiguration yaml = this.loadYaml(categoryPath);
         this.validateShopCategoryFile(categoryPath, yaml, failures);
      }

      assertTrue(failures.isEmpty(), String.join(System.lineSeparator(), failures));
   }

   @Test
   void bundledEngineMenusCoverEveryRequiredMenuId() {
      for (String required : Arrays.asList("shop-main", "category", "favorites", "recent", "search",
         "amount-selector", "bulk-buy", "bulk-sell", "purchase-confirmation")) {
         this.loadYaml("shops/menus/" + required + ".yml");
      }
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
   void bundledAmountSelectorUsesPendingTradeControls() {
      YamlConfiguration yaml = this.loadYaml("shops/menus/amount-selector.yml");

      assertEquals("%zshop_pending_control_max%", yaml.getString("items.control-add-1.view_requirement.requirements.amount-below-control-max.output"));
      assertEquals("%zshop_pending_control_max%", yaml.getString("items.control-add-10.view_requirement.requirements.amount-below-control-max.output"));
      assertEquals("%zshop_pending_control_max%", yaml.getString("items.control-set-16.view_requirement.requirements.control-max-is-16.input"));
      assertEquals("%zshop_pending_control_max%", yaml.getString("items.control-set-64.view_requirement.requirements.control-max-is-64.input"));
      List<String> controlFailures = new ArrayList<String>();
      this.requireAmountControl(yaml.getConfigurationSection("items"), "set", "1", controlFailures);
      this.requireAmountControl(yaml.getConfigurationSection("items"), "set", "64", controlFailures);
      this.requireAmountControl(yaml.getConfigurationSection("items"), "remove", "10", controlFailures);
      this.requireAmountControl(yaml.getConfigurationSection("items"), "add", "1", controlFailures);
      this.requireAmountControl(yaml.getConfigurationSection("items"), "max", "", controlFailures);
      assertTrue(controlFailures.isEmpty(), String.join(System.lineSeparator(), controlFailures));
   }

   private void validateEngineMenu(String path, YamlConfiguration yaml, List<String> failures) {
      if (yaml == null) {
         failures.add(path + ": configuration did not load.");
         return;
      }

      if (!yaml.isSet("menu_title")) {
         failures.add(path + ": engine menus must define menu_title.");
      }

      ConfigurationSection items = yaml.getConfigurationSection("items");
      if (items == null || items.getKeys(false).isEmpty()) {
         failures.add(path + ": engine menus must define at least one item.");
         return;
      }

      for (String itemId : items.getKeys(false)) {
         ConfigurationSection item = items.getConfigurationSection(itemId);
         if (item == null) {
            continue;
         }

         String material = item.getString("material");
         if (material == null || material.trim().isEmpty()) {
            failures.add(path + " -> items." + itemId + ".material: missing material.");
            continue;
         }

         this.validateMenuMaterial(path, "items." + itemId + ".material", material, failures);
      }

      this.validateEngineActions(path, yaml, failures);
   }

   private void validateMenuMaterial(String path, String location, String material, List<String> failures) {
      String trimmed = material.trim();
      String lower = trimmed.toLowerCase(Locale.ROOT);
      if (trimmed.indexOf('%') >= 0 || lower.startsWith("placeholder-") || lower.startsWith("head-")
         || lower.startsWith("nexo-") || lower.startsWith("oraxen-") || lower.startsWith("base64-")
         || lower.startsWith("texture-") || lower.startsWith("hdb-") || lower.startsWith("itemstack-")) {
         return;
      }

      String materialName = trimmed;
      int dash = trimmed.indexOf('-');
      if (dash > 0 && !trimmed.substring(dash + 1).isEmpty()) {
         materialName = trimmed.substring(0, dash);
      }

      if (Material.matchMaterial(materialName.toUpperCase(Locale.ROOT)) == null) {
         failures.add(path + " -> " + location + ": material '" + trimmed + "' is not a valid material name.");
      }
   }

   private void validateEngineActions(String path, YamlConfiguration yaml, List<String> failures) {
      for (String key : yaml.getKeys(true)) {
         String normalized = key.toLowerCase(Locale.ROOT).replace('_', '-');
         if (!normalized.endsWith("-commands") && !normalized.endsWith("-actions")) {
            continue;
         }

         Object value = yaml.get(key);
         if (value instanceof ConfigurationSection) {
            continue;
         }

         List<?> values = value instanceof List ? (List<?>) value : Arrays.asList(value);
         for (Object entry : values) {
            if (entry == null) {
               continue;
            }

            String raw = String.valueOf(entry).trim();
            if (raw.isEmpty() || !raw.startsWith("[")) {
               continue;
            }

            int end = raw.indexOf(']');
            if (end <= 1) {
               failures.add(path + " -> " + key + ": invalid action syntax '" + raw + "'");
               continue;
            }

            String token = raw.substring(1, end).trim().toLowerCase(Locale.ROOT);
            if (path.endsWith("example-menu.yml") && Arrays.asList("close", "open", "message").contains(token)) {
               continue;
            }

            if (ActionType.getByIdentifier("[" + token + "]") == null) {
               failures.add(path + " -> " + key + ": unknown engine action '[" + token + "]'");
            }
         }
      }
   }

   private void validateSellGuiLayout(YamlConfiguration yaml, List<String> failures) {
      if (yaml == null) {
         failures.add("sell-gui.yml: configuration did not load.");
         return;
      }

      ConfigurationSection items = yaml.getConfigurationSection("items");
      if (items == null) {
         failures.add("sell-gui.yml: missing items section.");
         return;
      }

      boolean hasSellSlot = false;
      for (String itemId : items.getKeys(false)) {
         ConfigurationSection item = items.getConfigurationSection(itemId);
         if (item == null) {
            continue;
         }

         if ("SELL_SLOT".equalsIgnoreCase(item.getString("type", ""))) {
            hasSellSlot = true;
         }

         String material = item.getString("material");
         if (material != null && !material.trim().isEmpty()
            && !material.contains("%")
            && MaterialDirectiveParser.validationMessage(material) == null
            && !MaterialDirectiveParser.isStructuredMaterial(material)) {
            try {
               MaterialNameResolver.resolve(material, item.getString("damage", "0"));
            } catch (RuntimeException exception) {
               failures.add("sell-gui.yml -> items." + itemId + ".material: " + exception.getMessage());
            }
         }
      }

      if (!hasSellSlot) {
         failures.add("sell-gui.yml: no SELL_SLOT item defined.");
      }
   }

   private void requireAmountControl(ConfigurationSection items, String action, String value, List<String> failures) {
      if (items == null) {
         failures.add("shops/menus/amount-selector.yml: missing items section.");
         return;
      }

      for (String itemId : items.getKeys(false)) {
         ConfigurationSection item = items.getConfigurationSection(itemId);
         if (item == null) {
            continue;
         }

         for (String actionLine : readActionLines(item)) {
            String trimmed = actionLine == null ? "" : actionLine.trim();
            if (!trimmed.toLowerCase(Locale.ROOT).startsWith("[zshop_amount]")) {
               continue;
            }

            String[] parts = trimmed.substring("[zshop_amount]".length()).trim().split(" ");
            if (value.isEmpty()) {
               if (parts.length == 1 && action.equalsIgnoreCase(parts[0].trim())) {
                  return;
               }
               continue;
            }

            if (parts.length == 2 && action.equalsIgnoreCase(parts[0].trim()) && value.equalsIgnoreCase(parts[1].trim())) {
               return;
            }
         }
      }

      failures.add("shops/menus/amount-selector.yml: missing " + action + (value.isEmpty() ? "" : " " + value) + " amount control.");
   }

   private static List<String> readActionLines(ConfigurationSection item) {
      List<String> lines = new ArrayList<String>();
      for (String key : Arrays.asList("click_commands", "click-commands", "left_click_commands", "right_click_commands")) {
         if (item.isList(key)) {
            lines.addAll(item.getStringList(key));
         }
      }
      return lines;
   }

   private void validateShopCategoryFile(String filePath, YamlConfiguration yaml, List<String> failures) {
      this.validateRootCommands(filePath, yaml, failures);
      ConfigurationSection items = yaml.getConfigurationSection("items");
      if (items == null) {
         failures.add(filePath + ": missing items section.");
         return;
      }

      Set<String> normalizedItemIds = new LinkedHashSet<String>();
      for (String itemId : items.getKeys(false)) {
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

      List<Integer> slots = this.parseItemSlots(item);
      if (slots.isEmpty() && !this.usesPaginatedLayout(item.getRoot())) {
         failures.add(filePath + " -> items." + itemId + ": missing slot or slots.");
      }
   }

   private List<Integer> parseItemSlots(ConfigurationSection section) {
      List<Integer> slots = new ArrayList<Integer>();
      if (section.isInt("slot")) {
         slots.add(section.getInt("slot"));
      } else if (section.isString("slot")) {
         slots.addAll(PaginationLayout.parseSlotTokensPublic(Arrays.asList((Object) section.getString("slot"))));
      }

      if (section.isList("slots")) {
         slots.addAll(PaginationLayout.parseSlotTokensPublic(section.getList("slots")));
      }
      return slots;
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
      this.validateCommandList(filePath, "open_command", this.readStringList(yaml, "open_command", "open_commands"), false, failures);
      this.validateCommandList(filePath, "open_sub_command", this.readStringList(yaml, "open_sub_command", "open_sub_commands"), true, failures);
   }

   private void validateCommandList(String filePath, String key, List<String> commands, boolean singleTokenOnly, List<String> failures) {
      Set<String> normalizedCommands = new LinkedHashSet<String>();
      for (String command : commands) {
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

   private YamlConfiguration loadYaml(String path) {
      InputStream stream = BundledResourceValidationTest.class.getClassLoader().getResourceAsStream(path);
      assertNotNull(stream, path + " must be bundled");
      return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
   }

   private List<String> readStringList(ConfigurationSection section, String... keys) {
      List<String> values = new ArrayList<String>();
      for (String key : keys) {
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
}
