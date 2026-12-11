package net.zaminmc.zaminshop.service.input;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import java.lang.reflect.Method;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

final class FloodgateBridge {
   private final ZaminShopPlugin plugin;
   private final Method getInstanceMethod;
   private final Method isFloodgatePlayerMethod;
   private boolean lookupFailureLogged;

   FloodgateBridge(ZaminShopPlugin plugin) {
      this.plugin = plugin;
      Method[] methods = probeFloodgateApi(plugin);
      this.getInstanceMethod = methods[0];
      this.isFloodgatePlayerMethod = methods[1];
   }

   /**
    * Re-runs the API lookup for servers where floodgate enabled after ZaminShop,
    * so Bedrock sign input starts working without a manual reload.
    */
   FloodgateBridge reprobe() {
      if (this.isAvailable()) {
         return this;
      }

      return new FloodgateBridge(this.plugin);
   }

   private static Method[] probeFloodgateApi(ZaminShopPlugin plugin) {
      Method instance = null;
      Method floodgatePlayer = null;

      Plugin floodgate = plugin.getServer().getPluginManager().getPlugin("floodgate");
      if (floodgate != null && floodgate.isEnabled()) {
         try {
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            instance = apiClass.getMethod("getInstance");
            floodgatePlayer = apiClass.getMethod("isFloodgatePlayer", UUID.class);
         } catch (ReflectiveOperationException | LinkageError exception) {
            if (Settings.debug) {
               plugin.debug("Input sign | Floodgate API unavailable: " + exception.getClass().getSimpleName() + " | " + exception.getMessage());
            }
         }
      }

      return new Method[] { instance, floodgatePlayer };
   }

   boolean isAvailable() {
      return this.getInstanceMethod != null && this.isFloodgatePlayerMethod != null;
   }

   boolean isBedrockPlayer(Player player) {
      if (player == null || !this.isAvailable()) {
         return false;
      }

      try {
         Object api = this.getInstanceMethod.invoke(null);
         Object result = this.isFloodgatePlayerMethod.invoke(api, player.getUniqueId());
         return Boolean.TRUE.equals(result);
      } catch (ReflectiveOperationException | RuntimeException exception) {
         if (!this.lookupFailureLogged && Settings.debug) {
            this.lookupFailureLogged = true;
            this.plugin.debug("Input sign | Floodgate lookup failed: " + exception.getClass().getSimpleName() + " | " + exception.getMessage());
         }
         return false;
      }
   }
}
