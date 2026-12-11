package net.zaminmc.zaminshop.config.settings;

public final class WebhookSettings {
   private final boolean enabled;

   public WebhookSettings(boolean enabled) {
      this.enabled = enabled;
   }

   public boolean isEnabled() {
      return this.enabled;
   }
}
