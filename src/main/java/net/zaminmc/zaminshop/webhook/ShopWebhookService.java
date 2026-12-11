package net.zaminmc.zaminshop.webhook;

import com.google.gson.Gson;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.util.BackgroundExecutors;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * Durable, rate-limited webhook queue that never performs network I/O on a server thread.
 */
public final class ShopWebhookService {
   private static final int DISCORD_TITLE_LIMIT = 256;
   private static final int DISCORD_DESCRIPTION_LIMIT = 4096;
   private static final int DISCORD_FIELD_NAME_LIMIT = 256;
   private static final int DISCORD_FIELD_VALUE_LIMIT = 1024;
   private static final int DISCORD_AUTHOR_LIMIT = 256;
   private static final int DISCORD_FOOTER_LIMIT = 2048;
   private static final int DISCORD_FIELDS_PER_EMBED = 25;
   private static final int DEFAULT_COLOR = 5793266;
   private final ZaminShopPlugin plugin;
   private final ShopWebhookRepository repository;
   private final WebhookTransport transport;
   private final Gson gson;
   private final ScheduledExecutorService deliveryExecutor =
      BackgroundExecutors.newSingleThreadScheduler("ZaminShop-Webhooks");
   private final AtomicBoolean draining = new AtomicBoolean();
   private final AtomicInteger sentThisWindow = new AtomicInteger();
   private final Set<String> warnedMissingUrls = Collections.synchronizedSet(new LinkedHashSet<String>());
   private volatile long rateWindowStarted = System.currentTimeMillis();

   public ShopWebhookService(
      ZaminShopPlugin plugin,
      ShopWebhookRepository repository,
      WebhookTransport transport,
      Gson gson
   ) {
      this.plugin = plugin;
      this.repository = repository;
      this.transport = transport;
      this.gson = gson;
   }

   public void publish(ShopWebhookEvent event) {
      FileConfiguration config = this.config(event == null ? null : event.getModule());
      if (event == null || config == null || !config.getBoolean("enabled", false)) {
         return;
      }
      if (!this.isEventEnabled(config, event) || !this.passesFilters(config, event)) {
         return;
      }
      Map<String, Object> payload = renderPayload(event, config);
      this.repository.enqueue(
         event.getModule(),
         event.getEventType(),
         this.gson.toJson(payload),
         this.maxPending(config)
      ).thenAccept(queued -> {
         if (!queued) {
            this.plugin.warningStatus("Webhooks", "outbox is full; event " + event.getEventType() + " was not queued");
         }
      }).exceptionally(error -> {
         this.plugin.getLogger().log(java.util.logging.Level.WARNING, "Could not queue shop webhook event.", error);
         return null;
      });
   }

   public void drain() {
      if (!this.draining.compareAndSet(false, true)) {
         return;
      }
      this.repository.listDue(System.currentTimeMillis(), 25).whenComplete((entries, error) -> {
         if (error != null) {
            this.draining.set(false);
            this.plugin.getLogger().log(java.util.logging.Level.WARNING, "Could not read the webhook outbox.", error);
            return;
         }
         this.deliveryExecutor.execute(() -> this.deliver(entries));
      });
   }

   public java.util.concurrent.CompletableFuture<Integer> pendingCount() {
      return this.repository.pendingCount();
   }

   public void shutdown() {
      this.deliveryExecutor.shutdown();
      try {
         if (!this.deliveryExecutor.awaitTermination(5L, TimeUnit.SECONDS)) {
            this.deliveryExecutor.shutdownNow();
         }
      } catch (InterruptedException error) {
         this.deliveryExecutor.shutdownNow();
         Thread.currentThread().interrupt();
      }
   }

   static Map<String, Object> renderPayload(ShopWebhookEvent event, FileConfiguration config) {
      Map<String, String> values = placeholderValues(event, config);
      Map<String, Object> payload = new LinkedHashMap<String, Object>();
      String username = replace(config.getString("defaults.username", "ZaminShop"), values);
      if (!username.trim().isEmpty()) {
         payload.put("username", sanitize(username, config, DISCORD_AUTHOR_LIMIT));
      }
      String avatarUrl = replace(config.getString("defaults.avatar-url", ""), values);
      if (!avatarUrl.trim().isEmpty()) {
         payload.put("avatar_url", avatarUrl);
      }
      if (!mentionsAllowed(config)) {
         Map<String, Object> allowedMentions = new LinkedHashMap<String, Object>();
         allowedMentions.put("parse", new ArrayList<Object>());
         payload.put("allowed_mentions", allowedMentions);
      }

      boolean useEmbeds = config.getBoolean("defaults.use-embeds", true);
      if (useEmbeds) {
         List<Map<String, Object>> embeds = buildEmbeds(event.getEventType(), values, config);
         if (!embeds.isEmpty()) {
            payload.put("embeds", embeds);
         }
      } else {
         String title = resolveTitle(event.getEventType(), values, config);
         String message = resolveDescription(event.getEventType(), values, config);
         if (!title.isEmpty() && !message.isEmpty()) {
            message = title + "\n" + message;
         } else if (message.isEmpty()) {
            message = title;
         }
         if (!message.trim().isEmpty()) {
            payload.put("content", sanitize(message, config, 2000));
         }
      }
      return payload;
   }

