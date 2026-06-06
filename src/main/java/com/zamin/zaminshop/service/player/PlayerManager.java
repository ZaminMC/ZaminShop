package com.zamin.zaminshop.service.player;

import java.util.HashMap;
import java.util.UUID;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.data.Callback;
import com.zamin.zaminshop.event.PlayerDataPostLoadEvent;
import com.zamin.zaminshop.exception.player.PlayerDataNotLoadedException;
import com.zamin.zaminshop.service.modifier.PriceModifierActionType;
import com.zamin.zaminshop.service.modifier.PriceModifierEntry;
import com.zamin.zaminshop.service.modifier.command.CommandPriceModifiers;
import com.tcoded.folialib.impl.PlatformScheduler;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

public class PlayerManager {
   private final ZaminShopPlugin plugin;
   private final PlatformScheduler scheduler;
   private final HashMap<UUID, PlayerData> loadedPlayers = new HashMap<>();

   public PlayerManager(ZaminShopPlugin plugin) {
      this.plugin = plugin;
      this.scheduler = ZaminShopPlugin.scheduler();
   }

   public void loadData(final Player player, final Callback<PlayerData> callback) {
      this.plugin.getDataManager().loadPlayerData(player, new Callback<PlayerData>() {
         public void onSuccess(PlayerData loadedData) {
            if (!PlayerManager.this.isPlayerLoaded(player)) {
               PlayerManager.this.loadedPlayers.put(player.getUniqueId(), loadedData);
            }

            PlayerManager.this.scheduler.runNextTick((task) -> {
               Bukkit.getPluginManager().callEvent(new PlayerDataPostLoadEvent(player, loadedData));
               callback.onSuccess(loadedData);
            });
         }

         public void onFailure(PlayerData failedData) {
            PlayerManager.this.scheduler.runNextTick((task) -> callback.onFailure(failedData));
         }
      });
   }

   public PlayerData registerPlayer(Player player) {
      PriceModifierEntry globalModifiers = this.createBasePriceModifiers();
      CommandPriceModifiers commandModifiers = new CommandPriceModifiers(globalModifiers, new HashMap<>(), new HashMap<>());
      PlayerData createdData = new PlayerData(player.getUniqueId(), player.getName(), commandModifiers, PlayerPreferences.createDefaults());
      this.loadedPlayers.put(player.getUniqueId(), createdData);
      this.plugin.getDataManager().registerPlayerData(createdData);
      return createdData;
   }

   private PriceModifierEntry createBasePriceModifiers() {
      PriceModifierEntry globalModifiers = new PriceModifierEntry(new HashMap<>());
      globalModifiers.set(PriceModifierActionType.BUY, (double)1.0F);
      globalModifiers.set(PriceModifierActionType.SELL, (double)1.0F);
      return globalModifiers;
   }

   public void unloadData(OfflinePlayer player) {
      this.loadedPlayers.remove(player.getUniqueId());
   }

   public boolean isPlayerLoaded(OfflinePlayer player) {
      return this.loadedPlayers.containsKey(player.getUniqueId());
   }

   public PlayerData getPlayerData(OfflinePlayer player) throws PlayerDataNotLoadedException {
      if (!this.isPlayerLoaded(player)) {
         throw new PlayerDataNotLoadedException(player);
      }

      return this.loadedPlayers.get(player.getUniqueId());
   }

   public void handlePlayerData(Player player, Callback<PlayerData> callback) {
      if (this.isPlayerLoaded(player)) {
         callback.onSuccess(this.loadedPlayers.get(player.getUniqueId()));
      } else {
         this.loadData(player, callback);
      }
   }
}


