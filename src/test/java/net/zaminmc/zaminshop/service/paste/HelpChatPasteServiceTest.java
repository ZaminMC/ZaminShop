package net.zaminmc.zaminshop.service.paste;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.zaminmc.zaminshop.util.SensitiveTextSanitizer;
import org.junit.jupiter.api.Test;

class HelpChatPasteServiceTest {
   @Test
   void parsesJsonResponseKey() {
      assertEquals("abc123", HelpChatPasteService.parseKey("{\"key\":\"abc123\"}"));
   }

   @Test
   void rejectsMissingJsonResponseKey() {
      assertEquals("", HelpChatPasteService.parseKey("{\"nope\":\"abc123\"}"));
   }

   @Test
   void extractsKeyFromFullPasteUrl() {
      assertEquals("abc123", HelpChatPasteService.extractKey("https://paste.helpch.at/abc123"));
   }

   @Test
   void formatsRawUrlFromKey() {
      assertEquals("https://paste.helpch.at/raw/abc123", HelpChatPasteService.toRawUrl("abc123"));
   }

   @Test
   void redactsSecrets() {
      String text = "password: hunter2\nurl: https://discord.com/api/webhooks/123/token";
      String redacted = SensitiveTextSanitizer.redactSecrets(text);
      assertTrue(redacted.contains("password: [redacted]"));
      assertTrue(redacted.contains("[redacted-discord-webhook]"));
   }
}
