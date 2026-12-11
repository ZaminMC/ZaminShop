package net.zaminmc.zaminshop.bootstrap;

import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.exception.api.ExternalSpawnerProviderNameConflictException;
import net.zaminmc.zaminshop.service.modifier.PriceModifier;
import net.zaminmc.zaminshop.service.modifier.PriceModifierActionType;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.hook.item.ItemProvider;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.hook.spawner.external.provider.ExternalSpawnerProvider;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class ZaminShopRuntime {
   private static final double PRICE_UNAVAILABLE = -1.0D;

   private static ZaminShopPlugin plugin;

   public static Shop getShop(String shopId) {
      return plugin.getShopManager().getShopById(shopId);
   }

   public static void openShopDirectory(Player player) throws PlayerDataNotLoadedException {
      if (!plugin.getPlayerManager().isPlayerLoaded(player)) {
         throw new PlayerDataNotLoadedException(player);
      }

      plugin.getShopManager().openShopDirectory(player);
   }

   public static void openShop(Player player, String shopId, int page) throws PlayerDataNotLoadedException {
      if (!plugin.getPlayerManager().isPlayerLoaded(player)) {
         throw new PlayerDataNotLoadedException(player);
      }

      plugin.getShopManager().openShopMenu(player, shopId, page, false);
   }

   public static Shop getItemStackShop(Player player, ItemStack itemStack) {
      ShopItem shopItem = getShopItem(player, itemStack);
      return shopItem != null ? shopItem.getShop() : null;
   }

   public static Shop getItemStackShop(ItemStack itemStack) {
      ShopItem shopItem = getShopItem(itemStack);
      return shopItem != null ? shopItem.getShop() : null;
   }

   public static ShopItem getItemStackShopItem(Player player, ItemStack itemStack) {
      return getShopItem(player, itemStack);
   }

   public static ShopItem getItemStackShopItem(ItemStack itemStack) {
      return getShopItem(itemStack);
   }

   public static double getItemStackPriceBuy(Player player, ItemStack itemStack) {
      ShopItem shopItem = getShopItem(player, itemStack);
      return shopItem == null ? PRICE_UNAVAILABLE : shopItem.getBuyPriceForAmount(player, itemStack.getAmount());
   }

   public static double getItemStackPriceBuy(ItemStack itemStack) {
      ShopItem shopItem = getShopItem(itemStack);
      return shopItem == null ? PRICE_UNAVAILABLE : shopItem.getBuyPriceForAmount(itemStack.getAmount());
   }

   public static double getItemStackPriceSell(Player player, ItemStack itemStack) {
      ShopItem shopItem = getShopItem(player, itemStack);
      return shopItem == null ? PRICE_UNAVAILABLE : shopItem.getSellPriceForAmount(player, itemStack.getAmount());
   }

   public static double getItemStackPriceSell(ItemStack itemStack) {
      ShopItem shopItem = getShopItem(itemStack);
      return shopItem == null ? PRICE_UNAVAILABLE : shopItem.getSellPriceForAmount(itemStack.getAmount());
   }

   public static PriceModifier getPriceModifier(Player player, ShopItem shopItem, PriceModifierActionType actionType) {
      return plugin.getPriceModifierManager().getPriceModifier(player, shopItem, actionType);
   }

   public static void setPriceModifier(Player player, ShopItem shopItem, PriceModifierActionType actionType, double multiplier) {
      plugin.getPriceModifierManager().setPriceModifier(player, shopItem, actionType, multiplier);
   }

   public static void resetPriceModifier(Player player, ShopItem shopItem, PriceModifierActionType actionType) {
      plugin.getPriceModifierManager().resetPriceModifier(player, shopItem, actionType);
   }

   public static PriceModifier getPriceModifier(Player player, Shop shop, PriceModifierActionType actionType) {
      return plugin.getPriceModifierManager().getPriceModifier(player, shop, actionType);
   }

   public static void setPriceModifier(Player player, Shop shop, PriceModifierActionType actionType, double multiplier) {
      plugin.getPriceModifierManager().setPriceModifier(player, shop, actionType, multiplier);
   }

   public static void resetPriceModifier(Player player, Shop shop, PriceModifierActionType actionType) {
      plugin.getPriceModifierManager().resetPriceModifier(player, shop, actionType);
   }

   public static PriceModifier getPriceModifier(Player player, PriceModifierActionType actionType) {
      return plugin.getPriceModifierManager().getPriceModifier(player, actionType);
   }

   public static void setPriceModifier(Player player, PriceModifierActionType actionType, double multiplier) {
      plugin.getPriceModifierManager().setPriceModifier(player, actionType, multiplier);
   }

   public static void resetPriceModifier(Player player, PriceModifierActionType actionType) {
      plugin.getPriceModifierManager().resetPriceModifier(player, actionType);
   }

   public static void registerSpawnerProvider(ExternalSpawnerProvider spawnerProvider) throws ExternalSpawnerProviderNameConflictException {
      plugin.getSpawnerManager().registerExternalSpawnerProvider(spawnerProvider);
   }

   public static void registerEconomyProvider(EconomyProvider economyProvider) {
      plugin.getEconomyManager().registerCustomEconomyProvider(economyProvider);
   }

   public static void registerEconomyProvider(String providerId, EconomyProvider economyProvider) {
      plugin.getEconomyManager().registerCustomEconomyProvider(providerId, economyProvider);
   }

   public static void registerItemProvider(ItemProvider itemProvider) {
      plugin.getItemManager().registerItemProvider(itemProvider);
   }

   public static ZaminShopPlugin getPlugin() {
      return plugin;
   }

   static void setPlugin(ZaminShopPlugin pluginInstance) {
      plugin = pluginInstance;
   }

   private static ShopItem getShopItem(Player player, ItemStack itemStack) {
      return plugin.getShopManager().findShopItemByItemStack(player, itemStack, false);
   }

   private static ShopItem getShopItem(ItemStack itemStack) {
      return plugin.getShopManager().findShopItemByItemStack(itemStack, false);
   }
}


