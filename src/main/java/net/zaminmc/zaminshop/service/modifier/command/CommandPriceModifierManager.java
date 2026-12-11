package net.zaminmc.zaminshop.service.modifier.command;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.modifier.PriceModifierActionType;
import net.zaminmc.zaminshop.service.player.PlayerData;
import org.bukkit.OfflinePlayer;

public class CommandPriceModifierManager {
   private final ZaminShopPlugin main;

   public CommandPriceModifierManager(ZaminShopPlugin plugin) {
      this.main = plugin;
   }

   public double getItemPriceModifier(OfflinePlayer player, ShopItem shopItem, PriceModifierActionType actionType) {
      return this.data(player).getPriceModifiers().getItemModifier(shopItem, actionType);
   }

   public void setItemPriceModifier(OfflinePlayer player, ShopItem shopItem, PriceModifierActionType actionType, double value) {
      PlayerData playerData = this.data(player);
      playerData.getPriceModifiers().setItemModifier(shopItem, actionType, value);
      this.save(playerData);
   }

   public void resetItemPriceModifier(OfflinePlayer player, ShopItem shopItem, PriceModifierActionType actionType) {
      PlayerData playerData = this.data(player);
      playerData.getPriceModifiers().resetItemModifier(shopItem, actionType);
      this.save(playerData);
   }

   public double getShopPriceModifier(OfflinePlayer player, Shop shop, PriceModifierActionType actionType) {
      return this.data(player).getPriceModifiers().getShopModifier(shop, actionType);
   }

   public void setShopPriceModifier(OfflinePlayer player, Shop shop, PriceModifierActionType actionType, double value) {
      PlayerData playerData = this.data(player);
      playerData.getPriceModifiers().setShopModifier(shop, actionType, value);
      this.save(playerData);
   }

   public void resetShopPriceModifier(OfflinePlayer player, Shop shop, PriceModifierActionType actionType) {
      PlayerData playerData = this.data(player);
      playerData.getPriceModifiers().resetShopModifier(shop, actionType);
      this.save(playerData);
   }

   public double getGlobalPriceModifier(OfflinePlayer player, PriceModifierActionType actionType) {
      return this.data(player).getPriceModifiers().getGlobalModifier(actionType);
   }

   public void setGlobalPriceModifier(OfflinePlayer player, PriceModifierActionType actionType, double value) {
      PlayerData playerData = this.data(player);
      playerData.getPriceModifiers().setGlobalModifier(actionType, value);
      this.save(playerData);
   }

   public void resetGlobalPriceModifier(OfflinePlayer player, PriceModifierActionType actionType) {
      PlayerData playerData = this.data(player);
      playerData.getPriceModifiers().resetGlobalModifier(actionType);
      this.save(playerData);
   }

   private PlayerData data(OfflinePlayer player) {
      return this.main.getPlayerManager().getPlayerData(player);
   }

   private void save(PlayerData playerData) {
      this.main.getDataManager().savePlayerData(playerData);
   }
}
