package com.zamin.zaminshop.service.permission;

import java.lang.reflect.Method;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

/**
 * Isolates the optional Vault permission API from ZaminShop's core class loader.
 *
 * <p>Vault is not required for normal Bukkit permission checks. The bridge is
 * created only when its permission service is present, preventing missing Vault
 * classes from disabling servers that use item and command shops exclusively.</p>
 */
public final class PermissionProviderBridge {
   private static final String PERMISSION_CLASS = "net.milkbowl.vault.permission.Permission";
   private final Object provider;

   private PermissionProviderBridge(Object provider) {
      this.provider = provider;
   }

   /**
    * Detects the currently registered Vault-compatible permission provider.
    *
    * @param server active Bukkit server
    * @return a bridge when the API and service are available, otherwise {@code null}
    */
   public static PermissionProviderBridge detect(Server server) {
      if (server == null) {
         return null;
      }

      try {
         Class<?> permissionClass = Class.forName(PERMISSION_CLASS, false, PermissionProviderBridge.class.getClassLoader());
         RegisteredServiceProvider<?> registration = server.getServicesManager().getRegistration(permissionClass);
         Object provider = registration == null ? null : registration.getProvider();
         return provider == null ? null : new PermissionProviderBridge(provider);
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         return null;
      }
   }

   /**
    * Checks a world-aware permission through the optional provider.
    *
    * @param worldName world name, or {@code null} for the provider default
    * @param player player being checked
    * @param permission permission node
    * @return whether the provider reports the permission
    */
   public boolean playerHas(String worldName, Player player, String permission) {
      Object result = this.invokePlayerMethod("playerHas", worldName, player, permission);
      return result instanceof Boolean && (Boolean)result;
   }

   /**
    * Grants a world-aware permission through the optional provider.
    *
    * @param worldName world name, or {@code null} for the provider default
    * @param player player receiving the permission
    * @param permission permission node
    * @return whether the provider accepted the change
    */
   public boolean playerAdd(String worldName, Player player, String permission) {
      Object result = this.invokePlayerMethod("playerAdd", worldName, player, permission);
      return result instanceof Boolean && (Boolean)result;
   }

   /**
    * Returns the concrete service name for startup diagnostics.
    *
    * @return permission provider implementation name
    */
   public String getProviderName() {
      return this.provider.getClass().getSimpleName();
   }

   private Object invokePlayerMethod(String methodName, String worldName, Player player, String permission) {
      if (player == null || permission == null) {
         return null;
      }

      try {
         for(Method method : this.provider.getClass().getMethods()) {
            if (!methodName.equals(method.getName()) || method.getParameterTypes().length != 3) {
               continue;
            }

            Class<?>[] parameters = method.getParameterTypes();
            if (!String.class.isAssignableFrom(parameters[0]) || !String.class.isAssignableFrom(parameters[2])) {
               continue;
            }

            Object playerArgument;
            if (parameters[1].isInstance(player)) {
               playerArgument = player;
            } else if (String.class.isAssignableFrom(parameters[1])) {
               playerArgument = player.getName();
            } else {
               continue;
            }

            return method.invoke(this.provider, worldName, playerArgument, permission);
         }
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         return null;
      }
      return null;
   }
}
