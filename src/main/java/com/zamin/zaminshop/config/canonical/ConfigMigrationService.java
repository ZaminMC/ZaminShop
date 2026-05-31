package com.zamin.zaminshop.config.canonical;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public class ConfigMigrationService {
   public static final int CURRENT_CONFIG_VERSION = 2;
   private final ZaminShopPlugin main;

   public ConfigMigrationService(ZaminShopPlugin main) {
      this.main = main;
   }

   public boolean migrateMainConfigIfNeeded() {
      int version = this.main.getConfigMain().getConfig().getInt("config-version", 1);
      if (version >= CURRENT_CONFIG_VERSION) {
         return false;
      }

      File file = new File(this.main.getDataFolder(), "config.yml");
      if (!this.backup(file)) {
         this.main.warning("Warning: config migration skipped because config.yml backup could not be created.");
         return false;
      }

      this.main.getConfigMain().getConfig().set("config-version", CURRENT_CONFIG_VERSION);
      this.main.getConfigMain().save();
      this.main.info("Migrated config.yml metadata to config-version " + CURRENT_CONFIG_VERSION + ". Existing values were preserved.");
      return true;
   }

   private boolean backup(File file) {
      if (!file.isFile()) {
         return true;
      }

      File backup = new File(file.getParentFile(), file.getName() + ".v1-backup");
      int index = 1;
      while(backup.exists()) {
         backup = new File(file.getParentFile(), file.getName() + ".v1-backup-" + index++);
      }

      try {
         Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.COPY_ATTRIBUTES);
         return true;
      } catch (IOException exception) {
         return false;
      }
   }
}
