package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.service.player.PlayerData;
import org.bukkit.entity.Player;

public class CustomMenuSession extends PagedMenuSession {
   public CustomMenuSession(Player player, PlayerData playerData, String menuId, String previousMenuId) {
      super(player, playerData, MenuType.CUSTOM, (Shop)null);
      this.setMenuId(menuId);
      this.setPreviousMenuId(previousMenuId);
   }
}
