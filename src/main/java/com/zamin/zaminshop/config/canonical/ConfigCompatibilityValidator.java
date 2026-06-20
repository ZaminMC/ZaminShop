package com.zamin.zaminshop.config.canonical;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.common.support.BConfig;
import com.zamin.zaminshop.platform.capability.ServerCapabilities;
import com.zamin.zaminshop.platform.item.MaterialNameResolver;
import com.zamin.zaminshop.platform.sound.SoundResolver;
import com.zamin.zaminshop.platform.item.VersionedItemFeatureSupport;
import com.zamin.zaminshop.gui.sell.SellGuiConfig;
import com.zamin.zaminshop.service.sound.SoundAction;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

public class ConfigCompatibilityValidator {
   private final ZaminShopPlugin main;
   private final ServerCapabilities capabilities;
   private final VersionedItemFeatureSupport itemFeatureSupport;

   public ConfigCompatibilityValidator(ZaminShopPlugin main, ServerCapabilities capabilities) {
      this.main = main;
      this.capabilities = capabilities;
      this.itemFeatureSupport = new VersionedItemFeatureSupport(capabilities);
   }

   public ConfigCompatibilityReport validate() {
      ConfigCompatibilityReport report = new ConfigCompatibilityReport(this.main.getConfigMain().getConfig().getInt("config-version", 1));
      this.scanConfig(this.main.getConfigMain(), report);
      this.scanConfig(this.main.getConfigGuiSettings(), report);
      this.scanConfig(this.main.getConfigAmountSelector(), report);
      this.scanConfig(this.main.getConfigBulkBuy(), report);
      this.scanConfig(this.main.getConfigBulkSell(), report);
      this.scanConfig(this.main.getConfigRecentMenu(), report);
      this.scanConfig(this.main.getConfigFavoritesMenu(), report);
      this.scanConfig(this.main.getConfigSearchMenu(), report);
      this.scanConfig(this.main.getConfigSellGui(), report);
      this.scanConfig(this.main.getConfigConfirmPurchaseMenu(), report);
      this.scanConfig(this.main.getConfigPlayerSettingsMenu(), report);
      this.scanConfig(this.main.getConfigAdminSettingsMenu(), report);
      this.validateSellGui(report);
      return report;
   }

   private void validateSellGui(ConfigCompatibilityReport report) {
      BConfig config = this.main.getConfigSellGui();
      if (config == null) {
         return;
      }

      ConfigurationSection root = config.getConfig();
      int rows = root.getInt("rows", 6);
      String path = config.getName() == null ? "guis/sell.yml" : config.getName();
      if (rows < 1 || rows > 6) {
         report.warn(path + ".rows", "rows must be between 1 and 6");
      }

      int size = Math.max(1, Math.min(6, rows)) * 9;
      Set<Integer> sellSlots = SellGuiConfig.parseSlots(root.getList("sellSlots"), size);
      if (sellSlots.isEmpty()) {
         report.warn(path + ".sellSlots", "sell GUI has no valid sell slots");
      }

      Set<Integer> utilitySlots = new HashSet<>();
      ConfigurationSection filler = root.getConfigurationSection("filler");
      if (filler != null && filler.isList("slots")) {
         utilitySlots.addAll(SellGuiConfig.parseSlots(filler.getList("slots"), size));
      }

      ConfigurationSection customItems = root.getConfigurationSection("customItems");
      if (customItems != null) {
         for(String key : customItems.getKeys(false)) {
            ConfigurationSection item = customItems.getConfigurationSection(key);
            if (item == null) {
               continue;
            }

            int slot = item.getInt("slot", -1);
            if (slot < 0 || slot >= size) {
               report.warn(path + ".customItems." + key + ".slot", "custom item slot is outside menu size " + size);
            } else if (!utilitySlots.add(slot)) {
               report.warn(path + ".customItems." + key + ".slot", "custom item slot overlaps another utility slot");
            }
         }
      }

      for(Integer slot : sellSlots) {
         if (utilitySlots.contains(slot)) {
            report.warn(path + ".sellSlots", "sell slot " + slot + " overlaps filler/custom item slots");
         }
      }

      ConfigurationSection messages = root.getConfigurationSection("messages");
      for(String key : Arrays.asList("invalidItem", "sold", "noItemsSold", "inventoryFullReturned")) {
         if (messages == null || !messages.isString(key)) {
            report.warn(path + ".messages." + key, "required sell GUI message is missing");
         }
      }
   }

