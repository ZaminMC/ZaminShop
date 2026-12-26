package net.zaminmc.zaminshop.util;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.zaminmc.zaminshop.exception.item.InvalidBase64SkinException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class StringUtils {
   private static final String TEXTURE_URL_PREFIX = "https://textures.minecraft.net/textures/";

   private StringUtils() {
   }

   /**
    * Formats a count with the grammatically correct singular or plural noun,
    * e.g. {@code 1 shop pack} / {@code 2 shop packs}.
    */
   public static String pluralize(int count, String singularNoun) {
      return count + " " + singularNoun + (count == 1 ? "" : "s");
   }

   public static String extractPlayerSkinUrl(String encodedTextures) {
      String directTextureUrl = resolveDirectTextureUrl(encodedTextures);
      if (directTextureUrl != null) {
         return directTextureUrl;
      }

      try {
         String decodedJson = new String(Base64.getDecoder().decode(encodedTextures), StandardCharsets.UTF_8);
         JsonObject root = JsonParser.parseString(decodedJson).getAsJsonObject();
         JsonObject textures = root.getAsJsonObject("textures");
         JsonObject skin = textures.getAsJsonObject("SKIN");
         return skin.get("url").getAsString();
      } catch (IllegalArgumentException | IllegalStateException | NullPointerException | JsonParseException exception) {
         throw new InvalidBase64SkinException();
      }
   }

   public static String toLegacyHeadTextureValue(String encodedTextures) {
      if (resolveDirectTextureUrl(encodedTextures) == null) {
         return encodedTextures;
      }

      String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + extractPlayerSkinUrl(encodedTextures) + "\"}}}";
      return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
   }

   private static String resolveDirectTextureUrl(String encodedTextures) {
      if (encodedTextures == null) {
         return null;
      }

      String trimmed = encodedTextures.trim();
      if (trimmed.isEmpty()) {
         return null;
      }

      if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
         return trimmed;
      }

      if (trimmed.indexOf('/') >= 0 || trimmed.indexOf('{') >= 0 || trimmed.indexOf('=') >= 0) {
         return null;
      }

      return TEXTURE_URL_PREFIX + trimmed;
   }
}


