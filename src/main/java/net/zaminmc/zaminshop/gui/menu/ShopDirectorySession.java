package net.zaminmc.zaminshop.gui.menu;

import java.util.List;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopDirectoryEntry;
import org.bukkit.entity.Player;

public class ShopDirectorySession extends MenuSession {
   public ShopDirectorySession(Player player, PlayerData playerData, MenuSession.MenuType type, Shop shop) {
      super(player, playerData, type, shop);
   }

   public void registerDirectoryActions(List<ShopDirectoryEntry> entries) {
      this.resetActions();

      for(ShopDirectoryEntry entry : entries) {
         for(int slot : entry.getSlots()) {
            this.registerAction(slot, "directory-slot:" + slot);
         }
      }
   }
}


