package net.zaminmc.zaminshop.service.render;

import net.zaminmc.zaminshop.platform.item.MaterialNameResolver;
import net.zaminmc.zaminshop.platform.item.MaterialDirectiveParser;
import net.zaminmc.zaminshop.service.item.ItemManager;
import net.zaminmc.zaminshop.util.StringUtils;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class ChestMenuRenderService {
   private final ItemManager itemManager;

   public ChestMenuRenderService(ItemManager itemManager) {
      this.itemManager = itemManager;
   }

   public RenderResult render(String title, ItemStack[] contents, int inventorySize, boolean trimFullBarrierRows) {
      int sourceRows = Math.max(0, inventorySize / 9);
      Set<Integer> trimmedRows = trimFullBarrierRows ? this.findTrimmedRows(contents, sourceRows) : java.util.Collections.<Integer>emptySet();
      Map<Integer, Integer> rowShift = this.buildRowShiftMap(sourceRows, trimmedRows);
      int renderedRows = Math.max(1, sourceRows - trimmedRows.size());
      List<RenderedItem> renderedItems = new ArrayList<RenderedItem>();
      List<RenderWarning> warnings = new ArrayList<RenderWarning>();
      Map<String, Integer> usedKeys = new HashMap<String, Integer>();

      if (contents != null) {
         int limit = Math.min(contents.length, inventorySize);
         for (int slot = 0; slot < limit; slot++) {
            ItemStack item = contents[slot];
            if (item == null || item.getType() == null || item.getType() == Material.AIR) {
               continue;
            }

            int sourceRow = slot / 9;
            if (trimmedRows.contains(Integer.valueOf(sourceRow))) {
               continue;
            }

            int renderedSlot = slot - rowShift.get(Integer.valueOf(sourceRow)).intValue() * 9;
            RenderedItem renderedItem = this.renderItem(item, slot, renderedSlot, usedKeys, warnings);
            if (renderedItem != null) {
               renderedItems.add(renderedItem);
            }
         }
      }

      return new RenderResult(this.buildYaml(title, renderedRows, renderedItems), sourceRows, renderedRows, renderedItems.size(), warnings);
   }

   private Set<Integer> findTrimmedRows(ItemStack[] contents, int rows) {
      Set<Integer> trimmedRows = new HashSet<Integer>();
      if (contents == null) {
         return trimmedRows;
      }

      for (int row = 0; row < rows; row++) {
         if (this.isBarrierMarkerRow(contents, row * 9)) {
            trimmedRows.add(Integer.valueOf(row));
         }
      }
      return trimmedRows;
   }

   private boolean isBarrierMarkerRow(ItemStack[] contents, int rowStart) {
      for (int slot = rowStart; slot < rowStart + 9; slot++) {
         if (slot >= contents.length) {
            return false;
         }

         ItemStack item = contents[slot];
         if (item == null || item.getType() != Material.BARRIER || this.hasMeaningfulBarrierMetadata(item)) {
            return false;
         }
      }
      return true;
   }

   private boolean hasMeaningfulBarrierMetadata(ItemStack item) {
      if (item == null) {
         return false;
      }
      if (item.getDurability() > 0) {
         return true;
      }

      ItemMeta meta = item.getItemMeta();
      if (meta == null) {
         return false;
      }
      if (meta.hasDisplayName() || meta.hasLore() || !meta.getEnchants().isEmpty() || !meta.getItemFlags().isEmpty()) {
         return true;
      }
      return this.readCustomModelData(meta) != null;
   }

   private Map<Integer, Integer> buildRowShiftMap(int sourceRows, Set<Integer> trimmedRows) {
      Map<Integer, Integer> shifts = new HashMap<Integer, Integer>();
      int removedBefore = 0;
      for (int row = 0; row < sourceRows; row++) {
         shifts.put(Integer.valueOf(row), Integer.valueOf(removedBefore));
         if (trimmedRows.contains(Integer.valueOf(row))) {
            removedBefore++;
         }
      }
      return shifts;
   }

   private RenderedItem renderItem(ItemStack item, int sourceSlot, int renderedSlot, Map<String, Integer> usedKeys, List<RenderWarning> warnings) {
      String material = this.describeMaterial(item);
      if (material.isEmpty()) {
         warnings.add(new RenderWarning(sourceSlot, "Could not resolve item material; skipped the item."));
         return null;
      }

      String displayName = this.describeDisplayName(item, material);
      List<String> lore = this.describeLore(item);
      String key = this.uniqueKey(this.baseKey(material), renderedSlot, usedKeys);
      Integer customModelData = this.readCustomModelData(item.getItemMeta());
      List<String> flags = this.describeFlags(item.getItemMeta());

      short durability = item.getDurability();
      boolean includeDamage = durability > 0 && material.equalsIgnoreCase(item.getType().name());
      return new RenderedItem(key, material, renderedSlot, displayName, lore, item.getAmount(), includeDamage ? Short.valueOf(durability) : null, customModelData, flags);
   }

   private String describeMaterial(ItemStack item) {
      if (item == null) {
         return "";
      }

      String described = this.itemManager == null ? null : this.itemManager.describeMaterial(item);
      if (described != null && !described.trim().isEmpty()) {
         return described.trim();
      }

      if (item.getType() == null) {
         return "";
      }

      String modernName = MaterialNameResolver.describeModernMaterial(item.getType(), item.getDurability());
      return modernName == null || modernName.trim().isEmpty() ? item.getType().name() : modernName;
   }

   private String describeDisplayName(ItemStack item, String material) {
      ItemMeta meta = item == null ? null : item.getItemMeta();
      if (meta != null && meta.hasDisplayName()) {
         return this.toAmpersandColors(meta.getDisplayName());
      }

      String friendlySource = material == null || material.trim().isEmpty() ? "item" : material.trim();
      if (friendlySource.indexOf(':') >= 0) {
         friendlySource = friendlySource.substring(friendlySource.lastIndexOf(':') + 1);
      } else if (friendlySource.indexOf('-') >= 0 && !friendlySource.equals(friendlySource.toUpperCase(Locale.ROOT))) {
         friendlySource = friendlySource.substring(friendlySource.lastIndexOf('-') + 1);
      }
      return StringUtils.capitalizeWords(friendlySource.toLowerCase(Locale.ROOT).replace('_', ' ').replace('-', ' '));
   }

   private List<String> describeLore(ItemStack item) {
      ItemMeta meta = item == null ? null : item.getItemMeta();
      if (meta == null || !meta.hasLore() || meta.getLore() == null || meta.getLore().isEmpty()) {
         return java.util.Collections.emptyList();
      }

      List<String> lore = new ArrayList<String>();
      for (String line : meta.getLore()) {
         lore.add(this.toAmpersandColors(line));
      }
      return lore;
   }

   private List<String> describeFlags(ItemMeta meta) {
      if (meta == null || meta.getItemFlags() == null || meta.getItemFlags().isEmpty()) {
         return java.util.Collections.emptyList();
      }

      List<String> flags = new ArrayList<String>();
      for (ItemFlag flag : meta.getItemFlags()) {
         flags.add(flag.name());
      }
      java.util.Collections.sort(flags);
      return flags;
   }

   private Integer readCustomModelData(ItemMeta meta) {
      if (meta == null) {
         return null;
      }

      try {
         Method hasMethod = ItemMeta.class.getMethod("hasCustomModelData");
         Object hasValue = hasMethod.invoke(meta);
         if (!(hasValue instanceof Boolean) || !((Boolean)hasValue).booleanValue()) {
            return null;
         }

         Method getMethod = ItemMeta.class.getMethod("getCustomModelData");
         Object value = getMethod.invoke(meta);
         return value instanceof Integer ? (Integer)value : null;
      } catch (ReflectiveOperationException ignored) {
         return null;
      }
   }

   private String baseKey(String material) {
      if (material == null || material.trim().isEmpty()) {
         return "ITEM";
      }

      String normalized = material.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_").replaceAll("_+", "_");
      normalized = normalized.replaceAll("^_+", "").replaceAll("_+$", "");
      return normalized.isEmpty() ? "ITEM" : normalized;
   }

   private String uniqueKey(String baseKey, int renderedSlot, Map<String, Integer> usedKeys) {
      if (!usedKeys.containsKey(baseKey)) {
         usedKeys.put(baseKey, Integer.valueOf(1));
         return baseKey;
      }

      String candidate = baseKey + "_" + renderedSlot;
      if (!usedKeys.containsKey(candidate)) {
         usedKeys.put(candidate, Integer.valueOf(1));
         return candidate;
      }

      int index = usedKeys.get(baseKey).intValue() + 1;
      usedKeys.put(baseKey, Integer.valueOf(index));
      candidate = baseKey + "_" + renderedSlot + "_" + index;
      usedKeys.put(candidate, Integer.valueOf(1));
      return candidate;
   }

   private String buildYaml(String rawTitle, int rows, List<RenderedItem> items) {
      String title = rawTitle == null || rawTitle.trim().isEmpty() ? "Rendered Menu" : this.toAmpersandColors(rawTitle);
      StringBuilder yaml = new StringBuilder(512);
      yaml.append("menu_title: ").append(this.quoted(title)).append('\n');
      yaml.append("rows: ").append(Math.max(1, rows)).append('\n');
      yaml.append('\n');

      if (items.isEmpty()) {
         yaml.append("items: {}").append('\n');
         return yaml.toString();
      }

      yaml.append("items:").append('\n');
      for (int index = 0; index < items.size(); index++) {
         RenderedItem item = items.get(index);
         yaml.append("  '").append(item.key).append("':").append('\n');
         yaml.append("    material: ").append(item.material).append('\n');
         if (item.amount > 1) {
            yaml.append("    amount: ").append(item.amount).append('\n');
         }
         if (item.damage != null) {
            yaml.append("    damage: ").append(item.damage.shortValue()).append('\n');
         }
         if (item.customModelData != null && !MaterialDirectiveParser.encodesCustomModelData(item.material)) {
            yaml.append("    custom-model-data: ").append(item.customModelData.intValue()).append('\n');
         }
         if (!item.flags.isEmpty()) {
            yaml.append("    item-flags:").append('\n');
            for (String flag : item.flags) {
               yaml.append("      - ").append(flag).append('\n');
            }
         }
         yaml.append("    slot: ").append(item.slot).append('\n');
         yaml.append("    display-name: ").append(this.quoted(item.displayName)).append('\n');
         if (!item.lore.isEmpty()) {
            yaml.append("    lore:").append('\n');
            for (String line : item.lore) {
               yaml.append("      - ").append(this.quoted(line)).append('\n');
            }
         }
         if (index + 1 < items.size()) {
            yaml.append('\n');
         }
      }

      return yaml.toString();
   }

   private String toAmpersandColors(String value) {
      if (value == null) {
         return "";
      }
      return value.indexOf('\u00A7') >= 0 ? value.replace('\u00A7', '&') : value;
   }

   private String quoted(String value) {
      String safe = value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
      return "\"" + safe + "\"";
   }

   private static final class RenderedItem {
      private final String key;
      private final String material;
      private final int slot;
      private final String displayName;
      private final List<String> lore;
      private final int amount;
      private final Short damage;
      private final Integer customModelData;
      private final List<String> flags;

      private RenderedItem(String key, String material, int slot, String displayName, List<String> lore, int amount, Short damage, Integer customModelData, List<String> flags) {
         this.key = key;
         this.material = material;
         this.slot = slot;
         this.displayName = displayName == null ? "" : displayName;
         this.lore = lore == null ? java.util.Collections.<String>emptyList() : lore;
         this.amount = Math.max(1, amount);
         this.damage = damage;
         this.customModelData = customModelData;
         this.flags = flags == null ? java.util.Collections.<String>emptyList() : flags;
      }
   }
}
