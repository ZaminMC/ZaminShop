package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.common.support.ZaminConfig;
import net.zaminmc.zaminshop.config.ConfigurationKeys;
import net.zaminmc.zaminshop.config.canonical.CanonicalItemSpec;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition;
import net.zaminmc.zaminshop.gui.menu.model.PageVisibility;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition;
import net.zaminmc.zaminshop.gui.menu.model.ZRequirement;
import net.zaminmc.zaminshop.gui.menu.model.ZRequirementRule;
import net.zaminmc.zaminshop.gui.pagination.MenuPageState;
import net.zaminmc.zaminshop.gui.pagination.PaginationLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

public class ZMenuLoader {
   public ZMenuDefinition load(String id, ZaminConfig config) {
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
            items.put(
               itemId,
               new ZMenuItemDefinition(
                  itemId,
                  normalizeItemType(firstNonBlank(section.getString("type"), inferModernType(itemId))),
                  spec,
                  parseSlots(section),
                  section.getInt("priority", defaultPriority(section, itemId)),
                  readPageVisibility(section),
                  section.getBoolean("update", false),
                  ConfigurationKeys.getBoolean(section, "show-when-empty", false),
                  parseRequirement(ConfigurationKeys.getSection(section, "view-requirement")),
                  parseClickActions(section),
                  parseClickRequirements(section),
                  metadata,
                  section
               )
            );
         }
      }

      String title = firstNonBlank(ConfigurationKeys.getString(root, "menu-title"));
      boolean dynamicSize = isDynamicSize(root);
      int size = dynamicSize ? 54 : normalizeSize(root.isSet("rows") ? root.getInt("rows", 6) * 9 : root.getInt("size", 54));
      return new ZMenuDefinition(id, title, size, dynamicSize, ConfigurationKeys.getInt(root, "update-interval", root.getInt("refresh", 0)), ConfigurationKeys.getBoolean(root, "register-command", false), readOpenCommands(root), readStringList(root, "open-actions"), readStringList(root, "close-actions"), parseRequirement(ConfigurationKeys.getSection(root, "open-requirement")), items, PaginationLayout.from(root));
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

      copyActionList(section, actions, "left-click-actions", "left");
      copyActionList(section, actions, "right-click-actions", "right");
      copyActionList(section, actions, "shift-left-click-actions", "shift_left");
      copyActionList(section, actions, "shift-right-click-actions", "shift_right");
      copyActionList(section, actions, "middle-click-actions", "middle");
      copyActionList(section, actions, "click-actions", "click");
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

   public static List<Integer> resolveSlotsForPage(ConfigurationSection section, MenuPageState pageState) {
      if (section == null) {
         return Collections.emptyList();
      }

      ConfigurationSection slotsSection = section.getConfigurationSection("slots");
      if (slotsSection == null) {
         return parseSlots(section);
      }

      List<Integer> singlePage = slotsSection.isList("single-page") ? parseSlotTokens(slotsSection.getList("single-page")) : Collections.<Integer>emptyList();
      List<Integer> firstPage = slotsSection.isList("first-page") ? parseSlotTokens(slotsSection.getList("first-page")) : Collections.<Integer>emptyList();
      List<Integer> middlePage = slotsSection.isList("middle-page") ? parseSlotTokens(slotsSection.getList("middle-page")) : Collections.<Integer>emptyList();
      List<Integer> lastPage = slotsSection.isList("last-page") ? parseSlotTokens(slotsSection.getList("last-page")) : Collections.<Integer>emptyList();
      if (pageState == null || pageState.getMaxPage() <= 0) {
         return firstNonEmpty(singlePage, firstPage, middlePage, lastPage);
      }

      if (pageState.getPage() <= 0) {
         return firstNonEmpty(firstPage, singlePage, middlePage, lastPage);
      }

      if (pageState.getPage() >= pageState.getMaxPage()) {
         return firstNonEmpty(lastPage, middlePage, firstPage, singlePage);
      }

      return firstNonEmpty(middlePage, firstPage, lastPage, singlePage);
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
               String normalizedOption = optionKey.replace('_', '-');
               if (!"success-actions".equalsIgnoreCase(normalizedOption) && !"deny-actions".equalsIgnoreCase(normalizedOption)) {
                  options.put(optionKey, ruleSection.get(optionKey));
               }
            }

            rules.put(key, new ZRequirementRule(key, ruleSection.getString("type"), options, ruleSection.getBoolean("optional", false), readStringList(ruleSection, "success-actions"), readStringList(ruleSection, "deny-actions")));
         }
      }

      return new ZRequirement(rules, ConfigurationKeys.getInt(section, "minimum-requirements", 0), ConfigurationKeys.getBoolean(section, "stop-at-success", false), readStringList(section, "success-actions"), readStringList(section, "deny-actions"));
   }

   public static Map<String, ZRequirement> parseClickRequirements(ConfigurationSection section) {
      Map<String, ZRequirement> requirements = new LinkedHashMap<>();
      if (section == null) {
         return requirements;
      }

      copyRequirement(section, requirements, "click-requirement", "click");
      copyRequirement(section, requirements, "left-click-requirement", "left");
      copyRequirement(section, requirements, "right-click-requirement", "right");
      copyRequirement(section, requirements, "shift-left-click-requirement", "shift_left");
      copyRequirement(section, requirements, "shift-right-click-requirement", "shift_right");
      copyRequirement(section, requirements, "middle-click-requirement", "middle");
      return requirements;
   }

   private static boolean hasRenderableItem(ConfigurationSection section) {
      if (section == null) {
         return false;
      }

      return section.isString("material");
   }

   private static ConfigurationSection normalizeItemSection(ConfigurationSection section) {
      org.bukkit.configuration.file.YamlConfiguration yaml = new org.bukkit.configuration.file.YamlConfiguration();
      ConfigurationSection item = yaml.createSection("item");
      ConfiguredStaticMenu.copyConfiguredSection(section, item);

      if (ConfigurationKeys.isString(section, "display-name") && !item.isString("name")) {
         item.set("name", ConfigurationKeys.getString(section, "display-name"));
      }
      if (section.isList("lore") && !item.isList("lore")) {
         item.set("lore", section.getStringList("lore"));
      }
      if (section.isBoolean("glow") && !item.isSet("glow")) {
         item.set("glow", section.getBoolean("glow"));
      }
      if (ConfigurationKeys.isList(section, "item-flags") && !item.isList("flags")) {
         item.set("flags", ConfigurationKeys.getStringList(section, "item-flags"));
      }
      return item;
   }

   private static void copyActionList(ConfigurationSection section, Map<String, List<String>> target, String key, String clickKey) {
      if (ConfigurationKeys.isList(section, key)) {
         target.put(clickKey, ConfigurationKeys.getStringList(section, key));
      }
   }

   private static List<String> readStringList(ConfigurationSection section, String... keys) {
      for(String key : keys) {
         if (ConfigurationKeys.isList(section, key)) {
            return ConfigurationKeys.getStringList(section, key);
         }

         if (ConfigurationKeys.isString(section, key)) {
            return Collections.singletonList(ConfigurationKeys.getString(section, key));
         }
      }

      return Collections.emptyList();
   }

   private static List<String> readOpenCommands(ConfigurationSection section) {
      List<String> commands = new ArrayList<String>();
      commands.addAll(readStringList(section, "open-command"));
      commands.addAll(readStringList(section, "open-commands"));
      return commands;
   }

   private static boolean isKnownItemKey(String key) {
      String normalized = key.toLowerCase(Locale.ROOT).replace('_', '-');
      return normalized.equals("type") || normalized.equals("material") || normalized.equals("damage") || normalized.equals("quantity") || normalized.equals("amount") || normalized.equals("dynamic-amount") || normalized.equals("value") || normalized.equals("amount-action") || normalized.equals("amount-value") || normalized.equals("input-mode") || normalized.equals("display-name") || normalized.equals("display-page") || normalized.equals("only-show-on-page") || normalized.equals("lore") || normalized.equals("slot") || normalized.equals("slots") || normalized.equals("priority") || normalized.equals("update") || normalized.equals("view-requirement") || normalized.equals("click-requirement") || normalized.equals("left-click-requirement") || normalized.equals("right-click-requirement") || normalized.equals("shift-left-click-requirement") || normalized.equals("shift-right-click-requirement") || normalized.equals("middle-click-requirement") || normalized.equals("glow") || normalized.equals("item-flags") || normalized.equals("show-when-empty") || normalized.equals("show-when-unavailable") || normalized.equals("shift-click-jump") || normalized.equals("default") || normalized.equals("modes") || normalized.equals("current") || normalized.equals("shop") || normalized.equals("category") || normalized.equals("setting-key") || normalized.equals("custom-model-data") || normalized.equals("model") || normalized.equals("model-data-component") || normalized.equals("item-model") || normalized.equals("tooltip-style") || normalized.equals("banner-meta") || normalized.equals("base-color") || normalized.equals("rgb") || normalized.equals("trim-material") || normalized.equals("trim-pattern") || normalized.equals("potion-effects") || normalized.equals("hide-tooltip") || normalized.equals("enchantment-glint-override") || normalized.endsWith("-click-actions");
   }

   private static boolean isMetadataItemKey(String key) {
      String normalized = key == null ? "" : key.toLowerCase(Locale.ROOT).replace('_', '-');
      return normalized.equals("value") || normalized.equals("shop") || normalized.equals("category") || normalized.equals("setting-key") || normalized.equals("shift-click-jump") || normalized.equals("amount-action") || normalized.equals("amount-value") || normalized.equals("input-mode");
   }

   private static String inferModernType(String itemId) {
      return "";
   }

   private static String normalizeItemType(String type) {
      if (type == null || type.trim().isEmpty()) {
         return "CUSTOM";
      }

      String normalized = type.trim().toUpperCase(Locale.ROOT);
      if ("AMOUNT".equals(normalized)) {
         return "AMOUNT_INPUT";
      }
      return normalized;
   }

   private static int defaultPriority(ConfigurationSection section, String itemId) {
      String type = normalizeItemType(firstNonBlank(section == null ? null : section.getString("type"), inferModernType(itemId)));
      if ("SHOP_ITEM".equals(type) || "FAVORITE_ITEM".equals(type) || "RECENT_ITEM".equals(type) || "SEARCH_ITEM".equals(type) || "SHOP_CATEGORY".equals(type) || "SELL_SLOT".equals(type) || "SELL_ITEM".equals(type) || "SELL_SUMMARY".equals(type) || "AMOUNT_CONTROL".equals(type) || "AMOUNT_INPUT".equals(type)) {
         return 0;
      }
      if ("SORT_CYCLE".equals(type) || "CONFIRM".equals(type) || "PLAYER_SETTING".equals(type) || "SEARCH".equals(type) || "PREVIOUS_PAGE".equals(type) || "NEXT_PAGE".equals(type) || "BACK".equals(type)) {
         return 50;
      }
      return 100;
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

   @SafeVarargs
   private static List<Integer> firstNonEmpty(List<Integer>... values) {
      for (List<Integer> value : values) {
         if (value != null && !value.isEmpty()) {
            return value;
         }
      }

      return Collections.emptyList();
   }

   private static PageVisibility readPageVisibility(ConfigurationSection section) {
      if (section == null) {
         return PageVisibility.allPages();
      }

      List<PageVisibility.PageRange> ranges = parsePageRanges(ConfigurationKeys.get(section, "only-show-on-page"));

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

      return Math.max(0, ConfigurationKeys.getInt(section, "display-page", 0));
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

   private static void copyRequirement(ConfigurationSection section, Map<String, ZRequirement> target, String key, String clickKey) {
      ConfigurationSection requirementSection = ConfigurationKeys.getSection(section, key);
      if (requirementSection == null) {
         return;
      }

      target.put(clickKey, parseRequirement(requirementSection));
   }
}