   static String resolveWebhookUrl(FileConfiguration config, String eventType) {
      String channel = config.getString("events." + eventType + ".channel", "default");
      String url = config.getString("channels." + channel + ".url", "");
      if (url == null || url.trim().isEmpty()) {
         url = config.getString("channels.default.url", "");
      }
      return url == null ? "" : url.trim();
   }

   private void deliver(List<WebhookOutboxEntry> entries) {
      try {
         for (WebhookOutboxEntry entry : entries) {
            if (!this.acquireRatePermit()) {
               break;
            }
            FileConfiguration config = this.config(entry.getModule());
            String url = config == null ? "" : resolveWebhookUrl(config, entry.getEventType());
            if (url.isEmpty()) {
               this.warnMissingUrl(entry.getEventType());
               this.repository.markFailed(entry.getEventId()).join();
               continue;
            }

            boolean delivered = false;
            try {
               delivered = this.transport.post(url, entry.getPayload(), Math.max(1000, config.getInt("delivery.timeout-ms", 5000)));
            } catch (IOException ignored) {
               // Intentionally omit the webhook URL from logs.
            }
            if (delivered) {
               this.repository.markSent(entry.getEventId()).join();
            } else {
               this.retryOrFail(entry, config);
            }
         }
      } finally {
         this.draining.set(false);
      }
   }

   private void warnMissingUrl(String eventType) {
      String warningKey = eventType == null ? "default" : eventType.toLowerCase(java.util.Locale.ROOT);
      if (!this.warnedMissingUrls.add(warningKey)) {
         return;
      }
      this.plugin.warningStatus("Webhooks", "event " + warningKey + " is enabled but no usable webhook URL is configured");
   }

   private void retryOrFail(WebhookOutboxEntry entry, FileConfiguration config) {
      int maximum = config == null ? 3 : Math.max(0, config.getInt("delivery.max-retries", config.getInt("settings.max-retries", config.getInt("queue.retry-attempts", 3))));
      if (entry.getAttempts() >= maximum) {
         this.repository.markFailed(entry.getEventId()).join();
         if (config == null || config.getBoolean("delivery.log-failures", true)) {
            this.plugin.warningStatus("Webhooks", "delivery failed after retries for event " + entry.getEventId());
         }
         return;
      }
      long baseDelay = config == null ? 10L : Math.max(1L, config.getLong("delivery.retry-delay-seconds", config.getLong("queue.retry-delay-seconds", 10L)));
      long multiplier = 1L << Math.min(10, entry.getAttempts());
      this.repository.scheduleRetry(
         entry.getEventId(),
         System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(baseDelay * multiplier)
      ).join();
   }

   private boolean acquireRatePermit() {
      FileConfiguration config = this.config(null);
      if (config == null || !config.getBoolean("rate-limit.enabled", true)) {
         return true;
      }
      long now = System.currentTimeMillis();
      if (now - this.rateWindowStarted >= 60000L) {
         this.rateWindowStarted = now;
         this.sentThisWindow.set(0);
      }
      return this.sentThisWindow.incrementAndGet()
         <= Math.max(1, config.getInt("rate-limit.max-events-per-minute", 60));
   }

   private FileConfiguration config(String module) {
      if (this.plugin.getShopConfigs() == null) {
         return null;
      }
      return this.plugin.getShopConfigs().getWebhooks().getConfig();
   }

   private boolean isEventEnabled(FileConfiguration config, ShopWebhookEvent event) {
      return config.getBoolean("events." + event.getEventType() + ".enabled", false);
   }

   private int maxPending(FileConfiguration config) {
      return config.getInt("delivery.queue-size", config.getInt("settings.queue-size", config.getInt("queue.max-pending", 500)));
   }

