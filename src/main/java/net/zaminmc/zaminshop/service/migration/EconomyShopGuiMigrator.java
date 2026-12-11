package net.zaminmc.zaminshop.service.migration;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Migrates EconomyShopGUI shops (plugins/EconomyShopGUI/shops/*.yml with their
 * sections/*.yml counterparts) into ZaminShop categories. Schema verified
 * against EconomyShopGUI 7.3.2 bundled defaults: shops define
 * {@code pages: {pageN: {items: {id: {material, buy, sell, ...}}}}} and sections
 * carry the main-menu icon plus visibility flags.
 */
public final class EconomyShopGuiMigrator {
   private EconomyShopGuiMigrator() {
   }

   private static final List<String> KNOWN_ITEM_KEYS = Arrays.asList(
      "material", "buy", "sell", "displayname", "name", "lore", "enchantments",
      "spawnertype", "potiontypes", "slot", "section"
   );

   public static List<ShopPackWriter.MigratedCategory> migrate(File shopsFolder, File sectionsFolder, MigrationReport report) {
      List<ShopPackWriter.MigratedCategory> categories = new ArrayList<>();
      File[] files = shopsFolder.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".yml"));
      if (files == null || files.length == 0) {
         return categories;
      }

      Arrays.sort(files, Comparator.comparing(File::getName));
      for (File file : files) {
         String shopName = file.getName().substring(0, file.getName().length() - 4);
         File sectionFile = new File(sectionsFolder, shopName + ".yml");
         Map<String, Object> section = sectionFile.isFile() ? ShopGuiPlusMigrator.loadOrdered(sectionFile) : null;

         if (section != null && Boolean.FALSE.equals(section.get("enable"))) {
            report.incrementSkippedShops();
            report.note("section " + shopName + " is disabled (enable: false), skipped.");
            continue;
         }

         if (section != null && Boolean.TRUE.equals(section.get("display-item"))) {
            report.incrementSkippedShops();
            report.note("section " + shopName + " is a display item (display-item: true), skipped.");
            continue;
         }

         ShopPackWriter.MigratedCategory category = migrateShop(file, shopName, section, report);
         if (category != null) {
            categories.add(category);
         }
      }

      return categories;
   }

   private static ShopPackWriter.MigratedCategory migrateShop(File file, String shopName, Map<String, Object> section, MigrationReport report) {
      Map<String, Object> root = ShopGuiPlusMigrator.loadOrdered(file);
      if (root == null) {
         report.warn(file.getName() + ": could not be parsed as YAML, skipped.");
         report.incrementSkippedShops();
         return null;
      }

      if (!(root.get("pages") instanceof Map)) {
         report.incrementSkippedShops();
         report.warn(file.getName() + ": no pages defined, skipped.");
         return null;
      }

      @SuppressWarnings("unchecked")
      Map<String, Object> pages = (Map<String, Object>) root.get("pages");
      List<Map.Entry<String, Object>> orderedPages = new ArrayList<Map.Entry<String, Object>>(pages.entrySet());
      orderedPages.sort((first, second) -> Integer.compare(pageIndex(first.getKey()), pageIndex(second.getKey())));

      List<ShopPackWriter.MigratedItem> converted = new ArrayList<>();
      for (Map.Entry<String, Object> pageEntry : orderedPages) {
         if (!(pageEntry.getValue() instanceof Map)) {
            continue;
         }

         @SuppressWarnings("unchecked")
         Map<String, Object> page = (Map<String, Object>) pageEntry.getValue();
         if (!(page.get("items") instanceof Map)) {
            continue;
         }

         @SuppressWarnings("unchecked")
         Map<String, Object> items = (Map<String, Object>) page.get("items");
         for (Map.Entry<String, Object> itemEntry : items.entrySet()) {
            if (!(itemEntry.getValue() instanceof Map)) {
               continue;
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> item = (Map<String, Object>) itemEntry.getValue();
            ShopPackWriter.MigratedItem convertedItem = convertItem(file.getName(), shopName, item, report);
            if (convertedItem != null) {
               converted.add(convertedItem);
            }
         }
      }

      if (converted.isEmpty()) {
         report.incrementSkippedShops();
         report.warn(file.getName() + ": every item was skipped, category not created.");
         return null;
      }

      if (section != null && Boolean.TRUE.equals(section.get("sub-section"))) {
         report.note(shopName + " is a sub-section; it was migrated as a normal category.");
      }

      report.incrementLoadedShops();
      report.addLoadedItems(converted.size());

      String title = section == null ? null : ShopGuiPlusMigrator.text(section.get("title"), null);
      if (title == null || title.trim().isEmpty()) {
         title = ShopGuiPlusMigrator.capitalize(shopName);
      }

      return new ShopPackWriter.MigratedCategory(
         ShopGuiPlusMigrator.sanitizeId(shopName),
         title,
         section == null ? null : readIconMaterial(section),
         converted
      );
   }

   private static ShopPackWriter.MigratedItem convertItem(String fileName, String shopName, Map<String, Object> item, MigrationReport report) {
      for (String key : item.keySet()) {
         if (!KNOWN_ITEM_KEYS.contains(key)) {
            report.note(fileName + " > " + shopName + ": item key '" + key + "' has no ZaminShop equivalent and was not migrated.");
         }
      }

      if (item.get("section") != null) {
         report.incrementSkippedItems();
         report.note(fileName + " > " + shopName + ": entry references another section ('section' key), skipped.");
         return null;
      }

      MigrationMaterials.MappedMaterial material = MigrationMaterials.map(
         ShopGuiPlusMigrator.text(item.get("material"), null),
         ShopGuiPlusMigrator.text(item.get("spawnertype"), null)
      );
      if (material.getMaterial() == null) {
         report.incrementSkippedItems();
         report.warn(fileName + " > " + shopName + ": item without a material, skipped.");
         return null;
      }

      Double buy = ShopGuiPlusMigrator.readPrice(item.get("buy"));
      Double sell = ShopGuiPlusMigrator.readPrice(item.get("sell"));
      if (buy == null && sell == null) {
         report.incrementSkippedItems();
         report.note(fileName + " > " + shopName + ": item has no buy or sell price, skipped.");
         return null;
      }

      List<String> enchantments = ShopGuiPlusMigrator.readEnchantments(item.get("enchantments"));
      String displayName = ShopGuiPlusMigrator.text(item.get("displayname"), ShopGuiPlusMigrator.text(item.get("name"), null));
      List<String> lore = ShopGuiPlusMigrator.readStringList(item.get("lore"));

      List<String> potionTypes = ShopGuiPlusMigrator.readStringList(item.get("potiontypes"));
      if (potionTypes != null && !potionTypes.isEmpty()) {
         String firstEffect = potionTypes.get(0).trim().toLowerCase(Locale.ROOT).replace(' ', '_');
         material = MigrationMaterials.map("potion_of-" + firstEffect, null);
         if (potionTypes.size() > 1) {
            report.note(fileName + " > " + shopName + ": potion item lists " + potionTypes.size()
               + " effects; ZaminShop directives carry one effect, so only '" + firstEffect + "' was migrated.");
         }
      }

      return new ShopPackWriter.MigratedItem(
         material.getMaterial(),
         material.getDamage(),
         null,
         buy,
         sell,
         displayName,
         lore,
         enchantments
      );
   }

   private static String readIconMaterial(Map<String, Object> section) {
      if (!(section.get("item") instanceof Map)) {
         return null;
      }

      @SuppressWarnings("unchecked")
      Map<String, Object> icon = (Map<String, Object>) section.get("item");
      Object material = icon.get("material");
      if (material == null || "AIR".equalsIgnoreCase(String.valueOf(material))) {
         return null;
      }

      return MigrationMaterials.map(String.valueOf(material), null).getMaterial();
   }

   private static int pageIndex(String pageName) {
      String normalized = pageName == null ? "" : pageName.trim().toLowerCase(Locale.ROOT).replace("page", "").trim();
      try {
        return Integer.parseInt(normalized);
      } catch (NumberFormatException ignored) {
         return Integer.MAX_VALUE;
      }
   }
}
