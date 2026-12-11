package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class MenuDiagnostics {
   private static final Set<String> WARNED_KEYS = ConcurrentHashMap.newKeySet();
   private final ZaminShopPlugin plugin;

   public MenuDiagnostics(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   public void warning(String message) {
      if (this.plugin != null && message != null && !message.trim().isEmpty()) {
         this.plugin.warning(message);
      }
   }

   public void warningOnce(String key, String message) {
      if (key != null && WARNED_KEYS.add(key)) {
         this.warning(message);
      }
   }
}
