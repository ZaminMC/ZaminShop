package net.zaminmc.zaminshop.command.shop;

import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.security.permission.PermissionManager;
import net.zaminmc.zaminshop.service.blocklink.BlockPosition;
import net.zaminmc.zaminshop.service.blocklink.BlockLinkService;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import net.zaminmc.zaminshop.util.ChatUtils;

/**
 * Manages persistent world blocks that open a configured shop or shop pack.
 */
public final class BlockLinkSubcommand extends ZaminSubCommand {
   public BlockLinkSubcommand() {
      this.aliases.add("blocklink");
      this.correctUsage = "/zaminshop blocklink";
      this.permission = "";
      this.senderMustBePlayer = false;
   }

   @Override
   public void execute() {
      BlockLinkService service = this.main.getBlockLinkService();
      if (service == null || !service.isEnabled()) {
         this.msgConfig("MSG.BLOCK_LINK.DISABLED");
         return;
      }
      if (this.args.length == 0) {
         this.sendCorrectUsage();
         return;
      }

      String action = this.args[0].toLowerCase(java.util.Locale.ROOT);
      if (!"cancel".equals(action) && !"tp".equals(action) && !PermissionManager.hasPermission(this.sender, "zaminshop.admin.block-links." + action)) {
         this.msg(Lang.MSG_NOACCESS.toMsg());
         return;
      }
      if ("add".equals(action)) {
         this.beginAdd(service);
      } else if ("tp".equals(action)) {
         this.teleportToLink();
      } else if ("remove".equals(action)) {
         this.beginRemove(service);
      } else if ("list".equals(action)) {
         this.list(service);
      } else if ("clear".equals(action)) {
         this.clear(service);
      } else if ("cancel".equals(action)) {
         if (!this.isPlayer()) {
            this.msgConfig("MSG.INGAMEONLY");
         } else if (service.cancel(this.player)) {
            this.msgConfig("MSG.BLOCK_LINK.CANCELLED");
         } else {
            this.msgConfig("MSG.BLOCK_LINK.NOT_PENDING");
         }
      } else {
         this.sendCorrectUsage();
      }
   }

   private void beginAdd(BlockLinkService service) {
      if (!this.isPlayer()) {
         this.msgConfig("MSG.INGAMEONLY");
         return;
      }
      if (this.args.length < 2 || this.args[1] == null || this.args[1].trim().isEmpty()) {
         this.sendCorrectUsage();
         return;
      }
      if (!service.targetExists(this.args[1])) {
         this.msgConfig("MSG.BLOCK_LINK.SHOP_MISSING", "%shop%", this.args[1]);
         return;
      }
      service.beginAdd(this.player, this.args[1]);
      this.msgConfig("MSG.BLOCK_LINK.WAITING_ADD", "%shop%", this.args[1]);
   }

   private void beginRemove(BlockLinkService service) {
      if (!this.isPlayer()) {
         this.msgConfig("MSG.INGAMEONLY");
         return;
      }
      service.beginRemove(this.player);
      this.msgConfig("MSG.BLOCK_LINK.WAITING_REMOVE");
   }

   private void list(BlockLinkService service) {
      String target = this.args.length < 2 ? "" : this.args[1];
      List<BlockLinkService.BlockLinkEntry> positions = service.listEntries(target);
      this.msgConfig(
         target.isEmpty() ? "MSG.BLOCK_LINK.LIST_HEADER_ALL" : "MSG.BLOCK_LINK.LIST_HEADER",
         "%shop%", target,
         "%count%", positions.size()
      );
      if (positions.isEmpty()) {
         this.msgConfig("MSG.BLOCK_LINK.LIST_EMPTY");
         return;
      }
      for(BlockLinkService.BlockLinkEntry entry : positions) {
         BlockPosition position = entry.getPosition();
         String positionText = entry.getTarget() + " @ "
            + position.getWorldName() + " " + position.getX() + " " + position.getY() + " " + position.getZ();
         String command = "/zaminshop blocklink tp " + position.getWorldName() + " " + position.getX() + " " + position.getY() + " " + position.getZ();
         this.sendCommandButtonLine(
            this.main.getLanguageManager().get("MSG.BLOCK_LINK.LIST_ENTRY", "%position%", positionText),
            "&b[TP]",
            "&7Teleport to this linked block",
            command
         );
      }
   }

   private void clear(BlockLinkService service) {
      if (this.args.length < 2) {
         this.sendCorrectUsage();
         return;
      }
      int removed = service.clear(this.args[1]);
      this.msgConfig("MSG.BLOCK_LINK.CLEARED", "%shop%", this.args[1], "%count%", removed);
   }

   private void teleportToLink() {
      if (!this.isPlayer()) {
         this.msgConfig("MSG.INGAMEONLY");
         return;
      }
      if (!PermissionManager.hasPermission(this.sender, "zaminshop.admin.block-links.list")) {
         this.msg(Lang.MSG_NOACCESS.toMsg());
         return;
      }
      if (this.args.length < 5) {
         this.sendCorrectUsage();
         return;
      }

      String worldName = this.args[1];
      World world = Bukkit.getWorld(worldName);
      if (world == null) {
         this.msg(ChatUtils.fixColors("&cWorld '" + worldName + "' was not found."));
         return;
      }

      try {
         int x = Integer.parseInt(this.args[2]);
         int y = Integer.parseInt(this.args[3]);
         int z = Integer.parseInt(this.args[4]);
         this.player.teleport(new Location(world, x + 0.5D, y + 1.0D, z + 0.5D));
      } catch (NumberFormatException exception) {
         this.sendCorrectUsage();
      }
   }
}
