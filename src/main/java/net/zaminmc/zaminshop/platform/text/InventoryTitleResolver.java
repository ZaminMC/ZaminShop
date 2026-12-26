package net.zaminmc.zaminshop.platform.text;

import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;

public class InventoryTitleResolver {
   private final ServerCapabilities capabilities;

   public InventoryTitleResolver(ServerCapabilities capabilities) {
      this.capabilities = capabilities;
   }

   public String resolve(String title) {
      if (title == null) {
         return "";
      }

      if (this.capabilities.supportsLongInventoryTitles() || title.length() <= 32) {
         return title;
      }

      return title.substring(0, 32);
   }
}
