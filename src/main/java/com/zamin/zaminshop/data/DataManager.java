package com.zamin.zaminshop.data;

import com.google.gson.reflect.TypeToken;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.service.modifier.command.CommandPriceModifiers;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.service.player.PlayerPreferences;
import com.zamin.zaminshop.util.BackgroundExecutors;
import org.bukkit.entity.Player;

public abstract class DataManager {
   protected ZaminShopPlugin main;
   protected String playersTableName;
   protected String favoritesTableName = "favorite_entries";
   protected String recentTransactionsTableName = "recent_transactions";
   protected String fileBackendName = "database";
   protected Connection connection = null;
   protected ExecutorService executorService;
   private long lastValidation;

   public DataManager(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.playersTableName = Settings.databaseTableNamePlayers;
      this.executorService = BackgroundExecutors.newSingleThreadExecutor("ZaminShop-Database");
      this.lastValidation = System.currentTimeMillis();
   }

   public abstract void setup();

   public abstract void open();

   public void close() {
      try {
         if (this.connection == null || this.connection.isClosed()) {
            return;
         }

         this.connection.close();
      } catch (SQLException exception) {
         this.main.getLogger().log(Level.WARNING, "Failed to close " + this.fileBackendName + " connection cleanly.", exception);
      }

   }

   public void shutdown() {
      this.executorService.shutdown();

      try {
         if (!this.executorService.awaitTermination(5L, TimeUnit.SECONDS)) {
            this.executorService.shutdownNow();
         }
      } catch (InterruptedException exception) {
         this.executorService.shutdownNow();
         Thread.currentThread().interrupt();
      }

      this.close();
   }

   public Connection getConnection() {
      try {
         if (this.connection == null || this.connection.isClosed()) {
            this.open();
         }

         if (System.currentTimeMillis() - this.lastValidation >= 5000L) {
            try (PreparedStatement validationStatement = this.connection.prepareStatement("SELECT 1")) {
               validationStatement.executeQuery();
            }

            this.lastValidation = System.currentTimeMillis();
         }
      } catch (SQLException exception) {
         this.main.getLogger().log(Level.WARNING, "Database connection validation failed. Reopening the connection.", exception);
         this.open();
      }

      return this.connection;
   }

   protected void executeUpdateAsync(String sql, StatementBinder binder, String failureContext) {
      this.executeAsync(() -> {
         try (PreparedStatement statement = this.getConnection().prepareStatement(sql)) {
            if (binder != null) {
               binder.bind(statement);
            }

            statement.executeUpdate();
         } catch (SQLException exception) {
            this.main.getLogger().log(Level.SEVERE, "Failed to execute database update: " + failureContext, exception);
         }
      });
   }

   public void executeAsync(Runnable task) {
      this.executorService.submit(task);
   }

   public String getFavoritesTableName() {
      return this.favoritesTableName;
   }

   public String getRecentTransactionsTableName() {
      return this.recentTransactionsTableName;
   }

   protected PlayerData getPlayerDataFromResult(ResultSet resultSet) throws SQLException {
      CommandPriceModifiers modifiers = (CommandPriceModifiers)this.main.getGson().fromJson(resultSet.getString("priceModifiers"), (new TypeToken<CommandPriceModifiers>() {
      }).getType());
      String rawPreferences = resultSet.getString("preferences");
      PlayerPreferences preferences = rawPreferences == null || rawPreferences.trim().isEmpty()
            ? PlayerPreferences.createDefaults()
            : (PlayerPreferences)this.main.getGson().fromJson(rawPreferences, PlayerPreferences.class);
      return new PlayerData(UUID.fromString(resultSet.getString("uuid")), resultSet.getString("name"), modifiers, preferences);
   }

   public void loadPlayerData(Player player, Callback<PlayerData> callback) {
      this.executorService.submit(() -> {
         String sql = "SELECT * FROM " + this.playersTableName + " WHERE uuid=?";

         try (PreparedStatement statement = this.getConnection().prepareStatement(sql)) {
            statement.setString(1, String.valueOf(player.getUniqueId()));

            try (ResultSet resultSet = statement.executeQuery()) {
               if (!resultSet.next()) {
                  callback.onSuccess(this.main.getPlayerManager().registerPlayer(player));
               } else {
                  callback.onSuccess(this.getPlayerDataFromResult(resultSet));
               }
            }
         } catch (SQLException exception) {
            this.main.getLogger().log(Level.SEVERE, "Failed to load player data for " + player.getName(), exception);
            callback.onFailure(null);
         }
      });
   }

   public void retrievePlayerData(String playerName, Callback<PlayerData> callback) {
      this.executorService.submit(() -> {
         String sql = "SELECT * FROM " + this.playersTableName + " WHERE name=?";

         try (PreparedStatement statement = this.getConnection().prepareStatement(sql)) {
            statement.setString(1, playerName);

            try (ResultSet resultSet = statement.executeQuery()) {
               if (!resultSet.next()) {
                  callback.onSuccess(null);
               } else {
                  callback.onSuccess(this.getPlayerDataFromResult(resultSet));
               }
            }
         } catch (SQLException exception) {
            this.main.getLogger().log(Level.SEVERE, "Failed to retrieve player data for name " + playerName, exception);
            callback.onFailure(null);
         }
      });
   }

   public void registerPlayerData(PlayerData playerData) {
      String sql = "INSERT INTO " + this.playersTableName + "(uuid, name, priceModifiers, preferences) VALUES (?, ?, ?, ?)";
      String priceModifiersJson = this.main.getGson().toJson(playerData.getPriceModifiers());
      String preferencesJson = this.main.getGson().toJson(playerData.getPreferences());
      this.executeUpdateAsync(sql, (statement) -> {
         statement.setString(1, playerData.getId().toString());
         statement.setString(2, playerData.getName());
         statement.setString(3, priceModifiersJson);
         statement.setString(4, preferencesJson);
      }, "register player " + playerData.getId());
   }

   public void savePlayerData(PlayerData playerData) {
      String sql = "UPDATE " + this.playersTableName + " SET name=?, priceModifiers=?, preferences=? WHERE uuid=?";
      String priceModifiersJson = this.main.getGson().toJson(playerData.getPriceModifiers());
      String preferencesJson = this.main.getGson().toJson(playerData.getPreferences());
      this.executeUpdateAsync(sql, (statement) -> {
         statement.setString(1, playerData.getName());
         statement.setString(2, priceModifiersJson);
         statement.setString(3, preferencesJson);
         statement.setString(4, playerData.getId().toString());
      }, "save player " + playerData.getId());
   }

   @FunctionalInterface
   protected interface StatementBinder {
      void bind(PreparedStatement statement) throws SQLException;
   }

   public static enum DatabaseType {
      MYSQL,
      SQLITE
   }
}


