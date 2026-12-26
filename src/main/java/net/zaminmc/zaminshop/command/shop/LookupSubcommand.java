package net.zaminmc.zaminshop.command.shop;

import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.service.item.ItemLookupService;
import net.zaminmc.zaminshop.util.InventoryUtils;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public class LookupSubcommand extends ZaminSubCommand {
   public LookupSubcommand() {
      this.aliases.add("lookup");
      this.correctUsage = "/zaminshop lookup";
      this.permission = "zaminshop.admin.lookup";
      this.senderMustBePlayer = true;
   }

   @Override
   public void execute() {
      ItemStack itemInHand = InventoryUtils.getItemInPlayersMainHand(this.player);
      if (itemInHand == null || itemInHand.getType() == Material.AIR) {
         this.msg(Lang.MSG_CMD_ZAMINSHOP_LOOKUP_NOITEM.toMsg());
         return;
      }

      this.msg(Lang.MSG_CMD_ZAMINSHOP_LOOKUP_HEADER.toMsg());
      List<String> lines = new ItemLookupService(this.main.getItemManager()).format(itemInHand);
      for(String line : lines) {
         this.msg(line);
      }
   }
}
