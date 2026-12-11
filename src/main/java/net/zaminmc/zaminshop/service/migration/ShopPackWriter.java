package net.zaminmc.zaminshop.service.migration;

import net.zaminmc.zaminshop.feature.shop.ShopFileManager;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Writes a migrated shop pack in ZaminShop's pack layout: main menu, category
 * files, and a textual entry in shops_registration.yml so the existing file's
 * formatting survives untouched.
 */
public final class ShopPackWriter {
   private ShopPackWriter() {
   }

   /** One migrated source section/shop ready to become a ZaminShop category. */
   public static final class MigratedCategory {
      private final String id;
      private final String title;
      private final String iconMaterial;
      private final List<MigratedItem> items;

      public MigratedCategory(String id, String title, String iconMaterial, List<MigratedItem> items) {
         this.id = id;
         this.title = title;
         this.iconMaterial = iconMaterial;
         this.items = items;
      }

      public String getId() {
         return this.id;
      }

      public String getTitle() {
         return this.title;
      }

      public String getIconMaterial() {
         return this.iconMaterial;
      }

      public List<MigratedItem> getItems() {
         return this.items;
      }
   }

   /** One migrated shop item in the order it should fill the pagination slots. */
   public static final class MigratedItem {
      private final String material;
      private final Integer damage;
      private final Integer quantity;
      private final Double buyPrice;
      private final Double sellPrice;
      private final String displayName;
      private final List<String> lore;
      private final List<String> enchantments;

      public MigratedItem(String material, Integer damage, Integer quantity, Double buyPrice, Double sellPrice,
                          String displayName, List<String> lore, List<String> enchantments) {
         this.material = material;
         this.damage = damage;
         this.quantity = quantity;
         this.buyPrice = buyPrice;
         this.sellPrice = sellPrice;
         this.displayName = displayName;
         this.lore = lore;
         this.enchantments = enchantments;
      }

      public String getMaterial() {
         return this.material;
      }

      public Integer getDamage() {
         return this.damage;
      }

      public Integer getQuantity() {
         return this.quantity;
      }

      public Double getBuyPrice() {
         return this.buyPrice;
      }

      public Double getSellPrice() {
         return this.sellPrice;
      }

      public String getDisplayName() {
         return this.displayName;
      }

      public List<String> getLore() {
         return this.lore;
      }

      public List<String> getEnchantments() {
         return this.enchantments;
      }
   }

   /**
    * Writes migrated categories into the single-shop layout: category files go
    * to {@code shops/categories/<source>-<id>.yml} and one SHOP_CATEGORY button
    * per category is merged into {@code shops/main-menu.yml} at free grid slots.
    * Existing files are never overwritten; colliding names get a numeric suffix.
    *
    * @param dataFolder the ZaminShop data folder (plugins/ZaminShop)
    * @param sourcePrefix token naming the migration source, e.g. {@code shopguiplus}
    * @return the categories folder the files were written to
    */
   public static File write(File dataFolder, String sourcePrefix, String mainMenuTitle, List<MigratedCategory> categories) throws IOException {
      File shopsRoot = new File(dataFolder, "shops");
      File categoriesFolder = new File(shopsRoot, ShopFileManager.SINGLE_SHOP_CATEGORIES);
      if (!categoriesFolder.isDirectory() && !categoriesFolder.mkdirs()) {
         throw new IOException("could not create " + categoriesFolder);
      }

      File mainMenuFile = new File(shopsRoot, ShopFileManager.SINGLE_SHOP_MAIN_MENU);
      if (!mainMenuFile.isFile()) {
         createMainMenu(mainMenuFile, mainMenuTitle);
      }

      YamlConfiguration mainMenu = new YamlConfiguration();
      try {
         mainMenu.load(mainMenuFile);
      } catch (Exception exception) {
         throw new IOException("could not read " + mainMenuFile + ": " + exception.getMessage(), exception);
      }

      List<Integer> usedSlots = collectUsedCategorySlots(mainMenu);
      java.util.Deque<Integer> freeSlots = new java.util.ArrayDeque<Integer>();
      for (int slot : CATEGORY_GRID_SLOTS) {
         if (!usedSlots.contains(slot)) {
            freeSlots.add(slot);
         }
      }

      for (MigratedCategory category : categories) {
         String fileBase = sourcePrefix + "-" + category.getId();
         File categoryFile = new File(categoriesFolder, fileBase + ".yml");
         int suffix = 2;
         while (categoryFile.exists()) {
            categoryFile = new File(categoriesFolder, fileBase + "-" + suffix + ".yml");
            suffix++;
         }

         String categoryId = categoryFile.getName().substring(0, categoryFile.getName().length() - 4);
         writeCategoryFile(categoryFile, category);

         if (freeSlots.isEmpty()) {
            // The category still loads; it just needs a button added by hand.
            continue;
         }

         int slot = freeSlots.poll();
         org.bukkit.configuration.ConfigurationSection button = mainMenu.createSection("items.category_" + categoryId);
         button.set("type", "SHOP_CATEGORY");
         button.set("material", category.getIconMaterial() == null ? "CHEST" : category.getIconMaterial());
         button.set("slot", slot);
         button.set("display-name", category.getTitle() == null || category.getTitle().trim().isEmpty() ? category.getId() : category.getTitle());
         button.set("shop", categoryId);
      }

      mainMenu.save(mainMenuFile);
      return categoriesFolder;
   }

