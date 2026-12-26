package net.zaminmc.zaminshop.command.shop;

import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.data.Callback;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.modifier.PriceModifierActionType;
import net.zaminmc.zaminshop.service.modifier.PriceModifierScope;
import net.zaminmc.zaminshop.service.player.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

public class ResetPriceModifierSubcommand extends ZaminSubCommand {
   public ResetPriceModifierSubcommand() {
      this.aliases.add("resetmodifier");
      this.aliases.add("removemodifier");
      this.aliases.add("deletemodifier");
      this.aliases.add("rm");
      this.aliases.add("dm");
      this.correctUsage = "/zaminshop resetmodifier <item|shop|global>";
      this.permission = "zaminshop.admin.modifier";
      this.senderMustBePlayer = false;
   }

   public void execute() {
      if (this.args.length < 2) {
         this.sendCorrectUsage();
         return;
      }

      PriceModifierScope scope = PriceModifierScope.getScope(this.args[0]);
      if (scope == null) {
         this.sendCorrectUsage();
         return;
      }

      OfflinePlayer targetPlayer = Bukkit.getOfflinePlayer(this.args[1]);
      if (targetPlayer == null) {
         this.msg(Lang.MSG_INVALIDPLAYER.toMsg());
         return;
      }

      this.withPlayerData(targetPlayer, playerData -> this.handle(scope, targetPlayer, playerData));
   }

   private void withPlayerData(final OfflinePlayer targetPlayer, final PriceModifierDataConsumer consumer) {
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
               ResetPriceModifierSubcommand.this.msg(Lang.MSG_INVALIDPLAYER.toMsg());
               return;
            }

            consumer.accept(playerData);
         }

         public void onFailure(PlayerData playerData) {
            ResetPriceModifierSubcommand.this.msg(Lang.MSG_ERROR.toMsg());
         }
      });
   }

   private void handle(PriceModifierScope scope, OfflinePlayer targetPlayer, PlayerData playerData) {
      if (scope == PriceModifierScope.ITEM) {
         this.resetItemModifier(targetPlayer, playerData);
      } else if (scope == PriceModifierScope.SHOP) {
         this.resetShopModifier(targetPlayer, playerData);
      } else if (scope == PriceModifierScope.GLOBAL) {
         this.resetGlobalModifier(targetPlayer, playerData);
      }
   }

   private void resetItemModifier(OfflinePlayer targetPlayer, PlayerData playerData) {
      if (this.args.length < 4) {
         this.msg(Lang.MSG_USAGE_SUBCOMMAND.toMsg().replace("%usage%", Lang.MSG_CMD_ZAMINSHOP_RESETMODIFIER_ITEM_USAGE.toString()));
         return;
      }

      String shopId = this.args[2];
      Shop shop = this.main.getShopManager().getShopById(shopId);
      if (shop == null) {
         this.msg(Lang.MSG_INVALIDSHOP.toMsg().replace("%shop%", shopId));
         return;
      }

      String itemId = this.args[3];
      ShopItem shopItem = shop.getShopItem(itemId);
      if (shopItem == null) {
         this.msg(Lang.MSG_INVALIDITEM.toMsg().replace("%shop%", shopId).replace("%item%", itemId));
         return;
      }

      PriceModifierActionType actionType = this.readActionType(4);
      if (actionType == null) {
         return;
      }

      playerData.getPriceModifiers().resetItemModifier(shopItem, actionType);
      this.main.getDataManager().savePlayerData(playerData);
      this.notifyTarget(targetPlayer, Lang.MSG_CMD_ZAMINSHOP_RESETMODIFIER_ITEM_RESETBY.toMsg()
         .replace("%player%", this.getSenderName())
         .replace("%type%", actionType.getTranslation())
         .replace("%item%", itemId)
         .replace("%shop%", shopId));
      this.msg(Lang.MSG_CMD_ZAMINSHOP_RESETMODIFIER_ITEM_RESET.toMsg()
         .replace("%player%", targetPlayer.getName())
         .replace("%type%", actionType.getTranslation())
         .replace("%item%", itemId)
         .replace("%shop%", shopId));
   }

   private void resetShopModifier(OfflinePlayer targetPlayer, PlayerData playerData) {
      if (this.args.length < 3) {
         this.msg(Lang.MSG_USAGE_SUBCOMMAND.toMsg().replace("%usage%", Lang.MSG_CMD_ZAMINSHOP_RESETMODIFIER_SHOP_USAGE.toString()));
         return;
      }

      String shopId = this.args[2];
      Shop shop = this.main.getShopManager().getShopById(shopId);
      if (shop == null) {
         this.msg(Lang.MSG_INVALIDSHOP.toMsg().replace("%shop%", shopId));
         return;
      }

      PriceModifierActionType actionType = this.readActionType(3);
      if (actionType == null) {
         return;
      }

      playerData.getPriceModifiers().resetShopModifier(shop, actionType);
      this.main.getDataManager().savePlayerData(playerData);
      this.notifyTarget(targetPlayer, Lang.MSG_CMD_ZAMINSHOP_RESETMODIFIER_SHOP_RESETBY.toMsg()
         .replace("%player%", this.getSenderName())
         .replace("%type%", actionType.getTranslation())
         .replace("%shop%", shopId));
      this.msg(Lang.MSG_CMD_ZAMINSHOP_RESETMODIFIER_SHOP_RESET.toMsg()
         .replace("%player%", targetPlayer.getName())
         .replace("%type%", actionType.getTranslation())
         .replace("%shop%", shopId));
   }

   private void resetGlobalModifier(OfflinePlayer targetPlayer, PlayerData playerData) {
      PriceModifierActionType actionType = this.readActionType(2);
      if (actionType == null) {
         return;
      }

      playerData.getPriceModifiers().resetGlobalModifier(actionType);
      this.main.getDataManager().savePlayerData(playerData);
      this.notifyTarget(targetPlayer, Lang.MSG_CMD_ZAMINSHOP_RESETMODIFIER_GLOBAL_RESETBY.toMsg()
         .replace("%player%", this.getSenderName())
         .replace("%type%", actionType.getTranslation()));
      this.msg(Lang.MSG_CMD_ZAMINSHOP_RESETMODIFIER_GLOBAL_RESET.toMsg()
         .replace("%player%", targetPlayer.getName())
         .replace("%type%", actionType.getTranslation()));
   }

   private PriceModifierActionType readActionType(int index) {
      if (this.args.length <= index) {
         return PriceModifierActionType.BOTH;
      }

      PriceModifierActionType actionType = PriceModifierActionType.getType(this.args[index]);
      if (actionType == null) {
         this.msg(Lang.MSG_MODIFIER_INVALIDTYPE.toMsg());
      }
      return actionType;
   }

   private void notifyTarget(OfflinePlayer targetPlayer, String message) {
      if (targetPlayer.getPlayer() != null) {
         targetPlayer.getPlayer().sendMessage(message);
      }
   }

   private interface PriceModifierDataConsumer {
      void accept(PlayerData playerData);
   }
}
