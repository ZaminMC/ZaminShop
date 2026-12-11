package net.zaminmc.zaminshop.gui.menu.model;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

public class ZClickContext extends ZMenuContext {
   private final int slot;
   private final ClickType clickType;

   public ZClickContext(ZaminShopPlugin plugin, Player player, MenuSession session, Shop shop, ShopItem shopItem, Map<String, String> placeholders, int slot, ClickType clickType) {
      super(plugin, player, session, shop, shopItem, placeholders);
      this.slot = slot;
      this.clickType = clickType;
   }

   public int getSlot() {
      return this.slot;
   }

   public ClickType getClickType() {
      return this.clickType;
   }
}
