package com.zamin.zaminshop.util;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.zamin.zaminshop.exception.item.InvalidBase64SkinException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class StringUtils {
   private StringUtils() {
   }

   public static String extractPlayerSkinUrl(String encodedTextures) {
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
}


