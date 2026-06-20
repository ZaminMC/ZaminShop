package com.zamin.zaminshop.service.player;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Settings;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

public final class PlayerIdentityService {
   public enum Mode {
      AUTO,
      UUID,
      OFFLINE_NAME_UUID
   }

   private final ZaminShopPlugin plugin;

   public PlayerIdentityService(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   public UUID resolvePrimaryId(Player player) {
      if (player == null) {
         return null;
      }

      if (this.resolveMode() != Mode.OFFLINE_NAME_UUID) {
         return player.getUniqueId();
      }

      UUID offlineNameUuid = this.toOfflineNameUuid(player.getName());
      return offlineNameUuid != null ? offlineNameUuid : player.getUniqueId();
   }

   public Set<UUID> resolveLookupIds(Player player) {
      LinkedHashSet<UUID> ids = new LinkedHashSet<>();
      if (player == null) {
         return ids;
      }

      // Keep every stable identifier variant we can derive so data survives online/offline
      // mode changes and older builds that generated offline UUIDs differently.
      UUID primaryId = this.resolvePrimaryId(player);
      if (primaryId != null) {
         ids.add(primaryId);
      }
      if (player.getUniqueId() != null) {
         ids.add(player.getUniqueId());
      }
      UUID offlineNameUuid = this.toOfflineNameUuid(player.getName());
      if (offlineNameUuid != null) {
         ids.add(offlineNameUuid);
      }
      UUID legacyOfflineNameUuid = this.toLegacyLowercaseOfflineNameUuid(player.getName());
      if (legacyOfflineNameUuid != null) {
         ids.add(legacyOfflineNameUuid);
      }

      return ids;
   }

   public Set<UUID> resolveLookupIds(UUID playerId) {
      LinkedHashSet<UUID> ids = new LinkedHashSet<>();
      if (playerId == null) {
         return ids;
      }

      ids.add(playerId);
      OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(playerId);
      if (offlinePlayer != null) {
         UUID offlineNameUuid = this.toOfflineNameUuid(offlinePlayer.getName());
         if (offlineNameUuid != null) {
            ids.add(offlineNameUuid);
         }
         UUID legacyOfflineNameUuid = this.toLegacyLowercaseOfflineNameUuid(offlinePlayer.getName());
         if (legacyOfflineNameUuid != null) {
            ids.add(legacyOfflineNameUuid);
         }
      }

      return ids;
   }

   private Mode resolveMode() {
      String configured = Settings.playerIdentityMode;
      if (configured != null) {
         try {
            Mode mode = Mode.valueOf(configured.trim().toUpperCase(Locale.ROOT));
            if (mode != Mode.AUTO) {
               return mode;
            }
         } catch (IllegalArgumentException ignored) {
            if (this.plugin != null) {
               this.plugin.warning("Config warning: invalid player-identity.mode '" + configured + "'. Falling back to AUTO.");
            }
         }
      }

      // Tests and early bootstrap paths can hit this service before Bukkit is live.
      // In that case we stay on the raw UUID path instead of guessing server mode.
      if (Bukkit.getServer() == null) {
         return Mode.UUID;
      }

      return Bukkit.getOnlineMode() ? Mode.UUID : Mode.OFFLINE_NAME_UUID;
   }

   private UUID toOfflineNameUuid(String playerName) {
      if (playerName == null || playerName.trim().isEmpty()) {
         return null;
      }

      String normalized = playerName.trim();
      return UUID.nameUUIDFromBytes(("OfflinePlayer:" + normalized).getBytes(StandardCharsets.UTF_8));
   }

   private UUID toLegacyLowercaseOfflineNameUuid(String playerName) {
      if (playerName == null || playerName.trim().isEmpty()) {
         return null;
      }

      String normalized = playerName.trim().toLowerCase(Locale.ROOT);
      return UUID.nameUUIDFromBytes(("OfflinePlayer:" + normalized).getBytes(StandardCharsets.UTF_8));
   }
}
