package net.zaminmc.zaminshop.command.shop;

import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.data.Callback;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.modifier.PriceModifierActionType;
import net.zaminmc.zaminshop.service.modifier.PriceModifierScope;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.util.NumberUtils;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

public class AddPriceModifierSubcommand extends ZaminSubCommand {
   public AddPriceModifierSubcommand() {
      this.aliases.add("addmodifier");
      this.aliases.add("setmodifier");
      this.aliases.add("am");
      this.aliases.add("sm");
      this.correctUsage = "/zaminshop addmodifier <item|shop|global>";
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
               AddPriceModifierSubcommand.this.msg(Lang.MSG_INVALIDPLAYER.toMsg());
               return;
            }

            consumer.accept(playerData);
         }

         public void onFailure(PlayerData playerData) {
            AddPriceModifierSubcommand.this.msg(Lang.MSG_ERROR.toMsg());
         }
      });
   }

   private void handle(PriceModifierScope scope, OfflinePlayer targetPlayer, PlayerData playerData) {
      if (scope == PriceModifierScope.ITEM) {
         this.addItemModifier(targetPlayer, playerData);
      } else if (scope == PriceModifierScope.SHOP) {
         this.addShopModifier(targetPlayer, playerData);
      } else if (scope == PriceModifierScope.GLOBAL) {
         this.addGlobalModifier(targetPlayer, playerData);
      }
   }

   private void addItemModifier(OfflinePlayer targetPlayer, PlayerData playerData) {
      if (this.args.length < 5) {
         this.msg(Lang.MSG_USAGE_SUBCOMMAND.toMsg().replace("%usage%", Lang.MSG_CMD_ZAMINSHOP_ADDMODIFIER_ITEM_USAGE.toString()));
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

      if (!NumberUtils.isPositiveDouble(this.args[4])) {
         this.msg(Lang.MSG_MODIFIER_INVALIDAMOUNT.toMsg());
         return;
      }

      double modifier = Double.parseDouble(this.args[4]);
      PriceModifierActionType actionType = this.readActionType(5);
      if (actionType == null) {
         return;
      }

      playerData.getPriceModifiers().setItemModifier(shopItem, actionType, modifier);
      this.main.getDataManager().savePlayerData(playerData);
      this.notifyTarget(targetPlayer, Lang.MSG_CMD_ZAMINSHOP_ADDMODIFIER_ITEM_ADDEDBY.toMsg()
         .replace("%player%", this.getSenderName())
         .replace("%type%", actionType.getTranslation())
         .replace("%item%", itemId)
         .replace("%shop%", shopId)
         .replace("%modifier%", Settings.formatModifierString(modifier)));
      this.msg(Lang.MSG_CMD_ZAMINSHOP_ADDMODIFIER_ITEM_ADDED.toMsg()
         .replace("%player%", targetPlayer.getName())
         .replace("%type%", actionType.getTranslation())
         .replace("%item%", itemId)
         .replace("%shop%", shopId)
         .replace("%modifier%", Settings.formatModifierString(modifier)));
   }

   private void addShopModifier(OfflinePlayer targetPlayer, PlayerData playerData) {
      if (this.args.length < 4) {
         this.msg(Lang.MSG_USAGE_SUBCOMMAND.toMsg().replace("%usage%", Lang.MSG_CMD_ZAMINSHOP_ADDMODIFIER_SHOP_USAGE.toString()));
         return;
      }

      String shopId = this.args[2];
      Shop shop = this.main.getShopManager().getShopById(shopId);
      if (shop == null) {
         this.msg(Lang.MSG_INVALIDSHOP.toMsg().replace("%shop%", shopId));
         return;
      }

      if (!NumberUtils.isPositiveDouble(this.args[3])) {
         this.msg(Lang.MSG_MODIFIER_INVALIDAMOUNT.toMsg());
         return;
      }

      double modifier = Double.parseDouble(this.args[3]);
      PriceModifierActionType actionType = this.readActionType(4);
      if (actionType == null) {
         return;
      }

      playerData.getPriceModifiers().setShopModifier(shop, actionType, modifier);
      this.main.getDataManager().savePlayerData(playerData);
      this.notifyTarget(targetPlayer, Lang.MSG_CMD_ZAMINSHOP_ADDMODIFIER_SHOP_ADDEDBY.toMsg()
         .replace("%player%", this.getSenderName())
         .replace("%type%", actionType.getTranslation())
         .replace("%shop%", shopId)
         .replace("%modifier%", Settings.formatModifierString(modifier)));
      this.msg(Lang.MSG_CMD_ZAMINSHOP_ADDMODIFIER_SHOP_ADDED.toMsg()
         .replace("%player%", targetPlayer.getName())
         .replace("%type%", actionType.getTranslation())
         .replace("%shop%", shopId)
         .replace("%modifier%", Settings.formatModifierString(modifier)));
   }

   private void addGlobalModifier(OfflinePlayer targetPlayer, PlayerData playerData) {
      if (this.args.length < 3) {
         this.msg(Lang.MSG_USAGE_SUBCOMMAND.toMsg().replace("%usage%", Lang.MSG_CMD_ZAMINSHOP_ADDMODIFIER_GLOBAL_USAGE.toString()));
         return;
      }

      if (!NumberUtils.isPositiveDouble(this.args[2])) {
         this.msg(Lang.MSG_MODIFIER_INVALIDAMOUNT.toMsg());
         return;
      }

      double modifier = Double.parseDouble(this.args[2]);
      PriceModifierActionType actionType = this.readActionType(3);
      if (actionType == null) {
         return;
      }

      playerData.getPriceModifiers().setGlobalModifier(actionType, modifier);
      this.main.getDataManager().savePlayerData(playerData);
      this.notifyTarget(targetPlayer, Lang.MSG_CMD_ZAMINSHOP_ADDMODIFIER_GLOBAL_ADDEDBY.toMsg()
         .replace("%player%", this.getSenderName())
         .replace("%type%", actionType.getTranslation())
         .replace("%modifier%", Settings.formatModifierString(modifier)));
      this.msg(Lang.MSG_CMD_ZAMINSHOP_ADDMODIFIER_GLOBAL_ADDED.toMsg()
         .replace("%player%", targetPlayer.getName())
         .replace("%type%", actionType.getTranslation())
         .replace("%modifier%", Settings.formatModifierString(modifier)));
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