   private static final int[] CATEGORY_GRID_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};

   private static List<Integer> collectUsedCategorySlots(YamlConfiguration mainMenu) {
      List<Integer> used = new ArrayList<Integer>();
      org.bukkit.configuration.ConfigurationSection items = mainMenu.getConfigurationSection("items");
      if (items == null) {
         return used;
      }

      for (String key : items.getKeys(false)) {
         org.bukkit.configuration.ConfigurationSection item = items.getConfigurationSection(key);
         if (item == null) {
            continue;
         }

         if (item.isSet("slot") && "SHOP_CATEGORY".equalsIgnoreCase(item.getString("type", ""))) {
            used.add(item.getInt("slot"));
         }
      }

      return used;
   }

   private static void createMainMenu(File mainMenuFile, String mainMenuTitle) throws IOException {
      YamlConfiguration main = new YamlConfiguration();
      main.set("menu_title", mainMenuTitle);
      main.set("open_command", "shop");
      main.set("register_command", true);
      main.set("size", 54);

      org.bukkit.configuration.ConfigurationSection filler = main.createSection("items.filler");
      filler.set("material", "GRAY_STAINED_GLASS_PANE");
      filler.set("slots", java.util.Arrays.asList("0-8", "9", "17", "18", "26", "27", "35", "36", "44", "45-53"));
      filler.set("display-name", "&r");
      filler.set("priority", 100);
      main.save(mainMenuFile);
   }

   private static void writeCategoryFile(File categoryFile, MigratedCategory category) throws IOException {
      YamlConfiguration file = new YamlConfiguration();
      file.set("menu_title", category.getTitle() == null || category.getTitle().trim().isEmpty()
         ? category.getId()
         : category.getTitle());
      file.set("rows", 6);
      file.set("pagination.shop-item-slots", java.util.Arrays.asList("10-16", "19-25", "28-34", "37-43"));

      org.bukkit.configuration.ConfigurationSection filler = file.createSection("items.filler");
      filler.set("material", "GRAY_STAINED_GLASS_PANE");
      filler.set("slots", java.util.Collections.singletonList("0-53"));
      filler.set("display-name", "&r");
      filler.set("priority", 100);

      int index = 1;
      for (MigratedItem item : category.getItems()) {
         // Bukkit sorts YAML keys alphabetically on save; the zero padding keeps
         // the migrated order identical to the source layout.
         String key = String.format(Locale.ROOT, "item-%04d", index);
         org.bukkit.configuration.ConfigurationSection section = file.createSection("items." + key);
         section.set("type", "SHOP_ITEM");
         section.set("material", item.getMaterial());
         if (item.getDamage() != null && item.getDamage() > 0) {
            section.set("damage", item.getDamage());
         }
         if (item.getQuantity() != null && item.getQuantity() > 1) {
            section.set("quantity", item.getQuantity());
         }
         if (item.getBuyPrice() != null) {
            section.set("buy-price", item.getBuyPrice());
         }
         if (item.getSellPrice() != null) {
            section.set("sell-price", item.getSellPrice());
         }
         if (item.getDisplayName() != null && !item.getDisplayName().trim().isEmpty()) {
            section.set("display-name", item.getDisplayName());
         }
         if (item.getLore() != null && !item.getLore().isEmpty()) {
            section.set("lore", item.getLore());
         }
         if (item.getEnchantments() != null && !item.getEnchantments().isEmpty()) {
            section.set("enchantments", item.getEnchantments());
         }

         file.set("items." + key, section);
         index++;
      }

      file.save(categoryFile);
   }
}
