package net.zaminmc.zaminshop.webhook;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Java 8 compatible HTTP webhook transport.
 */
public final class HttpWebhookTransport implements WebhookTransport {
   @Override
   public boolean post(String url, String payload, int timeoutMillis) throws IOException {
      HttpURLConnection connection = (HttpURLConnection)new URL(url).openConnection();
      int timeout = Math.max(1000, timeoutMillis);
      connection.setConnectTimeout(timeout);
      connection.setReadTimeout(timeout);
      connection.setRequestMethod("POST");
      connection.setRequestProperty("Content-Type", "application/json");
      connection.setDoOutput(true);
      byte[] body = payload.getBytes(StandardCharsets.UTF_8);
      connection.setFixedLengthStreamingMode(body.length);
      try (OutputStream output = connection.getOutputStream()) {
         output.write(body);
      }
      int response = connection.getResponseCode();
      connection.disconnect();
      return response >= 200 && response < 300;
   }
}

