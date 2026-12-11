package net.zaminmc.zaminshop.config.settings;

public final class IntegrationSettings {
   private final String spawnerProvider;

   public IntegrationSettings(String spawnerProvider) {
      this.spawnerProvider = spawnerProvider == null ? "" : spawnerProvider;
   }

   public String getSpawnerProvider() {
      return this.spawnerProvider;
   }
}
