package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.security.permission.PermissionManager;
import net.zaminmc.zaminshop.service.economy.EconomyType;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.util.ItemUtils;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class Shop {
   private String id;
   private String packId;
   private String localId;
   private String name;
   private int size;
   private int pages;
   private boolean enablePerItemPermissions;
   private boolean denyDirectAccess;
   private boolean enableBuyGUI;
   private boolean enableSellGUI;
   private boolean enableSellGUISellAll;
   private boolean enableBuyMoreGUI;
   private boolean enableSellMoreGUI;
   private String messageBuy;
   private String messageSell;
   private String messageSellAll;
   private String messageCannotAfford;
   private EconomyType economyType;
   private List<String> worldsWhitelist;
   private List<String> worldsBlacklist;
   private List<ShopItem> shopItems;
   private ZMenuDefinition menuDefinition;
   private List<String> openSubCommands = Collections.emptyList();
   private List<String> requiredPermissions = Collections.emptyList();
   private List<String> buyPermissions = Collections.emptyList();
   private List<String> currencyProviderIds = Collections.emptyList();

   public Shop(String id, String name, int size, EconomyType economyType, List<String> worldsWhitelist, List<String> worldsBlacklist) {
      this.id = id;
      this.name = name;
      this.size = size;
      this.economyType = economyType;
      this.worldsWhitelist = worldsWhitelist;
      this.worldsBlacklist = worldsBlacklist;
      this.shopItems = new ArrayList<ShopItem>();
   }

   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
   }

   public String getPackId() {
      return this.packId;
   }

   public void setPackId(String packId) {
      this.packId = packId;
   }

   public String getLocalId() {
      return this.localId;
   }

   public void setLocalId(String localId) {
      this.localId = localId;
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public int getSize() {
      return this.size;
   }

   public void setSize(int size) {
      this.size = size;
   }

   public boolean isEnablePerItemPermissions() {
      return this.enablePerItemPermissions;
   }

   public void setEnablePerItemPermissions(boolean enablePerItemPermissions) {
      this.enablePerItemPermissions = enablePerItemPermissions;
   }

   public boolean isDenyDirectAccess() {
      return this.denyDirectAccess;
   }

   public void setDenyDirectAccess(boolean denyDirectAccess) {
      this.denyDirectAccess = denyDirectAccess;
   }

   public boolean isEnableBuyGUI() {
      return this.enableBuyGUI;
   }

   public void setEnableBuyGUI(boolean enableBuyGUI) {
      this.enableBuyGUI = enableBuyGUI;
   }

   public boolean isEnableSellGUI() {
      return this.enableSellGUI;
   }

   public void setEnableSellGUI(boolean enableSellGUI) {
      this.enableSellGUI = enableSellGUI;
   }

   public boolean isEnableSellGUISellAll() {
      return this.enableSellGUISellAll;
   }

   public void setEnableSellGUISellAll(boolean enableSellGUISellAll) {
      this.enableSellGUISellAll = enableSellGUISellAll;
   }

   public boolean isEnableBuyMoreGUI() {
      return this.enableBuyMoreGUI;
   }

   public void setEnableBuyMoreGUI(boolean enableBuyMoreGUI) {
      this.enableBuyMoreGUI = enableBuyMoreGUI;
   }

   public boolean isEnableSellMoreGUI() {
      return this.enableSellMoreGUI;
   }

   public void setEnableSellMoreGUI(boolean enableSellMoreGUI) {
      this.enableSellMoreGUI = enableSellMoreGUI;
   }

   public String getMessageBuy() {
      return this.messageBuy;
   }

   public void setMessageBuy(String messageBuy) {
      this.messageBuy = messageBuy;
   }

   public String getMessageSell() {
      return this.messageSell;
   }

   public void setMessageSell(String messageSell) {
      this.messageSell = messageSell;
   }

   public String getMessageSellAll() {
      return this.messageSellAll;
   }

   public void setMessageSellAll(String messageSellAll) {
      this.messageSellAll = messageSellAll;
   }

   public String getMessageCannotAfford() {
      return this.messageCannotAfford;
   }

   public void setMessageCannotAfford(String messageCannotAfford) {
      this.messageCannotAfford = messageCannotAfford;
   }

   public EconomyType getEconomyType() {
      return this.economyType;
   }

   public void setEconomyType(EconomyType economyType) {
      this.economyType = economyType;
   }

   public List<String> getWorldsWhitelist() {
      return this.worldsWhitelist;
   }

   public void setWorldsWhitelist(List<String> worldsWhitelist) {
      this.worldsWhitelist = worldsWhitelist;
   }

   public List<String> getWorldsBlacklist() {
      return this.worldsBlacklist;
   }

   public void setWorldsBlacklist(List<String> worldsBlacklist) {
      this.worldsBlacklist = worldsBlacklist;
   }

   public List<ShopItem> getShopItems() {
      return this.shopItems;
   }

   public void setShopItems(List<ShopItem> shopItems) {
      this.shopItems = shopItems;
      this.pages = this.shopItems.stream().max(Comparator.comparing(ShopItem::getPage)).map(ShopItem::getPage).orElse(1);
   }

   public ShopItem getShopItem(String itemId) {
      for(ShopItem shopItem : this.shopItems) {
         if (shopItem.getId().equalsIgnoreCase(itemId)) {
            return shopItem;
         }
      }

      return null;
   }

   public ShopItem getShopItem(int page, int slot) {
      for(ShopItem shopItem : this.shopItems) {
         if (shopItem.getPage() == page && shopItem.getSlot() == slot) {
            return shopItem;
         }
      }

      return null;
   }

   public ZMenuDefinition getMenuDefinition() {
      return this.menuDefinition;
   }

   public void setMenuDefinition(ZMenuDefinition menuDefinition) {
      this.menuDefinition = menuDefinition;
   }

   public List<String> getOpenSubCommands() {
      return this.openSubCommands;
   }

   public void setOpenSubCommands(List<String> openSubCommands) {
      this.openSubCommands = openSubCommands == null ? Collections.emptyList() : new ArrayList<>(openSubCommands);
   }

   public List<String> getRequiredPermissions() {
      return this.requiredPermissions;
   }

   public void setRequiredPermissions(List<String> requiredPermissions) {
      this.requiredPermissions = requiredPermissions == null ? Collections.emptyList() : new ArrayList<>(requiredPermissions);
   }

   public List<String> getCurrencyProviderIds() {
      return this.currencyProviderIds;
   }

   public void setCurrencyProviderIds(List<String> currencyProviderIds) {
      this.currencyProviderIds = currencyProviderIds == null ? Collections.<String>emptyList() : new ArrayList<String>(currencyProviderIds);
   }

   public List<String> getBuyPermissions() {
      return this.buyPermissions;
   }

   public void setBuyPermissions(List<String> buyPermissions) {
      this.buyPermissions = buyPermissions == null ? Collections.<String>emptyList() : new ArrayList<String>(buyPermissions);
   }

   public int getPages() {
      return this.pages;
   }

   public boolean hasAccess(Player player) {
      return this.requiredPermissions == null || this.requiredPermissions.stream().allMatch(player::hasPermission);
   }

   public boolean hasBuyAccess(Player player) {
      return this.buyPermissions == null || this.buyPermissions.stream().allMatch(player::hasPermission);
   }

   public boolean hasAccessToItem(Player player, ShopItem shopItem, boolean notifyPlayer) {
      if (!shopItem.hasRequiredPermissions(player)) {
         this.sendNoItemAccessMessage(player, notifyPlayer);
         return false;
      }

      if (this.enablePerItemPermissions && !this.hasPerItemPermission(player, shopItem)) {
         this.sendNoItemAccessMessage(player, notifyPlayer);
         return false;
      }

      return true;
   }

   private boolean hasPerItemPermission(Player player, ShopItem shopItem) {
      return PermissionManager.hasPermission(player, "zaminshop.player.items." + this.id + "." + shopItem.getId())
            || PermissionManager.hasPermission(player, "zaminshop.player.items." + this.id + ".*");
   }

   private void sendNoItemAccessMessage(Player player, boolean notifyPlayer) {
      if (notifyPlayer) {
         ZaminShopPlugin.getInstance().getNotificationService().send(
            player,
            NotificationKey.ITEM_ACCESS_DENIED,
            Lang.MSG_ITEM_NOACCESS.toMsg()
         );
      }
   }

   public List<ShopItem> findShopItems(Player player, ItemStack itemStack) {
      return this.findShopItems(player, itemStack, false);
   }

   public List<ShopItem> findShopItems(Player player, ItemStack itemStack, boolean sellContext) {
      List<ShopItem> matchingItems = new ArrayList<ShopItem>();
      for(ShopItem shopItem : this.shopItems) {
         if (this.hasAccessToItem(player, shopItem, false) && this.matchesConfiguredItem(itemStack, shopItem, sellContext)) {
            matchingItems.add(shopItem);
         }
      }

      return matchingItems;
   }

   public ShopItem findShopItem(Player player, ItemStack itemStack, boolean requirePositiveSellPrice) {
      for(ShopItem shopItem : this.shopItems) {
         if (this.hasAccessToItem(player, shopItem, false) && this.matchesConfiguredItem(itemStack, shopItem, true)) {
            double sellPrice = shopItem.getSellPrice(player);
            if (!requirePositiveSellPrice || sellPrice > 0.0D) {
               return shopItem;
            }
         }
      }

      return null;
   }

   public ShopItem findShopItem(ItemStack itemStack, boolean requirePositiveSellPrice) {
      for(ShopItem shopItem : this.shopItems) {
         if ((!requirePositiveSellPrice || shopItem.getSellPrice() > 0.0D) && this.matchesConfiguredItem(itemStack, shopItem, true)) {
            return shopItem;
         }
      }

      return null;
   }

   private boolean matchesConfiguredItem(ItemStack itemStack, ShopItem shopItem, boolean sellContext) {
      if (ItemUtils.compareItemStacks(itemStack, shopItem.getItem(), shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost())) {
         return true;
      }

      return sellContext
         && shopItem.isCompareMeta()
         && ItemUtils.compareItemStacksIgnoringDisplayText(itemStack, shopItem.getItem(), shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost(), true);
   }

   public EconomyProvider getEconomyProvider() {
      return ZaminShopPlugin.getInstance().getEconomyManager().getEconomyProvider(this.economyType);
   }

   public EconomyProvider getEconomyProvider(String providerId) {
      EconomyProvider provider = ZaminShopPlugin.getInstance().getEconomyManager().getEconomyProvider(providerId);
      return provider == null ? this.getEconomyProvider() : provider;
   }

   @Override
   public boolean equals(Object other) {
      if (this == other) {
         return true;
      }

      if (!(other instanceof Shop)) {
         return false;
      }

      Shop shop = (Shop)other;
      return Objects.equals(this.id, shop.id);
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.id);
   }
}
