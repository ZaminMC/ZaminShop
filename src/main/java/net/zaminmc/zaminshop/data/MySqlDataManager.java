package net.zaminmc.zaminshop.data;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import org.bukkit.Bukkit;

public class MySqlDataManager extends DataManager {
   public MySqlDataManager(ZaminShopPlugin plugin) {
      super(plugin);
   }

   @Override
   public Connection getConnection() {
      this.ensureConnection();
      return super.getConnection();
   }

   @Override
   public void setup() {
      this.ensureConnection();
      try (PreparedStatement statement = this.getConnection().prepareStatement("CREATE TABLE IF NOT EXISTS " + this.playersTableName + " (`id` int(11) NOT NULL AUTO_INCREMENT, `uuid` char(36) CHARACTER SET utf8 NOT NULL, `name` varchar(64) CHARACTER SET utf8 NOT NULL, `priceModifiers` TEXT NOT NULL, `preferences` TEXT NOT NULL, PRIMARY KEY (`id`));")) {
         statement.executeUpdate();
      } catch (SQLException exception) {
         this.main.getLogger().log(Level.SEVERE, "Failed to initialize MySQL schema", exception);
      }

      this.ensurePreferencesColumn();
      this.ensurePlayerNameCapacity();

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

      this.setupCommerceSchema();
   }

   private void setupCommerceSchema() {
      String[] statements = new String[] {
         "CREATE TABLE IF NOT EXISTS " + this.commerceSchemaTableName + " (`version` int(11) NOT NULL);",
         "CREATE TABLE IF NOT EXISTS " + this.commerceBalancesTableName + " (`player_uuid` char(36) NOT NULL, `currency_id` varchar(64) NOT NULL, `last_known_name` varchar(64) NOT NULL DEFAULT '', `balance_minor` BIGINT NOT NULL DEFAULT 0, `updated_at` BIGINT NOT NULL, PRIMARY KEY (`player_uuid`, `currency_id`), CHECK (`balance_minor` >= 0));",
         "CREATE TABLE IF NOT EXISTS " + this.commerceLedgerTableName + " (`entry_id` char(36) NOT NULL, `transaction_id` char(36) NOT NULL, `player_uuid` char(36), `currency_id` varchar(64) NOT NULL, `amount_minor` BIGINT NOT NULL, `balance_after_minor` BIGINT, `entry_type` varchar(32) NOT NULL, `reference_type` varchar(32) NOT NULL, `reference_id` varchar(64), `created_at` BIGINT NOT NULL, PRIMARY KEY (`entry_id`), KEY `idx_commerce_ledger_transaction` (`transaction_id`));",
         "CREATE TABLE IF NOT EXISTS " + this.commerceTransactionsTableName + " (`transaction_id` char(36) NOT NULL, `module` varchar(32) NOT NULL, `operation` varchar(48) NOT NULL, `player_uuid` char(36), `reference_id` varchar(64), `state` varchar(32) NOT NULL, `detail` TEXT, `attempts` int(11) NOT NULL DEFAULT 0, `version` BIGINT NOT NULL DEFAULT 0, `created_at` BIGINT NOT NULL, `updated_at` BIGINT NOT NULL, PRIMARY KEY (`transaction_id`), KEY `idx_commerce_transactions_state` (`state`, `updated_at`));",
         "CREATE TABLE IF NOT EXISTS " + this.commerceWebhookOutboxTableName + " (`event_id` char(36) NOT NULL, `module` varchar(32) NOT NULL, `event_type` varchar(64) NOT NULL, `payload` MEDIUMTEXT NOT NULL, `state` varchar(32) NOT NULL, `attempts` int(11) NOT NULL DEFAULT 0, `next_attempt_at` BIGINT NOT NULL, `created_at` BIGINT NOT NULL, `updated_at` BIGINT NOT NULL, PRIMARY KEY (`event_id`), KEY `idx_webhook_outbox_due` (`state`, `next_attempt_at`));"
      };

      for (String sql : statements) {
         try (PreparedStatement statement = this.getConnection().prepareStatement(sql)) {
            statement.executeUpdate();
         } catch (SQLException exception) {
            this.main.getLogger().log(Level.SEVERE, "Failed to initialize MySQL commerce schema", exception);
            return;
         }
      }

      try (PreparedStatement statement = this.getConnection().prepareStatement("INSERT INTO " + this.commerceSchemaTableName + " (`version`) SELECT 2 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM " + this.commerceSchemaTableName + ");")) {
         statement.executeUpdate();
      } catch (SQLException exception) {
         this.main.getLogger().log(Level.SEVERE, "Failed to record MySQL commerce schema version", exception);
      }
      try (PreparedStatement statement = this.getConnection().prepareStatement("UPDATE " + this.commerceSchemaTableName + " SET `version`=2 WHERE `version`<2")) {
         statement.executeUpdate();
      } catch (SQLException exception) {
         this.main.getLogger().log(Level.SEVERE, "Failed to update MySQL commerce schema version", exception);
      }
   }

