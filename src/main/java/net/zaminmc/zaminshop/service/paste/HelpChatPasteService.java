package net.zaminmc.zaminshop.service.paste;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.util.BackgroundExecutors;
import net.zaminmc.zaminshop.util.SensitiveTextSanitizer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;

public final class HelpChatPasteService {
   private static final String CREATE_URL = "https://paste.helpch.at/documents";
   private static final String PASTE_URL = "https://paste.helpch.at/";
   private static final String RAW_URL = "https://paste.helpch.at/raw/";
   private static final Pattern KEY_PATTERN = Pattern.compile("\"key\"\\s*:\\s*\"([^\"]+)\"");
   private final ZaminShopPlugin plugin;
   private final ScheduledExecutorService executor;

   public HelpChatPasteService(ZaminShopPlugin plugin) {
      this.plugin = plugin;
      this.executor = BackgroundExecutors.newSingleThreadScheduler("ZaminShop-Paste");
   }

   public void uploadAsync(String rawText, Consumer<PasteResult> callback) {
      this.executor.execute(() -> {
         PasteResult result;
         try {
            result = this.uploadBlocking(rawText);
         } catch (Throwable error) {
            result = PasteResult.failure(error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage(), error);
         }

         if (callback == null) {
            return;
         }
         final PasteResult finalResult = result;
         ZaminShopPlugin.scheduler().runNextTick(ignored -> callback.accept(finalResult));
      });
   }

   public PasteResult uploadBlocking(String rawText) throws IOException {
      if (Bukkit.isPrimaryThread()) {
         throw new IllegalStateException("HelpChat paste upload cannot run on the server thread.");
      }

      String payload = SensitiveTextSanitizer.redactSecrets(rawText);
      if (Settings.pasteMaxChars > 0 && payload.length() > Settings.pasteMaxChars) {
         payload = payload.substring(0, Settings.pasteMaxChars);
      }

      HttpURLConnection connection = (HttpURLConnection) new URL(CREATE_URL).openConnection();
      connection.setRequestMethod("POST");
      connection.setDoOutput(true);
      connection.setConnectTimeout(Settings.pasteTimeoutMs);
      connection.setReadTimeout(Settings.pasteTimeoutMs);
      connection.setRequestProperty("Content-Type", "text/plain; charset=utf-8");
      connection.setRequestProperty("User-Agent", "ZaminShop/" + this.plugin.getDescription().getVersion());

      byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
      try (OutputStream output = connection.getOutputStream()) {
         output.write(bytes);
      }

      int status = connection.getResponseCode();
      String body = readFully(status >= 200 && status < 300 ? connection.getInputStream() : connection.getErrorStream());
      if (status < 200 || status >= 300) {
         throw new IOException("HelpChat paste returned HTTP " + status + (body.isEmpty() ? "" : ": " + body));
      }

      String key = parseKey(body);
      if (key.isEmpty()) {
         throw new IOException("HelpChat paste response did not include a key.");
      }
      return PasteResult.success(key, toPasteUrl(key), toRawUrl(key));
   }

   public void shutdown() {
      this.executor.shutdownNow();
   }

   static String parseKey(String responseBody) {
      if (responseBody == null) {
         return "";
      }
      Matcher matcher = KEY_PATTERN.matcher(responseBody);
      return matcher.find() ? matcher.group(1) : "";
   }

   static String extractKey(String value) {
      if (value == null) {
         return "";
      }
      String normalized = value.trim();
      if (normalized.startsWith(PASTE_URL)) {
         normalized = normalized.substring(PASTE_URL.length());
      } else if (normalized.startsWith(RAW_URL)) {
         normalized = normalized.substring(RAW_URL.length());
      }
      int slash = normalized.indexOf('/');
      return slash >= 0 ? normalized.substring(0, slash) : normalized;
   }

   static String toPasteUrl(String key) {
      return PASTE_URL + extractKey(key);
   }

   static String toRawUrl(String key) {
      return RAW_URL + extractKey(key);
   }

   private static String readFully(InputStream input) throws IOException {
      if (input == null) {
         return "";
      }
      try (InputStream stream = input; ByteArrayOutputStream output = new ByteArrayOutputStream()) {
         byte[] buffer = new byte[4096];
         int read;
         while ((read = stream.read(buffer)) != -1) {
            output.write(buffer, 0, read);
         }
         return new String(output.toByteArray(), StandardCharsets.UTF_8);
      }
   }

   public static final class PasteResult {
      private final boolean success;
      private final String key;
      private final String url;
      private final String rawUrl;
      private final String errorMessage;
      private final Throwable error;

      private PasteResult(boolean success, String key, String url, String rawUrl, String errorMessage, Throwable error) {
         this.success = success;
         this.key = key;
         this.url = url;
         this.rawUrl = rawUrl;
         this.errorMessage = errorMessage;
         this.error = error;
      }

      public static PasteResult success(String key, String url, String rawUrl) {
         return new PasteResult(true, key, url, rawUrl, "", null);
      }

      public static PasteResult failure(String errorMessage, Throwable error) {
         return new PasteResult(false, "", "", "", errorMessage == null ? "unknown error" : errorMessage, error);
      }

      public boolean isSuccess() {
         return this.success;
      }

      public String getKey() {
         return this.key;
      }

      public String getUrl() {
         return this.url;
      }

      public String getRawUrl() {
         return this.rawUrl;
      }

      public String getErrorMessage() {
         return this.errorMessage;
      }

      public Throwable getError() {
         return this.error;
      }
   }
}