   private void scanConfig(BConfig config, ConfigCompatibilityReport report) {
      if (config != null) {
         String name = config.getName() == null ? "config.yml" : config.getName();
         this.scanSection(name, config.getConfig(), report);
         this.validateSlots(name, config.getConfig(), report);
      }
   }

   private void scanSection(String path, ConfigurationSection section, ConfigCompatibilityReport report) {
      this.validateTitle(path, section, report);
      for(CompatibilityWarning warning : this.itemFeatureSupport.inspect(section, path)) {
         report.warn(warning.getPath(), warning.getMessage());
      }

      for(String key : section.getKeys(false)) {
         String childPath = path + "." + key;
         if (section.isConfigurationSection(key)) {
            this.scanSection(childPath, section.getConfigurationSection(key), report);
         } else if (key.equalsIgnoreCase("material")) {
            this.validateMaterial(childPath, section, key, report);
         } else if (key.equalsIgnoreCase("sound") || this.isSoundAction(key)) {
            this.validateSound(childPath, section.getString(key), report);
         } else if ((key.equalsIgnoreCase("model") || key.equalsIgnoreCase("custom-model-data")) && !this.capabilities.supportsCustomModelData()) {
            report.warn(childPath, "custom model data will be ignored on this server version");
         } else if (this.isActionKey(key)) {
            this.validateActions(childPath, section, key, report);
         }
      }
   }

   private void validateMaterial(String path, ConfigurationSection section, String key, ConfigCompatibilityReport report) {
      try {
         MaterialNameResolver.resolve(section.getString(key), section.getString("damage", "0"));
      } catch (RuntimeException exception) {
         report.error(path, exception.getMessage());
      }
   }

   private void validateSound(String path, String value, ConfigCompatibilityReport report) {
      if (value == null || value.trim().isEmpty()) {
         return;
      }

      String normalized = value.trim().toUpperCase(Locale.ROOT).replace('-', '_');
      try {
         SoundAction.valueOf(normalized);
         return;
      } catch (IllegalArgumentException ignored) {
      }

      if ((new SoundResolver(this.capabilities)).resolve(new CanonicalSoundSpec(value)) == null) {
         report.warn(path, "sound '" + value + "' is unsupported on this server version");
      }
   }

   private boolean isSoundAction(String key) {
      List<String> actions = Arrays.asList("MAIN_MENU_OPEN", "SHOP_OPEN", "SHOP_SWITCH_PAGE", "SHOP_SELECT_ITEM", "SELL_ITEM", "SELL_ALL_ITEM", "BUY_ITEM", "FULL_INVENTORY", "INSUFFICIENT_FUNDS", "CANCEL");
      return actions.contains(key.toUpperCase(java.util.Locale.ROOT));
   }

   private void validateTitle(String path, ConfigurationSection section, ConfigCompatibilityReport report) {
      String title = null;
      if (section.isString("title")) {
         title = section.getString("title");
      } else if (section.isString("shopMenuName")) {
         title = section.getString("shopMenuName");
      }

      if (title != null && !this.capabilities.supportsLongInventoryTitles() && this.stripLegacyColors(title).length() > 32) {
         report.warn(path, "inventory title is longer than 32 visible characters and will be truncated on this server version");
      }
   }

   private void validateActions(String path, ConfigurationSection section, String key, ConfigCompatibilityReport report) {
      Object value = section.get(key);
      if (value instanceof ConfigurationSection) {
         ConfigurationSection actionSection = (ConfigurationSection)value;
         for(String childKey : actionSection.getKeys(false)) {
            this.validateActionValue(path + "." + childKey, actionSection.get(childKey), report);
         }
      } else {
         this.validateActionValue(path, value, report);
      }
   }

   private void validateActionValue(String path, Object value, ConfigCompatibilityReport report) {
      if (value instanceof List) {
         for(Object entry : (List<?>)value) {
            this.validateSingleAction(path, entry, report);
         }
      } else {
         this.validateSingleAction(path, value, report);
      }
   }

   private void validateSingleAction(String path, Object value, ConfigCompatibilityReport report) {
      if (value == null) {
         return;
      }

      String raw = String.valueOf(value).trim();
      if (raw.isEmpty() || !raw.startsWith("[")) {
         return;
      }

      int end = raw.indexOf(']');
      if (end <= 1) {
         report.warn(path, "invalid GUI action syntax '" + raw + "'");
         return;
      }

      String action = raw.substring(1, end).toLowerCase(Locale.ROOT);
      Set<String> allowed = new HashSet<>(Arrays.asList("message", "broadcast", "console", "player", "chat", "sound", "rawsound", "close", "open", "back", "refresh", "next_page", "previous_page", "toggle_favorite", "clear_favorites", "clear_recent", "toggle_compact_mode", "sort_next", "sort_previous", "sort_reset", "buy", "sell", "sell_all", "shop", "category"));
      if (!allowed.contains(action)) {
         report.warn(path, "unknown GUI action '" + action + "'");
      }
   }

