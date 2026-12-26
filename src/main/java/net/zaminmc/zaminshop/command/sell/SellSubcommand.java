package net.zaminmc.zaminshop.command.sell;

import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import net.zaminmc.zaminshop.util.InventoryUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class SellSubcommand extends ZaminSubCommand {
   public void execute() {
   }

   boolean assertPlayerInAllowedWorld(Player player) {
      if (Settings.disableShopsInWorlds.contains(player.getLocation().getWorld().getName())) {
         this.notice(NotificationKey.SHOP_WORLD_BLOCKED, Lang.MSG_WORLDBANNED.toMsg().replace("%world%", player.getLocation().getWorld().getName()));
         return true;
      } else {
         return false;
      }
   }

   boolean assertPlayerInAllowedGamemode(Player player) {
      if (Settings.disableShopsInGamemodes.contains(player.getGameMode())) {
         this.notice(NotificationKey.SHOP_GAMEMODE_BLOCKED, Lang.MSG_GAMEMODEBANNED.toMsg().replace("%gamemode%", player.getGameMode().toString().toLowerCase()));
         return true;
      } else {
         return false;
      }
   }

   boolean assertPlayerHasItemInHand(Player player) {
      ItemStack itemInHand = InventoryUtils.getItemInPlayersMainHand(player);
      if (itemInHand != null && itemInHand.getType() != Material.AIR) {
         return false;
      } else {
         this.notice(NotificationKey.INSUFFICIENT_ITEMS, Lang.MSG_SELLHAND_NOITEM.toMsg());
         return true;
      }
   }
}


