package net.zaminmc.zaminshop.feature.shop;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ShopCategoryDefinition {
   private final String id;
   private final String relativeFilePath;
   private final File file;
   private final List<String> viewPermissions;
   private final List<String> buyPermissions;

   public ShopCategoryDefinition(String id, String relativeFilePath, File file, List<String> viewPermissions, List<String> buyPermissions) {
      this.id = id == null ? "" : id.trim();
      this.relativeFilePath = relativeFilePath == null ? "" : relativeFilePath.trim();
      this.file = file;
      this.viewPermissions = immutableCopy(viewPermissions);
      this.buyPermissions = immutableCopy(buyPermissions);
   }

   public String getId() {
      return this.id;
   }

   public String getRelativeFilePath() {
      return this.relativeFilePath;
   }

   public File getFile() {
      return this.file;
   }

   public List<String> getViewPermissions() {
      return this.viewPermissions;
   }

   public List<String> getBuyPermissions() {
      return this.buyPermissions;
   }

   private static List<String> immutableCopy(List<String> values) {
      if (values == null || values.isEmpty()) {
         return Collections.emptyList();
      }

      return Collections.unmodifiableList(new ArrayList<String>(values));
   }
}
