package com.zamin.zaminshop.data;

import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Map;
import java.util.logging.Level;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Settings;
import org.bukkit.Bukkit;

public class MySqlDataManager extends DataManager {
   public MySqlDataManager(ZaminShopPlugin plugin) {
      super(plugin);
   }

   public void setup() {
      try (PreparedStatement statement = this.getConnection().prepareStatement("CREATE TABLE IF NOT EXISTS " + this.playersTableName + " (`id` int(11) NOT NULL AUTO_INCREMENT, `uuid` char(36) CHARACTER SET utf8 NOT NULL, `name` varchar(16) CHARACTER SET utf8 NOT NULL, `priceModifiers` TEXT NOT NULL, `preferences` TEXT NOT NULL, PRIMARY KEY (`id`));")) {
         statement.executeUpdate();
      } catch (SQLException exception) {
         this.main.getLogger().log(Level.SEVERE, "Failed to initialize MySQL schema", exception);
      }

      this.ensurePreferencesColumn();

      try (PreparedStatement statement = this.getConnection().prepareStatement("CREATE TABLE IF NOT EXISTS " + this.favoritesTableName + " (`player_uuid` char(36) CHARACTER SET utf8 NOT NULL, `favorite_key` varchar(255) CHARACTER SET utf8 NOT NULL, `created_at` BIGINT NOT NULL DEFAULT 0, PRIMARY KEY (`player_uuid`, `favorite_key`));")) {
         statement.executeUpdate();
      } catch (SQLException exception) {
         this.main.getLogger().log(Level.SEVERE, "Failed to initialize MySQL favorites schema", exception);
      }

      try (PreparedStatement statement = this.getConnection().prepareStatement("CREATE TABLE IF NOT EXISTS " + this.recentTransactionsTableName + " (`player_uuid` char(36) CHARACTER SET utf8 NOT NULL, `entry_index` int(11) NOT NULL, `shop_id` varchar(255) CHARACTER SET utf8 NOT NULL, `item_id` varchar(255) CHARACTER SET utf8 NOT NULL, `action` varchar(16) CHARACTER SET utf8 NOT NULL, `amount` int(11) NOT NULL, `price` DOUBLE NOT NULL, `timestamp` BIGINT NOT NULL, PRIMARY KEY (`player_uuid`, `entry_index`));")) {
         statement.executeUpdate();
      } catch (SQLException exception) {
         this.main.getLogger().log(Level.SEVERE, "Failed to initialize MySQL recent transaction schema", exception);
      }

   }

   private void ensurePreferencesColumn() {
      try (PreparedStatement statement = this.getConnection().prepareStatement("ALTER TABLE " + this.playersTableName + " ADD COLUMN `preferences` TEXT NOT NULL")) {
         statement.executeUpdate();
      } catch (SQLException ignored) {
      }
   }

   public void open() {
      try {
         Class.forName("com.mysql.jdbc.Driver");
         StringBuilder jdbcUrl = new StringBuilder("jdbc:mysql://" + Settings.databaseMySQLHost + ":" + Settings.databaseMySQLPort + "/" + Settings.databaseMySQLDatabase + "?characterEncoding=utf8&autoReconnect=true&useSSL=false");

         for(Map.Entry<String, String> parameter : Settings.databaseMySQLParameters.entrySet()) {
            jdbcUrl.append("&").append(parameter.getKey()).append("=").append(parameter.getValue());
         }

         this.connection = DriverManager.getConnection(jdbcUrl.toString(), Settings.databaseMySQLUser, Settings.databaseMySQLPassword);
      } catch (SQLException exception) {
         this.main.severe("ZaminShop disabled because the MySQL connection failed.");
         Bukkit.getServer().getPluginManager().disablePlugin(this.main);
         this.main.getLogger().log(Level.SEVERE, "MySQL connection error", exception);
      } catch (ClassNotFoundException exception) {
         this.main.severe("ZaminShop disabled because the MySQL JDBC driver is missing.");
         Bukkit.getServer().getPluginManager().disablePlugin(this.main);
         this.main.getLogger().log(Level.SEVERE, "MySQL driver missing", exception);
      }

   }
}


