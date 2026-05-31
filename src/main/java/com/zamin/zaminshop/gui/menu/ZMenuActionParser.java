package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.gui.menu.model.ZAction;
import com.zamin.zaminshop.gui.menu.model.ZActionType;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class ZMenuActionParser {
   private static final Set<String> warnedActions = ConcurrentHashMap.newKeySet();

   private ZMenuActionParser() {
   }

   public static ZAction parse(String raw) {
      if (raw == null) {
         return new ZAction("", ZActionType.UNKNOWN, "");
      }

      String trimmed = raw.trim();
      if (trimmed.isEmpty() || !trimmed.startsWith("[")) {
         return new ZAction(trimmed, ZActionType.UNKNOWN, trimmed);
      }

      int closingIndex = trimmed.indexOf(']');
      if (closingIndex <= 1) {
         return new ZAction(trimmed, ZActionType.UNKNOWN, "");
      }

      String token = trimmed.substring(1, closingIndex).trim();
      String argument = trimmed.substring(closingIndex + 1).trim();
      ZActionType type = ZActionType.fromToken(token);
      if (type == ZActionType.UNKNOWN) {
         warnOnce("[" + token + "]");
      }

      return new ZAction(trimmed, type, argument);
   }

   private static void warnOnce(String token) {
      if (!warnedActions.add(token)) {
         return;
      }

      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (plugin != null) {
         plugin.warning("Warning: unsupported GUI action " + token + " was skipped.");
      }
   }
}
