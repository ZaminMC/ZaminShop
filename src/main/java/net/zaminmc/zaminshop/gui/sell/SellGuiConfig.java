package net.zaminmc.zaminshop.gui.sell;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.exception.item.ItemLoadException;
import net.zaminmc.zaminshop.util.ItemUtils;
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

   private SellGuiConfig(boolean enabled, String permission, String title, int rows, Set<Integer> sellSlots, boolean sellOnClose, boolean returnInvalidItemsOnClose, boolean allowShiftClick, boolean allowDragIntoSellSlots, Map<Integer, CustomItem> customItems, Map<String, GuiSound> sounds) {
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
   }

   /**
    * Loads the sell GUI layout from {@code sell-gui.yml}. The sell GUI stays a
    * ZaminShop-built inventory (players place items into it), so its layout is
    * a ZaminShop-native config instead of an engine menu file.
    */
   public static SellGuiConfig load(ZaminShopPlugin main) {
      ConfigurationSection root = main.getConfigSellGui() == null ? null : main.getConfigSellGui().getConfig();
      ConfigurationSection behavior = main.getConfigGuiSettings() == null || main.getConfigGuiSettings().getConfig() == null
         ? null
         : main.getConfigGuiSettings().getConfig().getConfigurationSection("sell-gui");
      if (behavior == null && main.getConfigGuiSettings() != null && main.getConfigGuiSettings().getConfig() != null) {
         behavior = main.getConfigGuiSettings().getConfig().getConfigurationSection("sellGui");
      }
      if (behavior == null) {
         behavior = new org.bukkit.configuration.file.YamlConfiguration();
      }

      int size = root == null ? 54 : Math.max(9, Math.min(54, root.getInt("size", root.getInt("rows", 54) * 9)));
      if (size % 9 != 0) {
         size = ((size / 9) + 1) * 9;
      }

      int rows = Math.max(1, size / 9);
      Set<Integer> sellSlots = new LinkedHashSet<>();
      Map<String, GuiSound> sounds = loadSounds(behavior.getConfigurationSection("sounds"));
      Map<Integer, CustomItem> customItems = new LinkedHashMap<>();
      if (root != null) {
         ConfigurationSection items = root.getConfigurationSection("items");
         if (items != null) {
            for(String itemId : items.getKeys(false)) {
               ConfigurationSection item = items.getConfigurationSection(itemId);
               if (item == null) {
                  continue;
               }

               String type = item.getString("type", "CUSTOM").trim().toUpperCase(Locale.ROOT);
               Set<Integer> slots = parseItemSlots(item, size);
               if ("SELL_SLOT".equals(type) || "SELL_ITEM".equals(type)) {
                  sellSlots.addAll(slots);
                  continue;
               }

               if (slots.isEmpty() || item.getString("material") == null) {
                  continue;
               }

               try {
                  ItemStack itemStack = compileItem(item, "");
                  Map<String, List<String>> clickActions = loadClickActions(item);
                  for (int slot : slots) {
                     customItems.put(slot, new CustomItem(itemId, type, slot, itemStack.clone(), clickActions));
                  }
               } catch (RuntimeException exception) {
                  main.warning("Warning: sell GUI item '" + itemId + "' was skipped. " + exception.getMessage());
               }
            }
         }
      }

      String title = root == null ? "&8Sell Items" : root.getString("menu_title", root.getString("title", "&8Sell Items"));
      return new SellGuiConfig(getBoolean(behavior, "enabled", true), getString(behavior, "permission", "zaminshop.player.sell-gui"), title, rows, Collections.unmodifiableSet(sellSlots), getBoolean(behavior, "sell-on-close", true), getBoolean(behavior, "return-invalid-items-on-close", true), getBoolean(behavior, "allow-shift-click", true), getBoolean(behavior, "allow-drag-into-sell-slots", true), Collections.unmodifiableMap(customItems), sounds);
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

   /**
    * Reads the per-click-type action lists of a sell GUI item. Accepts both
    * hyphen and underscore key spellings ({@code left-click-actions} /
    * {@code left_click_actions}); plain {@code click-actions} applies to every
    * click type.
    */
   private static Map<String, List<String>> loadClickActions(ConfigurationSection section) {
      Map<String, List<String>> actions = new LinkedHashMap<>();
      if (section == null) {
         return actions;
      }

      putClickActions(actions, section, "click");
      putClickActions(actions, section, "left");
      putClickActions(actions, section, "right");
      putClickActions(actions, section, "shift-left");
      putClickActions(actions, section, "shift-right");
      putClickActions(actions, section, "middle");
      return actions;
   }

   private static void putClickActions(Map<String, List<String>> actions, ConfigurationSection section, String click) {
      List<String> values = null;
      if (section.isList(click + "-actions")) {
         values = section.getStringList(click + "-actions");
      } else if (section.isList(click.replace('-', '_') + "_actions")) {
         values = section.getStringList(click.replace('-', '_') + "_actions");
      } else if (section.isString(click + "-actions")) {
         values = Collections.singletonList(section.getString(click + "-actions"));
      }

      if (values != null && !values.isEmpty()) {
         actions.put(click, values);
      }
   }

   private static Map<String, GuiSound> loadSounds(ConfigurationSection section) {
      Map<String, GuiSound> sounds = new LinkedHashMap<>();
      if (section == null) {
         return sounds;
      }

      for(String key : section.getKeys(false)) {
         ConfigurationSection sound = section.getConfigurationSection(key);
         if (sound != null) {
            sounds.put(canonicalKey(key), new GuiSound(sound.getBoolean("enabled", true), sound.getString("sound", ""), (float)sound.getDouble("volume", 1.0D), (float)sound.getDouble("pitch", 1.0D)));
         }
      }

      return sounds;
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
      return this.sounds.get(canonicalKey(key));
   }

   public String getMessage(String key, String fallback) {
      return fallback;
   }

   public List<String> getMessageLines(String key, List<String> fallback) {
      return fallback == null ? Collections.<String>emptyList() : new ArrayList<>(fallback);
   }

   private static String canonicalKey(String key) {
      if (key == null) {
         return "";
      }

      String normalized = key.replace('_', '-');
      normalized = normalized.replaceAll("([a-z0-9])([A-Z])", "$1-$2");
      return normalized.toLowerCase(Locale.ROOT);
   }

   public static final class CustomItem {
      private final String id;
      private final String type;
      private final int slot;
      private final ItemStack item;
      private final Map<String, List<String>> clickActions;

      private CustomItem(String id, String type, int slot, ItemStack item, Map<String, List<String>> clickActions) {
         this.id = id;
         this.type = type == null ? "CUSTOM" : type.toUpperCase(Locale.ROOT);
         this.slot = slot;
         this.item = item;
         this.clickActions = clickActions;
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
