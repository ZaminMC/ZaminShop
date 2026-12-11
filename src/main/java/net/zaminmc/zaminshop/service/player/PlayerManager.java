package net.zaminmc.zaminshop.service.player;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.data.Callback;
import net.zaminmc.zaminshop.event.PlayerDataPostLoadEvent;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.service.modifier.PriceModifierActionType;
import net.zaminmc.zaminshop.service.modifier.PriceModifierEntry;
import net.zaminmc.zaminshop.service.modifier.command.CommandPriceModifiers;
import com.tcoded.folialib.impl.PlatformScheduler;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

/**
 * Owns loaded player data and coalesces concurrent database reads.
 *
 * <p>Menu commands can request player data several times in the same tick. A
 * single in-flight read is shared between those callers, and quit cleanup
 * cancels the pending callbacks so an asynchronous result cannot retain an
 * offline player.</p>
 */
public class PlayerManager {
   private final ZaminShopPlugin plugin;
   private final PlatformScheduler scheduler;
   private final ConcurrentHashMap<UUID, PlayerData> loadedPlayers = new ConcurrentHashMap<>();
   private final ConcurrentHashMap<UUID, PendingPlayerLoad> pendingLoads = new ConcurrentHashMap<>();

   public PlayerManager(ZaminShopPlugin plugin) {
      this.plugin = plugin;
      this.scheduler = ZaminShopPlugin.scheduler();
   }

   /**
    * Loads player data once and shares the result with concurrent callers.
    *
    * @param player online player being loaded
    * @param callback callback invoked on the server thread
    */
   public void loadData(final Player player, final Callback<PlayerData> callback) {
      UUID playerId = player.getUniqueId();
      PlayerData loadedData = this.loadedPlayers.get(playerId);
      if (loadedData != null) {
         callback.onSuccess(loadedData);
         return;
      }

      PendingPlayerLoad newLoad = new PendingPlayerLoad();
      PendingPlayerLoad pendingLoad = this.pendingLoads.putIfAbsent(playerId, newLoad);
      if (pendingLoad != null) {
         if (pendingLoad.add(callback)) {
            return;
         }

         // The previous load completed between the map lookup and callback
         // registration. Retry against the loaded cache or a new pending load.
         this.loadData(player, callback);
         return;
      }

      newLoad.add(callback);
      this.plugin.getDataManager().loadPlayerData(player, new Callback<PlayerData>() {
         public void onSuccess(PlayerData loadedData) {
            PlayerManager.this.scheduler.runNextTick((task) -> PlayerManager.this.completeLoad(player, newLoad, loadedData));
         }

         public void onFailure(PlayerData failedData) {
            PlayerManager.this.scheduler.runNextTick((task) -> PlayerManager.this.failLoad(player, newLoad, failedData));
         }
      });
   }

   /**
    * Creates and queues persistence for a player who has no stored record.
    *
    * @param player online player being registered
    * @return newly created player data
    */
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
      UUID playerId = player.getUniqueId();
      this.loadedPlayers.remove(playerId);
      PendingPlayerLoad pendingLoad = this.pendingLoads.remove(playerId);
      if (pendingLoad != null) {
         pendingLoad.cancel();
      }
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

   private void completeLoad(Player player, PendingPlayerLoad pendingLoad, PlayerData loadedData) {
      UUID playerId = player.getUniqueId();
      if (!this.pendingLoads.remove(playerId, pendingLoad) || pendingLoad.isCancelled() || !player.isOnline()) {
         pendingLoad.cancel();
         return;
      }

      boolean newlyRegistered = loadedData == null;
      if (newlyRegistered) {
         loadedData = this.registerPlayer(player);
      }

      PlayerData activeData = newlyRegistered ? loadedData : this.loadedPlayers.putIfAbsent(playerId, loadedData);
      if (newlyRegistered || activeData == null) {
         if (activeData == null) {
            activeData = loadedData;
         }
         Bukkit.getPluginManager().callEvent(new PlayerDataPostLoadEvent(player, activeData));
      }

      pendingLoad.succeed(activeData);
   }

   private void failLoad(Player player, PendingPlayerLoad pendingLoad, PlayerData failedData) {
      if (!this.pendingLoads.remove(player.getUniqueId(), pendingLoad) || pendingLoad.isCancelled() || !player.isOnline()) {
         pendingLoad.cancel();
         return;
      }

      pendingLoad.fail(failedData);
   }

   private static final class PendingPlayerLoad {
      private final List<Callback<PlayerData>> callbacks = new ArrayList<>();
      private boolean completed;
      private boolean cancelled;

      private synchronized boolean add(Callback<PlayerData> callback) {
         if (callback != null && !this.cancelled && !this.completed) {
            this.callbacks.add(callback);
            return true;
         }
         return false;
      }

      private void succeed(PlayerData playerData) {
         List<Callback<PlayerData>> pendingCallbacks = this.complete();
         for(Callback<PlayerData> callback : pendingCallbacks) {
            callback.onSuccess(playerData);
         }
      }

      private void fail(PlayerData playerData) {
         List<Callback<PlayerData>> pendingCallbacks = this.complete();
         for(Callback<PlayerData> callback : pendingCallbacks) {
            callback.onFailure(playerData);
         }
      }

      private synchronized List<Callback<PlayerData>> complete() {
         if (this.cancelled || this.completed) {
            return java.util.Collections.emptyList();
         }

         this.completed = true;
         List<Callback<PlayerData>> pendingCallbacks = new ArrayList<>(this.callbacks);
         this.callbacks.clear();
         return pendingCallbacks;
      }

      private synchronized void cancel() {
         this.cancelled = true;
         this.callbacks.clear();
      }

      private synchronized boolean isCancelled() {
         return this.cancelled;
      }
   }
}


