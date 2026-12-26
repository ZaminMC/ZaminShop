package net.zaminmc.zaminshop.service.player;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;

/**
 * Uses the UUID assigned by the server as ZaminShop's player identity.
 *
 * <p>Offline-mode servers already derive a stable UUID before the player joins,
 * while Floodgate assigns Bedrock players its own stable UUID. Recomputing an
 * offline UUID from the visible name breaks that contract and can split one
 * player across multiple database records.</p>
 */
public final class PlayerIdentityService {
   public PlayerIdentityService(ZaminShopPlugin plugin) {
   }

   /**
    * Returns the identity supplied by Bukkit for the connected player.
    *
    * @param player connected player
    * @return server-assigned UUID, or {@code null} when no player was supplied
    */
   public UUID resolvePrimaryId(Player player) {
      return player == null ? null : player.getUniqueId();
   }

   /**
    * Returns the only supported identity for a connected player.
    *
    * @param player connected player
    * @return set containing the server-assigned UUID
    */
   public Set<UUID> resolveLookupIds(Player player) {
      LinkedHashSet<UUID> ids = new LinkedHashSet<>();
      UUID playerId = this.resolvePrimaryId(player);
      if (playerId != null) {
         ids.add(playerId);
      }
      return ids;
   }

   /**
    * Wraps an existing UUID in the same lookup shape used by player-based calls.
    *
    * @param playerId stored player UUID
    * @return set containing the UUID when present
    */
   public Set<UUID> resolveLookupIds(UUID playerId) {
      LinkedHashSet<UUID> ids = new LinkedHashSet<>();
      if (playerId != null) {
         ids.add(playerId);
      }
      return ids;
   }
}
