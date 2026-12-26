package net.zaminmc.zaminshop.webhook;

import java.io.IOException;

/**
 * Network boundary used by the webhook queue.
 */
public interface WebhookTransport {
   boolean post(String url, String payload, int timeoutMillis) throws IOException;
}

