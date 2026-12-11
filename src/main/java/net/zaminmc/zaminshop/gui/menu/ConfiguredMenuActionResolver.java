package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.entity.Player;

final class ConfiguredMenuActionResolver {
   private ConfiguredMenuActionResolver() {
   }

   static Map<String, List<String>> resolve(ZaminShopPlugin plugin, Player player, String menuId, ZMenuItemDefinition item, MenuSession session, MenuDiagnostics diagnostics) {
      Map<String, List<String>> actions = new LinkedHashMap<>(item.getClickActions());
      String type = item.getType() == null ? "" : item.getType().toUpperCase(Locale.ROOT);
      if (!actions.isEmpty()) {
         return actions;
      }

      if ("SHOP_CATEGORY".equals(type)) {
         String categoryId = firstNonBlank(item.getStringMetadata("shop"), item.getStringMetadata("category"));
         if (categoryId == null) {
            return actions;
         }

         String shopPackId = session == null ? null : session.getShopPackId();
         if (plugin == null || plugin.getShopManager() == null) {
            actions.put("left", Collections.singletonList(shopPackId == null ? "[shop] " + categoryId : "[openshopcategory] " + shopPackId + " " + categoryId));
            return actions;
         }

         Shop targetShop = plugin.getShopManager().resolveShop(categoryId, shopPackId);
         if (targetShop == null) {
            String warningKey = menuId + ":" + item.getId() + ":" + categoryId + ":" + (shopPackId == null ? "" : shopPackId);
            diagnostics.warningOnce(warningKey, net.zaminmc.zaminshop.config.Lang.WARN_MENU_ITEM_DISABLED_TARGET.format("%menu%", menuId, "%item%", item.getId(), "%shop%", categoryId));
            return actions;
         }

         if (player != null && !targetShop.hasAccess(player)) {
            return Collections.emptyMap();
         }

         actions.put("left", Collections.singletonList(shopPackId == null ? "[shop] " + categoryId : "[openshopcategory] " + shopPackId + " " + categoryId));
         return actions;
      }

      if ("BACK".equals(type)) {
         actions.put("left", Collections.singletonList("[back]"));
         return actions;
      }

      if ("PREVIOUS_PAGE".equals(type)) {
         actions.put("left", Collections.singletonList("[previous_page]"));
         return actions;
      }

      if ("NEXT_PAGE".equals(type)) {
         actions.put("left", Collections.singletonList("[next_page]"));
         return actions;
      }

      if ("PLAYER_SETTING".equals(type) || "CONFIRM".equals(type)) {
         String settingKey = ConfiguredStatefulMenuItemRenderer.resolvePlayerSettingKey(item);
         if (!settingKey.isEmpty()) {
            actions.put("left", Collections.singletonList("[toggle_player_setting] " + settingKey));
         }
         return actions;
      }

      if ("SEARCH".equals(type)) {
         String configuredMode = item.getStringMetadata("input-mode");
         actions.put("left", Collections.singletonList("[search] " + (configuredMode == null ? "" : configuredMode.trim().toUpperCase(Locale.ROOT))));
         return actions;
      }

      // Amount behavior types (AMOUNT_CONFIRM, OPEN_BULK_BUY, ...) are no longer
      // supported: configure click actions such as [amount_confirm] or
      // [open_bulk_buy] directly. The validator reports the old types with this
      // guidance.

      return actions;
   }

   private static String firstNonBlank(String... values) {
      for(String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            return value;
         }
      }

      return null;
   }
}
