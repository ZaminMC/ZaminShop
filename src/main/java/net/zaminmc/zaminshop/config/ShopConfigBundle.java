package net.zaminmc.zaminshop.config;

import net.zaminmc.zaminshop.common.support.ZaminConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Reloadable configuration files used by shop services.
 */
public final class ShopConfigBundle {
   private final ZaminConfig webhooks;
   private final List<ZaminConfig> supportFiles;

   public ShopConfigBundle(JavaPlugin plugin, ZaminConfig mainConfig) {
      this.webhooks = new ZaminConfig(plugin, "webhooks/config.yml");
      this.supportFiles = Collections.unmodifiableList(new ArrayList<ZaminConfig>());
   }

   public ZaminConfig getWebhooks() {
      return this.webhooks;
   }

   public List<ZaminConfig> getSupportFiles() {
      return this.supportFiles;
   }

   public ZaminConfig getSupportFile(String path) {
      if (path == null) {
         return null;
      }
      String normalized = path.replace('\\', '/');
      for (ZaminConfig config : this.supportFiles) {
         if (normalized.equals(config.getName().replace('\\', '/'))) {
            return config;
         }
      }
      throw new IllegalArgumentException("Unknown shop configuration: " + path);
   }
}

