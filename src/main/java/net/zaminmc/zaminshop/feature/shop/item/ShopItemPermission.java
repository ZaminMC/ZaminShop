package net.zaminmc.zaminshop.feature.shop.item;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import org.bukkit.entity.Player;

public class ShopItemPermission {
   private String permissionNode;
   private String worldName;

   public ShopItemPermission(String permissionNode, String world) {
      this.permissionNode = permissionNode;
      this.worldName = world;
   }

   public String getPermissionNode() {
      return this.permissionNode;
   }

   public void setPermissionNode(String permissionNode) {
      this.permissionNode = permissionNode;
   }

   public String getWorld() {
      return this.worldName;
   }

   public void setWorld(String world) {
      this.worldName = world;
   }

   public boolean has(Player player) {
      if (this.worldName == null) {
         return player.hasPermission(this.permissionNode);
      }

      if (ZaminShopPlugin.getInstance() == null || ZaminShopPlugin.getInstance().getPermissions() == null) {
         return player.hasPermission(this.permissionNode);
      }
      return ZaminShopPlugin.getInstance().getPermissions().playerHas(this.worldName, player, this.permissionNode);
   }
}

