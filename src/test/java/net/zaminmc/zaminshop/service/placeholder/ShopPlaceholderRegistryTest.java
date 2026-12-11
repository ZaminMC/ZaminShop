package net.zaminmc.zaminshop.service.placeholder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ShopPlaceholderRegistryTest {
   @Test
   void registersEntriesWithUniqueKeys() {
      ShopPlaceholderRegistry registry = new ShopPlaceholderRegistry(null);

      Set<String> seen = new HashSet<>();
      for (ShopPlaceholderRegistry.Entry entry : registry.getEntries()) {
         assertTrue(seen.add(entry.canonicalKey()), "duplicate placeholder key: " + entry.canonicalKey());
      }
   }

   @Test
   void documentsPlaceholderSyntaxWithPrefix() {
      ShopPlaceholderRegistry registry = new ShopPlaceholderRegistry(null);

      for (ShopPlaceholderRegistry.Entry entry : registry.getEntries()) {
         assertTrue(entry.toPlaceholderSyntax().startsWith("%zaminshop_"), entry.canonicalKey());
         assertTrue(entry.toPlaceholderSyntax().endsWith("%"), entry.canonicalKey());
      }
   }

   @Test
   void keepsCoreLimitAndBalancePlaceholdersAvailable() {
      ShopPlaceholderRegistry registry = new ShopPlaceholderRegistry(null);

      Set<String> keys = new HashSet<>();
      for (ShopPlaceholderRegistry.Entry entry : registry.getEntries()) {
         keys.add(entry.canonicalKey());
      }

      assertTrue(keys.contains("daily_sell_money"));
      assertTrue(keys.contains("balance"));
      assertTrue(keys.contains("owned"));
      assertTrue(keys.contains("menu_type"));
   }
}
