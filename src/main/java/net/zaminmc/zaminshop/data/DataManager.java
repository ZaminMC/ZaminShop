package net.zaminmc.zaminshop.data;

import com.google.gson.reflect.TypeToken;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.regex.Pattern;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.service.modifier.command.CommandPriceModifiers;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.service.player.PlayerPreferences;
import net.zaminmc.zaminshop.util.BackgroundExecutors;
import org.bukkit.entity.Player;

public abstract class DataManager {
   private static final Pattern SQL_IDENTIFIER = Pattern.compile("[A-Za-z0-9_]+");
   protected ZaminShopPlugin main;
   protected String playersTableName;
   protected String favoritesTableName = "favorite_entries";
   protected String recentTransactionsTableName = "recent_transactions";
   protected String commerceBalancesTableName = "commerce_balances";
   protected String commerceLedgerTableName = "commerce_ledger";
   protected String commerceSchemaTableName = "commerce_schema_version";
   protected String commerceTransactionsTableName = "commerce_transactions";
   protected String commerceWebhookOutboxTableName = "commerce_webhook_outbox";
   protected String fileBackendName = "database";
   protected Connection connection = null;
   protected ScheduledExecutorService executorService;
   private volatile long lastValidation;

   public DataManager(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.playersTableName = requireSafeSqlIdentifier(Settings.databaseTableNamePlayers, "database.tableNames.players");
      this.favoritesTableName = requireSafeSqlIdentifier(this.favoritesTableName, "favorites table");
      this.recentTransactionsTableName = requireSafeSqlIdentifier(this.recentTransactionsTableName, "recent transactions table");
      this.commerceBalancesTableName = requireSafeSqlIdentifier(this.commerceBalancesTableName, "commerce balances table");
      this.commerceLedgerTableName = requireSafeSqlIdentifier(this.commerceLedgerTableName, "commerce ledger table");
      this.commerceSchemaTableName = requireSafeSqlIdentifier(this.commerceSchemaTableName, "commerce schema table");
      this.commerceTransactionsTableName = requireSafeSqlIdentifier(this.commerceTransactionsTableName, "commerce transactions table");
      this.commerceWebhookOutboxTableName = requireSafeSqlIdentifier(this.commerceWebhookOutboxTableName, "commerce webhook outbox table");
      this.executorService = BackgroundExecutors.newSingleThreadScheduler("ZaminShop-Database");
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
            // Runtime reconnects must not disable the plugin from the database
            // thread; only the startup open() is allowed to fail fast.
            this.tryReopen();
         }

