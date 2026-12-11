package net.zaminmc.zaminshop.service.permission;

import java.lang.reflect.Method;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

/**
 * Isolates optional permission integrations from the core runtime.
 *
 * <p>LuckPerms is preferred when available because permission purchases and
 * world-aware permission checks should not depend on Vault being present.
 * Vault remains the fallback bridge for other permission services.</p>
 */
public final class PermissionProviderBridge {
   private static final String LUCKPERMS_PLUGIN = "LuckPerms";
   private static final String LUCKPERMS_SUPPORT = "net.zaminmc.zaminshop.service.permission.LuckPermsPermissionSupport";
   private static final String VAULT_PERMISSION_CLASS = "net.milkbowl.vault.permission.Permission";
   private final PermissionBackend backend;

   PermissionProviderBridge(PermissionBackend backend) {
      this.backend = backend;
   }

   public static PermissionProviderBridge detect(Server server) {
      if (server == null) {
         return null;
      }

      PermissionProviderBridge luckPermsBridge = detectLuckPerms(server);
      return luckPermsBridge != null ? luckPermsBridge : detectVault(server);
   }

   public boolean playerHas(String worldName, Player player, String permission) {
      return this.backend != null && this.backend.playerHas(worldName, player, permission);
   }

   public boolean playerAdd(String worldName, Player player, String permission) {
      return this.backend != null && this.backend.playerAdd(worldName, player, permission);
   }

   public String getProviderName() {
      return this.backend == null ? "Bukkit" : this.backend.getProviderName();
   }

   private static PermissionProviderBridge detectLuckPerms(Server server) {
      Plugin plugin = server.getPluginManager().getPlugin(LUCKPERMS_PLUGIN);
      if (plugin == null || !plugin.isEnabled()) {
         return null;
      }

      try {
         Class<?> supportClass = Class.forName(LUCKPERMS_SUPPORT, true, PermissionProviderBridge.class.getClassLoader());
         Method detect = supportClass.getDeclaredMethod("detect");
         Object bridge = detect.invoke(null);
         return bridge instanceof PermissionProviderBridge ? (PermissionProviderBridge)bridge : null;
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         return null;
      }
   }

   private static PermissionProviderBridge detectVault(Server server) {
      try {
         Class<?> permissionClass = Class.forName(VAULT_PERMISSION_CLASS, false, PermissionProviderBridge.class.getClassLoader());
         RegisteredServiceProvider<?> registration = server.getServicesManager().getRegistration(permissionClass);
         Object provider = registration == null ? null : registration.getProvider();
         return provider == null ? null : new PermissionProviderBridge(new VaultPermissionBackend(provider));
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         return null;
      }
   }

   private static final class VaultPermissionBackend implements PermissionBackend {
      private final Object provider;

      private VaultPermissionBackend(Object provider) {
         this.provider = provider;
      }

      @Override
      public boolean playerHas(String worldName, Player player, String permission) {
         Object result = this.invokePlayerMethod("playerHas", worldName, player, permission);
         return result instanceof Boolean && (Boolean)result;
      }

      @Override
      public boolean playerAdd(String worldName, Player player, String permission) {
         Object result = this.invokePlayerMethod("playerAdd", worldName, player, permission);
         return result instanceof Boolean && (Boolean)result;
      }

      @Override
      public String getProviderName() {
         return this.provider.getClass().getSimpleName();
      }

      private Object invokePlayerMethod(String methodName, String worldName, Player player, String permission) {
         if (player == null || permission == null) {
            return null;
         }

         try {
            for (Method method : this.provider.getClass().getMethods()) {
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
}
