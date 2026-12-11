package net.zaminmc.zaminshop.webhook;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Immutable shop event queued for optional external delivery.
 */
public final class ShopWebhookEvent {
   private final String module;
   private final String eventType;
   private final Map<String, String> placeholders;

   public ShopWebhookEvent(String module, String eventType, Map<String, String> placeholders) {
      if (module == null || module.trim().isEmpty() || eventType == null || eventType.trim().isEmpty()) {
         throw new IllegalArgumentException("module and eventType are required");
      }
      this.module = module.trim().toLowerCase(java.util.Locale.ROOT);
      this.eventType = eventType.trim().toLowerCase(java.util.Locale.ROOT);
      this.placeholders = Collections.unmodifiableMap(
         placeholders == null
            ? new LinkedHashMap<String, String>()
            : new LinkedHashMap<String, String>(placeholders)
      );
   }

   public String getModule() {
      return this.module;
   }

   public String getEventType() {
      return this.eventType;
   }

   public Map<String, String> getPlaceholders() {
      return this.placeholders;
   }
}

