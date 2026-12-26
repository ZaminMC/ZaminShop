package net.zaminmc.zaminshop.service.permission;

import java.util.concurrent.CompletableFuture;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.cacheddata.CachedPermissionData;
import net.luckperms.api.context.DefaultContextKeys;
import net.luckperms.api.context.ImmutableContextSet;
import net.luckperms.api.model.data.DataMutateResult;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import net.luckperms.api.platform.PlayerAdapter;
import net.luckperms.api.query.QueryOptions;
import net.luckperms.api.util.Tristate;
import org.bukkit.entity.Player;

final class LuckPermsPermissionSupport {
   private LuckPermsPermissionSupport() {
   }

   static PermissionProviderBridge detect() {
      try {
         LuckPerms api = LuckPermsProvider.get();
         return api == null ? null : new PermissionProviderBridge(new LuckPermsBackend(api));
      } catch (RuntimeException | LinkageError exception) {
         return null;
      }
   }

   private static final class LuckPermsBackend implements PermissionBackend {
      private final LuckPerms api;
      private final PlayerAdapter<Player> playerAdapter;

      private LuckPermsBackend(LuckPerms api) {
         this.api = api;
         this.playerAdapter = api.getPlayerAdapter(Player.class);
      }

      @Override
      public boolean playerHas(String worldName, Player player, String permission) {
         if (player == null || permission == null || permission.trim().isEmpty()) {
            return false;
         }

         User user = this.playerAdapter.getUser(player);
         if (user == null) {
            user = this.api.getUserManager().getUser(player.getUniqueId());
         }
         if (user == null) {
            return player.hasPermission(permission);
         }

         QueryOptions queryOptions = this.playerAdapter.getQueryOptions(player);
         if (worldName != null && !worldName.trim().isEmpty()) {
            ImmutableContextSet contextSet = ImmutableContextSet.builder()
               .addAll(queryOptions.context())
               .add(DefaultContextKeys.WORLD_KEY, worldName.trim())
               .build();
            queryOptions = QueryOptions.contextual(contextSet, queryOptions.flags());
         }

         CachedPermissionData permissionData = user.getCachedData().getPermissionData(queryOptions);
         Tristate result = permissionData.checkPermission(permission);
         return result.asBoolean();
      }

      @Override
      public boolean playerAdd(String worldName, Player player, String permission) {
         if (player == null || permission == null || permission.trim().isEmpty()) {
            return false;
         }

         User user = this.playerAdapter.getUser(player);
         if (user == null) {
            user = this.api.getUserManager().getUser(player.getUniqueId());
         }
         if (user == null) {
            return false;
         }

         Node node = this.createPermissionNode(worldName, permission);
         DataMutateResult result = user.data().add(node);
         if (!result.wasSuccessful()) {
            return false;
         }

         CompletableFuture<Void> saveFuture = this.api.getUserManager().saveUser(user);
         if (saveFuture != null) {
            saveFuture.exceptionally(ignored -> null);
         }
         return true;
      }

      @Override
      public String getProviderName() {
         return "LuckPerms";
      }

      private Node createPermissionNode(String worldName, String permission) {
         net.luckperms.api.node.NodeBuilder<?, ?> builder = Node.builder(permission.trim());
         if (worldName != null && !worldName.trim().isEmpty()) {
            builder.withContext(DefaultContextKeys.WORLD_KEY, worldName.trim());
         }
         return builder.build();
      }
   }
}
