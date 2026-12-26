package net.zaminmc.zaminshop.config.settings;

public final class LoggingSettings {
   private final boolean logToConsole;
   private final boolean logToFile;
   private final boolean transactionAuditEnabled;
   private final boolean transactionAuditLogSuccess;
   private final boolean transactionAuditLogFailures;
   private final boolean transactionAuditIncludeInventorySummary;
   private final String dateFormat;
   private final String buyCommandFormat;
   private final String buyEnchantmentFormat;
   private final String buyPermissionFormat;
   private final String buyItemFormat;
   private final String sellItemFormat;
   private final String sellAllFormat;

   public LoggingSettings(
      boolean logToConsole,
      boolean logToFile,
      boolean transactionAuditEnabled,
      boolean transactionAuditLogSuccess,
      boolean transactionAuditLogFailures,
      boolean transactionAuditIncludeInventorySummary,
      String dateFormat,
      String buyCommandFormat,
      String buyEnchantmentFormat,
      String buyPermissionFormat,
      String buyItemFormat,
      String sellItemFormat,
      String sellAllFormat
   ) {
      this.logToConsole = logToConsole;
      this.logToFile = logToFile;
      this.transactionAuditEnabled = transactionAuditEnabled;
      this.transactionAuditLogSuccess = transactionAuditLogSuccess;
      this.transactionAuditLogFailures = transactionAuditLogFailures;
      this.transactionAuditIncludeInventorySummary = transactionAuditIncludeInventorySummary;
      this.dateFormat = dateFormat == null ? "yyyy/MM/dd HH:mm:ss" : dateFormat;
      this.buyCommandFormat = buyCommandFormat == null ? "" : buyCommandFormat;
      this.buyEnchantmentFormat = buyEnchantmentFormat == null ? "" : buyEnchantmentFormat;
      this.buyPermissionFormat = buyPermissionFormat == null ? "" : buyPermissionFormat;
      this.buyItemFormat = buyItemFormat == null ? "" : buyItemFormat;
      this.sellItemFormat = sellItemFormat == null ? "" : sellItemFormat;
      this.sellAllFormat = sellAllFormat == null ? "" : sellAllFormat;
   }

   public boolean isLogToConsole() {
      return this.logToConsole;
   }

   public boolean isLogToFile() {
      return this.logToFile;
   }

   public boolean isTransactionAuditEnabled() {
      return this.transactionAuditEnabled;
   }

   public boolean isTransactionAuditLogSuccess() {
      return this.transactionAuditLogSuccess;
   }

   public boolean isTransactionAuditLogFailures() {
      return this.transactionAuditLogFailures;
   }

   public boolean isTransactionAuditIncludeInventorySummary() {
      return this.transactionAuditIncludeInventorySummary;
   }

   public String getDateFormat() {
      return this.dateFormat;
   }

   public String getBuyCommandFormat() {
      return this.buyCommandFormat;
   }

   public String getBuyEnchantmentFormat() {
      return this.buyEnchantmentFormat;
   }

   public String getBuyPermissionFormat() {
      return this.buyPermissionFormat;
   }

   public String getBuyItemFormat() {
      return this.buyItemFormat;
   }

   public String getSellItemFormat() {
      return this.sellItemFormat;
   }

   public String getSellAllFormat() {
      return this.sellAllFormat;
   }
}
