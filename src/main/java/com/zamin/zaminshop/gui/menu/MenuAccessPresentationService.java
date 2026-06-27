package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.gui.menu.model.ZMenuItemDefinition;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.PlaceholderUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class MenuAccessPresentationService {
   private final ZaminShopPlugin plugin;

   public MenuAccessPresentationService(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   public ItemStack applyCategoryAccessState(Player player, ItemStack rendered, ZMenuItemDefinition item, String shopPackId, Map<String, String> placeholders, Map<String, List<String>> actions) {
      if (!"SHOP_CATEGORY".equalsIgnoreCase(item.getType()) || !actions.isEmpty()) {
         return rendered;
      } else {
         String shopId = firstNonBlank(item.getStringMetadata("shop"), item.getStringMetadata("category"));
         Shop targetShop = shopId == null || this.plugin == null ? null : this.plugin.getShopManager().resolveShop(shopId, shopPackId);
         return this.appendDeniedLore(rendered, player, placeholders, targetShop);
      }
   }

   public ItemStack applyLockedShopItemState(Player player, ItemStack rendered, ShopItem shopItem, Map<String, String> placeholders) {
      return this.appendDeniedLore(rendered, player, placeholders, shopItem == null ? null : shopItem.getShop(), this.resolvePermissionDeniedLore(shopItem));
   }

   public List<String> resolvePermissionDeniedLore(ShopItem shopItem) {
      if (shopItem != null && shopItem.getPermissionDeniedLore() != null && !shopItem.getPermissionDeniedLore().isEmpty()) {
         return shopItem.getPermissionDeniedLore();
      } else if (this.plugin != null && this.plugin.getLanguageManager() != null) {
         List<String> configuredLore = this.plugin.getLanguageManager().getStringList("GUI.ACCESS.ITEM_NOACCESS.LORE");
         return configuredLore.isEmpty() ? Collections.singletonList(Lang.MSG_ITEM_NOACCESS.toString()) : configuredLore;
      } else {
         return Collections.singletonList(Lang.MSG_ITEM_NOACCESS.toString());
      }
   }

   private ItemStack appendDeniedLore(ItemStack rendered, Player player, Map<String, String> placeholders, Shop targetShop) {
      return this.appendDeniedLore(rendered, player, placeholders, targetShop, this.resolvePermissionDeniedLore(null));
   }

   private ItemStack appendDeniedLore(ItemStack rendered, Player player, Map<String, String> placeholders, Shop targetShop, List<String> denyLore) {
      if (rendered == null || targetShop == null || player == null || targetShop.hasAccess(player)) {
         return rendered;
      } else {
         ItemMeta meta = rendered.getItemMeta();
         if (meta == null) {
            return rendered;
         } else {
            List<String> lore = meta.hasLore() && meta.getLore() != null ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
            lore.addAll(ChatUtils.fixColors(PlaceholderUtils.apply(player, denyLore, placeholders)));
            meta.setLore(lore);
            rendered.setItemMeta(meta);
            return rendered;
         }
      }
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
