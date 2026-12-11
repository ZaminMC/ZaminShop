package net.zaminmc.zaminshop.feature.shop;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.List;

public class ShopPackDefinition {
   public static final String AMOUNT_SELECTOR = "amount-selector";
   public static final String BULK_BUY = "bulk-buy";
   public static final String BULK_SELL = "bulk-sell";
   public static final String PURCHASE_CONFIRMATION = "purchase-confirmation";
   private final String id;
   private final String displayName;
   private final String folderName;
   private final String mainFileName;
   private final File folder;
   private final File mainFile;
   private final Set<String> commandLabels = new LinkedHashSet<>();
   private final List<String> currencyProviderIds = new ArrayList<String>();
   private final List<ShopCategoryDefinition> categoryDefinitions = new ArrayList<ShopCategoryDefinition>();
   private String amountSelectorFileName = "default.yml";
   private String bulkBuyFileName = "default.yml";
   private String bulkSellFileName = "default.yml";
   private String purchaseConfirmationFileName = "default.yml";

   public ShopPackDefinition(String id, String displayName, String folderName, String mainFileName, File folder) {
      this.id = id == null ? "" : id;
      this.displayName = displayName == null ? this.id : displayName;
      this.folderName = folderName == null ? "" : folderName;
      this.mainFileName = mainFileName == null ? "main.yml" : mainFileName;
      this.folder = folder;
      this.mainFile = new File(folder, this.mainFileName);
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public String getFolderName() {
      return this.folderName;
   }

   public String getMainFileName() {
      return this.mainFileName;
   }

   public File getFolder() {
      return this.folder;
   }

   public File getMainFile() {
      return this.mainFile;
   }

   /**
    * Owner-facing label of the main menu file, layout aware: single-shop packs
    * report {@code shops/main-menu.yml}, legacy packs keep their pack path.
    */
   public String getFileLabel() {
      return this.describeMainFile();
   }

   public String describeMainFile() {
      return this.isLegacyPackFolder()
         ? "shops/packs/" + this.folderName + "/" + this.mainFileName
         : "shops/" + this.mainFileName;
   }

   public String describeCategoryFile(String relativeFilePath) {
      return this.isLegacyPackFolder()
         ? "shops/packs/" + this.folderName + "/" + relativeFilePath
         : "shops/" + relativeFilePath;
   }

   private boolean isLegacyPackFolder() {
      File parent = this.folder == null ? null : this.folder.getParentFile();
      return parent != null && "packs".equals(parent.getName());
   }

   public String getMenuId() {
      return "shop-pack:" + this.id;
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

   public List<String> getCurrencyProviderIds() {
      return Collections.unmodifiableList(this.currencyProviderIds);
   }

   public void replaceCurrencyProviderIds(List<String> providerIds) {
      this.currencyProviderIds.clear();
      if (providerIds != null) {
         this.currencyProviderIds.addAll(providerIds);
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

   public String getAmountSelectorFileName() {
      return this.amountSelectorFileName;
   }

   public void setAmountSelectorFileName(String amountSelectorFileName) {
      this.amountSelectorFileName = normalizeMenuFileName(amountSelectorFileName);
   }

   public String getBulkBuyFileName() {
      return this.bulkBuyFileName;
   }

   public void setBulkBuyFileName(String bulkBuyFileName) {
      this.bulkBuyFileName = normalizeMenuFileName(bulkBuyFileName);
   }

   public String getBulkSellFileName() {
      return this.bulkSellFileName;
   }

   public void setBulkSellFileName(String bulkSellFileName) {
      this.bulkSellFileName = normalizeMenuFileName(bulkSellFileName);
   }

   public String getPurchaseConfirmationFileName() {
      return this.purchaseConfirmationFileName;
   }

   public void setPurchaseConfirmationFileName(String purchaseConfirmationFileName) {
      this.purchaseConfirmationFileName = normalizeMenuFileName(purchaseConfirmationFileName);
   }

   public String getSharedMenuFileName(String family) {
      if (AMOUNT_SELECTOR.equalsIgnoreCase(family)) {
         return this.amountSelectorFileName;
      }
      if (BULK_BUY.equalsIgnoreCase(family)) {
         return this.bulkBuyFileName;
      }
      if (BULK_SELL.equalsIgnoreCase(family)) {
         return this.bulkSellFileName;
      }
      if (PURCHASE_CONFIRMATION.equalsIgnoreCase(family)) {
         return this.purchaseConfirmationFileName;
      }
      return "default.yml";
   }

   public String getScopedMenuId(String family) {
      return this.getMenuId() + ":" + family;
   }

   private static String normalizeMenuFileName(String value) {
      if (value == null || value.trim().isEmpty()) {
         return "default.yml";
      }
      return value.trim();
   }
}
