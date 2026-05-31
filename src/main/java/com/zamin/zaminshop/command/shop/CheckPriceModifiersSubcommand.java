package com.zamin.zaminshop.command.shop;

import com.zamin.zaminshop.common.support.BSubCommand;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.data.Callback;
import com.zamin.zaminshop.exception.player.PlayerDataNotLoadedException;
import com.zamin.zaminshop.service.modifier.PriceModifierEntry;
import com.zamin.zaminshop.service.modifier.PriceModifierScope;
import com.zamin.zaminshop.service.modifier.command.CommandPriceModifiers;
import com.zamin.zaminshop.service.modifier.permission.PermissionPriceModifier;
import com.zamin.zaminshop.service.player.PlayerData;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

public class CheckPriceModifiersSubcommand extends BSubCommand {
   public CheckPriceModifiersSubcommand() {
      this.aliases.add("viewmodifiers");
      this.aliases.add("viewmodifier");
      this.aliases.add("checkmodifiers");
      this.aliases.add("checkmodifier");
      this.aliases.add("vm");
      this.aliases.add("cm");
      this.correctUsage = "/zaminshop checkmodifiers <player>";
      this.permission = "zaminshop.admin.modifier";
      this.senderMustBePlayer = false;
   }

   public void execute() {
      if (this.args.length < 1) {
         this.sendCorrectUsage();
         return;
      }

      OfflinePlayer targetPlayer = Bukkit.getOfflinePlayer(this.args[0]);
      if (targetPlayer == null) {
         this.msg(Lang.MSG_INVALIDPLAYER.toMsg());
         return;
      }

      this.withPlayerData(targetPlayer, playerData -> this.handle(targetPlayer, playerData));
   }

   private void withPlayerData(final OfflinePlayer targetPlayer, final PlayerDataConsumer consumer) {
      if (this.main.getPlayerManager().isPlayerLoaded(targetPlayer)) {
         try {
            consumer.accept(this.main.getPlayerManager().getPlayerData(targetPlayer));
         } catch (PlayerDataNotLoadedException exception) {
            this.msg(Lang.MSG_ERROR.toMsg());
         }
         return;
      }

      this.main.getDataManager().retrievePlayerData(targetPlayer.getName(), new Callback<PlayerData>() {
         public void onSuccess(PlayerData playerData) {
            if (playerData == null) {
               CheckPriceModifiersSubcommand.this.msg(Lang.MSG_INVALIDPLAYER.toMsg());
               return;
            }

            consumer.accept(playerData);
         }

         public void onFailure(PlayerData playerData) {
            CheckPriceModifiersSubcommand.this.msg(Lang.MSG_ERROR.toMsg());
         }
      });
   }

   private void handle(OfflinePlayer targetPlayer, PlayerData playerData) {
      CommandPriceModifiers commandModifiers = playerData.getPriceModifiers();
      String globalModifiers = commandModifiers.getGlobalModifier().formatPlaceholders(Lang.MSG_CMD_ZAMINSHOP_CHECKMODIFIERS_ENTRY_GLOBAL.toString());
      String shopModifiers = this.formatShopCommandModifiers(commandModifiers);
      String itemModifiers = this.formatItemCommandModifiers(commandModifiers);
      this.msg(Lang.MSG_CMD_ZAMINSHOP_CHECKMODIFIERS_VIEW.toMsg()
         .replace("%player%", targetPlayer.getName())
         .replace("%global%", globalModifiers)
         .replace("%shop%", shopModifiers)
         .replace("%item%", itemModifiers));

      if (targetPlayer.isOnline()) {
         this.sendPermissionModifierView(targetPlayer.getPlayer());
      }
   }

   private String formatShopCommandModifiers(CommandPriceModifiers commandModifiers) {
      StringBuilder builder = new StringBuilder();
      for(Map.Entry<String, PriceModifierEntry> entry : commandModifiers.getShopModifiers().entrySet()) {
         builder.append(entry.getValue().formatPlaceholders(Lang.MSG_CMD_ZAMINSHOP_CHECKMODIFIERS_ENTRY_SHOP.toString()).replace("%shop%", entry.getKey())).append("\n");
      }
      return builder.toString();
   }

   private String formatItemCommandModifiers(CommandPriceModifiers commandModifiers) {
      StringBuilder builder = new StringBuilder();
      for(Map.Entry<String, Map<String, PriceModifierEntry>> shopEntry : commandModifiers.getItemModifiers().entrySet()) {
         for(Map.Entry<String, PriceModifierEntry> itemEntry : shopEntry.getValue().entrySet()) {
            builder.append(itemEntry.getValue().formatPlaceholders(Lang.MSG_CMD_ZAMINSHOP_CHECKMODIFIERS_ENTRY_ITEM.toString())
               .replace("%shop%", shopEntry.getKey())
               .replace("%item%", itemEntry.getKey())).append("\n");
         }
      }
      return builder.toString();
   }

   private void sendPermissionModifierView(Player targetPlayer) {
      List<PermissionPriceModifier> permissionModifiers = this.main.getPriceModifierManager().getPermissionPriceModifierManager().getPlayerPermissionPriceModifiers(targetPlayer);
      StringBuilder globalModifiers = new StringBuilder();
      StringBuilder shopModifiers = new StringBuilder();
      StringBuilder itemModifiers = new StringBuilder();

      for(PermissionPriceModifier modifier : permissionModifiers) {
         if (modifier.getScope() == PriceModifierScope.GLOBAL) {
            globalModifiers.append(modifier.formatPlaceholders(Lang.MSG_CMD_ZAMINSHOP_CHECKMODIFIERS_ENTRY_GLOBAL.toString())).append("\n");
         } else if (modifier.getScope() == PriceModifierScope.SHOP) {
            shopModifiers.append(modifier.formatPlaceholders(Lang.MSG_CMD_ZAMINSHOP_CHECKMODIFIERS_ENTRY_SHOP.toString()).replace("%shop%", modifier.getShopId())).append("\n");
         } else if (modifier.getScope() == PriceModifierScope.ITEM) {
            itemModifiers.append(modifier.formatPlaceholders(Lang.MSG_CMD_ZAMINSHOP_CHECKMODIFIERS_ENTRY_SHOP.toString())
               .replace("%shop%", modifier.getShopId())
               .replace("%item%", modifier.getShopItemId())).append("\n");
         }
      }

      this.msg(Lang.MSG_CMD_ZAMINSHOP_CHECKMODIFIERS_PERMISSION_VIEW.toMsg()
         .replace("%player%", targetPlayer.getName())
         .replace("%global%", globalModifiers.toString())
         .replace("%shop%", shopModifiers.toString())
         .replace("%item%", itemModifiers.toString()));
   }

   private interface PlayerDataConsumer {
      void accept(PlayerData playerData);
   }
}
