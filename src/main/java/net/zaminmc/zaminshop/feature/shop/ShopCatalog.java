package net.zaminmc.zaminshop.feature.shop;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The one shop catalog: the main menu plus every category file under shops/.
 * ZaminShop has a single global shop; this object carries no shop identifier
 * because there is nothing to distinguish it from.
 */
public class ShopCatalog {
   /** Stable menu id of the shop main menu in the menu registry. */
   public static final String MAIN_MENU_ID = "shop-main";
   /** Shared menu family ids registered in the menu registry. */
   public static final String AMOUNT_SELECTOR = "amount-selector";
   public static final String BULK_BUY = "bulk-buy";
   public static final String BULK_SELL = "bulk-sell";
   public static final String PURCHASE_CONFIRMATION = "purchase-confirmation";
   private final File shopsDirectory;
   private final String mainFileName;
   private final File mainFile;
   private final Set<String> commandLabels = new LinkedHashSet<>();
   private final List<ShopCategoryDefinition> categoryDefinitions = new ArrayList<ShopCategoryDefinition>();

   public ShopCatalog(File shopsDirectory, String mainFileName) {
      this.shopsDirectory = shopsDirectory;
      this.mainFileName = mainFileName == null || mainFileName.trim().isEmpty() ? "menus/shop-main.yml" : mainFileName.trim();
      this.mainFile = new File(shopsDirectory, this.mainFileName);
   }

   public File getShopsDirectory() {
      return this.shopsDirectory;
   }

   public String getMainFileName() {
      return this.mainFileName;
   }

   public File getMainFile() {
      return this.mainFile;
   }

   /** Owner-facing label of the main menu file, e.g. {@code shops/menus/shop-main.yml}. */
   public String getFileLabel() {
      return "shops/" + this.mainFileName;
   }

   public String describeCategoryFile(String relativeFilePath) {
      return "shops/" + (relativeFilePath == null ? "" : relativeFilePath.replace('\\', '/'));
   }

   public String getMenuId() {
      return MAIN_MENU_ID;
   }

   public Set<String> getCommandLabels() {
      return Collections.unmodifiableSet(this.commandLabels);
   }

   public void replaceCommandLabels(Set<String> labels) {
      this.commandLabels.clear();
      if (labels != null) {
         this.commandLabels.addAll(labels);
      }
   }

   public List<ShopCategoryDefinition> getCategoryDefinitions() {
      return Collections.unmodifiableList(this.categoryDefinitions);
   }

   public void replaceCategoryDefinitions(List<ShopCategoryDefinition> definitions) {
      this.categoryDefinitions.clear();
      if (definitions != null) {
         this.categoryDefinitions.addAll(definitions);
      }
   }

   public ShopCategoryDefinition getCategoryDefinition(String categoryId) {
      if (categoryId == null || categoryId.trim().isEmpty()) {
         return null;
      }

      for(ShopCategoryDefinition definition : this.categoryDefinitions) {
         if (definition != null && categoryId.equalsIgnoreCase(definition.getId())) {
            return definition;
         }
      }

      return null;
   }
}
