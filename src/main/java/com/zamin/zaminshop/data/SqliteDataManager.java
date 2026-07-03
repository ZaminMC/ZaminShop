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
      try (PreparedStatement statement = this.getConnection().prepareStatement("CREATE TABLE IF NOT EXISTS " + this.playersTableName + " (`id` INTEGER PRIMARY KEY, `uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `priceModifiers` TEXT NOT NULL, `preferences` TEXT NOT NULL DEFAULT '{}');")) {
         statement.executeUpdate();
      } catch (SQLException exception) {
         this.main.getLogger().log(Level.SEVERE, "Failed to initialize SQLite schema", exception);
      }

      this.ensurePreferencesColumn();

      try (PreparedStatement statement = this.getConnection().prepareStatement("CREATE TABLE IF NOT EXISTS " + this.favoritesTableName + " (`player_uuid` TEXT NOT NULL, `favorite_key` TEXT NOT NULL, `created_at` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY (`player_uuid`, `favorite_key`));")) {
         statement.executeUpdate();
      } catch (SQLException exception) {
         this.main.getLogger().log(Level.SEVERE, "Failed to initialize SQLite favorites schema", exception);
      }

      try (PreparedStatement statement = this.getConnection().prepareStatement("CREATE TABLE IF NOT EXISTS " + this.recentTransactionsTableName + " (`player_uuid` TEXT NOT NULL, `entry_index` INTEGER NOT NULL, `shop_id` TEXT NOT NULL, `item_id` TEXT NOT NULL, `action` TEXT NOT NULL, `amount` INTEGER NOT NULL, `price` REAL NOT NULL, `timestamp` INTEGER NOT NULL, PRIMARY KEY (`player_uuid`, `entry_index`));")) {
         statement.executeUpdate();
      } catch (SQLException exception) {
         this.main.getLogger().log(Level.SEVERE, "Failed to initialize SQLite recent transaction schema", exception);
      }

      this.setupCommerceSchema();
   }

   private void setupCommerceSchema() {
      String[] statements = new String[] {
         "CREATE TABLE IF NOT EXISTS " + this.commerceSchemaTableName + " (`version` INTEGER NOT NULL);",
         "CREATE TABLE IF NOT EXISTS " + this.commerceBalancesTableName + " (`player_uuid` TEXT NOT NULL, `currency_id` TEXT NOT NULL, `last_known_name` TEXT NOT NULL DEFAULT '', `balance_minor` INTEGER NOT NULL DEFAULT 0 CHECK (`balance_minor` >= 0), `updated_at` INTEGER NOT NULL, PRIMARY KEY (`player_uuid`, `currency_id`));",
         "CREATE TABLE IF NOT EXISTS " + this.commerceLedgerTableName + " (`entry_id` TEXT NOT NULL, `transaction_id` TEXT NOT NULL, `player_uuid` TEXT, `currency_id` TEXT NOT NULL, `amount_minor` INTEGER NOT NULL, `balance_after_minor` INTEGER, `entry_type` TEXT NOT NULL, `reference_type` TEXT NOT NULL, `reference_id` TEXT, `created_at` INTEGER NOT NULL, PRIMARY KEY (`entry_id`));",
         "CREATE INDEX IF NOT EXISTS `idx_commerce_ledger_transaction` ON " + this.commerceLedgerTableName + " (`transaction_id`);",
         "CREATE TABLE IF NOT EXISTS " + this.commerceTransactionsTableName + " (`transaction_id` TEXT NOT NULL, `module` TEXT NOT NULL, `operation` TEXT NOT NULL, `player_uuid` TEXT, `reference_id` TEXT, `state` TEXT NOT NULL, `detail` TEXT, `attempts` INTEGER NOT NULL DEFAULT 0, `version` INTEGER NOT NULL DEFAULT 0, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, PRIMARY KEY (`transaction_id`));",
         "CREATE INDEX IF NOT EXISTS `idx_commerce_transactions_state` ON " + this.commerceTransactionsTableName + " (`state`, `updated_at`);",
         "CREATE TABLE IF NOT EXISTS " + this.commerceWebhookOutboxTableName + " (`event_id` TEXT NOT NULL, `module` TEXT NOT NULL, `event_type` TEXT NOT NULL, `payload` TEXT NOT NULL, `state` TEXT NOT NULL, `attempts` INTEGER NOT NULL DEFAULT 0, `next_attempt_at` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, PRIMARY KEY (`event_id`));",
         "CREATE INDEX IF NOT EXISTS `idx_webhook_outbox_due` ON " + this.commerceWebhookOutboxTableName + " (`state`, `next_attempt_at`);"
      };

      for (String sql : statements) {
         try (PreparedStatement statement = this.getConnection().prepareStatement(sql)) {
            statement.executeUpdate();
         } catch (SQLException exception) {
            this.main.getLogger().log(Level.SEVERE, "Failed to initialize SQLite commerce schema", exception);
            return;
         }
      }

      try (PreparedStatement statement = this.getConnection().prepareStatement("INSERT INTO " + this.commerceSchemaTableName + " (`version`) SELECT 2 WHERE NOT EXISTS (SELECT 1 FROM " + this.commerceSchemaTableName + ");")) {
         statement.executeUpdate();
      } catch (SQLException exception) {
         this.main.getLogger().log(Level.SEVERE, "Failed to record SQLite commerce schema version", exception);
      }
      try (PreparedStatement statement = this.getConnection().prepareStatement("UPDATE " + this.commerceSchemaTableName + " SET `version`=2 WHERE `version`<2")) {
         statement.executeUpdate();
      } catch (SQLException exception) {
         this.main.getLogger().log(Level.SEVERE, "Failed to update SQLite commerce schema version", exception);
      }
   }

   private void addColumnIfMissing(String sql) {
      try (PreparedStatement statement = this.getConnection().prepareStatement(sql)) {
         statement.executeUpdate();
      } catch (SQLException ignored) {
      }
   }

   private void ensurePreferencesColumn() {
      try (PreparedStatement statement = this.getConnection().prepareStatement("ALTER TABLE " + this.playersTableName + " ADD COLUMN `preferences` TEXT NOT NULL DEFAULT '{}'")) {
         statement.executeUpdate();
      } catch (SQLException ignored) {
      }
   }

   public void open() {
      try {
         Class.forName("org.sqlite.JDBC");
         if (!this.main.getDataFolder().exists() && !this.main.getDataFolder().mkdirs()) {
            throw new SQLException("Could not create plugin data directory: " + this.main.getDataFolder());
         }
         File legacyDataDirectory = new File(this.main.getDataFolder(), "playerdata");
         File playerDataDirectory = legacyDataDirectory.isDirectory() ? legacyDataDirectory : new File(this.main.getDataFolder(), "data");
         if (!playerDataDirectory.exists() && !playerDataDirectory.mkdirs()) {
            throw new SQLException("Could not create player data directory: " + playerDataDirectory);
         }
         this.connection = DriverManager.getConnection("jdbc:sqlite:" + playerDataDirectory.getPath() + File.separator + this.fileBackendName + ".db");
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

