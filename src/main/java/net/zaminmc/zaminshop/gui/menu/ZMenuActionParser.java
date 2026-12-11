package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.gui.menu.model.ZAction;
import net.zaminmc.zaminshop.gui.menu.model.ZActionType;

public final class ZMenuActionParser {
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
      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (plugin != null) {
         new MenuDiagnostics(plugin).warningOnce("unsupported-action:" + token, "Warning: unsupported GUI action " + token + " was skipped.");
      }
   }
}
