package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.common.support.BConfig;
import com.zamin.zaminshop.config.canonical.CanonicalItemSpec;
import com.zamin.zaminshop.gui.menu.model.ZMenuDefinition;
import com.zamin.zaminshop.gui.menu.model.PageVisibility;
import com.zamin.zaminshop.gui.menu.model.ZMenuItemDefinition;
import com.zamin.zaminshop.gui.menu.model.ZRequirement;
import com.zamin.zaminshop.gui.menu.model.ZRequirementRule;
import com.zamin.zaminshop.gui.pagination.PaginationLayout;
import com.zamin.zaminshop.platform.item.LegacyItemDirectiveSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

public class ZMenuLoader {
   public ZMenuDefinition load(String id, BConfig config) {
      return this.load(id, config == null ? null : config.getConfig());
   }

   public ZMenuDefinition load(String id, FileConfiguration config) {
      if (config == null) {
         return new ZMenuDefinition(id, "", 54, false, 0, false, Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), null, Collections.emptyMap(), PaginationLayout.empty());
      }

      return this.loadModernMenu(id, config);
   }

   public ZMenuDefinition load(String id, ConfigurationSection config) {
      if (config == null) {
         return new ZMenuDefinition(id, "", 54, false, 0, false, Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), null, Collections.emptyMap(), PaginationLayout.empty());
      }

      return this.loadModernMenu(id, config);
   }

   private ZMenuDefinition loadModernMenu(String id, ConfigurationSection root) {
      Map<String, ZMenuItemDefinition> items = new LinkedHashMap<>();
      ConfigurationSection itemRoot = root.getConfigurationSection("items");
      if (itemRoot != null) {
         for(String itemId : itemRoot.getKeys(false)) {
            ConfigurationSection section = itemRoot.getConfigurationSection(itemId);
            if (section == null) {
               continue;
            }

            Map<String, Object> metadata = new LinkedHashMap<>();
            for(String key : section.getKeys(false)) {
               if (isMetadataItemKey(key) && !section.isConfigurationSection(key) && !section.isList(key)) {
                  metadata.put(key, section.get(key));
                  continue;
               }

               if (!section.isConfigurationSection(key) && !section.isList(key) && !isKnownItemKey(key)) {
                  metadata.put(key, section.get(key));
               }
            }

            CanonicalItemSpec spec = hasRenderableItem(section) ? CanonicalItemSpec.fromConfig(normalizeItemSection(section)) : null;
            items.put(itemId, new ZMenuItemDefinition(itemId, firstNonBlank(section.getString("type"), inferModernType(itemId)), spec, parseSlots(section), section.getInt("priority", Integer.MAX_VALUE), readPageVisibility(section), section.getBoolean("update", false), section.getBoolean("show-when-empty", false), parseRequirement(section.getConfigurationSection("view_requirement")), parseClickActions(section), parseClickRequirements(section), metadata, section));
         }
      }

      String title = firstNonBlank(root.getString("menu_title"));
      boolean dynamicSize = isDynamicSize(root);
      int size = dynamicSize ? 54 : normalizeSize(root.isSet("rows") ? root.getInt("rows", 6) * 9 : root.getInt("size", 54));
      return new ZMenuDefinition(id, title, size, dynamicSize, root.getInt("update_interval", root.getInt("refresh", 0)), root.getBoolean("register_command", false), readStringList(root, "open_command"), readStringList(root, "open_actions", "open_commands"), readStringList(root, "close_actions"), parseRequirement(root.getConfigurationSection("open_requirement")), items, PaginationLayout.from(root));
   }

   private static boolean isDynamicSize(ConfigurationSection root) {
      if (root == null) {
         return false;
      }

      return isDynamicToken(root.get("size")) || isDynamicToken(root.get("rows"));
   }

   private static boolean isDynamicToken(Object value) {
      return value instanceof String && "dynamic".equalsIgnoreCase(String.valueOf(value).trim());
   }

   public static Map<String, List<String>> parseClickActions(ConfigurationSection section) {
      Map<String, List<String>> actions = new LinkedHashMap<>();
      if (section == null) {
         return actions;
      }

      for(String key : section.getKeys(false)) {
         String normalizedKey = normalizeClickKey(key);
         if (isDirectClickKey(normalizedKey) && section.isList(key)) {
            actions.put(normalizedKey, section.getStringList(key));
         }
      }

      copyActionList(section, actions, "left_click_actions", "left_click_commands", "left");
      copyActionList(section, actions, "right_click_actions", "right_click_commands", "right");
      copyActionList(section, actions, "shift_left_click_actions", "shift_left_click_commands", "shift_left");
      copyActionList(section, actions, "shift_right_click_actions", "shift_right_click_commands", "shift_right");
      copyActionList(section, actions, "middle_click_actions", "middle_click_commands", "middle");
      copyActionList(section, actions, "click_actions", "click_commands", "click");
      return actions;
   }

   private static boolean isDirectClickKey(String key) {
      return "left".equals(key) || "right".equals(key) || "shift_left".equals(key) || "shift_right".equals(key) || "middle".equals(key) || "click".equals(key);
   }

   public static List<Integer> parseSlots(ConfigurationSection section) {
      List<Integer> slots = new ArrayList<>();
      if (section == null) {
         return slots;
      }

      if (section.isInt("slot")) {
         slots.add(section.getInt("slot"));
      } else if (section.isString("slot")) {
         slots.addAll(parseSlotTokens(Collections.singletonList(section.getString("slot"))));
      }

      if (section.isList("slots")) {
         slots.addAll(parseSlotTokens(section.getList("slots")));
      }

      return slots;
   }

   public static List<Integer> parseSlotTokens(List<?> tokens) {
      List<Integer> slots = new ArrayList<>();
      if (tokens == null) {
         return slots;
      }

      for(Object token : tokens) {
         if (token instanceof Number) {
            slots.add(((Number)token).intValue());
            continue;
         }

         if (token == null) {
            continue;
         }

         String value = String.valueOf(token).trim();
         if (value.isEmpty()) {
            continue;
         }

         int separator = value.indexOf('-');
         if (separator > 0) {
            try {
               int start = Integer.parseInt(value.substring(0, separator).trim());
               int end = Integer.parseInt(value.substring(separator + 1).trim());
               int step = start <= end ? 1 : -1;
               for(int slot = start; slot != end + step; slot += step) {
                  slots.add(slot);
               }
            } catch (NumberFormatException ignored) {
            }
         } else {
            try {
               slots.add(Integer.parseInt(value));
            } catch (NumberFormatException ignored) {
            }
         }
      }

      return slots;
   }

   public static ZRequirement parseRequirement(ConfigurationSection section) {
      if (section == null) {
         return new ZRequirement(null, 0, false, null, null);
      }

      Map<String, ZRequirementRule> rules = new LinkedHashMap<>();
      ConfigurationSection requirements = section.getConfigurationSection("requirements");
      if (requirements != null) {
         for(String key : requirements.getKeys(false)) {
            ConfigurationSection ruleSection = requirements.getConfigurationSection(key);
            if (ruleSection == null) {
               continue;
            }

            Map<String, Object> options = new LinkedHashMap<>();
            for(String optionKey : ruleSection.getKeys(false)) {
               if (!"success_actions".equalsIgnoreCase(optionKey) && !"success_commands".equalsIgnoreCase(optionKey) && !"deny_actions".equalsIgnoreCase(optionKey) && !"deny_commands".equalsIgnoreCase(optionKey)) {
                  options.put(optionKey, ruleSection.get(optionKey));
               }
            }

            rules.put(key, new ZRequirementRule(key, ruleSection.getString("type"), options, ruleSection.getBoolean("optional", false), readStringList(ruleSection, "success_actions", "success_commands"), readStringList(ruleSection, "deny_actions", "deny_commands")));
         }
      }

      return new ZRequirement(rules, section.getInt("minimum_requirements", 0), section.getBoolean("stop_at_success", false), readStringList(section, "success_actions", "success_commands"), readStringList(section, "deny_actions", "deny_commands"));
   }

   public static Map<String, ZRequirement> parseClickRequirements(ConfigurationSection section) {
      Map<String, ZRequirement> requirements = new LinkedHashMap<>();
      if (section == null) {
         return requirements;
      }

      copyRequirement(section, requirements, "click_requirement", "click-requirement", "click");
      copyRequirement(section, requirements, "left_click_requirement", "left-click-requirement", "left");
      copyRequirement(section, requirements, "right_click_requirement", "right-click-requirement", "right");
      copyRequirement(section, requirements, "shift_left_click_requirement", "shift-left-click-requirement", "shift_left");
      copyRequirement(section, requirements, "shift_right_click_requirement", "shift-right-click-requirement", "shift_right");
      copyRequirement(section, requirements, "middle_click_requirement", "middle-click-requirement", "middle");
      return requirements;
   }

   private static boolean hasRenderableItem(ConfigurationSection section) {
      if (section == null) {
         return false;
      }

      if (section.isString("material") || section.isConfigurationSection("item")) {
         return true;
      }

      return section.isSet("oraxen") || section.isSet("nexo") || section.isSet("itemsAdder") || section.isSet("headDatabase") || section.isConfigurationSection("mmoItems");
   }

   private static ConfigurationSection normalizeItemSection(ConfigurationSection section) {
      org.bukkit.configuration.file.YamlConfiguration yaml = new org.bukkit.configuration.file.YamlConfiguration();
      ConfigurationSection item = yaml.createSection("item");
      if (section.isConfigurationSection("item")) {
         ConfigurationSection nested = section.getConfigurationSection("item");
         if (nested == null) {
            return section;
         }
         ConfiguredStaticMenu.copyConfiguredSection(nested, item);
      } else {
         ConfiguredStaticMenu.copyConfiguredSection(section, item);
      }

      if ((section.isString("display-name") || section.isString("display_name")) && !item.isString("name")) {
         item.set("name", section.isString("display-name") ? section.getString("display-name") : section.getString("display_name"));
      }
      if (section.isList("lore") && !item.isList("lore")) {
         item.set("lore", section.getStringList("lore"));
      }
      if (section.isBoolean("glow") && !item.isSet("glow")) {
         item.set("glow", section.getBoolean("glow"));
      }
      if ((section.isList("item-flags") || section.isList("item_flags")) && !item.isList("item_flags")) {
         item.set("item_flags", section.isList("item-flags") ? section.getStringList("item-flags") : section.getStringList("item_flags"));
      }
      LegacyItemDirectiveSupport.applyCompatibilityMaterial(item);
      return item;
   }

   private static void copyActionList(ConfigurationSection section, Map<String, List<String>> target, String primaryKey, String aliasKey, String clickKey) {
      if (section.isList(primaryKey)) {
         target.put(clickKey, section.getStringList(primaryKey));
      } else if (section.isList(aliasKey)) {
         target.put(clickKey, section.getStringList(aliasKey));
      }
   }

   private static List<String> readStringList(ConfigurationSection section, String... keys) {
      for(String key : keys) {
         if (section.isList(key)) {
            return section.getStringList(key);
         }

         if (section.isString(key)) {
            return Collections.singletonList(section.getString(key));
         }
      }

      return Collections.emptyList();
   }

   private static boolean isKnownItemKey(String key) {
      String normalized = key.toLowerCase(Locale.ROOT);
      return normalized.equals("type") || normalized.equals("material") || normalized.equals("damage") || normalized.equals("data") || normalized.equals("quantity") || normalized.equals("amount") || normalized.equals("dynamic_amount") || normalized.equals("dynamic-amount") || normalized.equals("value") || normalized.equals("display_name") || normalized.equals("display-name") || normalized.equals("display_page") || normalized.equals("display-page") || normalized.equals("only-show-on-page") || normalized.equals("only_show_on_page") || normalized.equals("lore") || normalized.equals("slot") || normalized.equals("slots") || normalized.equals("priority") || normalized.equals("update") || normalized.equals("view_requirement") || normalized.equals("view-requirement") || normalized.equals("click_requirement") || normalized.equals("click-requirement") || normalized.equals("left_click_requirement") || normalized.equals("left-click-requirement") || normalized.equals("right_click_requirement") || normalized.equals("right-click-requirement") || normalized.equals("shift_left_click_requirement") || normalized.equals("shift-left-click-requirement") || normalized.equals("shift_right_click_requirement") || normalized.equals("shift-right-click-requirement") || normalized.equals("middle_click_requirement") || normalized.equals("middle-click-requirement") || normalized.equals("glow") || normalized.equals("item_flags") || normalized.equals("item-flags") || normalized.equals("show-when-empty") || normalized.equals("show-when-unavailable") || normalized.equals("shift-click-jump") || normalized.equals("shift_click_jump") || normalized.equals("default") || normalized.equals("modes") || normalized.equals("current") || normalized.equals("shop") || normalized.equals("category") || normalized.equals("setting-key") || normalized.equals("setting_key") || normalized.equals("config-path") || normalized.equals("config_path") || normalized.equals("custom-model-data") || normalized.equals("custom_model_data") || normalized.equals("model") || normalized.equals("model_data") || normalized.equals("model_data_component") || normalized.equals("item_model") || normalized.equals("tooltip_style") || normalized.equals("banner_meta") || normalized.equals("base_color") || normalized.equals("rgb") || normalized.equals("trim_material") || normalized.equals("trim_pattern") || normalized.equals("potion_effects") || normalized.equals("hide_tooltip") || normalized.equals("enchantment_glint_override") || normalized.endsWith("_click_actions") || normalized.endsWith("_click_commands");
   }

   private static boolean isMetadataItemKey(String key) {
      String normalized = key == null ? "" : key.toLowerCase(Locale.ROOT);
      return normalized.equals("value") || normalized.equals("shop") || normalized.equals("category") || normalized.equals("setting-key") || normalized.equals("setting_key") || normalized.equals("config-path") || normalized.equals("config_path") || normalized.equals("shift-click-jump") || normalized.equals("shift_click_jump");
   }

   private static String inferModernType(String itemId) {
      return itemId == null ? "CUSTOM" : itemId.toUpperCase(Locale.ROOT);
   }

   private static String normalizeClickKey(String key) {
      return key == null ? "click" : key.trim().toLowerCase(Locale.ROOT).replace("left_click", "left").replace("right_click", "right").replace("shift_left_click", "shift_left").replace("shift_right_click", "shift_right").replace("middle_click", "middle");
   }

   private static int normalizeSize(int size) {
      int normalized = Math.max(9, Math.min(54, size));
      return normalized % 9 == 0 ? normalized : ((normalized / 9) + 1) * 9;
   }

   private static String firstNonBlank(String... values) {
      for(String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            return value;
         }
      }

      return "";
   }

   private static PageVisibility readPageVisibility(ConfigurationSection section) {
      if (section == null) {
         return PageVisibility.allPages();
      }

      List<PageVisibility.PageRange> ranges = parsePageRanges(section.get("only-show-on-page"));
      if (ranges.isEmpty()) {
         ranges = parsePageRanges(section.get("only_show_on_page"));
      }

      if (!ranges.isEmpty()) {
         return PageVisibility.fromRanges(ranges);
      }

      int displayPage = readDisplayPage(section);
      return displayPage > 0 ? PageVisibility.exactPage(displayPage) : PageVisibility.allPages();
   }

   private static int readDisplayPage(ConfigurationSection section) {
      if (section == null) {
         return 0;
      }

      if (section.isInt("display-page")) {
         return Math.max(0, section.getInt("display-page"));
      }

      if (section.isInt("display_page")) {
         return Math.max(0, section.getInt("display_page"));
      }

      return 0;
   }

   private static List<PageVisibility.PageRange> parsePageRanges(Object rawValue) {
      List<PageVisibility.PageRange> ranges = new ArrayList<>();
      if (rawValue == null) {
         return ranges;
      }

      if (rawValue instanceof Number) {
         int page = ((Number)rawValue).intValue();
         if (page >= 1) {
            ranges.add(new PageVisibility.PageRange(page, page));
         }
         return ranges;
      }

      if (rawValue instanceof Iterable<?>) {
         for(Object entry : (Iterable<?>)rawValue) {
            ranges.addAll(parsePageRanges(entry));
         }
         return ranges;
      }

      String value = String.valueOf(rawValue).trim();
      if (value.isEmpty()) {
         return ranges;
      }

      if (value.contains("-")) {
         String[] parts = value.split("-", 2);
         if (parts.length == 2 && isPositiveInteger(parts[0]) && isPositiveInteger(parts[1])) {
            ranges.add(new PageVisibility.PageRange(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim())));
         }
         return ranges;
      }

      if (isPositiveInteger(value)) {
         int page = Integer.parseInt(value);
         ranges.add(new PageVisibility.PageRange(page, page));
      }

      return ranges;
   }

   private static boolean isPositiveInteger(String value) {
      if (value == null) {
         return false;
      }

      String trimmed = value.trim();
      if (trimmed.isEmpty()) {
         return false;
      }

      for(int index = 0; index < trimmed.length(); ++index) {
         if (!Character.isDigit(trimmed.charAt(index))) {
            return false;
         }
      }

      return Integer.parseInt(trimmed) >= 1;
   }

   private static void copyRequirement(ConfigurationSection section, Map<String, ZRequirement> target, String primaryKey, String aliasKey, String clickKey) {
      ConfigurationSection requirementSection = section.getConfigurationSection(primaryKey);
      if (requirementSection == null) {
         requirementSection = section.getConfigurationSection(aliasKey);
      }

      if (requirementSection == null) {
         return;
      }

      target.put(clickKey, parseRequirement(requirementSection));
   }
}