   private boolean isActionKey(String key) {
      String normalized = key.toLowerCase(Locale.ROOT);
      return normalized.equals("actions") || normalized.equals("click_actions") || normalized.equals("open_actions") || normalized.equals("open_commands") || normalized.equals("close_actions") || normalized.equals("deny_actions") || normalized.equals("deny_commands") || normalized.endsWith("_click_actions") || normalized.endsWith("_click_commands") || normalized.endsWith("_requirement");
   }

   private void validateSlots(String name, ConfigurationSection root, ConfigCompatibilityReport report) {
      int size = this.detectMenuSize(root);
      Map<Integer, String> usedSlots = new HashMap<>();
      List<SlotEntry> slots = new ArrayList<>();
      this.collectSlots(name, root, slots);

      for(SlotEntry entry : slots) {
         if (entry.slot < -1) {
            report.warn(entry.path, "slot " + entry.slot + " is invalid");
            continue;
         }

         if (entry.slot == -1) {
            continue;
         }

         if (size > 0 && entry.slot >= size) {
            report.warn(entry.path, "slot " + entry.slot + " is outside menu size " + size);
         }

         String previousPath = usedSlots.putIfAbsent(entry.slot, entry.path);
         if (previousPath != null && !this.isAllowedDynamicOverlap(entry.path, previousPath)) {
            report.warn(entry.path, "slot " + entry.slot + " conflicts with " + previousPath);
         }
      }
   }

   private int detectMenuSize(ConfigurationSection root) {
      if (root.isInt("size")) {
         return root.getInt("size");
      }

      if (root.isInt("rows")) {
         return root.getInt("rows") * 9;
      }

      ConfigurationSection amountGui = root.getConfigurationSection("amountSelectionGUI");
      if (amountGui != null && amountGui.isInt("rows")) {
         return amountGui.getInt("rows") * 9;
      }

      ConfigurationSection bulkBuy = root.getConfigurationSection("amountSelectionGUIBulkBuy");
      if (bulkBuy != null && bulkBuy.isInt("rows")) {
         return bulkBuy.getInt("rows") * 9;
      }

      ConfigurationSection bulkSell = root.getConfigurationSection("amountSelectionGUIBulkSell");
      if (bulkSell != null && bulkSell.isInt("rows")) {
         return bulkSell.getInt("rows") * 9;
      }

      return -1;
   }

   private void collectSlots(String path, ConfigurationSection section, List<SlotEntry> slots) {
      if (section.isInt("slot")) {
         slots.add(new SlotEntry(path + ".slot", section.getInt("slot")));
      }

      if (section.isList("slots")) {
         for(Object value : section.getList("slots")) {
            for(Integer slot : this.parseSlotValue(value)) {
               slots.add(new SlotEntry(path + ".slots", slot));
            }
         }
      }

      for(String key : section.getKeys(false)) {
         if (section.isConfigurationSection(key)) {
            this.collectSlots(path + "." + key, section.getConfigurationSection(key), slots);
         }
      }
   }

   private List<Integer> parseSlotValue(Object value) {
      List<Integer> output = new ArrayList<>();
      if (value instanceof Number) {
         output.add(((Number)value).intValue());
         return output;
      }

      String raw = String.valueOf(value).trim();
      int separator = raw.indexOf('-');
      if (separator > 0) {
         try {
            int start = Integer.parseInt(raw.substring(0, separator).trim());
            int end = Integer.parseInt(raw.substring(separator + 1).trim());
            int step = start <= end ? 1 : -1;
            for(int slot = start; slot != end + step; slot += step) {
               output.add(slot);
            }
         } catch (NumberFormatException ignored) {
         }
      } else {
         try {
            output.add(Integer.parseInt(raw));
         } catch (NumberFormatException ignored) {
         }
      }

      return output;
   }

   private boolean isAllowedDynamicOverlap(String firstPath, String secondPath) {
      return firstPath.contains(".empty.") || secondPath.contains(".empty.");
   }

   private String stripLegacyColors(String value) {
      return value == null ? "" : value.replaceAll("(?i)&[0-9A-FK-ORX]", "");
   }

   private static final class SlotEntry {
      private final String path;
      private final int slot;

      private SlotEntry(String path, int slot) {
         this.path = path;
         this.slot = slot;
      }
   }
}