   private void addColumnIfMissing(String sql) {
      try (PreparedStatement statement = this.getConnection().prepareStatement(sql)) {
         statement.executeUpdate();
      } catch (SQLException ignored) {
      }
   }

   private void ensurePreferencesColumn() {
      try (PreparedStatement statement = this.getConnection().prepareStatement("ALTER TABLE " + this.playersTableName + " ADD COLUMN `preferences` TEXT NOT NULL")) {
         statement.executeUpdate();
      } catch (SQLException ignored) {
      }
   }

   /**
    * Expands older schemas so Floodgate prefixes and future platform usernames
    * cannot make player registration fail.
    */
   private void ensurePlayerNameCapacity() {
      try (PreparedStatement statement = this.getConnection().prepareStatement("ALTER TABLE " + this.playersTableName + " MODIFY COLUMN `name` varchar(64) CHARACTER SET utf8 NOT NULL")) {
         statement.executeUpdate();
      } catch (SQLException exception) {
         this.main.getLogger().log(Level.WARNING, "Could not verify the player name column width. Bedrock names may be truncated by this MySQL schema.", exception);
      }
   }

   /**
    * Ensures the MySQL connection is open and responsive.
    * MySQL servers may drop idle connections after wait_timeout expires,
    * or network interruptions may sever the TCP socket. We validate the connection
    * with a 3-second timeout and reconnect if dropped or invalid.
    */
   private void ensureConnection() {
      try {
         boolean needsReconnect;
         try {
            needsReconnect = this.connection == null || this.connection.isClosed() || !this.connection.isValid(3);
         } catch (SQLException checkError) {
            needsReconnect = true;
         }

         if (needsReconnect) {
            this.openConnection();
            this.main.getLogger().warning("MySQL database connection restored.");
         }
      } catch (Exception exception) {
         this.main.getLogger().log(Level.SEVERE, "Could not restore the MySQL database connection; operations will retry.", exception);
      }
   }

   public void open() {
      try {
         this.openConnection();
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

   @Override
   protected void openConnection() throws SQLException, ClassNotFoundException {
      this.loadDriver();
      if (this.connection != null) {
         try {
            this.connection.close();
         } catch (SQLException ignored) {
         }
      }

      StringBuilder jdbcUrl = new StringBuilder("jdbc:mysql://" + Settings.databaseMySQLHost + ":" + Settings.databaseMySQLPort + "/" + Settings.databaseMySQLDatabase + "?characterEncoding=utf8&useSSL=false");

      // Default connection parameters to ensure automatic recovery and prevent indefinite hangs
      // on stalled sockets or network partitions. Custom parameters from configuration override defaults.
      Map<String, String> parameters = new LinkedHashMap<>();
      parameters.put("autoReconnect", "true");
      parameters.put("connectTimeout", "5000");
      parameters.put("socketTimeout", "30000");
      if (Settings.databaseMySQLParameters != null) {
         parameters.putAll(Settings.databaseMySQLParameters);
      }

      for (Map.Entry<String, String> parameter : parameters.entrySet()) {
         jdbcUrl.append("&").append(parameter.getKey()).append("=").append(parameter.getValue());
      }

      this.connection = DriverManager.getConnection(jdbcUrl.toString(), Settings.databaseMySQLUser, Settings.databaseMySQLPassword);
   }

   private void loadDriver() throws ClassNotFoundException {
      try {
         Class.forName("com.mysql.cj.jdbc.Driver");
      } catch (ClassNotFoundException modernDriverMissing) {
         Class.forName("com.mysql.jdbc.Driver");
      }
   }
}
