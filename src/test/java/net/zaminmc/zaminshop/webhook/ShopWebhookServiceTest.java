package net.zaminmc.zaminshop.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ShopWebhookServiceTest {
   @Test
   void rendersLegacyFieldListFormat() {
      YamlConfiguration config = yaml(
         "enabled: true\n"
            + "defaults:\n  use-embeds: true\n"
            + "security:\n  allow-mentions: false\n  max-field-length: 1024\n"
            + "events:\n"
            + "  purchase:\n"
            + "    enabled: true\n"
            + "    title: \"Shop Purchase\"\n"
            + "    color: \"#57F287\"\n"
            + "    message: \"{player} bought {item}\"\n"
            + "    fields:\n"
            + "      - \"Player: {player}\"\n"
      );

      Map<String, Object> payload = ShopWebhookService.renderPayload(event("purchase"), config);
      List<?> embeds = (List<?>) payload.get("embeds");
      Map<?, ?> embed = (Map<?, ?>) embeds.get(0);
      assertEquals("Shop Purchase", embed.get("title"));
      assertEquals("Abasing bought Diamond", embed.get("description"));
      List<?> fields = (List<?>) embed.get("fields");
      Map<?, ?> field = (Map<?, ?>) fields.get(0);
      assertEquals("Player", field.get("name"));
      assertEquals("Abasing", field.get("value"));
      assertEquals(Boolean.TRUE, field.get("inline"));
   }

   @Test
   void rendersFooterAndStructuredFields() {
      YamlConfiguration config = yaml(
         "enabled: true\n"
            + "defaults:\n  use-embeds: true\n"
            + "security:\n  allow-mentions: false\n  max-field-length: 1024\n"
            + "events:\n"
            + "  purchase:\n"
            + "    enabled: true\n"
            + "    embed:\n"
            + "      body:\n"
            + "        title: \"Title\"\n"
            + "        description: \"Desc\"\n"
            + "      fields:\n"
            + "        - name: \"Player\"\n"
            + "          value: \"{player}\"\n"
            + "          inline: false\n"
            + "      footer:\n"
            + "        text: \"Transaction ID: {transaction_id}\"\n"
            + "        timestamp: true\n"
      );

      Map<String, Object> payload = ShopWebhookService.renderPayload(event("purchase"), config);
      Map<?, ?> embed = (Map<?, ?>) ((List<?>) payload.get("embeds")).get(0);
      Map<?, ?> footer = (Map<?, ?>) embed.get("footer");
      assertEquals("Transaction ID: TX-1", footer.get("text"));
      assertTrue(embed.containsKey("timestamp"));
      List<?> fields = (List<?>) embed.get("fields");
      assertEquals(Boolean.FALSE, ((Map<?, ?>) fields.get(0)).get("inline"));
   }

   @Test
   void splitsExtraImagesIntoAdditionalEmbeds() {
      YamlConfiguration config = yaml(
         "enabled: true\n"
            + "defaults:\n  use-embeds: true\n"
            + "security:\n  allow-mentions: false\n  max-field-length: 1024\n"
            + "events:\n"
            + "  purchase:\n"
            + "    enabled: true\n"
            + "    embed:\n"
            + "      body:\n"
            + "        title: \"Title\"\n"
            + "      images:\n"
            + "        image-url: \"https://example.com/main.png\"\n"
            + "        extra-image-urls:\n"
            + "          - \"https://example.com/one.png\"\n"
            + "          - \"https://example.com/two.png\"\n"
      );

      List<?> embeds = (List<?>) ShopWebhookService.renderPayload(event("purchase"), config).get("embeds");
      assertEquals(3, embeds.size());
      assertTrue(((Map<?, ?>) ((Map<?, ?>) embeds.get(0)).get("image")).get("url").toString().contains("main.png"));
   }

   @Test
   void fallsBackToDefaultWebhookUrl() {
      YamlConfiguration config = yaml(
         "channels:\n"
            + "  default:\n"
            + "    url: \"https://example.com/default\"\n"
            + "events:\n"
            + "  purchase:\n"
            + "    channel: \"transactions\"\n"
      );

      assertEquals("https://example.com/default", ShopWebhookService.resolveWebhookUrl(config, "purchase"));
   }

   @Test
   void blocksMentionsAndTruncatesFields() {
      YamlConfiguration config = yaml(
         "enabled: true\n"
            + "defaults:\n  use-embeds: true\n"
            + "security:\n  allow-mentions: false\n  max-field-length: 12\n"
            + "events:\n"
            + "  purchase:\n"
            + "    enabled: true\n"
            + "    embed:\n"
            + "      body:\n"
            + "        title: \"@everyone title\"\n"
            + "      fields:\n"
            + "        - name: \"Player\"\n"
            + "          value: \"@everyone abcdefghijklmnopqrstuvwxyz\"\n"
      );

      Map<String, Object> payload = ShopWebhookService.renderPayload(event("purchase"), config);
      assertTrue(payload.containsKey("allowed_mentions"));
      Map<?, ?> embed = (Map<?, ?>) ((List<?>) payload.get("embeds")).get(0);
      assertFalse(embed.get("title").toString().contains("@everyone"));
      Map<?, ?> field = (Map<?, ?>) ((List<?>) embed.get("fields")).get(0);
      assertTrue(field.get("value").toString().length() <= 12);
   }

   @Test
   void keepsFormattedPriceVerbatim() {
      YamlConfiguration config = yaml(
         "enabled: true\n"
            + "defaults:\n  use-embeds: true\n"
            + "security:\n  allow-mentions: false\n  max-field-length: 1024\n"
            + "events:\n"
            + "  purchase:\n"
            + "    enabled: true\n"
            + "    embed:\n"
            + "      body:\n"
            + "        description: \"{player} bought {amount}x {item} for {price}.\"\n"
            + "      fields:\n"
            + "        - name: \"Price\"\n"
            + "          value: \"{price}\"\n"
      );

      Map<String, String> values = new LinkedHashMap<String, String>(baseEventValues());
      values.put("amount", "1");
      values.put("item", "Rabbit Spawner");
      values.put("price", "$4,500");
      values.put("currency", "Vault");
      values.put("currency_id", "vault");
      ShopWebhookEvent event = new ShopWebhookEvent("shop", "purchase", values);
      Map<String, Object> payload = ShopWebhookService.renderPayload(event, config);
      Map<?, ?> embed = (Map<?, ?>) ((List<?>) payload.get("embeds")).get(0);

      assertEquals("Abasing bought 1x Rabbit Spawner for $4,500.", embed.get("description"));
      Map<?, ?> field = (Map<?, ?>) ((List<?>) embed.get("fields")).get(0);
      assertEquals("$4,500", field.get("value"));
      assertFalse(embed.get("description").toString().contains("Vault."));
   }

   @Test
   void keepsItemNameAndPriceSeparatedInDescription() {
      YamlConfiguration config = yaml(
         "enabled: true\n"
            + "defaults:\n  use-embeds: true\n"
            + "security:\n  allow-mentions: false\n  max-field-length: 1024\n"
            + "events:\n"
            + "  purchase:\n"
            + "    enabled: true\n"
            + "    embed:\n"
            + "      body:\n"
            + "        description: \"{player} bought {amount}x {item} for {price}.\"\n"
      );

      Map<String, String> values = new LinkedHashMap<String, String>(baseEventValues());
      values.put("amount", "1");
      values.put("item", "Rabbit Spawner");
      values.put("price", "$4,500");
      ShopWebhookEvent event = new ShopWebhookEvent("shop", "purchase", values);
      Map<?, ?> embed = (Map<?, ?>) ((List<?>) ShopWebhookService.renderPayload(event, config).get("embeds")).get(0);

      assertEquals("Abasing bought 1x Rabbit Spawner for $4,500.", embed.get("description"));
      assertFalse(embed.get("description").toString().contains("Rabbit Spawner4500"));
   }

   @Test
   void preservesRawAndFormattedPricePlaceholders() {
      YamlConfiguration config = yaml(
         "filters:\n"
            + "  minimum-transaction-price: 4000.0\n"
      );

      Map<String, String> values = new LinkedHashMap<String, String>(baseEventValues());
      values.put("raw_price", "4500.0");
      values.put("price", "$4,500");
      ShopWebhookEvent event = new ShopWebhookEvent("shop", "purchase", values);
      Map<String, String> placeholders = ShopWebhookService.placeholderValues(event, config);

      assertEquals("4500.0", placeholders.get("raw_price"));
      assertEquals("$4,500", placeholders.get("price"));
      assertEquals("4500.0", placeholders.get("{raw_price}"));
      assertEquals("$4,500", placeholders.get("%price%"));
   }

   private static ShopWebhookEvent event(String eventType) {
      return new ShopWebhookEvent("shop", eventType, baseEventValues());
   }

   private static Map<String, String> baseEventValues() {
      Map<String, String> values = new LinkedHashMap<String, String>();
      values.put("player", "Abasing");
      values.put("item", "Diamond");
      values.put("transaction_id", "TX-1");
      return values;
   }

   private static YamlConfiguration yaml(String text) {
      YamlConfiguration config = new YamlConfiguration();
      try {
         config.loadFromString(text);
      } catch (Exception error) {
         throw new IllegalStateException(error);
      }
      return config;
   }
}

