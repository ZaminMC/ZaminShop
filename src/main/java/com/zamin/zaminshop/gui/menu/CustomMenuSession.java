package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.service.player.PlayerData;
import org.bukkit.entity.Player;

public class CustomMenuSession extends PagedMenuSession {
   public CustomMenuSession(Player player, PlayerData playerData, String menuId, String previousMenuId) {
      super(player, playerData, MenuType.CUSTOM, (Shop)null);
      this.setMenuId(menuId);
      this.setPreviousMenuId(previousMenuId);
   }
}