   private boolean passesFilters(FileConfiguration config, ShopWebhookEvent event) {
      Map<String, String> values = event.getPlaceholders();
      double minimum = config.getDouble("filters.minimum-transaction-price", 0.0D);
      String price = first(first(values.get("raw_price"), values.get("{raw_price}")), first(values.get("price"), values.get("{price}")));
      if (minimum > 0.0D && price != null && !price.trim().isEmpty() && parseDouble(price) < minimum) {
         return false;
      }
      return !containsIgnoreCase(config.getStringList("filters.ignored-shops"), first(values.get("shop"), values.get("{shop}")))
         && !containsIgnoreCase(config.getStringList("filters.ignored-categories"), first(values.get("category"), values.get("{category}")))
         && !containsIgnoreCase(config.getStringList("filters.ignored-worlds"), first(values.get("world"), values.get("{world}")));
   }

   static List<Map<String, Object>> buildEmbeds(String eventType, Map<String, String> values, FileConfiguration config) {
      String eventPath = "events." + eventType;
      List<Map<String, Object>> allEmbeds = new ArrayList<Map<String, Object>>();
      Map<String, Object> base = buildBaseEmbed(eventPath, values, config);
      List<Map<String, Object>> fields = resolveFields(eventPath, values, config);
      int maxFields = Math.max(1, Math.min(DISCORD_FIELDS_PER_EMBED, config.getInt("security.max-fields-per-embed", DISCORD_FIELDS_PER_EMBED)));
      boolean split = config.getBoolean("security.auto-split-large-embeds", true);

      if (fields.isEmpty()) {
         allEmbeds.add(base);
      } else if (!split || fields.size() <= maxFields) {
         base.put("fields", fields.subList(0, Math.min(fields.size(), maxFields)));
         allEmbeds.add(base);
      } else {
         for (int index = 0; index < fields.size(); index += maxFields) {
            Map<String, Object> embed = index == 0 ? cloneEmbed(base) : new LinkedHashMap<String, Object>();
            List<Map<String, Object>> slice = new ArrayList<Map<String, Object>>(fields.subList(index, Math.min(fields.size(), index + maxFields)));
            embed.put("fields", slice);
            allEmbeds.add(embed);
         }
      }

      attachImageConfig(eventPath, values, config, allEmbeds);
      return allEmbeds;
   }

   private static Map<String, Object> buildBaseEmbed(String eventPath, Map<String, String> values, FileConfiguration config) {
      Map<String, Object> embed = new LinkedHashMap<String, Object>();
      ConfigurationSection authorSection = config.getConfigurationSection(eventPath + ".embed.author");
      if (authorSection != null) {
         Map<String, Object> author = new LinkedHashMap<String, Object>();
         String name = sanitize(replace(authorSection.getString("name", ""), values), config, DISCORD_AUTHOR_LIMIT);
         if (!name.isEmpty()) {
            author.put("name", name);
         }
         String url = replace(authorSection.getString("url", ""), values);
         if (!url.isEmpty()) {
            author.put("url", url);
         }
         String iconUrl = replace(authorSection.getString("icon-url", ""), values);
         if (!iconUrl.isEmpty()) {
            author.put("icon_url", iconUrl);
         }
         if (!author.isEmpty()) {
            embed.put("author", author);
         }
      }

      String title = resolveTitle(eventPath.substring("events.".length()), values, config);
      String description = resolveDescription(eventPath.substring("events.".length()), values, config);
      if (!title.isEmpty()) {
         embed.put("title", sanitize(title, config, DISCORD_TITLE_LIMIT));
      }
      if (!description.isEmpty()) {
         embed.put("description", sanitize(description, config, DISCORD_DESCRIPTION_LIMIT));
      }
      String bodyUrl = replace(config.getString(eventPath + ".embed.body.url", ""), values);
      if (!bodyUrl.isEmpty()) {
         embed.put("url", bodyUrl);
      }
      embed.put("color", resolveColor(eventPath.substring("events.".length()), config));
      attachFooter(eventPath, values, config, embed);
      return embed;
   }

   private static void attachFooter(String eventPath, Map<String, String> values, FileConfiguration config, Map<String, Object> embed) {
      ConfigurationSection footerSection = config.getConfigurationSection(eventPath + ".embed.footer");
      if (footerSection == null) {
         return;
      }
      Map<String, Object> footer = new LinkedHashMap<String, Object>();
      String text = sanitize(replace(footerSection.getString("text", ""), values), config, DISCORD_FOOTER_LIMIT);
      if (!text.isEmpty()) {
         footer.put("text", text);
      }
      String iconUrl = replace(footerSection.getString("icon-url", ""), values);
      if (!iconUrl.isEmpty()) {
         footer.put("icon_url", iconUrl);
      }
      if (!footer.isEmpty()) {
         embed.put("footer", footer);
      }
      if (footerSection.getBoolean("timestamp", false)) {
         embed.put("timestamp", Instant.now().toString());
      }
   }

