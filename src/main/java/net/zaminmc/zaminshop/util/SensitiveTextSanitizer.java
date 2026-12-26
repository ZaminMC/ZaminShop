package net.zaminmc.zaminshop.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SensitiveTextSanitizer {
   private static final Pattern DISCORD_WEBHOOK_PATTERN = Pattern.compile("https://discord(?:app)?\\.com/api/webhooks/[A-Za-z0-9_\\-]+/[A-Za-z0-9_\\-]+", Pattern.CASE_INSENSITIVE);
   private static final Pattern JDBC_PATTERN = Pattern.compile("jdbc:[^\\s]+", Pattern.CASE_INSENSITIVE);
   private static final Pattern KEY_VALUE_PATTERN = Pattern.compile("(?im)^(\\s*[A-Za-z0-9_.\\- ]*(?:password|token|secret|api[-_ ]?key|license[-_ ]?key|webhook[-_ ]?url)\\s*[:=]\\s*)(.+)$");

   private SensitiveTextSanitizer() {
   }

   public static String redactSecrets(String input) {
      String redacted = input == null ? "" : input;
      redacted = DISCORD_WEBHOOK_PATTERN.matcher(redacted).replaceAll("[redacted-discord-webhook]");
      redacted = JDBC_PATTERN.matcher(redacted).replaceAll("[redacted-jdbc-url]");
      Matcher matcher = KEY_VALUE_PATTERN.matcher(redacted);
      StringBuffer buffer = new StringBuffer();

      while (matcher.find()) {
         matcher.appendReplacement(buffer, Matcher.quoteReplacement(matcher.group(1) + "[redacted]"));
      }
      matcher.appendTail(buffer);
      return buffer.toString();
   }

   public static String redactWebhookUrl(String url) {
      if (url == null || url.trim().isEmpty()) {
         return "";
      }
      return DISCORD_WEBHOOK_PATTERN.matcher(url).replaceAll("[redacted-discord-webhook]");
   }
}
