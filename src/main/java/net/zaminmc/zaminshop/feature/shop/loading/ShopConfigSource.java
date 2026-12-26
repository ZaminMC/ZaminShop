package net.zaminmc.zaminshop.feature.shop.loading;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.io.File;
import org.bukkit.configuration.ConfigurationSection;

public class ShopConfigSource {
   private final File file;
   private final String fileLabel;
   private final String rootPath;
   private final ConfigurationSection section;
   private final String shopId;
   private final List<String> viewPermissions;
   private final List<String> buyPermissions;

   public ShopConfigSource(File file, String fileLabel, String rootPath, ConfigurationSection section) {
      this(file, fileLabel, rootPath, section, section == null ? "" : section.getName());
   }

   public ShopConfigSource(File file, String fileLabel, String rootPath, ConfigurationSection section, String shopId) {
      this(file, fileLabel, rootPath, section, shopId, Collections.<String>emptyList(), Collections.<String>emptyList());
   }

   public ShopConfigSource(File file, String fileLabel, String rootPath, ConfigurationSection section, String shopId, List<String> viewPermissions, List<String> buyPermissions) {
      this.file = file;
      this.fileLabel = fileLabel;
      this.rootPath = rootPath;
      this.section = section;
      this.shopId = shopId == null ? "" : shopId;
      this.viewPermissions = immutableCopy(viewPermissions);
      this.buyPermissions = immutableCopy(buyPermissions);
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

    public List<String> getViewPermissions() {
      return this.viewPermissions;
   }

   public List<String> getBuyPermissions() {
      return this.buyPermissions;
   }

   public String describe(String relativePath) {
      String base = this.rootPath == null || this.rootPath.trim().isEmpty() ? this.fileLabel : this.fileLabel + " -> " + this.rootPath;
      if (relativePath == null || relativePath.trim().isEmpty()) {
         return base;
      } else {
         return base + " -> " + relativePath;
      }
   }

   private static List<String> immutableCopy(List<String> values) {
      if (values == null || values.isEmpty()) {
         return Collections.emptyList();
      }

      return Collections.unmodifiableList(new ArrayList<String>(values));
   }
}
