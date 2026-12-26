package net.zaminmc.zaminshop.config.settings;

import net.zaminmc.zaminshop.data.DataManager;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class DatabaseSettings {
   private final DataManager.DatabaseType databaseType;
   private final String mysqlHost;
   private final int mysqlPort;
   private final String mysqlDatabase;
   private final String mysqlUser;
   private final String mysqlPassword;
   private final String playersTableName;
   private final Map<String, String> mysqlParameters;

   public DatabaseSettings(
      DataManager.DatabaseType databaseType,
      String mysqlHost,
      int mysqlPort,
      String mysqlDatabase,
      String mysqlUser,
      String mysqlPassword,
      String playersTableName,
      Map<String, String> mysqlParameters
   ) {
      this.databaseType = databaseType == null ? DataManager.DatabaseType.SQLITE : databaseType;
      this.mysqlHost = mysqlHost == null ? "localhost" : mysqlHost;
      this.mysqlPort = mysqlPort;
      this.mysqlDatabase = mysqlDatabase == null ? "db" : mysqlDatabase;
      this.mysqlUser = mysqlUser == null ? "root" : mysqlUser;
      this.mysqlPassword = mysqlPassword == null ? "" : mysqlPassword;
      this.playersTableName = playersTableName == null ? "players" : playersTableName;
      this.mysqlParameters = mysqlParameters == null
         ? Collections.<String, String>emptyMap()
         : Collections.unmodifiableMap(new LinkedHashMap<String, String>(mysqlParameters));
   }

   public DataManager.DatabaseType getDatabaseType() {
      return this.databaseType;
   }

   public String getMysqlHost() {
      return this.mysqlHost;
   }

   public int getMysqlPort() {
      return this.mysqlPort;
   }

   public String getMysqlDatabase() {
      return this.mysqlDatabase;
   }

   public String getMysqlUser() {
      return this.mysqlUser;
   }

   public String getMysqlPassword() {
      return this.mysqlPassword;
   }

   public String getPlayersTableName() {
      return this.playersTableName;
   }

   public Map<String, String> getMysqlParameters() {
      return this.mysqlParameters;
   }
}
