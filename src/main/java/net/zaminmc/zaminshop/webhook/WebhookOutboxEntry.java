package net.zaminmc.zaminshop.webhook;

/**
 * Durable webhook delivery record.
 */
public final class WebhookOutboxEntry {
   private final String eventId;
   private final String module;
   private final String eventType;
   private final String payload;
   private final int attempts;

   public WebhookOutboxEntry(String eventId, String module, String eventType, String payload, int attempts) {
      this.eventId = eventId;
      this.module = module;
      this.eventType = eventType;
      this.payload = payload;
      this.attempts = attempts;
   }

   public String getEventId() {
      return this.eventId;
   }

   public String getModule() {
      return this.module;
   }

   public String getEventType() {
      return this.eventType;
   }

   public String getPayload() {
      return this.payload;
   }

   public int getAttempts() {
      return this.attempts;
   }
}

