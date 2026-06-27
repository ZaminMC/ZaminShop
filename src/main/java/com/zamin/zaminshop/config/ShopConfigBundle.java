package com.zamin.zaminshop.config;

import com.zamin.zaminshop.common.support.BConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Reloadable configuration files used by shop services.
 */
public final class ShopConfigBundle {
   private final BConfig webhooks;
   private final List<BConfig> supportFiles;

   public ShopConfigBundle(JavaPlugin plugin, BConfig mainConfig) {
      this.webhooks = new BConfig(plugin, "webhooks/config.yml");
      this.supportFiles = Collections.unmodifiableList(new ArrayList<BConfig>());
   }

   public BConfig getWebhooks() {
      return this.webhooks;
   }

   public List<BConfig> getSupportFiles() {
      return this.supportFiles;
   }

   public BConfig getSupportFile(String path) {
      if (path == null) {
         return null;
      }
      String normalized = path.replace('\\', '/');
      for (BConfig config : this.supportFiles) {
         if (normalized.equals(config.getName().replace('\\', '/'))) {
            return config;
         }
      }
      throw new IllegalArgumentException("Unknown shop configuration: " + path);
   }
}