   private static void attachImageConfig(String eventPath, Map<String, String> values, FileConfiguration config, List<Map<String, Object>> embeds) {
      if (embeds.isEmpty()) {
         return;
      }
      ConfigurationSection images = config.getConfigurationSection(eventPath + ".embed.images");
      if (images == null) {
         return;
      }
      String imageUrl = replace(images.getString("image-url", ""), values);
      if (!imageUrl.isEmpty()) {
         Map<String, Object> image = new LinkedHashMap<String, Object>();
         image.put("url", imageUrl);
         embeds.get(0).put("image", image);
      }
      String thumbnailUrl = replace(images.getString("thumbnail-url", ""), values);
      if (!thumbnailUrl.isEmpty()) {
         Map<String, Object> thumbnail = new LinkedHashMap<String, Object>();
         thumbnail.put("url", thumbnailUrl);
         embeds.get(0).put("thumbnail", thumbnail);
      }
      List<String> extraImages = images.getStringList("extra-image-urls");
      int limit = Math.min(4, extraImages.size());
      for (int index = 0; index < limit; index++) {
         String extraUrl = replace(extraImages.get(index), values);
         if (extraUrl.isEmpty()) {
            continue;
         }
         Map<String, Object> embed = new LinkedHashMap<String, Object>();
         if (embeds.get(0).containsKey("url")) {
            embed.put("url", embeds.get(0).get("url"));
         }
         Map<String, Object> image = new LinkedHashMap<String, Object>();
         image.put("url", extraUrl);
         embed.put("image", image);
         embeds.add(embed);
      }
   }

   private static List<Map<String, Object>> resolveFields(String eventPath, Map<String, String> values, FileConfiguration config) {
      List<Map<String, Object>> rendered = new ArrayList<Map<String, Object>>();
      ConfigurationSection eventSection = config.getConfigurationSection(eventPath);
      if (eventSection != null && eventSection.isList("embed.fields")) {
         List<?> rawFields = eventSection.getList("embed.fields");
         if (rawFields != null) {
            for (Object rawField : rawFields) {
               Map<String, Object> field = renderFieldObject(rawField, values, config);
               if (field != null) {
                  rendered.add(field);
               }
            }
         }
      }
      if (!rendered.isEmpty()) {
         return rendered;
      }

      for (String fieldLine : config.getStringList(eventPath + ".fields")) {
         int split = fieldLine.indexOf(':');
         if (split <= 0) {
            continue;
         }
         Map<String, Object> field = new LinkedHashMap<String, Object>();
         field.put("name", sanitize(replace(fieldLine.substring(0, split).trim(), values), config, DISCORD_FIELD_NAME_LIMIT));
         field.put("value", sanitize(replace(fieldLine.substring(split + 1).trim(), values), config, resolveFieldValueLimit(config)));
         field.put("inline", true);
         rendered.add(field);
      }
      return rendered;
   }

   static Map<String, Object> renderFieldObject(Object rawField, Map<String, String> values, FileConfiguration config) {
      if (!(rawField instanceof Map)) {
         return null;
      }
      Map<?, ?> source = (Map<?, ?>) rawField;
      String name = sanitize(replace(stringValue(source.get("name")), values), config, DISCORD_FIELD_NAME_LIMIT);
      String value = sanitize(replace(stringValue(source.get("value")), values), config, resolveFieldValueLimit(config));
      if (name.isEmpty() || value.isEmpty()) {
         return null;
      }
      Map<String, Object> field = new LinkedHashMap<String, Object>();
      field.put("name", name);
      field.put("value", value);
      field.put("inline", !(source.get("inline") instanceof Boolean) || Boolean.TRUE.equals(source.get("inline")));
      return field;
   }

   static Map<String, String> placeholderValues(ShopWebhookEvent event, FileConfiguration config) {
      Map<String, String> values = new LinkedHashMap<String, String>();
      for (Map.Entry<String, String> entry : event.getPlaceholders().entrySet()) {
         values.put(entry.getKey(), sanitize(entry.getValue(), config, resolveFieldValueLimit(config)));
      }
      values.put("module", event.getModule());
      values.put("time", String.valueOf(System.currentTimeMillis()));
      for (Map.Entry<String, String> entry : new LinkedHashMap<String, String>(values).entrySet()) {
         String key = entry.getKey();
         String value = entry.getValue() == null ? "" : entry.getValue();
         values.put(key, value);
         if (!key.startsWith("{") && !key.startsWith("%")) {
            values.put("{" + key + "}", value);
            values.put("%" + key + "%", value);
         } else if (key.startsWith("%") && key.endsWith("%") && key.length() > 2) {
            values.put("{" + key.substring(1, key.length() - 1) + "}", value);
         } else if (key.startsWith("{") && key.endsWith("}") && key.length() > 2) {
            values.put("%" + key.substring(1, key.length() - 1) + "%", value);
         }
      }
      return values;
   }

