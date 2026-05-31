package com.zamin.zaminshop.feature.shop.loading;

import java.io.File;
import org.bukkit.configuration.ConfigurationSection;

public class ShopConfigSource {
   private final File file;
   private final String fileLabel;
   private final String rootPath;
   private final ConfigurationSection section;
   private final String shopId;
   private final String shopPackId;
   private final String localShopId;

   public ShopConfigSource(File file, String fileLabel, String rootPath, ConfigurationSection section) {
      this(file, fileLabel, rootPath, section, section == null ? "" : section.getName());
   }

   public ShopConfigSource(File file, String fileLabel, String rootPath, ConfigurationSection section, String shopId) {
      this(file, fileLabel, rootPath, section, shopId, "", shopId);
   }

   public ShopConfigSource(File file, String fileLabel, String rootPath, ConfigurationSection section, String shopId, String shopPackId, String localShopId) {
      this.file = file;
      this.fileLabel = fileLabel;
      this.rootPath = rootPath;
      this.section = section;
      this.shopId = shopId == null ? "" : shopId;
      this.shopPackId = shopPackId == null ? "" : shopPackId;
      this.localShopId = localShopId == null ? "" : localShopId;
   }

   public File getFile() {
      return this.file;
   }

   public String getFileLabel() {
      return this.fileLabel;
   }

   public String getRootPath() {
      return this.rootPath;
   }

   public ConfigurationSection getSection() {
      return this.section;
   }

   public String getShopId() {
      return this.shopId;
   }

   public String getShopPackId() {
      return this.shopPackId;
   }

   public String getLocalShopId() {
      return this.localShopId;
   }

   public String describe(String relativePath) {
      String base = this.rootPath == null || this.rootPath.trim().isEmpty() ? this.fileLabel : this.fileLabel + " -> " + this.rootPath;
      if (relativePath == null || relativePath.trim().isEmpty()) {
         return base;
      } else {
         return base + " -> " + relativePath;
      }
   }
}
