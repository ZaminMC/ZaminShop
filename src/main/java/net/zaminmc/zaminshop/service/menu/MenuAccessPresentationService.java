package net.zaminmc.zaminshop.service.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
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

}
