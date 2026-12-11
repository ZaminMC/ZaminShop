package net.zaminmc.zaminshop.feature.shop.item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.gui.element.special.GuiSpecialElement;
import net.zaminmc.zaminshop.service.modifier.PriceModifierActionType;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.service.currency.ProviderPrice;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class ShopItem {
   private Shop shop;
   private String id;
   private ShopItemType type;
   private ItemStack item;
   private ItemStack placeholder;
   private int page;
   private int slot;
   private int enchantmentLevel;
   private double buyPrice;
   private double sellPrice;
   private int originalStackSize;
   private List<ShopItemPermission> permissions;
   private Enchantment enchantment;
   private List<String> commands;
   private GuiSpecialElement specialElement;
   private boolean runCommandsAsBuyer;
   private boolean runSingleCommand;
   private boolean closeGuiOnClick;
   private boolean enableBuyGUI;
   private boolean enableSellGUI;
   private boolean enableBuyMoreGUI;
   private boolean enableSellMoreGUI;
   private int commandsLimit;
   private boolean requireInventorySpace;
   private boolean unstack;
   private boolean stacked;
   private boolean stripMeta;
   private boolean compareMeta;
   private boolean compareModel;
   private boolean compareDamage;
   private boolean compareNbt;
   private boolean compareRepairCost;
   private int itemStackSizeCappedAt;
   private boolean force;
   private String messageBuy;
   private String messageSell;
   private String messageSellAll;
   private String messageCannotAfford;
   private double sellLimitMoney = -1.0D;
   private int sellLimitItems = -1;
   private int enchantmentStackSizeLimit;
   private ShopLink shopLink;
   private List<String> requiredPermissions;
   private List<String> commandsOnClick;
   private List<String> commandsOnBuy;
   private List<String> commandsOnSell;
   private List<String> commandsOnClickConsole;
   private List<String> commandsOnBuyConsole;
   private List<String> commandsOnSellConsole;
   private List<String> permissionDeniedLore;
   private List<String> belowLore;
   private Map<String, ProviderPrice> providerPrices;
   private String currencyProviderId;
   private String sourceProviderId;

   public ShopItem(Shop shop, String id, ShopItemType type) {
      this.shop = shop;
      this.id = id;
      this.type = type;
      this.initializeDefaults();
   }

   public ShopItem(Shop shop, String id, ShopItemType type, ItemStack item) {
      this(shop, id, type);
      this.item = item;
   }

   public ShopItem(Shop shop, String id, ShopItemType type, ItemStack item, boolean unstack, boolean stacked, int page, double buyPrice, double sellPrice, int originalStackSize) {
      this(shop, id, type, item);
      this.unstack = unstack;
      this.stacked = stacked;
      this.page = page;
      this.buyPrice = buyPrice;
      this.sellPrice = sellPrice;
      this.originalStackSize = originalStackSize;
   }

   public ShopItem(Shop shop, String id, ShopItemType type, ItemStack item, boolean unstack, boolean stacked, int page, int slot, double buyPrice, double sellPrice, int originalStackSize) {
      this(shop, id, type, item, unstack, stacked, page, buyPrice, sellPrice, originalStackSize);
      this.slot = slot;
   }

   public ShopItem(ShopItem source) {
      this.copyFrom(source);
   }

   private void initializeDefaults() {
      this.messageBuy = "";
      this.messageSell = "";
      this.messageSellAll = "";
      this.messageCannotAfford = "";
      this.commandsOnClick = new ArrayList<String>();
      this.commandsOnBuy = new ArrayList<String>();
      this.commandsOnSell = new ArrayList<String>();
      this.commandsOnClickConsole = new ArrayList<String>();
      this.commandsOnBuyConsole = new ArrayList<String>();
      this.commandsOnSellConsole = new ArrayList<String>();
      this.permissionDeniedLore = new ArrayList<String>();
      this.belowLore = new ArrayList<String>();
      this.providerPrices = new LinkedHashMap<String, ProviderPrice>();
   }

   private void copyFrom(ShopItem source) {
      this.shop = source.shop;
      this.id = source.id;
      this.type = source.type;
      this.item = source.item;
      this.placeholder = source.placeholder;
      this.page = source.page;
      this.slot = source.slot;
      this.enchantmentLevel = source.enchantmentLevel;
      this.buyPrice = source.buyPrice;
      this.sellPrice = source.sellPrice;
      this.originalStackSize = source.originalStackSize;
      this.permissions = source.permissions;
      this.enchantment = source.enchantment;
      this.commands = source.commands;
      this.specialElement = source.specialElement;
      this.runCommandsAsBuyer = source.runCommandsAsBuyer;
      this.runSingleCommand = source.runSingleCommand;
      this.closeGuiOnClick = source.closeGuiOnClick;
      this.enableBuyGUI = source.enableBuyGUI;
      this.enableSellGUI = source.enableSellGUI;
      this.enableBuyMoreGUI = source.enableBuyMoreGUI;
      this.enableSellMoreGUI = source.enableSellMoreGUI;
      this.commandsLimit = source.commandsLimit;
      this.requireInventorySpace = source.requireInventorySpace;
      this.unstack = source.unstack;
      this.stacked = source.stacked;
      this.stripMeta = source.stripMeta;
      this.compareMeta = source.compareMeta;
      this.compareModel = source.compareModel;
      this.compareDamage = source.compareDamage;
      this.compareNbt = source.compareNbt;
      this.compareRepairCost = source.compareRepairCost;
      this.itemStackSizeCappedAt = source.itemStackSizeCappedAt;
      this.force = source.force;
      this.messageBuy = source.messageBuy;
      this.messageSell = source.messageSell;
      this.messageSellAll = source.messageSellAll;
      this.messageCannotAfford = source.messageCannotAfford;
      this.sellLimitMoney = source.sellLimitMoney;
      this.sellLimitItems = source.sellLimitItems;
      this.enchantmentStackSizeLimit = source.enchantmentStackSizeLimit;
      this.shopLink = source.shopLink;
      this.requiredPermissions = source.requiredPermissions;
      this.commandsOnClick = source.commandsOnClick;
      this.commandsOnBuy = source.commandsOnBuy;
      this.commandsOnSell = source.commandsOnSell;
      this.commandsOnClickConsole = source.commandsOnClickConsole;
      this.commandsOnBuyConsole = source.commandsOnBuyConsole;
      this.commandsOnSellConsole = source.commandsOnSellConsole;
      this.permissionDeniedLore = source.permissionDeniedLore;
      this.belowLore = source.belowLore;
      this.providerPrices = new LinkedHashMap<String, ProviderPrice>(source.providerPrices);
      this.currencyProviderId = source.currencyProviderId;
      this.sourceProviderId = source.sourceProviderId;
   }

   public Shop getShop() {
      return this.shop;
   }

   public void setShop(Shop shop) {
      this.shop = shop;
   }

   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
   }

   public ItemStack getItem() {
      return this.item;
   }

   public void setItem(ItemStack item) {
      this.item = item;
   }

   public ItemStack getPlaceholder() {
      return this.placeholder;
   }

   public void setPlaceholder(ItemStack placeholder) {
      this.placeholder = placeholder;
   }

   public ShopItemType getType() {
      return this.type;
   }

   public void setType(ShopItemType type) {
      this.type = type;
   }

   public int getPage() {
      return this.page;
   }

   public void setPage(int page) {
      this.page = page;
   }

   public int getSlot() {
      return this.slot;
   }

   public void setSlot(int slot) {
      this.slot = slot;
   }

   public double getBuyPrice() {
      return this.buyPrice;
   }

   public void setBuyPrice(double buyPrice) {
      this.buyPrice = buyPrice;
   }

   public double getBuyPrice(Player player) {
      return this.buyPrice * this.getPriceModifier(player, PriceModifierActionType.BUY);
   }

   public double getBuyPrice(String providerId) {
      ProviderPrice price = this.providerPrices.get(normalizeProviderId(providerId));
      return price == null ? (this.providerPrices.isEmpty() ? this.buyPrice : 0.0D) : price.getBuyPrice();
   }

   public double getBuyPrice(Player player, String providerId) {
      return this.getBuyPrice(providerId) * this.getPriceModifier(player, PriceModifierActionType.BUY);
   }

   public double getSellPrice() {
      return this.sellPrice;
   }

   public void setSellPrice(double sellPrice) {
      this.sellPrice = sellPrice;
   }

   public double getSellPrice(Player player) {
      return this.sellPrice * this.getPriceModifier(player, PriceModifierActionType.SELL);
   }

   public double getSellPrice(String providerId) {
      ProviderPrice price = this.providerPrices.get(normalizeProviderId(providerId));
      return price == null ? (this.providerPrices.isEmpty() ? this.sellPrice : 0.0D) : price.getSellPrice();
   }

   public double getSellPrice(Player player, String providerId) {
      return this.getSellPrice(providerId) * this.getPriceModifier(player, PriceModifierActionType.SELL);
   }

   private double getPriceModifier(Player player, PriceModifierActionType actionType) {
      return ZaminShopPlugin.getInstance().getPriceModifierManager().getPriceModifier(player, this, actionType).getModifier();
   }

   public int getOriginalStackSize() {
      return this.originalStackSize;
   }

   public void setOriginalStackSize(int originalStackSize) {
      this.originalStackSize = originalStackSize;
   }

   public List<ShopItemPermission> getPermissions() {
      return this.permissions;
   }

   public void setPermissions(List<ShopItemPermission> permissions) {
      this.permissions = permissions;
   }

   public Enchantment getEnchantment() {
      return this.enchantment;
   }

   public void setEnchantment(Enchantment enchantment) {
      this.enchantment = enchantment;
   }

   public int getEnchantmentLevel() {
      return this.enchantmentLevel;
   }

   public void setEnchantmentLevel(int enchantmentLevel) {
      this.enchantmentLevel = enchantmentLevel;
   }

   public double getBuyPriceForAmount(int amount) {
      return Settings.parsePrice(this.buyPrice / (double)this.getPricingUnitSize() * (double)amount);
   }

   public double getBuyPriceForAmount(Player player, int amount) {
      return Settings.parsePrice(this.getBuyPrice(player) / (double)this.getPricingUnitSize() * (double)amount);
   }

   public double getBuyPriceForAmount(Player player, int amount, String providerId) {
      return Settings.parsePrice(this.getBuyPrice(player, providerId) / (double)this.getPricingUnitSize() * (double)amount);
   }

   public double getBuyPriceForAmount(int amount, String providerId) {
      return Settings.parsePrice(this.getBuyPrice(providerId) / (double)this.getPricingUnitSize() * (double)amount);
   }

   public double getSellPriceForAmount(int amount) {
      return Settings.parsePrice(this.sellPrice / (double)this.getPricingUnitSize() * (double)amount);
   }

   public double getSellPriceForAmount(Player player, int amount) {
      return Settings.parsePrice(this.getSellPrice(player) / (double)this.getPricingUnitSize() * (double)amount);
   }

   public double getSellPriceForAmount(Player player, int amount, String providerId) {
      return Settings.parsePrice(this.getSellPrice(player, providerId) / (double)this.getPricingUnitSize() * (double)amount);
   }

   public double getSellPriceForAmount(int amount, String providerId) {
      return Settings.parsePrice(this.getSellPrice(providerId) / (double)this.getPricingUnitSize() * (double)amount);
   }

   public Map<String, ProviderPrice> getProviderPrices() {
      return Collections.unmodifiableMap(this.providerPrices);
   }

   public void setProviderPrices(Map<String, ProviderPrice> providerPrices) {
      this.providerPrices = providerPrices == null ? new LinkedHashMap<String, ProviderPrice>() : new LinkedHashMap<String, ProviderPrice>(providerPrices);
   }

   public String getCurrencyProviderId() {
      return this.currencyProviderId;
   }

   public void setCurrencyProviderId(String currencyProviderId) {
      this.currencyProviderId = normalizeProviderId(currencyProviderId);
   }

   public String getSourceProviderId() {
      return this.sourceProviderId;
   }

   public void setSourceProviderId(String sourceProviderId) {
      this.sourceProviderId = normalizeProviderId(sourceProviderId);
   }

   private int getPricingUnitSize() {
      return Math.max(1, this.originalStackSize);
   }

   public List<String> getCommands() {
      return this.commands;
   }

   public void setCommands(List<String> commands) {
      this.commands = commands;
   }

   public GuiSpecialElement getSpecialElement() {
      return this.specialElement;
   }

   public void setSpecialElement(GuiSpecialElement specialElement) {
      this.specialElement = specialElement;
   }

   public boolean isRunCommandsAsBuyer() {
      return this.runCommandsAsBuyer;
   }

   public void setRunCommandsAsBuyer(boolean runCommandsAsBuyer) {
      this.runCommandsAsBuyer = runCommandsAsBuyer;
   }

   public boolean isRunSingleCommand() {
      return this.runSingleCommand;
   }

   public void setRunSingleCommand(boolean runSingleCommand) {
      this.runSingleCommand = runSingleCommand;
   }

   public boolean isCloseGuiOnClick() {
      return this.closeGuiOnClick;
   }

   public void setCloseGuiOnClick(boolean closeGuiOnClick) {
      this.closeGuiOnClick = closeGuiOnClick;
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

   public int getCommandsLimit() {
      return this.commandsLimit;
   }

   public boolean isRequireInventorySpace() {
      return this.requireInventorySpace;
   }

   public void setCommandsLimit(int commandsLimit) {
      this.commandsLimit = commandsLimit;
   }

   public void setRequireInventorySpace(boolean requireInventorySpace) {
      this.requireInventorySpace = requireInventorySpace;
   }

   public boolean isUnstack() {
      return this.unstack;
   }

   public void setUnstack(boolean unstack) {
      this.unstack = unstack;
   }

   public boolean isStacked() {
      return this.stacked;
   }

   public void setStacked(boolean stacked) {
      this.stacked = stacked;
   }

   public boolean isStripMeta() {
      return this.stripMeta;
   }

   public void setStripMeta(boolean stripMeta) {
      this.stripMeta = stripMeta;
   }

   public boolean isCompareMeta() {
      return this.compareMeta;
   }

   public void setCompareMeta(boolean compareMeta) {
      this.compareMeta = compareMeta;
   }

   public boolean isCompareModel() {
      return this.compareModel;
   }

   public void setCompareModel(boolean compareModel) {
      this.compareModel = compareModel;
   }

   public boolean isCompareDamage() {
      return this.compareDamage;
   }

   public void setCompareDamage(boolean compareDamage) {
      this.compareDamage = compareDamage;
   }

   public boolean isCompareNbt() {
      return this.compareNbt;
   }

   public void setCompareNbt(boolean compareNbt) {
      this.compareNbt = compareNbt;
   }

   public boolean isCompareRepairCost() {
      return this.compareRepairCost;
   }

   public void setCompareRepairCost(boolean compareRepairCost) {
      this.compareRepairCost = compareRepairCost;
   }

   public boolean isItemStackSizeCapped() {
      return this.itemStackSizeCappedAt > 0;
   }

   public int getItemStackSizeCappedAt() {
      return this.itemStackSizeCappedAt;
   }

   public void setItemStackSizeCappedAt(int itemStackSizeCappedAt) {
      this.itemStackSizeCappedAt = itemStackSizeCappedAt;
   }

   public boolean isForce() {
      return this.force;
   }

   public void setForce(boolean force) {
      this.force = force;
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

   public int getEnchantmentStackSizeLimit() {
      return this.enchantmentStackSizeLimit;
   }

   public double getSellLimitMoney() {
      return this.sellLimitMoney;
   }

   public void setSellLimitMoney(double sellLimitMoney) {
      this.sellLimitMoney = sellLimitMoney;
   }

   public int getSellLimitItems() {
      return this.sellLimitItems;
   }

   public void setSellLimitItems(int sellLimitItems) {
      this.sellLimitItems = sellLimitItems;
   }

   public void setEnchantmentStackSizeLimit(int enchantmentStackSizeLimit) {
      this.enchantmentStackSizeLimit = enchantmentStackSizeLimit;
   }

   public ShopLink getShopLink() {
      return this.shopLink;
   }

   public void setShopLink(ShopLink shopLink) {
      this.shopLink = shopLink;
   }

   public List<String> getRequiredPermissions() {
      return this.requiredPermissions;
   }

   public void setRequiredPermissions(List<String> requiredPermissions) {
      this.requiredPermissions = requiredPermissions;
   }

   public List<String> getCommandsOnClick() {
      return this.commandsOnClick;
   }

   public void setCommandsOnClick(List<String> commandsOnClick) {
      this.commandsOnClick = commandsOnClick;
   }

   public List<String> getCommandsOnBuy() {
      return this.commandsOnBuy;
   }

   public void setCommandsOnBuy(List<String> commandsOnBuy) {
      this.commandsOnBuy = commandsOnBuy;
   }

   public List<String> getCommandsOnSell() {
      return this.commandsOnSell;
   }

   public void setCommandsOnSell(List<String> commandsOnSell) {
      this.commandsOnSell = commandsOnSell;
   }

   public List<String> getCommandsOnClickConsole() {
      return this.commandsOnClickConsole;
   }

   public void setCommandsOnClickConsole(List<String> commandsOnClickConsole) {
      this.commandsOnClickConsole = commandsOnClickConsole;
   }

   public List<String> getCommandsOnBuyConsole() {
      return this.commandsOnBuyConsole;
   }

   public void setCommandsOnBuyConsole(List<String> commandsOnBuyConsole) {
      this.commandsOnBuyConsole = commandsOnBuyConsole;
   }

   public List<String> getCommandsOnSellConsole() {
      return this.commandsOnSellConsole;
   }

   public void setCommandsOnSellConsole(List<String> commandsOnSellConsole) {
      this.commandsOnSellConsole = commandsOnSellConsole;
   }

   public List<String> getPermissionDeniedLore() {
      return this.permissionDeniedLore;
   }

   public void setPermissionDeniedLore(List<String> permissionDeniedLore) {
      this.permissionDeniedLore = permissionDeniedLore;
   }

   public List<String> getBelowLore() {
      return this.belowLore;
   }

   public void setBelowLore(List<String> belowLore) {
      this.belowLore = belowLore;
   }

   public int getMaxStackSize() {
      switch (this.type) {
         case ITEM:
            int itemLimit = Math.min(Settings.getMaxStackSize(this.item), 64);
            if (this.itemStackSizeCappedAt > 0) {
               itemLimit = Math.min(itemLimit, this.itemStackSizeCappedAt);
            }
            return Math.max(1, itemLimit);
         case COMMAND:
            return this.commandsLimit > 0 ? Math.min(this.commandsLimit, 64) : 64;
         default:
            return 64;
      }
   }

   public boolean hasRequiredPermissions(Player player) {
      return this.requiredPermissions == null || this.requiredPermissions.stream().allMatch(player::hasPermission);
   }

   @Override
   public boolean equals(Object other) {
      if (this == other) {
         return true;
      }

      if (!(other instanceof ShopItem)) {
         return false;
      }

      ShopItem otherItem = (ShopItem)other;
      return this.page == otherItem.page
            && this.slot == otherItem.slot
            && this.enchantmentLevel == otherItem.enchantmentLevel
            && Double.compare(otherItem.buyPrice, this.buyPrice) == 0
            && Double.compare(otherItem.sellPrice, this.sellPrice) == 0
            && this.originalStackSize == otherItem.originalStackSize
            && this.runCommandsAsBuyer == otherItem.runCommandsAsBuyer
            && this.requireInventorySpace == otherItem.requireInventorySpace
            && this.unstack == otherItem.unstack
            && this.stacked == otherItem.stacked
            && this.stripMeta == otherItem.stripMeta
            && this.compareMeta == otherItem.compareMeta
            && this.compareModel == otherItem.compareModel
            && this.compareDamage == otherItem.compareDamage
            && this.compareNbt == otherItem.compareNbt
            && this.itemStackSizeCappedAt == otherItem.itemStackSizeCappedAt
            && this.force == otherItem.force
            && Double.compare(otherItem.sellLimitMoney, this.sellLimitMoney) == 0
            && this.sellLimitItems == otherItem.sellLimitItems
            && this.enchantmentStackSizeLimit == otherItem.enchantmentStackSizeLimit
            && Objects.equals(this.shop, otherItem.shop)
            && Objects.equals(this.id, otherItem.id)
            && this.type == otherItem.type
            && Objects.equals(this.item, otherItem.item)
            && Objects.equals(this.placeholder, otherItem.placeholder)
            && Objects.equals(this.permissions, otherItem.permissions)
            && Objects.equals(this.enchantment, otherItem.enchantment)
            && Objects.equals(this.commands, otherItem.commands)
            && Objects.equals(this.specialElement, otherItem.specialElement)
            && Objects.equals(this.messageBuy, otherItem.messageBuy)
            && Objects.equals(this.messageSell, otherItem.messageSell)
            && Objects.equals(this.messageSellAll, otherItem.messageSellAll)
            && Objects.equals(this.requiredPermissions, otherItem.requiredPermissions)
            && Objects.equals(this.commandsOnClick, otherItem.commandsOnClick)
            && Objects.equals(this.commandsOnBuy, otherItem.commandsOnBuy)
            && Objects.equals(this.commandsOnSell, otherItem.commandsOnSell)
            && Objects.equals(this.commandsOnClickConsole, otherItem.commandsOnClickConsole)
            && Objects.equals(this.commandsOnBuyConsole, otherItem.commandsOnBuyConsole)
            && Objects.equals(this.commandsOnSellConsole, otherItem.commandsOnSellConsole)
            && Objects.equals(this.permissionDeniedLore, otherItem.permissionDeniedLore)
            && Objects.equals(this.belowLore, otherItem.belowLore)
            && Objects.equals(this.providerPrices, otherItem.providerPrices)
            && Objects.equals(this.currencyProviderId, otherItem.currencyProviderId);
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.shop, this.id, this.type, this.item, this.placeholder, this.page, this.slot, this.enchantmentLevel, this.buyPrice, this.sellPrice, this.originalStackSize, this.permissions, this.enchantment, this.commands, this.specialElement, this.runCommandsAsBuyer, this.requireInventorySpace, this.unstack, this.stacked, this.stripMeta, this.compareMeta, this.compareModel, this.compareDamage, this.compareNbt, this.itemStackSizeCappedAt, this.force, this.messageBuy, this.messageSell, this.messageSellAll, this.sellLimitMoney, this.sellLimitItems, this.enchantmentStackSizeLimit, this.requiredPermissions, this.commandsOnClick, this.commandsOnBuy, this.commandsOnSell, this.commandsOnClickConsole, this.commandsOnBuyConsole, this.commandsOnSellConsole, this.permissionDeniedLore, this.belowLore, this.providerPrices, this.currencyProviderId);
   }

   private static String normalizeProviderId(String providerId) {
      return providerId == null ? "" : providerId.trim().toLowerCase(Locale.ROOT).replace('_', '-');
   }
}
