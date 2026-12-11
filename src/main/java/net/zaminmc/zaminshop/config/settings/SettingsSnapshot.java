package net.zaminmc.zaminshop.config.settings;

public final class SettingsSnapshot {
   private final CommandSettings commandSettings;
   private final MenuSettings menuSettings;
   private final ShopDefaultsSettings shopDefaultsSettings;
   private final SafetySettings safetySettings;
   private final EconomySettings economySettings;
   private final WebhookSettings webhookSettings;
   private final LanguageSettings languageSettings;
   private final BlockLinkSettings blockLinkSettings;
   private final IntegrationSettings integrationSettings;
   private final DebugSettings debugSettings;
   private final DatabaseSettings databaseSettings;
   private final FormattingSettings formattingSettings;
   private final LoggingSettings loggingSettings;
   private final DiagnosticsSettings diagnosticsSettings;
   private final ItemMatchingSettings itemMatchingSettings;

   public SettingsSnapshot(
      CommandSettings commandSettings,
      MenuSettings menuSettings,
      ShopDefaultsSettings shopDefaultsSettings,
      SafetySettings safetySettings,
      EconomySettings economySettings,
      WebhookSettings webhookSettings,
      LanguageSettings languageSettings,
      BlockLinkSettings blockLinkSettings,
      IntegrationSettings integrationSettings,
      DebugSettings debugSettings,
      DatabaseSettings databaseSettings,
      FormattingSettings formattingSettings,
      LoggingSettings loggingSettings,
      DiagnosticsSettings diagnosticsSettings,
      ItemMatchingSettings itemMatchingSettings
   ) {
      this.commandSettings = commandSettings;
      this.menuSettings = menuSettings;
      this.shopDefaultsSettings = shopDefaultsSettings;
      this.safetySettings = safetySettings;
      this.economySettings = economySettings;
      this.webhookSettings = webhookSettings;
      this.languageSettings = languageSettings;
      this.blockLinkSettings = blockLinkSettings;
      this.integrationSettings = integrationSettings;
      this.debugSettings = debugSettings;
      this.databaseSettings = databaseSettings;
      this.formattingSettings = formattingSettings;
      this.loggingSettings = loggingSettings;
      this.diagnosticsSettings = diagnosticsSettings;
      this.itemMatchingSettings = itemMatchingSettings;
   }

   public CommandSettings getCommandSettings() {
      return this.commandSettings;
   }

   public MenuSettings getMenuSettings() {
      return this.menuSettings;
   }

   public ShopDefaultsSettings getShopDefaultsSettings() {
      return this.shopDefaultsSettings;
   }

   public SafetySettings getSafetySettings() {
      return this.safetySettings;
   }

   public EconomySettings getEconomySettings() {
      return this.economySettings;
   }

   public WebhookSettings getWebhookSettings() {
      return this.webhookSettings;
   }

   public LanguageSettings getLanguageSettings() {
      return this.languageSettings;
   }

   public BlockLinkSettings getBlockLinkSettings() {
      return this.blockLinkSettings;
   }

   public IntegrationSettings getIntegrationSettings() {
      return this.integrationSettings;
   }

   public DebugSettings getDebugSettings() {
      return this.debugSettings;
   }

   public DatabaseSettings getDatabaseSettings() {
      return this.databaseSettings;
   }

   public FormattingSettings getFormattingSettings() {
      return this.formattingSettings;
   }

   public LoggingSettings getLoggingSettings() {
      return this.loggingSettings;
   }

   public DiagnosticsSettings getDiagnosticsSettings() {
      return this.diagnosticsSettings;
   }

   public ItemMatchingSettings getItemMatchingSettings() {
      return this.itemMatchingSettings;
   }
}
