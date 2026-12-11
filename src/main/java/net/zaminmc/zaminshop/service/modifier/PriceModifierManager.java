package net.zaminmc.zaminshop.service.modifier;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.modifier.command.CommandPriceModifierManager;
import net.zaminmc.zaminshop.service.modifier.permission.PermissionPriceModifier;
import net.zaminmc.zaminshop.service.modifier.permission.PermissionPriceModifierManager;
import org.bukkit.OfflinePlayer;

public class PriceModifierManager {
   private final ZaminShopPlugin main;
   private final CommandPriceModifierManager commandPriceModifierManager;
   private final PermissionPriceModifierManager permissionPriceModifierManager;

   public PriceModifierManager(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.commandPriceModifierManager = new CommandPriceModifierManager(plugin);
      this.permissionPriceModifierManager = new PermissionPriceModifierManager(plugin);
   }

   public CommandPriceModifierManager getCommandPriceModifierManager() {
      return this.commandPriceModifierManager;
   }

   public PermissionPriceModifierManager getPermissionPriceModifierManager() {
      return this.permissionPriceModifierManager;
   }

   public void loadPriceModifiers() {
      this.permissionPriceModifierManager.loadPermissionPriceModifiers();
      this.main.debug("Loaded " + this.permissionPriceModifierManager.getPermissionPriceModifiers().size() + " permission-based price modifiers.");
   }

   public int getLoadedPermissionModifierCount() {
      return this.permissionPriceModifierManager.getPermissionPriceModifiers().size();
   }

   public PriceModifier getPriceModifier(OfflinePlayer player, ShopItem shopItem, PriceModifierActionType actionType) {
      PermissionPriceModifier permissionModifier = null;
      double commandModifier = this.commandPriceModifierManager.getItemPriceModifier(player, shopItem, actionType);
      if (player.isOnline()) {
         permissionModifier = this.permissionPriceModifierManager.getPlayersPermissionPriceModifier(player.getPlayer(), shopItem, actionType);
      }
      return this.getEffectivePriceModifier(actionType, permissionModifier, commandModifier);
   }

   public void setPriceModifier(OfflinePlayer player, ShopItem shopItem, PriceModifierActionType actionType, double value) {
      this.commandPriceModifierManager.setItemPriceModifier(player, shopItem, actionType, value);
   }

   public void resetPriceModifier(OfflinePlayer player, ShopItem shopItem, PriceModifierActionType actionType) {
      this.commandPriceModifierManager.resetItemPriceModifier(player, shopItem, actionType);
   }

   public PriceModifier getPriceModifier(OfflinePlayer player, Shop shop, PriceModifierActionType actionType) {
      PermissionPriceModifier permissionModifier = null;
      double commandModifier = this.commandPriceModifierManager.getShopPriceModifier(player, shop, actionType);
      if (player.isOnline()) {
         permissionModifier = this.permissionPriceModifierManager.getShopPriceModifier(player.getPlayer(), shop, actionType);
      }
      return this.getEffectivePriceModifier(actionType, permissionModifier, commandModifier);
   }

   public void setPriceModifier(OfflinePlayer player, Shop shop, PriceModifierActionType actionType, double value) {
      this.commandPriceModifierManager.setShopPriceModifier(player, shop, actionType, value);
   }

   public void resetPriceModifier(OfflinePlayer player, Shop shop, PriceModifierActionType actionType) {
      this.commandPriceModifierManager.resetShopPriceModifier(player, shop, actionType);
   }

   public PriceModifier getPriceModifier(OfflinePlayer player, PriceModifierActionType actionType) {
      PermissionPriceModifier permissionModifier = null;
      double commandModifier = this.commandPriceModifierManager.getGlobalPriceModifier(player, actionType);
      if (player.isOnline()) {
         permissionModifier = this.permissionPriceModifierManager.getGlobalPriceModifier(player.getPlayer(), actionType);
      }
      return this.getEffectivePriceModifier(actionType, permissionModifier, commandModifier);
   }

   public void setPriceModifier(OfflinePlayer player, PriceModifierActionType actionType, double value) {
      this.commandPriceModifierManager.setGlobalPriceModifier(player, actionType, value);
   }

   public void resetPriceModifier(OfflinePlayer player, PriceModifierActionType actionType) {
      this.commandPriceModifierManager.resetGlobalPriceModifier(player, actionType);
   }

   private PriceModifier getEffectivePriceModifier(PriceModifierActionType actionType, PermissionPriceModifier permissionModifier, double commandModifier) {
      if (permissionModifier == null) {
         return new PriceModifier(PriceModifierType.COMMAND, commandModifier);
      }

      switch (Settings.priceModifiersType) {
         case COMMAND:
            return new PriceModifier(PriceModifierType.COMMAND, commandModifier);
         case PERMISSION:
            return new PriceModifier(PriceModifierType.PERMISSION, permissionModifier.getValue());
         case BOTH:
         default:
            return this.chooseBestModifier(actionType, permissionModifier, commandModifier);
      }
   }

   private PriceModifier chooseBestModifier(PriceModifierActionType actionType, PermissionPriceModifier permissionModifier, double commandModifier) {
      boolean commandModifierIsDefault = commandModifier == (double)1.0F;
      boolean commandBuyIsBetter = actionType == PriceModifierActionType.BUY && commandModifier < permissionModifier.getValue();
      boolean commandSellIsBetter = actionType == PriceModifierActionType.SELL && commandModifier > permissionModifier.getValue();
      if (!commandModifierIsDefault && (commandBuyIsBetter || commandSellIsBetter)) {
         return new PriceModifier(PriceModifierType.COMMAND, commandModifier);
      }
      return new PriceModifier(PriceModifierType.PERMISSION, permissionModifier.getValue());
   }
}