   private static boolean mentionsAllowed(FileConfiguration config) {
      return config.getBoolean("security.allow-mentions", config.getBoolean("settings.allow-mentions", false));
   }

   private static String resolveTitle(String eventType, Map<String, String> values, FileConfiguration config) {
      String eventPath = "events." + eventType;
      String title = config.getString(eventPath + ".embed.body.title");
      if (title == null || title.trim().isEmpty()) {
         title = config.getString(eventPath + ".title", eventType);
      }
      return replace(title, values);
   }

   static String resolveDescription(String eventType, Map<String, String> values, FileConfiguration config) {
      String eventPath = "events." + eventType;
      String description = config.getString(eventPath + ".embed.body.description");
      if (description == null || description.trim().isEmpty()) {
         description = config.getString(eventPath + ".message", "");
      }
      return replace(description, values);
   }

   private static int resolveColor(String eventType, FileConfiguration config) {
      String eventPath = "events." + eventType;
      String color = config.getString(eventPath + ".embed.body.color");
      if (color == null || color.trim().isEmpty()) {
         color = config.getString(eventPath + ".color", "#5865F2");
      }
      return parseColor(color);
   }

   static String sanitize(String value, FileConfiguration config, int maximumLength) {
      String result = value == null ? "" : value;
      if (config.getBoolean("security.strip-colors", config.getBoolean("settings.strip-colors", true))) {
         result = org.bukkit.ChatColor.stripColor(result.replace('&', '\u00A7'));
      }
      if (!mentionsAllowed(config)) {
         result = result.replace("@", "@\u200B");
      }
      return result.length() > maximumLength ? result.substring(0, maximumLength) : result;
   }

   static String replace(String text, Map<String, String> values) {
      String result = text == null ? "" : text;
      for (Map.Entry<String, String> entry : values.entrySet()) {
         String key = entry.getKey();
         if (key == null || (!key.startsWith("{") && !key.startsWith("%"))) {
            continue;
         }
         result = result.replace(key, entry.getValue() == null ? "" : entry.getValue());
      }
      return result.replaceAll("\\{[A-Za-z0-9_]+\\}", "").replaceAll("%[A-Za-z0-9_]+%", "");
   }

   static int parseColor(String value) {
      String normalized = value == null ? "" : value.trim();
      if (normalized.startsWith("#")) {
         normalized = normalized.substring(1);
      }
      try {
         return Integer.parseInt(normalized, 16);
      } catch (NumberFormatException ignored) {
         return DEFAULT_COLOR;
      }
   }

   private static int resolveFieldValueLimit(FileConfiguration config) {
      return Math.max(1, Math.min(DISCORD_FIELD_VALUE_LIMIT, config.getInt("security.max-field-length", config.getInt("settings.max-field-length", DISCORD_FIELD_VALUE_LIMIT))));
   }

   private static Map<String, Object> cloneEmbed(Map<String, Object> source) {
      Map<String, Object> clone = new LinkedHashMap<String, Object>();
      for (Map.Entry<String, Object> entry : source.entrySet()) {
         Object value = entry.getValue();
         if (value instanceof Map) {
            clone.put(entry.getKey(), new LinkedHashMap<Object, Object>((Map<?, ?>) value));
         } else if (value instanceof List) {
            clone.put(entry.getKey(), new ArrayList<Object>((List<?>) value));
         } else {
            clone.put(entry.getKey(), value);
         }
      }
      return clone;
   }

   private static boolean containsIgnoreCase(List<String> values, String target) {
      if (target == null || target.trim().isEmpty()) {
         return false;
      }
      for (String value : values) {
         if (target.equalsIgnoreCase(String.valueOf(value))) {
            return true;
         }
      }
      return false;
   }

   private static String first(String first, String second) {
      return first == null || first.trim().isEmpty() ? second : first;
   }

   private static double parseDouble(String value) {
      if (value == null) {
         return 0.0D;
      }
      try {
         return Double.parseDouble(value);
      } catch (NumberFormatException ignored) {
         return 0.0D;
      }
   }

   private static String stringValue(Object value) {
      return value == null ? "" : String.valueOf(value);
   }
}

