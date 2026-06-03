package com.zamin.zaminshop.feature.shop;

import java.io.File;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class ShopPackDefinition {
   private final String id;
   private final String displayName;
   private final String folderName;
   private final String mainFileName;
   private final File folder;
   private final File mainFile;
   private final File categoriesDirectory;
   private final Set<String> commandLabels = new LinkedHashSet<>();

   public ShopPackDefinition(String id, String displayName, String folderName, String mainFileName, File folder) {
      this.id = id == null ? "" : id;
      this.displayName = displayName == null ? this.id : displayName;
      this.folderName = folderName == null ? "" : folderName;
      this.mainFileName = mainFileName == null ? "main.yml" : mainFileName;
      this.folder = folder;
      this.mainFile = new File(folder, this.mainFileName);
      this.categoriesDirectory = new File(folder, "categories");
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

   public File getCategoriesDirectory() {
      return this.categoriesDirectory;
   }

   public String getFileLabel() {
      return "shops/" + this.folderName + "/" + this.mainFileName;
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
}
