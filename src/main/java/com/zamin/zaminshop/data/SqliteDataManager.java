package com.zamin.zaminshop.data;

import java.io.File;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.logging.Level;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import org.bukkit.Bukkit;

public class SqliteDataManager extends DataManager {
   public SqliteDataManager(ZaminShopPlugin plugin) {
      super(plugin);
   }

   public void setup() {
      try (PreparedStatement statement = this.getConnection().prepareStatement("CREATE TABLE IF NOT EXISTS " + this.playersTableName + " (`id` INTEGER PRIMARY KEY, `uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `priceModifiers` TEXT NOT NULL);")) {
         statement.executeUpdate();
      } catch (SQLException exception) {
         this.main.getLogger().log(Level.SEVERE, "Failed to initialize SQLite schema", exception);
      }

   }

   public void open() {
      try {
         Class.forName("org.sqlite.JDBC");
         String dataFolderPath = this.main.getDataFolder().getPath();
         this.connection = DriverManager.getConnection("jdbc:sqlite:" + dataFolderPath + File.separator + this.fileBackendName + ".db");
      } catch (SQLException exception) {
         this.main.severe("ZaminShop disabled because the SQLite connection failed.");
         Bukkit.getServer().getPluginManager().disablePlugin(this.main);
         this.main.getLogger().log(Level.SEVERE, "SQLite connection error", exception);
      } catch (ClassNotFoundException exception) {
         this.main.severe("ZaminShop disabled because the SQLite JDBC driver is missing.");
         Bukkit.getServer().getPluginManager().disablePlugin(this.main);
         this.main.getLogger().log(Level.SEVERE, "SQLite driver missing", exception);
      }

   }
}


