package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.gui.click.GuiClickActions;
import com.zamin.zaminshop.gui.element.button.GuiButton;
import com.zamin.zaminshop.gui.menu.model.ZMenuDefinition;
import com.zamin.zaminshop.hook.economy.EconomyProvider;
import com.zamin.zaminshop.security.permission.PermissionManager;
import com.zamin.zaminshop.service.economy.EconomyType;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.util.ItemUtils;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class Shop {
   private String id;
   private String packId;
   private String localId;
   private String name;
   private Map<Integer, String> namePerPage;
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
   private ItemStack fillItem;
   private GuiClickActions guiClickActions;
   private List<String> worldsWhitelist;
   private List<String> worldsBlacklist;
   private List<ShopItem> shopItems;
   private GuiButton buttonGoBack;
   private GuiButton buttonPreviousPage;
   private GuiButton buttonNextPage;
   private ZMenuDefinition menuDefinition;
   private List<String> openSubCommands = Collections.emptyList();
   private List<String> requiredPermissions = Collections.emptyList();

   public Shop(String id, String name, Map<Integer, String> namePerPage, int size, EconomyType economyType, ItemStack fillItem, GuiClickActions guiClickActions, List<String> worldsWhitelist, List<String> worldsBlacklist) {
      this.id = id;
      this.name = name;
      this.namePerPage = namePerPage;
      this.size = size;
      this.economyType = economyType;
      this.fillItem = fillItem;
      this.guiClickActions = guiClickActions;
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

   public Map<Integer, String> getNamePerPage() {
      return this.namePerPage;
   }

   public void setNamePerPage(Map<Integer, String> namePerPage) {
      this.namePerPage = namePerPage;
   }

   public String getName(int page) {
      return this.namePerPage.containsKey(page) ? this.namePerPage.get(page) : this.name;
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

   public ItemStack getFillItem() {
      return this.fillItem;
   }

   public void setFillItem(ItemStack fillItem) {
      this.fillItem = fillItem;
   }

   public GuiClickActions getGuiClickActions() {
      return this.guiClickActions;
   }

   public void setGuiClickActions(GuiClickActions guiClickActions) {
      this.guiClickActions = guiClickActions;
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

   public GuiButton getButtonGoBack() {
      return this.resolveButton(this.buttonGoBack, Settings.buttonGoBack);
   }

   public void setButtonGoBack(GuiButton buttonGoBack) {
      this.buttonGoBack = buttonGoBack;
   }

   public GuiButton getButtonPreviousPage() {
      return this.resolveButton(this.buttonPreviousPage, Settings.buttonPreviousPage);
   }

   public void setButtonPreviousPage(GuiButton buttonPreviousPage) {
      this.buttonPreviousPage = buttonPreviousPage;
   }

   public GuiButton getButtonNextPage() {
      return this.resolveButton(this.buttonNextPage, Settings.buttonNextPage);
   }

   public void setButtonNextPage(GuiButton buttonNextPage) {
      this.buttonNextPage = buttonNextPage;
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

   private GuiButton resolveButton(GuiButton shopButton, GuiButton defaultButton) {
      return shopButton == null ? defaultButton : shopButton;
   }

   public int getPages() {
      return this.pages;
   }

   public boolean hasAccess(Player player) {
      return PermissionManager.hasPermission(player, "zaminshop.shops." + this.id) && (this.requiredPermissions == null || this.requiredPermissions.stream().allMatch(player::hasPermission));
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
      return PermissionManager.hasPermission(player, "zaminshop.item." + this.id + "." + shopItem.getId())
            || PermissionManager.hasPermission(player, "zaminshop.item." + this.id + ".*");
   }

   private void sendNoItemAccessMessage(Player player, boolean notifyPlayer) {
      if (notifyPlayer) {
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_NOACCESS.toString());
      }
   }

   public List<ShopItem> findShopItems(Player player, ItemStack itemStack) {
      List<ShopItem> matchingItems = new ArrayList<ShopItem>();
      for(ShopItem shopItem : this.shopItems) {
         if (this.hasAccessToItem(player, shopItem, false) && this.matchesConfiguredItem(itemStack, shopItem)) {
            matchingItems.add(shopItem);
         }
      }

      return matchingItems;
   }

   /** @deprecated */
   @Deprecated
   public ShopItem findShopItem(Player player, PlayerData playerData, ItemStack itemStack, boolean requirePositiveSellPrice) {
      return this.findShopItem(player, itemStack, requirePositiveSellPrice);
   }

   public ShopItem findShopItem(Player player, ItemStack itemStack, boolean requirePositiveSellPrice) {
      for(ShopItem shopItem : this.shopItems) {
         if (this.hasAccessToItem(player, shopItem, false) && this.matchesConfiguredItem(itemStack, shopItem)) {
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
         if ((!requirePositiveSellPrice || shopItem.getSellPrice() > 0.0D) && this.matchesConfiguredItem(itemStack, shopItem)) {
            return shopItem;
         }
      }

      return null;
   }

   private boolean matchesConfiguredItem(ItemStack itemStack, ShopItem shopItem) {
      return ItemUtils.compareItemStacks(itemStack, shopItem.getItem(), shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost());
   }

   public EconomyProvider getEconomyProvider() {
      return ZaminShopPlugin.getInstance().getEconomyManager().getEconomyProvider(this.economyType);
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
