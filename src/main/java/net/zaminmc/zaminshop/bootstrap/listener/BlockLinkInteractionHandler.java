package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.service.blocklink.BlockLinkService;
import net.zaminmc.zaminshop.service.blocklink.BlockPosition;
import net.zaminmc.zaminshop.util.ChatUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

final class BlockLinkInteractionHandler {
   private final ZaminShopPlugin plugin;

   BlockLinkInteractionHandler(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   boolean handle(PlayerInteractEvent event) {
      BlockLinkService service = this.plugin.getBlockLinkService();
      if (service == null || !service.isEnabled() || event.getClickedBlock() == null || this.isOffHandInteraction(event)) {
         return false;
      }
      Action action = event.getAction();
      if (action != Action.RIGHT_CLICK_BLOCK && action != Action.LEFT_CLICK_BLOCK) {
         return false;
      }

      Player player = event.getPlayer();
      BlockPosition position = BlockPosition.from(event.getClickedBlock());
      if (action == Action.RIGHT_CLICK_BLOCK && service.hasPending(player)) {
         event.setCancelled(true);
         BlockLinkService.LinkResult result = service.applyPending(player, position);
         String key;
         if (result == BlockLinkService.LinkResult.ADDED) {
            key = "MSG.BLOCK_LINK.ADDED";
         } else if (result == BlockLinkService.LinkResult.REMOVED) {
            key = "MSG.BLOCK_LINK.REMOVED";
         } else if (result == BlockLinkService.LinkResult.ALREADY_EXISTS) {
            key = "MSG.BLOCK_LINK.ALREADY_EXISTS";
         } else {
            key = "MSG.BLOCK_LINK.NOT_FOUND";
         }
         player.sendMessage(ChatUtils.fixColors(this.plugin.getLanguageManager().get(key, "%shop%", String.valueOf(service.getTarget(position)))));
         return true;
      }

      String target = service.getTarget(position);
      if (target == null) {
         return false;
      }
      if (service.shouldOpenOn(action)) {
         if (service.shouldCancelInteraction()) {
            event.setCancelled(true);
         }
         if (!service.canUse(player)) {
            player.sendMessage(ChatUtils.fixColors(this.plugin.getLanguageManager().get("MSG.BLOCK_LINK.NO_PERMISSION")));
            return true;
         }
         if (!service.open(player, target)) {
            player.sendMessage(ChatUtils.fixColors(this.plugin.getLanguageManager().get("MSG.BLOCK_LINK.SHOP_MISSING", "%shop%", target)));
         }
         return true;
      }
      if (action == Action.LEFT_CLICK_BLOCK) {
         if (service.shouldShowLeftClickInfo() && service.shouldShowDebugInfo(player)) {
            player.sendMessage(ChatUtils.fixColors(this.plugin.getLanguageManager().get("MSG.BLOCK_LINK.INFO", "%shop%", target)));
            return true;
         }
         return false;
      }
      return false;
   }

   private boolean isOffHandInteraction(PlayerInteractEvent event) {
      try {
         Object hand = event.getClass().getMethod("getHand").invoke(event);
         return hand != null && "OFF_HAND".equals(String.valueOf(hand));
      } catch (ReflectiveOperationException ignored) {
         return false;
      }
   }
}
