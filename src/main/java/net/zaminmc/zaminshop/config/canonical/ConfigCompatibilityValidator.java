package net.zaminmc.zaminshop.config.canonical;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.common.support.ZaminConfig;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import net.zaminmc.zaminshop.platform.item.MaterialDirectiveParser;
import net.zaminmc.zaminshop.platform.item.MaterialNameResolver;
import net.zaminmc.zaminshop.platform.sound.SoundResolver;
import net.zaminmc.zaminshop.service.sound.SoundManager;
import net.zaminmc.zaminshop.platform.item.VersionedItemFeatureSupport;
import net.zaminmc.zaminshop.gui.sell.SellGuiConfig;
import net.zaminmc.zaminshop.libs.deluxemenus.action.ActionType;
import net.zaminmc.zaminshop.service.economy.EconomyType;
import net.zaminmc.zaminshop.service.economy.ItemCurrencyDefinition;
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
      this.validateSellGui(report);
      this.validateItemCurrency(report);
      return report;
   }

   private void validateItemCurrency(ConfigCompatibilityReport report) {
      ZaminConfig currencyConfig = this.main.getConfigCurrency();
      ConfigurationSection root = currencyConfig == null ? this.main.getConfigMain().getConfig() : currencyConfig.getConfig();
      ConfigurationSection itemProvider = root.getConfigurationSection("providers.item");
      boolean enabled = itemProvider != null
         && itemProvider.getBoolean("enabled", false)
         && EconomyType.parse(itemProvider.getString("type")) == EconomyType.ITEM;
      if (!enabled) {
         return;
      }

      try {
         ItemCurrencyDefinition.validateConfiguration(root);
      } catch (IllegalArgumentException exception) {
         report.error("currency.yml.providers.item", exception.getMessage());
      }
   }

   private void validateSellGui(ConfigCompatibilityReport report) {
      ZaminConfig config = this.main.getConfigSellGui();
      if (config == null) {
         return;
      }

      ConfigurationSection root = config.getConfig();
      if (usesConfiguredSellSlots(root)) {
         return;
      }
      int rows = root.getInt("rows", 6);
      String path = config.getName() == null ? "menus/sell_menu.yml" : config.getName();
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

   private void scanConfig(ZaminConfig config, ConfigCompatibilityReport report) {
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
      String material = section.getString(key);
      if (material != null && material.indexOf('%') >= 0) {
         return;
      }

      if (MaterialDirectiveParser.isStructuredMaterial(material)) {
         String validationMessage = MaterialDirectiveParser.validationMessage(material);
         if (validationMessage != null) {
            report.error(path, validationMessage);
         }
         return;
      }

      try {
         MaterialNameResolver.resolve(material, section.getString("damage", "0"));
      } catch (RuntimeException exception) {
         report.error(path, exception.getMessage());
      }
   }

   private void validateSound(String path, String value, ConfigCompatibilityReport report) {
      if (SoundManager.isDisabledSound(value)) {
         return;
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

      if (this.isSellGuiActionPath(path)) {
         this.validateSellGuiAction(path, raw, report);
         return;
      }

      if (ActionType.getByStart(raw) == null) {
         String token = raw;
         int end = raw.indexOf(']');
         if (end > 1) {
            token = raw.substring(1, end).toLowerCase(Locale.ROOT);
            report.warn(path, "unknown GUI action '" + token + "'");
            return;
         }

         report.warn(path, "invalid GUI action syntax '" + raw + "'");
      }
   }

   private boolean isSellGuiActionPath(String path) {
      return path != null && path.startsWith("sell-gui.yml");
   }

   private static final Set<String> SELL_GUI_ACTIONS = new HashSet<>(Arrays.asList(
      "close", "open", "message", "broadcast", "console", "player", "chat", "sound", "rawsound"));

   private void validateSellGuiAction(String path, String raw, ConfigCompatibilityReport report) {
      int end = raw.indexOf(']');
      if (end <= 1) {
         report.warn(path, "invalid sell GUI action syntax '" + raw + "'");
         return;
      }

      String token = raw.substring(1, end).toLowerCase(Locale.ROOT);
      if (!SELL_GUI_ACTIONS.contains(token)) {
         report.warn(path, "unknown sell GUI action '" + token + "'");
      }
   }

   private boolean isActionKey(String key) {
      String normalized = key.toLowerCase(Locale.ROOT).replace('_', '-');
      return normalized.equals("actions") || normalized.equals("click-actions") || normalized.equals("click-commands")
         || normalized.equals("open-actions") || normalized.equals("open-commands") || normalized.equals("close-actions") || normalized.equals("close-commands")
         || normalized.equals("deny-actions") || normalized.endsWith("-click-actions") || normalized.endsWith("-click-commands")
         || normalized.endsWith("-requirement") || normalized.endsWith("-requirements");
   }

   private void validateSlots(String name, ConfigurationSection root, ConfigCompatibilityReport report) {
      int size = this.detectMenuSize(root);
      Map<Integer, List<SlotEntry>> usedSlots = new HashMap<>();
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

         List<SlotEntry> previousEntries = usedSlots.computeIfAbsent(entry.slot, ignored -> new ArrayList<>());
         for(SlotEntry previousEntry : previousEntries) {
            if (!this.isAllowedOverlap(entry, previousEntry)) {
               report.warn(entry.path, "slot " + entry.slot + " conflicts with " + previousEntry.path);
               break;
            }
         }
         previousEntries.add(entry);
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
      int priority = section.getInt("priority", Integer.MAX_VALUE);
      if (section.isInt("slot")) {
         slots.add(new SlotEntry(path + ".slot", section.getInt("slot"), priority));
      }

      if (section.isList("slots")) {
         for(Object value : section.getList("slots")) {
            for(Integer slot : this.parseSlotValue(value)) {
               slots.add(new SlotEntry(path + ".slots", slot, priority));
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

   private boolean isAllowedOverlap(SlotEntry first, SlotEntry second) {
      if (first.priority != second.priority) {
         return true;
      }

      return first.path.contains(".empty.") || second.path.contains(".empty.")
         || isAmountSelectorStateOverlap(first.path, second.path);
   }

   private static boolean usesConfiguredSellSlots(ConfigurationSection root) {
      ConfigurationSection items = root.getConfigurationSection("items");
      if (items == null) {
         return false;
      }
      for(String itemId : items.getKeys(false)) {
         ConfigurationSection item = items.getConfigurationSection(itemId);
         if (item != null && "SELL_SLOT".equalsIgnoreCase(item.getString("type"))) {
            return true;
         }
      }
      return false;
   }

   private static boolean isAmountSelectorStateOverlap(String firstPath, String secondPath) {
      if (!firstPath.contains("amount-selector.yml") || !secondPath.contains("amount-selector.yml")) {
         return false;
      }
      if (firstPath.contains(".items.fill-empty-") || secondPath.contains(".items.fill-empty-")) {
         return true;
      }
      return isPair(firstPath, secondPath, ".items.control-set-16.", ".items.control-set-64.")
         || isPair(firstPath, secondPath, ".items.open-bulk-buy-action.", ".items.open-bulk-sell-action.")
         || isPair(firstPath, secondPath, ".items.confirm-buy-action.", ".items.confirm-sell-action.");
   }

   private static boolean isPair(String firstPath, String secondPath, String firstItem, String secondItem) {
      return firstPath.contains(firstItem) && secondPath.contains(secondItem)
         || firstPath.contains(secondItem) && secondPath.contains(firstItem);
   }

   private String stripLegacyColors(String value) {
      return value == null ? "" : value.replaceAll("(?i)&[0-9A-FK-ORX]", "");
   }

   private static final class SlotEntry {
      private final String path;
      private final int slot;
      private final int priority;

      private SlotEntry(String path, int slot, int priority) {
         this.path = path;
         this.slot = slot;
         this.priority = priority;
      }
   }
}
