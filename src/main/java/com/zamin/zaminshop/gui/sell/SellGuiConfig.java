package com.zamin.zaminshop.gui.sell;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.exception.item.ItemLoadException;
import com.zamin.zaminshop.gui.menu.ConfiguredItemRenderer;
import com.zamin.zaminshop.gui.menu.ZMenuLoader;
import com.zamin.zaminshop.gui.menu.model.ZMenuDefinition;
import com.zamin.zaminshop.gui.menu.model.ZMenuItemDefinition;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.ChatUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class SellGuiConfig {
   private final boolean enabled;
   private final String permission;
   private final String title;
   private final int rows;
   private final Set<Integer> sellSlots;
   private final boolean sellOnClose;
   private final boolean returnInvalidItemsOnClose;
   private final boolean allowShiftClick;
   private final boolean allowDragIntoSellSlots;
   private final Map<Integer, CustomItem> customItems;
   private final Map<String, GuiSound> sounds;
   private final Map<String, String> messages;
   private final Map<String, List<String>> messageLines;
   private final ZMenuDefinition definition;

   private SellGuiConfig(boolean enabled, String permission, String title, int rows, Set<Integer> sellSlots, boolean sellOnClose, boolean returnInvalidItemsOnClose, boolean allowShiftClick, boolean allowDragIntoSellSlots, Map<Integer, CustomItem> customItems, Map<String, GuiSound> sounds, Map<String, String> messages, Map<String, List<String>> messageLines, ZMenuDefinition definition) {
      this.enabled = enabled;
      this.permission = permission;
      this.title = title;
      this.rows = rows;
      this.sellSlots = sellSlots;
      this.sellOnClose = sellOnClose;
      this.returnInvalidItemsOnClose = returnInvalidItemsOnClose;
      this.allowShiftClick = allowShiftClick;
      this.allowDragIntoSellSlots = allowDragIntoSellSlots;
      this.customItems = customItems;
      this.sounds = sounds;
      this.messages = messages;
      this.messageLines = messageLines;
      this.definition = definition;
   }

   public static SellGuiConfig load(ZaminShopPlugin main) {
      ConfigurationSection root = main.getConfigSellGui().getConfig();
      ConfigurationSection behavior = main.getConfigGuiSettings().getConfig().getConfigurationSection("sellGui");
      if (behavior == null) {
         behavior = new org.bukkit.configuration.file.YamlConfiguration();
      }

      ZMenuDefinition definition = main.getMenuRegistry() != null && main.getMenuRegistry().get("sell") != null ? main.getMenuRegistry().get("sell") : (new ZMenuLoader()).load("sell", main.getConfigSellGui());
      int size = resolveMenuSize(root, definition);
      int rows = Math.max(1, size / 9);
      Set<Integer> sellSlots = new LinkedHashSet<>();
      Map<String, GuiSound> sounds = loadSounds(behavior.getConfigurationSection("sounds"));
      Map<String, String> messages = loadMessages(behavior.getConfigurationSection("messages"));
      Map<String, List<String>> messageLines = loadMessageLines(behavior.getConfigurationSection("messages"));
      Map<Integer, CustomItem> customItems = new LinkedHashMap<>();
      Map<Integer, Integer> priorities = new LinkedHashMap<>();
      if (definition != null) {
         for(ZMenuItemDefinition item : definition.getItems().values()) {
            String type = item.getType().toUpperCase(Locale.ROOT);
            if ("SELL_SLOT".equals(type) || "SELL_ITEM".equals(type)) {
               sellSlots.addAll(item.getSlots());
               continue;
            }

            if (item.getItemSpec() == null || item.getSlots().isEmpty()) {
               continue;
            }

            try {
               ItemStack itemStack = compileItem(item);
               for(int slot : item.getSlots()) {
                  if (slot < 0 || slot >= size) {
                     continue;
                  }

                  Integer existingPriority = priorities.get(slot);
                  if (existingPriority != null && existingPriority <= item.getPriority()) {
                     continue;
                  }

                  priorities.put(slot, item.getPriority());
                  customItems.put(slot, new CustomItem(item.getId(), type, slot, itemStack.clone(), item.getClickActions(), item));
               }
            } catch (RuntimeException exception) {
               main.warning("Warning: sell GUI item '" + item.getId() + "' was skipped. " + exception.getMessage());
            }
         }
      }

      return new SellGuiConfig(getBoolean(behavior, "enabled", true), getString(behavior, "permission", "zaminshop.sellgui"), definition == null ? root.getString("menu_title", "&8Sell Items") : definition.getTitle(), rows, Collections.unmodifiableSet(sellSlots), getBoolean(behavior, "sell-on-close", true), getBoolean(behavior, "return-invalid-items-on-close", true), getBoolean(behavior, "allow-shift-click", true), getBoolean(behavior, "allow-drag-into-sell-slots", true), Collections.unmodifiableMap(customItems), sounds, messages, messageLines, definition);
   }

   public static ValidationView createValidationView(ConfigurationSection root, ConfigurationSection behavior, ZMenuDefinition definition) {
      ConfigurationSection normalizedBehavior = behavior == null ? new org.bukkit.configuration.file.YamlConfiguration() : behavior;
      int size = resolveMenuSize(root, definition);
      int rows = Math.max(1, size / 9);
      Set<Integer> sellSlots = new LinkedHashSet<>();
      Map<String, Set<Integer>> utilitySlots = new LinkedHashMap<>();
      if (definition != null) {
         for(ZMenuItemDefinition item : definition.getItems().values()) {
            String type = item.getType().toUpperCase(Locale.ROOT);
            if ("SELL_SLOT".equals(type) || "SELL_ITEM".equals(type)) {
               sellSlots.addAll(item.getSlots());
            } else if (!item.getSlots().isEmpty()) {
               utilitySlots.put(item.getId(), new LinkedHashSet<>(item.getSlots()));
            }
         }
      } else if (root != null) {
         sellSlots.addAll(parseSlots(root.getList("sellSlots"), size));
         ConfigurationSection filler = root.getConfigurationSection("filler");
         if (filler != null && filler.isList("slots")) {
            utilitySlots.put("filler", new LinkedHashSet<>(parseSlots(filler.getList("slots"), size)));
         }

         ConfigurationSection customItems = root.getConfigurationSection("customItems");
         if (customItems != null) {
            for(String key : customItems.getKeys(false)) {
               ConfigurationSection item = customItems.getConfigurationSection(key);
               if (item != null) {
                  utilitySlots.put("customItems." + key, new LinkedHashSet<>(parseItemSlots(item, size)));
               }
            }
         }
      }

      return new ValidationView(rows, size, Collections.unmodifiableSet(sellSlots), freezeSlotMap(utilitySlots), Collections.unmodifiableMap(loadValidationMessages(normalizedBehavior.getConfigurationSection("messages"))));
   }

   private static int resolveMenuSize(ConfigurationSection root, ZMenuDefinition definition) {
      int size;
      if (definition != null) {
         size = definition.getSize();
      } else if (root != null && root.isInt("size")) {
         size = root.getInt("size");
      } else if (root != null && root.isInt("rows")) {
         size = root.getInt("rows") * 9;
      } else {
         size = 54;
      }

      if (size % 9 != 0) {
         size = ((size / 9) + 1) * 9;
      }

      return Math.max(9, Math.min(54, size));
   }

   private static Map<String, Set<Integer>> freezeSlotMap(Map<String, Set<Integer>> source) {
      Map<String, Set<Integer>> immutable = new LinkedHashMap<>();
      for(Map.Entry<String, Set<Integer>> entry : source.entrySet()) {
         immutable.put(entry.getKey(), Collections.unmodifiableSet(new LinkedHashSet<>(entry.getValue())));
      }

      return Collections.unmodifiableMap(immutable);
   }

   private static boolean getBoolean(ConfigurationSection section, String key, boolean fallback) {
      String resolvedKey = resolveKey(section, key);
      return resolvedKey == null ? fallback : section.getBoolean(resolvedKey, fallback);
   }

   private static String getString(ConfigurationSection section, String key, String fallback) {
      String resolvedKey = resolveKey(section, key);
      return resolvedKey == null ? fallback : section.getString(resolvedKey, fallback);
   }

   private static String resolveKey(ConfigurationSection section, String key) {
      if (section == null) {
         return null;
      }
      if (section.isSet(key)) {
         return key;
      }
      String underscoreKey = key.replace('-', '_');
      if (section.isSet(underscoreKey)) {
         return underscoreKey;
      }
      String camelKey = toCamelCase(key);
      return section.isSet(camelKey) ? camelKey : null;
   }

   private static String toCamelCase(String key) {
      StringBuilder builder = new StringBuilder();
      boolean upperNext = false;
      for(char character : key.toCharArray()) {
         if (character == '-' || character == '_') {
            upperNext = true;
            continue;
         }
         builder.append(upperNext ? Character.toUpperCase(character) : character);
         upperNext = false;
      }
      return builder.toString();
   }

   public static Set<Integer> parseSlots(List<?> rawSlots, int inventorySize) {
      if (rawSlots == null || rawSlots.isEmpty()) {
         return Collections.emptySet();
      }

      Set<Integer> slots = new LinkedHashSet<>();
      for(Object value : rawSlots) {
         if (value instanceof Number) {
            addSlot(slots, ((Number)value).intValue(), inventorySize);
            continue;
         }

         String raw = String.valueOf(value).trim();
         int separator = raw.indexOf('-');
         if (separator > 0) {
            try {
               int start = Integer.parseInt(raw.substring(0, separator).trim());
               int end = Integer.parseInt(raw.substring(separator + 1).trim());
               int step = start <= end ? 1 : -1;
               for(int slot = start; slot != end + step; slot += step) {
                  addSlot(slots, slot, inventorySize);
               }
            } catch (NumberFormatException ignored) {
            }
         } else {
            try {
               addSlot(slots, Integer.parseInt(raw), inventorySize);
            } catch (NumberFormatException ignored) {
            }
         }
      }

      return Collections.unmodifiableSet(slots);
   }

   static Set<Integer> parseItemSlots(ConfigurationSection section, int inventorySize) {
      Set<Integer> slots = new LinkedHashSet<>();
      if (section == null) {
         return Collections.emptySet();
      }

      if (section.isInt("slot")) {
         addSlot(slots, section.getInt("slot"), inventorySize);
      } else if (section.isString("slot")) {
         slots.addAll(parseSlots(Collections.singletonList(section.getString("slot")), inventorySize));
      } else if (section.isList("slot")) {
         slots.addAll(parseSlots(section.getList("slot"), inventorySize));
      }

      if (section.isList("slots")) {
         slots.addAll(parseSlots(section.getList("slots"), inventorySize));
      } else if (section.isString("slots")) {
         slots.addAll(parseSlots(Collections.singletonList(section.getString("slots")), inventorySize));
      }

      return Collections.unmodifiableSet(slots);
   }

   private static void addSlot(Set<Integer> slots, int slot, int inventorySize) {
      if (slot >= 0 && slot < inventorySize) {
         slots.add(slot);
      }
   }

   private static ItemStack compileItem(ConfigurationSection section, String path) {
      try {
         return ItemUtils.loadItemStackFromSection(section, path);
      } catch (RuntimeException exception) {
         throw new ItemLoadException(exception.getMessage());
      }
   }

   private static ItemStack compileItem(ZMenuItemDefinition definition) {
      try {
         return ConfiguredItemRenderer.render(null, definition.getSourceSection(), definition.getItemSpec(), Collections.emptyMap());
      } catch (RuntimeException exception) {
         throw new ItemLoadException(exception.getMessage());
      }
   }

   private static Map<String, List<String>> loadClickActions(ConfigurationSection section) {
      return ZMenuLoader.parseClickActions(section);
   }

   private static Map<String, GuiSound> loadSounds(ConfigurationSection section) {
      Map<String, GuiSound> sounds = new LinkedHashMap<>();
      if (section == null) {
         return sounds;
      }

      for(String key : section.getKeys(false)) {
         ConfigurationSection sound = section.getConfigurationSection(key);
         if (sound != null) {
            sounds.put(key.toLowerCase(Locale.ROOT), new GuiSound(sound.getBoolean("enabled", true), sound.getString("sound", ""), (float)sound.getDouble("volume", 1.0D), (float)sound.getDouble("pitch", 1.0D)));
         }
      }

      return sounds;
   }

   private static Map<String, String> loadMessages(ConfigurationSection section) {
      Map<String, String> messages = new LinkedHashMap<>();
      if (section == null) {
         return messages;
      }

      for(String key : section.getKeys(false)) {
         if (section.isString(key)) {
            messages.put(key, ChatUtils.fixColors(section.getString(key, "")));
         } else if (section.isList(key)) {
            List<String> lines = section.getStringList(key);
            messages.put(key, lines.isEmpty() ? "" : ChatUtils.fixColors(lines.get(0)));
         }
      }

      return messages;
   }

   private static Map<String, String> loadValidationMessages(ConfigurationSection section) {
      Map<String, String> messages = new LinkedHashMap<>();
      if (section == null) {
         return messages;
      }

      for(String key : section.getKeys(false)) {
         if (section.isString(key)) {
            messages.put(key, section.getString(key, ""));
         } else if (section.isList(key)) {
            List<String> lines = section.getStringList(key);
            messages.put(key, lines.isEmpty() ? "" : String.valueOf(lines.get(0)));
         }
      }

      return messages;
   }

   private static Map<String, List<String>> loadMessageLines(ConfigurationSection section) {
      Map<String, List<String>> messageLines = new LinkedHashMap<>();
      if (section == null) {
         return messageLines;
      }

      for(String key : section.getKeys(false)) {
         if (section.isList(key)) {
            messageLines.put(key, ChatUtils.fixColors(section.getStringList(key)));
         } else if (section.isString(key)) {
            messageLines.put(key, Collections.singletonList(ChatUtils.fixColors(section.getString(key, ""))));
         }
      }

      return messageLines;
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public String getPermission() {
      return this.permission;
   }

   public String getTitle() {
      return this.title;
   }

   public int getRows() {
      return this.rows;
   }

   public int getSize() {
      return this.rows * 9;
   }

   public Set<Integer> getSellSlots() {
      return this.sellSlots;
   }

   public boolean isSellOnClose() {
      return this.sellOnClose;
   }

   public boolean isReturnInvalidItemsOnClose() {
      return this.returnInvalidItemsOnClose;
   }

   public boolean isAllowShiftClick() {
      return this.allowShiftClick;
   }

   public boolean isAllowDragIntoSellSlots() {
      return this.allowDragIntoSellSlots;
   }

   public CustomItem getCustomItem(int slot) {
      return this.customItems.get(slot);
   }

   public Map<Integer, CustomItem> getCustomItems() {
      return this.customItems;
   }

   public GuiSound getSound(String key) {
      return this.sounds.get(key.toLowerCase(Locale.ROOT));
   }

   public String getMessage(String key, String fallback) {
      String value = this.messages.get(key);
      return value == null || value.isEmpty() ? fallback : value;
   }

   public List<String> getMessageLines(String key, List<String> fallback) {
      List<String> lines = this.messageLines.get(key);
      return lines == null || lines.isEmpty() ? fallback : new ArrayList<>(lines);
   }

   public ZMenuDefinition getDefinition() {
      return this.definition;
   }

   public static final class ValidationView {
      private final int rows;
      private final int size;
      private final Set<Integer> sellSlots;
      private final Map<String, Set<Integer>> utilitySlots;
      private final Map<String, String> messages;

      private ValidationView(int rows, int size, Set<Integer> sellSlots, Map<String, Set<Integer>> utilitySlots, Map<String, String> messages) {
         this.rows = rows;
         this.size = size;
         this.sellSlots = sellSlots;
         this.utilitySlots = utilitySlots;
         this.messages = messages;
      }

      public int getRows() {
         return this.rows;
      }

      public int getSize() {
         return this.size;
      }

      public Set<Integer> getSellSlots() {
         return this.sellSlots;
      }

      public Map<String, Set<Integer>> getUtilitySlots() {
         return this.utilitySlots;
      }

      public boolean hasMessage(String key) {
         String value = this.messages.get(key);
         return value != null && !value.trim().isEmpty();
      }
   }

   public static final class CustomItem {
      private final String id;
      private final String type;
      private final int slot;
      private final ItemStack item;
      private final Map<String, List<String>> clickActions;
      private final ZMenuItemDefinition definition;

      private CustomItem(String id, String type, int slot, ItemStack item, Map<String, List<String>> clickActions, ZMenuItemDefinition definition) {
         this.id = id;
         this.type = type == null ? "CUSTOM" : type.toUpperCase(Locale.ROOT);
         this.slot = slot;
         this.item = item;
         this.clickActions = clickActions;
         this.definition = definition;
      }

      public String getId() {
         return this.id;
      }

      public String getType() {
         return this.type;
      }

      public int getSlot() {
         return this.slot;
      }

      public ItemStack getItem() {
         return this.item;
      }

      public ZMenuItemDefinition getDefinition() {
         return this.definition;
      }

      public List<String> getClickActions(String click) {
         List<String> actions = this.clickActions.get(click.toLowerCase(Locale.ROOT));
         if (actions == null || actions.isEmpty()) {
            actions = this.clickActions.get("click");
         }

         return actions == null ? Collections.emptyList() : new ArrayList<>(actions);
      }
   }

   public static final class GuiSound {
      private final boolean enabled;
      private final String sound;
      private final float volume;
      private final float pitch;

      private GuiSound(boolean enabled, String sound, float volume, float pitch) {
         this.enabled = enabled;
         this.sound = sound;
         this.volume = volume;
         this.pitch = pitch;
      }

      public boolean isEnabled() {
         return this.enabled;
      }

      public String getSound() {
         return this.sound;
      }

      public float getVolume() {
         return this.volume;
      }

      public float getPitch() {
         return this.pitch;
      }
   }
}
