package net.zaminmc.zaminshop.gui.menu;

import java.util.List;
import org.bukkit.configuration.ConfigurationSection;

final class ConfiguredItemRenderProfile {
   private final boolean cacheable;

   private ConfiguredItemRenderProfile(boolean cacheable) {
      this.cacheable = cacheable;
   }

   static ConfiguredItemRenderProfile inspect(ConfigurationSection section) {
      // Keep render branching centralized here so new item features extend the shared path
      // instead of adding one-off checks in individual menus.
      return new ConfiguredItemRenderProfile(isStaticRenderable(section));
   }

   boolean isCacheable() {
      return this.cacheable;
   }

   private static boolean isStaticRenderable(ConfigurationSection section) {
      if (section == null) {
         return false;
      }

      for(String key : section.getKeys(false)) {
         Object value = section.get(key);
         if (value instanceof ConfigurationSection) {
            if (!isStaticRenderable((ConfigurationSection)value)) {
               return false;
            }
            continue;
         }

         String normalizedKey = key == null ? "" : key.trim().toLowerCase();
         if ("dynamic_amount".equals(normalizedKey) || "dynamic-amount".equals(normalizedKey)) {
            return false;
         }

         if (containsPlaceholders(value)) {
            return false;
         }
      }

      return true;
   }

   private static boolean containsPlaceholders(Object value) {
      if (value instanceof String) {
         return ((String)value).contains("%");
      }

      if (!(value instanceof List<?>)) {
         return false;
      }

      for(Object entry : (List<?>)value) {
         if (entry instanceof String && ((String)entry).contains("%")) {
            return true;
         }
      }

      return false;
   }
}
