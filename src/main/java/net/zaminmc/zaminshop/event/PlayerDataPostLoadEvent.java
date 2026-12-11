package net.zaminmc.zaminshop.event;

import net.zaminmc.zaminshop.service.player.PlayerData;
import java.util.Objects;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class PlayerDataPostLoadEvent extends Event {
   private static final HandlerList HANDLER_LIST = new HandlerList();

   private final Player player;
   private final PlayerData playerData;
   private final UUID playerId;
   private final String playerName;

   public PlayerDataPostLoadEvent(Player player, PlayerData playerData) {
      this.player = Objects.requireNonNull(player, "player");
      this.playerData = Objects.requireNonNull(playerData, "playerData");
      this.playerId = player.getUniqueId();
      this.playerName = player.getName();
   }

   public static HandlerList getHandlerList() {
      return HANDLER_LIST;
   }

   @Override
   public HandlerList getHandlers() {
      return HANDLER_LIST;
   }

   public Player getPlayer() {
      return player;
   }

   public PlayerData getPlayerData() {
      return playerData;
   }

   public UUID getPlayerId() {
      return playerId;
   }

   public String getPlayerName() {
      return playerName;
   }

   public boolean isFor(Player otherPlayer) {
      return otherPlayer != null && playerId.equals(otherPlayer.getUniqueId());
   }
}


