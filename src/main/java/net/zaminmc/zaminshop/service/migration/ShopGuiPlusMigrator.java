package net.zaminmc.zaminshop.service.migration;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.yaml.snakeyaml.Yaml;

/**
 * Migrates ShopGUIPlus shop files (plugins/ShopGUIPlus/shops/*.yml) into
 * ZaminShop categories. Schema verified against ShopGUIPlus 1.113.0 bundled
 * defaults: shops carry {@code items: {id: {type, item: {material, quantity,
 * damage}, buyPrice, sellPrice, slot, page}}}.
 */
public final class ShopGuiPlusMigrator {
   private ShopGuiPlusMigrator() {
   }

   /** Builds one category per ShopGUIPlus shop found in the given folder. */
   public static List<ShopPackWriter.MigratedCategory> migrate(File shopsFolder, MigrationReport report) {
      List<ShopPackWriter.MigratedCategory> categories = new ArrayList<>();
      File[] files = shopsFolder.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".yml"));
      if (files == null || files.length == 0) {
         return categories;
      }

      for (File file : files) {
         Map<String, Object> root = loadOrdered(file);
         if (root == null) {
            report.warn(file.getName() + ": could not be parsed as YAML, skipped.");
            continue;
         }

         for (Map.Entry<String, Object> entry : root.entrySet()) {
            if (!(entry.getValue() instanceof Map)) {
               continue;
            }

            String shopId = sanitizeId(entry.getKey());
            if (shopId.isEmpty()) {
               report.warn(file.getName() + ": shop '" + entry.getKey() + "' has an unusable id, skipped.");
               continue;
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> shop = (Map<String, Object>) entry.getValue();
            ShopPackWriter.MigratedCategory category = migrateShop(file.getName(), shopId, shop, report);
            if (category != null) {
               categories.add(category);
            }
         }
      }

      return categories;
   }

   private static ShopPackWriter.MigratedCategory migrateShop(String fileName, String shopId, Map<String, Object> shop, MigrationReport report) {
      Object itemsObject = shop.get("items");
      if (!(itemsObject instanceof Map) || ((Map<?, ?>) itemsObject).isEmpty()) {
         report.incrementSkippedShops();
         report.warn(fileName + " > " + shopId + ": no items configured, skipped.");
         return null;
      }

      warnUnknownKeys(report, fileName, shopId, shop);
      String title = cleanTitle(shop.get("name"), shopId);

      // Source order is page, then slot, then declaration order.
      List<MigratedSourceItem> sourceItems = new ArrayList<>();
      int declarationOrder = 0;
      for (Map.Entry<String, Object> itemEntry : ((Map<String, Object>) itemsObject).entrySet()) {
         if (!(itemEntry.getValue() instanceof Map)) {
            continue;
         }

         @SuppressWarnings("unchecked")
         Map<String, Object> item = (Map<String, Object>) itemEntry.getValue();
         warnUnknownItemKeys(report, fileName, shopId, item);
         sourceItems.add(new MigratedSourceItem(item, declarationOrder++));
      }

      sourceItems.sort(Comparator
         .comparingInt((MigratedSourceItem item) -> item.page)
         .thenComparingInt(item -> item.slot)
         .thenComparingInt(item -> item.order));

      List<ShopPackWriter.MigratedItem> converted = new ArrayList<>();
      for (MigratedSourceItem source : sourceItems) {
         ShopPackWriter.MigratedItem convertedItem = convertItem(fileName, shopId, source, report);
         if (convertedItem != null) {
            converted.add(convertedItem);
         }
      }

      if (converted.isEmpty()) {
         report.incrementSkippedShops();
         report.warn(fileName + " > " + shopId + ": every item was skipped, category not created.");
         return null;
      }

      report.incrementLoadedShops();
      report.addLoadedItems(converted.size());
      return new ShopPackWriter.MigratedCategory(shopId, title, iconFor(shop), converted);
   }

   private static ShopPackWriter.MigratedItem convertItem(String fileName, String shopId, MigratedSourceItem source, MigrationReport report) {
      Map<String, Object> item = source.data;

      String type = text(item.get("type"), "item");
      if (!"item".equalsIgnoreCase(type)) {
         // 'special' entries are main-menu decorations (BALANCE etc.), not items.
         report.incrementSkippedItems();
         report.note(fileName + " > " + shopId + ": item of type '" + type + "' is not a shop item, skipped.");
         return null;
      }

      if (!(item.get("item") instanceof Map)) {
         report.incrementSkippedItems();
         report.warn(fileName + " > " + shopId + ": item without an item section, skipped.");
         return null;
      }

      @SuppressWarnings("unchecked")
      Map<String, Object> details = (Map<String, Object>) item.get("item");
      MigrationMaterials.MappedMaterial material = MigrationMaterials.map(text(details.get("material"), null), null);
      if (material.getMaterial() == null) {
         report.incrementSkippedItems();
         report.warn(fileName + " > " + shopId + ": item without a material, skipped.");
         return null;
      }

      Integer damage = material.getDamage();
      if (damage == null && details.get("damage") instanceof Number) {
         damage = Integer.valueOf(((Number) details.get("damage")).intValue());
      }

      Integer quantity = null;
      if (details.get("quantity") instanceof Number && ((Number) details.get("quantity")).intValue() > 1) {
         quantity = Integer.valueOf(((Number) details.get("quantity")).intValue());
      }

      return new ShopPackWriter.MigratedItem(
         material.getMaterial(),
         damage,
         quantity,
         readPrice(item.get("buyPrice")),
         readPrice(item.get("sellPrice")),
         text(details.get("name"), text(details.get("displayname"), null)),
         readStringList(details.get("lore")),
         readEnchantments(details.get("enchantments"))
      );
   }

   private static String iconFor(Map<String, Object> shop) {
      // ShopGUIPlus keeps its category icons in config.yml shopMenuItems; without
      // them the pack main menu falls back to CHEST.
      return null;
   }

   private static void warnUnknownKeys(MigrationReport report, String fileName, String shopId, Map<String, Object> shop) {
      for (String key : shop.keySet()) {
         if (!"name".equals(key) && !"fillItem".equals(key) && !"buttons".equals(key) && !"items".equals(key) && !"size".equals(key)) {
            report.note(fileName + " > " + shopId + ": shop key '" + key + "' has no ZaminShop equivalent and was not migrated.");
         }
      }
   }

   private static void warnUnknownItemKeys(MigrationReport report, String fileName, String shopId, Map<String, Object> item) {
      for (String key : item.keySet()) {
         if (!"type".equals(key) && !"item".equals(key) && !"buyPrice".equals(key) && !"sellPrice".equals(key)
            && !"slot".equals(key) && !"page".equals(key) && !"priority".equals(key)) {
            report.note(fileName + " > " + shopId + ": item key '" + key + "' has no ZaminShop equivalent and was not migrated.");
         }
      }
   }

   static Double readPrice(Object raw) {
      if (raw instanceof Number) {
         double value = ((Number) raw).doubleValue();
         // -1 means the direction is disabled in both source plugins.
         return value < 0 ? null : Double.valueOf(value);
      }

      if (raw instanceof String) {
         try {
            double value = Double.parseDouble(((String) raw).trim());
            return value < 0 ? null : Double.valueOf(value);
         } catch (NumberFormatException ignored) {
            return null;
         }
      }

      return null;
   }

   static List<String> readEnchantments(Object raw) {
      if (!(raw instanceof List)) {
         return null;
      }

      List<String> enchantments = new ArrayList<>();
      for (Object entry : (List<?>) raw) {
         String mapped = MigrationMaterials.mapEnchantment(String.valueOf(entry));
         if (mapped != null) {
            enchantments.add(mapped);
         }
      }

      return enchantments;
   }

   static List<String> readStringList(Object raw) {
      if (!(raw instanceof List)) {
         return null;
      }

      List<String> values = new ArrayList<>();
      for (Object entry : (List<?>) raw) {
         values.add(String.valueOf(entry));
      }

      return values.isEmpty() ? null : values;
   }

   static String text(Object raw, String fallback) {
      return raw == null ? fallback : String.valueOf(raw);
   }

   private static String cleanTitle(Object rawName, String fallback) {
      String name = text(rawName, null);
      if (name == null || name.trim().isEmpty()) {
         return capitalize(fallback);
      }

      // Source titles carry the page marker; the pagination UI adds its own.
      return name.replace("(page %page%)", "").trim();
   }

   static String capitalize(String value) {
      if (value == null || value.isEmpty()) {
         return value;
      }

      return Character.toUpperCase(value.charAt(0)) + value.substring(1).replace('_', ' ').toLowerCase(Locale.ROOT);
   }

   static String sanitizeId(String rawId) {
      String id = rawId == null ? "" : rawId.trim().toLowerCase(Locale.ROOT)
         .replaceAll("[^a-z0-9_-]+", "-")
         .replaceAll("-{2,}", "-");
      while (id.startsWith("-")) {
         id = id.substring(1);
      }
      while (id.endsWith("-")) {
         id = id.substring(0, id.length() - 1);
      }

      return id.length() > 40 ? id.substring(0, 40) : id;
   }

   /**
    * Loads YAML preserving declaration order; Bukkit's YamlConfiguration sorts
    * keys alphabetically on read, which would scramble the source layout.
    */
   static Map<String, Object> loadOrdered(File file) {
      try {
         Yaml yaml = new Yaml();
         Object loaded = yaml.load(new String(java.nio.file.Files.readAllBytes(file.toPath()), java.nio.charset.StandardCharsets.UTF_8));
         return loaded instanceof Map ? (Map<String, Object>) loaded : null;
      } catch (Exception exception) {
         return null;
      }
   }

   private static final class MigratedSourceItem {
      private final Map<String, Object> data;
      private final int order;
      private final int page;
      private final int slot;

      private MigratedSourceItem(Map<String, Object> data, int order) {
         this.data = data;
         this.order = order;
         Object rawPage = data.get("page");
         this.page = rawPage instanceof Number ? ((Number) rawPage).intValue() : 1;
         Object rawSlot = data.get("slot");
         this.slot = rawSlot instanceof Number ? ((Number) rawSlot).intValue() : order;
      }
   }
}
