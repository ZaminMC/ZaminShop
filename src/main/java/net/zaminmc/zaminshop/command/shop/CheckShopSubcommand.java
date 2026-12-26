package net.zaminmc.zaminshop.command.shop;

import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import net.zaminmc.zaminshop.util.InventoryUtils;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public class CheckShopSubcommand extends ZaminSubCommand {
   public CheckShopSubcommand() {
      this.aliases.add("check");
      this.correctUsage = "/zaminshop check";
      this.permission = "zaminshop.admin.check";
      this.senderMustBePlayer = true;
   }

   public void execute() {
      if (!this.assertPlayerHasItemInHand()) {
         ItemStack itemInHand = InventoryUtils.getItemInPlayersMainHand(this.player);
         if (this.main.getPlaceholderContextService() != null) {
            this.main.getPlaceholderContextService().setPlayerValue(this.player, "item", itemInHand.getType().name());
            this.main.getPlaceholderContextService().setPlayerValue(this.player, "material", itemInHand.getType().name());
            this.main.getPlaceholderContextService().setPlayerValue(this.player, "damage", String.valueOf(itemInHand.getDurability()));
         }

         this.msg(Lang.MSG_CMD_ZAMINSHOP_CHECK_ITEM.toMsg().replace("%material%", itemInHand.getType().name()).replace("%damage%", String.valueOf(itemInHand.getDurability())));
      }
   }

   boolean assertPlayerHasItemInHand() {
      ItemStack itemInHand = InventoryUtils.getItemInPlayersMainHand(this.player);
      if (itemInHand != null && itemInHand.getType() != Material.AIR) {
         return false;
      } else {
         this.msg(Lang.MSG_CMD_ZAMINSHOP_CHECK_NOITEM.toMsg());
         return true;
      }
   }
}


