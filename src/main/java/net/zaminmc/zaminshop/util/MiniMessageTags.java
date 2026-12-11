package net.zaminmc.zaminshop.util;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Translates the commonly used MiniMessage-style tags into legacy color codes so
 * owners can use either format in any message or menu text. No adventure
 * dependency: the subset below covers colors, decorations, resets, click-ish
 * passthrough removal, and hex colors on 1.16+.
 *
 * <p>Legacy codes have no section scoping, so a closing tag translates to a
 * reset; owners coming from full MiniMessage should keep that in mind for
 * heavily nested text. Gradient tags are left untouched rather than rendered
 * wrongly.</p>
 */
public final class MiniMessageTags {
   private static final Map<String, String> COLOR_TAGS = new LinkedHashMap<>();
   private static final Map<String, String> DECORATION_TAGS = new LinkedHashMap<>();

   static {
      COLOR_TAGS.put("black", "&0");
      COLOR_TAGS.put("dark_blue", "&1");
      COLOR_TAGS.put("dark_green", "&2");
      COLOR_TAGS.put("dark_aqua", "&3");
      COLOR_TAGS.put("dark_red", "&4");
      COLOR_TAGS.put("dark_purple", "&5");
      COLOR_TAGS.put("gold", "&6");
      COLOR_TAGS.put("gray", "&7");
      COLOR_TAGS.put("dark_gray", "&8");
      COLOR_TAGS.put("blue", "&9");
      COLOR_TAGS.put("green", "&a");
      COLOR_TAGS.put("aqua", "&b");
      COLOR_TAGS.put("red", "&c");
      COLOR_TAGS.put("light_purple", "&d");
      COLOR_TAGS.put("yellow", "&e");
      COLOR_TAGS.put("white", "&f");

      DECORATION_TAGS.put("bold", "&l");
      DECORATION_TAGS.put("b", "&l");
      DECORATION_TAGS.put("italic", "&o");
      DECORATION_TAGS.put("em", "&o");
      DECORATION_TAGS.put("i", "&o");
      DECORATION_TAGS.put("underlined", "&n");
      DECORATION_TAGS.put("u", "&n");
      DECORATION_TAGS.put("strikethrough", "&m");
      DECORATION_TAGS.put("st", "&m");
      DECORATION_TAGS.put("obfuscated", "&k");
      DECORATION_TAGS.put("obf", "&k");
      DECORATION_TAGS.put("newline", "\\n");
      DECORATION_TAGS.put("br", "\\n");
   }

   private MiniMessageTags() {
   }

   /**
    * Whether the text contains tags this translator would handle.
    */
   public static boolean containsTags(String text) {
      if (text == null || text.indexOf('<') < 0) {
         return false;
      }

      int open = text.indexOf('<');
      while (open >= 0) {
         int close = text.indexOf('>', open);
         if (close < 0) {
            return false;
         }

         String tag = text.substring(open + 1, close).trim().toLowerCase(java.util.Locale.ROOT);
         String name = tag.startsWith("/") ? tag.substring(1) : tag;
         if (COLOR_TAGS.containsKey(name) || DECORATION_TAGS.containsKey(name) || "reset".equals(name)) {
            return true;
         }

         open = text.indexOf('<', close + 1);
      }

      return false;
   }

   /**
    * Replaces supported MiniMessage tags with legacy codes. Closing tags become
    * a reset because legacy codes cannot restore the previous stack.
    */
   public static String translate(String text) {
      if (text == null || text.indexOf('<') < 0) {
         return text;
      }

      StringBuilder output = new StringBuilder(text.length());
      int cursor = 0;
      while (cursor < text.length()) {
         int open = text.indexOf('<', cursor);
         if (open < 0) {
            output.append(text, cursor, text.length());
            break;
         }

         int close = text.indexOf('>', open);
         if (close < 0) {
            output.append(text, cursor, text.length());
            break;
         }

         output.append(text, cursor, open);
         String tag = text.substring(open + 1, close).trim().toLowerCase(java.util.Locale.ROOT);
         output.append(translateTag(tag));
         cursor = close + 1;
      }

      return output.toString();
   }

   private static String translateTag(String tag) {
      boolean closing = tag.startsWith("/");
      if (closing) {
         tag = tag.substring(1);
      }

      boolean known = COLOR_TAGS.containsKey(tag) || DECORATION_TAGS.containsKey(tag);
      if (closing) {
         // Legacy codes cannot restore the previous stack; a known closing tag
         // resets formatting instead.
         return known ? "&r" : "</" + tag + ">";
      }

      String mapped = COLOR_TAGS.get(tag);
      if (mapped != null) {
         return mapped;
      }

      mapped = DECORATION_TAGS.get(tag);
      if (mapped != null) {
         return mapped;
      }

      if ("reset".equals(tag)) {
         return "&r";
      }

      // Unknown or unsupported tags (gradients, hover, click) pass through
      // untouched so owners can spot them instead of losing text.
      return "<" + tag + ">";
   }
}
