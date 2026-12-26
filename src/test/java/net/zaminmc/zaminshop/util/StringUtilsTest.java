package net.zaminmc.zaminshop.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class StringUtilsTest {
   @Test
   void extractsDirectTextureUrls() {
      assertEquals("https://textures.minecraft.net/textures/abc123", StringUtils.extractPlayerSkinUrl("abc123"));
      assertEquals("https://textures.minecraft.net/textures/abc123", StringUtils.extractPlayerSkinUrl("https://textures.minecraft.net/textures/abc123"));
   }

   @Test
   void encodesLegacyTextureIdsIntoBase64Payloads() {
      String encoded = StringUtils.toLegacyHeadTextureValue("abc123");
      String decoded = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
      assertTrue(decoded.contains("https://textures.minecraft.net/textures/abc123"));
   }
}
