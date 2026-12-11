package net.zaminmc.zaminshop.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.google.gson.Gson;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import java.io.File;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DatabaseManagerHardeningTest {

   @TempDir
   Path tempDir;

   private ZaminShopPlugin plugin;

   @BeforeEach
   void setUp() {
      Settings.databaseTableNamePlayers = "players";
      this.plugin = mock(ZaminShopPlugin.class);
      when(this.plugin.getLogger()).thenReturn(Logger.getLogger("DatabaseManagerHardeningTest"));
      when(this.plugin.getDataFolder()).thenReturn(this.tempDir.toFile());
      when(this.plugin.getGson()).thenReturn(new Gson());
   }

   @Test
   void sqliteEnablesWalAndBusyTimeout() throws Exception {
      SqliteDataManager sqlite = new SqliteDataManager(this.plugin);
      sqlite.open();

      Connection connection = sqlite.getConnection();
      assertNotNull(connection);
      assertFalse(connection.isClosed());

      try (Statement statement = connection.createStatement()) {
         try (ResultSet rs = statement.executeQuery("PRAGMA journal_mode;")) {
            assertTrue(rs.next());
            assertEquals("wal", rs.getString(1).toLowerCase());
         }

         try (ResultSet rs = statement.executeQuery("PRAGMA busy_timeout;")) {
            assertTrue(rs.next());
            assertEquals(5000, rs.getInt(1));
         }
      }

      sqlite.shutdown();
   }

   @Test
   void sqliteReconnectsWhenConnectionClosed() throws Exception {
      SqliteDataManager sqlite = new SqliteDataManager(this.plugin);
      sqlite.open();

      Connection originalConnection = sqlite.getConnection();
      assertNotNull(originalConnection);
      assertFalse(originalConnection.isClosed());

      // Explicitly simulate dropped connection
      originalConnection.close();
      assertTrue(originalConnection.isClosed());

      // ensureConnection via getConnection should re-open
      Connection reconnected = sqlite.getConnection();
      assertNotNull(reconnected);
      assertFalse(reconnected.isClosed());

      // Setup should run cleanly on the re-established connection
      sqlite.setup();

      sqlite.shutdown();
   }
}