         if (System.currentTimeMillis() - this.lastValidation >= 5000L) {
            try (PreparedStatement validationStatement = this.connection.prepareStatement("SELECT 1")) {
               validationStatement.executeQuery();
            }

            this.lastValidation = System.currentTimeMillis();
         }
      } catch (SQLException exception) {
         this.main.getLogger().log(Level.WARNING, "Database connection validation failed. Reopening the connection.", exception);
         this.tryReopen();
      }

      return this.connection;
   }

   /**
    * Reopens the connection after a mid-runtime failure. The plugin keeps
    * running with logged database errors instead of being disabled from an
    * async thread, which Bukkit does not allow.
    */
   private void tryReopen() {
      try {
         this.openConnection();
         this.lastValidation = System.currentTimeMillis();
         this.main.getLogger().warning("Database connection restored.");
      } catch (Exception exception) {
         this.main.getLogger().log(Level.SEVERE, "Could not restore the " + this.fileBackendName + " connection; database operations will retry.", exception);
      }
   }

   /** Reconnects without startup side effects; backends override when their open path can fail fast. */
   protected void openConnection() throws Exception {
      this.open();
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

   /**
    * Runs a database operation on the serialized connection owner.
    *
    * <p>The returned future is completed on the database thread. Callers that
    * interact with Bukkit after completion must explicitly return to the
    * appropriate server or entity thread.</p>
    *
    * @param task database operation
    * @param <T> result type
    * @return future completed with the operation result
    */
   public <T> CompletableFuture<T> submit(DatabaseTask<T> task) {
      CompletableFuture<T> future = new CompletableFuture<T>();
      if (task == null || this.executorService.isShutdown()) {
         future.completeExceptionally(new IllegalStateException("Database executor is unavailable"));
         return future;
      }

      this.executorService.submit(() -> {
         try {
            future.complete(task.execute(this.getConnection()));
         } catch (Throwable error) {
            future.completeExceptionally(error);
         }
      });
      return future;
   }

   /**
    * Runs a database operation inside a JDBC transaction on the serialized
    * connection owner.
    *
    * @param task transactional database operation
    * @param <T> result type
    * @return future completed after commit or rollback
    */
   public <T> CompletableFuture<T> submitTransaction(DatabaseTask<T> task) {
      return this.submit(connection -> {
         boolean previousAutoCommit = connection.getAutoCommit();
         connection.setAutoCommit(false);

         try {
            T result = task.execute(connection);
            connection.commit();
            return result;
         } catch (Exception error) {
            try {
               connection.rollback();
            } catch (SQLException rollbackError) {
               error.addSuppressed(rollbackError);
            }
            throw error;
         } finally {
            connection.setAutoCommit(previousAutoCommit);
         }
      });
   }

   /**
    * Runs work on the serialized database executor and waits for completion.
    * Shutdown paths use this to drain coalesced writes without accessing the
    * shared JDBC connection from the server thread.
    *
    * @param task database work to complete
    * @return {@code true} when the task completed successfully
    */
   public boolean executeAndWait(Runnable task) {
      if (task == null || this.executorService.isShutdown()) {
         return false;
      }

      Future<?> future = this.executorService.submit(task);
      try {
         future.get();
         return true;
      } catch (InterruptedException exception) {
         Thread.currentThread().interrupt();
         return false;
      } catch (ExecutionException exception) {
         this.main.getLogger().log(Level.SEVERE, "A serialized database task failed.", exception.getCause());
         return false;
      }
   }

   /**
    * Schedules database work on the same serialized executor used by immediate queries.
    * This allows write-heavy services to coalesce bursts without introducing concurrent
    * access to the shared JDBC connection.
    *
    * @param task database work
    * @param delayMillis delay before execution in milliseconds
    */
   public void scheduleAsync(Runnable task, long delayMillis) {
      this.executorService.schedule(task, Math.max(0L, delayMillis), TimeUnit.MILLISECONDS);
   }

   public String getFavoritesTableName() {
      return this.favoritesTableName;
   }

   public String getRecentTransactionsTableName() {
      return this.recentTransactionsTableName;
   }

   public String getCommerceBalancesTableName() {
      return this.commerceBalancesTableName;
   }

   public String getCommerceLedgerTableName() {
      return this.commerceLedgerTableName;
   }

   public String getCommerceSchemaTableName() {
      return this.commerceSchemaTableName;
   }

   public String getCommerceTransactionsTableName() {
      return this.commerceTransactionsTableName;
   }

   public String getWebhookOutboxTableName() {
      return this.commerceWebhookOutboxTableName;
   }

   static String requireSafeSqlIdentifier(String identifier, String settingName) {
      if (identifier == null || !SQL_IDENTIFIER.matcher(identifier).matches()) {
         throw new IllegalArgumentException(settingName + " must contain only letters, numbers, and underscores.");
      }

      return identifier;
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
                  callback.onSuccess(null);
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

   /**
    * Database work executed while the caller owns the serialized connection.
    *
    * @param <T> operation result
    */
   @FunctionalInterface
   public interface DatabaseTask<T> {
      T execute(Connection connection) throws Exception;
   }

   public static enum DatabaseType {
      MYSQL,
      SQLITE
   }
}


