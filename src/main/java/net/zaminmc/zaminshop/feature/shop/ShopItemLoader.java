package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.ConfigurationKeys;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.exception.item.ItemLoadException;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemPermission;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.feature.shop.item.ShopLink;
import net.zaminmc.zaminshop.feature.shop.loading.ShopConfigSource;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import net.zaminmc.zaminshop.config.canonical.CompatibilityWarning;
import net.zaminmc.zaminshop.gui.element.special.GuiSpecialElement;
import net.zaminmc.zaminshop.gui.element.special.GuiSpecialElementType;
import net.zaminmc.zaminshop.gui.pagination.PaginationLayout;
import net.zaminmc.zaminshop.model.enchantment.EnchantmentNames;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilityDetector;
import net.zaminmc.zaminshop.platform.item.MaterialDirectiveParser;
import net.zaminmc.zaminshop.platform.item.MaterialNameResolver;
import net.zaminmc.zaminshop.platform.item.VersionedItemFeatureSupport;
import net.zaminmc.zaminshop.service.currency.ProviderPrice;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class ShopItemLoader {
   private final ZaminShopPlugin plugin;
   private final VersionedItemFeatureSupport itemFeatureSupport;

   public ShopItemLoader(ZaminShopPlugin plugin) {
      this.plugin = plugin;
      this.itemFeatureSupport = new VersionedItemFeatureSupport((new ServerCapabilityDetector()).detect());
   }

   public ShopLoadStats loadShopItems(Shop shop, ShopConfigSource source, ShopLoadReport report, Set<Shop> availableShops) {
      ConfigurationSection itemsSection = source.getSection().getConfigurationSection("items");
      ShopLoadStats stats = new ShopLoadStats();
      if (itemsSection == null) {
         return stats;
      }

      List<ShopItem> loadedShopItems = new ArrayList<ShopItem>();
      List<ShopItem> paginatedShopItems = new ArrayList<ShopItem>();
      List<String> deferredItemIds = new ArrayList<String>();
      for(String itemId : this.orderedItemIds(itemsSection)) {
         if ("filler".equalsIgnoreCase(itemId)) {
            continue;
         }

         ConfigurationSection itemSection = itemsSection.getConfigurationSection(itemId);
         if (this.shouldLoadItemLast(itemSection)) {
            deferredItemIds.add(itemId);
            continue;
         }

         this.addLoadedShopItems(shop, itemId, itemSection, source, report, loadedShopItems, paginatedShopItems, stats, availableShops);
      }

      for(String deferredItemId : deferredItemIds) {
         this.addLoadedShopItems(shop, deferredItemId, itemsSection.getConfigurationSection(deferredItemId), source, report, loadedShopItems, paginatedShopItems, stats, availableShops);
      }

      this.assignPaginatedShopItemSlots(shop, paginatedShopItems);
      loadedShopItems.addAll(paginatedShopItems);
      this.warnDuplicateItemSlots(shop, loadedShopItems);
      shop.setShopItems(loadedShopItems);
      return stats;
   }

   private void addLoadedShopItems(Shop shop, String itemId, ConfigurationSection itemSection, ShopConfigSource source, ShopLoadReport report, List<ShopItem> loadedShopItems, List<ShopItem> paginatedShopItems, ShopLoadStats stats, Set<Shop> availableShops) {
      List<ShopItem> shopItems = this.loadShopItem(shop, itemId, itemSection, source, report, availableShops);
      if (shopItems != null) {
         if (this.usesPaginatedShopLayout(shop, shopItems)) {
            paginatedShopItems.addAll(shopItems);
         } else {
            loadedShopItems.addAll(shopItems);
         }
         stats.markLoaded(shopItems.size());
      } else {
         stats.markSkipped();
      }
   }

   private List<String> orderedItemIds(ConfigurationSection itemsSection) {
      if (itemsSection == null) {
         return Collections.emptyList();
      }

      // Paginated shops should respect the author's YAML order instead of relying on
      // whatever traversal a later map/set conversion might happen to produce.
      Map<String, Object> definedItems = new LinkedHashMap<String, Object>(itemsSection.getValues(false));
      if (!definedItems.isEmpty()) {
         return new ArrayList<String>(definedItems.keySet());
      }

      return new ArrayList<String>(itemsSection.getKeys(false));
   }

   private void warnDuplicateItemSlots(Shop shop, List<ShopItem> loadedShopItems) {
      Map<String, List<String>> itemsByPageSlot = new HashMap<String, List<String>>();
      for(ShopItem shopItem : loadedShopItems) {
         if (shopItem.getSlot() >= 0 && shopItem.getSlot() <= shop.getSize()) {
            String pageSlotKey = shopItem.getPage() + "-" + shopItem.getSlot();
            itemsByPageSlot.computeIfAbsent(pageSlotKey, ignored -> new ArrayList<String>()).add(shopItem.getId());
         }
      }

      for(Map.Entry<String, List<String>> entry : itemsByPageSlot.entrySet()) {
         if (entry.getValue().size() > 1) {
            String page = entry.getKey().split("-")[0];
            String slot = entry.getKey().split("-")[1];
            Logger logger = this.plugin.getLogger();
            logger.warning(Lang.WARN_SHOP_ITEM_DUPLICATE_SLOT.format("%shop%", shop.getId(), "%items%", ChatUtils.getValuesList(entry.getValue().stream().map(itemId -> "'" + itemId + "'").collect(Collectors.toList())), "%slot%", slot, "%page%", page));
         }
      }
   }

   private boolean shouldLoadItemLast(ConfigurationSection itemSection) {
      try {
         return ShopItemType.getType(itemSection.getString("type")) == ShopItemType.SHOP_LINK;
      } catch (IllegalArgumentException | NullPointerException exception) {
         return false;
      }
   }

   private List<ShopItem> loadShopItem(Shop shop, String itemId, ConfigurationSection itemSection, ShopConfigSource source, ShopLoadReport report, Set<Shop> availableShops) {
      this.collectCompatibilityWarnings(itemSection, source.describe("items." + itemId), report);
      ShopItemType itemType = this.readShopItemType(itemId, itemSection, source, report);
      if (itemType == null) {
         return java.util.Collections.emptyList();
      }

      if (isNumericItemId(itemId)) {
         report.warn(source.describe("items." + itemId), "numeric item IDs are no longer supported. Use a readable ID such as grass_block.");
         return null;
      }

      ItemStack itemStack = this.readShopItemStack(itemId, itemType, itemSection, source, report);
      if (itemType != ShopItemType.SPECIAL && itemStack == null) {
         return null;
      }

      boolean paginatedByLayout = this.usesPaginatedShopLayout(shop, itemType);
      List<Integer> pages = paginatedByLayout ? Arrays.asList(1) : this.readShopItemPages(itemSection);
      List<Integer> slots = paginatedByLayout ? Arrays.asList(-1) : this.readShopItemSlots(itemSection);
      if (!paginatedByLayout && slots.isEmpty()) {
         report.warn(source.describe("items." + itemId + ".slot"), "missing slot definition, item skipped.");
         return null;
      }

      ShopItem template = this.createShopItemTemplate(shop, itemId, itemType, itemStack, itemSection, pages.get(0), source, report);
      if (template == null) {
         return null;
      }
      if (!this.configureShopItemByType(shop, template, itemType, itemSection, itemId, availableShops)) {
         return null;
      }

      this.applySharedShopItemOptions(shop, template, itemSection, itemId, source, report);
      return this.expandShopItemPagesAndSlots(template, pages, slots);
   }

   private ShopItemType readShopItemType(String itemId, ConfigurationSection itemSection, ShopConfigSource source, ShopLoadReport report) {
      if (itemSection != null && isMenuOnlyShopEntry(itemId, itemSection)) {
         return null;
      }

      try {
         return this.resolveShopItemType(itemSection.getString("type"));
      } catch (IllegalArgumentException | NullPointerException exception) {
         report.warn(source.describe("items." + itemId + ".type"), "invalid or missing item type. Valid values are " + ChatUtils.getValuesList(ShopItemType.class) + ".");
         return null;
      }
   }

   private ItemStack readShopItemStack(String itemId, ShopItemType itemType, ConfigurationSection itemSection, ShopConfigSource source, ShopLoadReport report) {
      if (itemType == ShopItemType.SPECIAL) {
         return null;
      }

      try {
         ItemStack itemStack = ShopConfigItemStackReader.load(itemSection);
         if (itemStack.getType() == Material.AIR) {
            throw new ItemLoadException("Shop Item Material cannot be air!");
         }
         return itemStack;
      } catch (ItemLoadException exception) {
         report.warn(source.describe("items." + itemId + ".item"), "item not loaded: " + exception.getMessage());
         return null;
      }
   }

   private List<Integer> readShopItemPages(ConfigurationSection itemSection) {
      return Arrays.asList(1);
   }

   private List<Integer> readShopItemSlots(ConfigurationSection itemSection) {
      return parseItemSlots(itemSection);
   }

   /** Slot candidates of an item section: "slot" plus the "slots" list. */
   private static java.util.List<Integer> parseItemSlots(org.bukkit.configuration.ConfigurationSection section) {
      java.util.List<Integer> slots = new ArrayList<>();
      if (section == null) {
         return slots;
      }

      if (section.isInt("slot")) {
         slots.add(section.getInt("slot"));
      } else if (section.isString("slot")) {
         slots.addAll(net.zaminmc.zaminshop.gui.pagination.PaginationLayout.parseSlotTokensPublic(java.util.Collections.singletonList(section.getString("slot"))));
      }

      if (section.isList("slots")) {
         slots.addAll(net.zaminmc.zaminshop.gui.pagination.PaginationLayout.parseSlotTokensPublic(section.getList("slots")));
      }

      return slots;
   }

   private ShopItem createShopItemTemplate(Shop shop, String itemId, ShopItemType itemType, ItemStack itemStack, ConfigurationSection itemSection, int firstPage, ShopConfigSource source, ShopLoadReport report) {
      if (itemType == ShopItemType.SPECIAL) {
         return new ShopItem(shop, itemId, itemType);
      }
      if (itemType == ShopItemType.DUMMY || itemType == ShopItemType.SHOP_LINK) {
         return new ShopItem(shop, itemId, itemType, itemStack);
      }

      boolean unstack = itemSection.getBoolean("unstack", false);
      boolean stacked = itemSection.getBoolean("stacked", false);
      Double buyPrice = this.readOptionalPrice(itemSection, "buy-price", source.describe("items." + itemId + ".buy-price"), report);
      Double sellPrice = this.readOptionalPrice(itemSection, "sell-price", source.describe("items." + itemId + ".sell-price"), report);
      if (buyPrice == null || sellPrice == null) {
         return null;
      }

      int transactionQuantity = Math.max(1, readInt(itemSection, "quantity", 1));
      ShopItem shopItem = new ShopItem(shop, itemId, itemType, itemStack, unstack, stacked, firstPage, buyPrice, sellPrice, transactionQuantity);
      shopItem.setSourceProviderId(normalizeSourceProviderId(MaterialDirectiveParser.requiredProvider(readString(itemSection, "material", ""))));
      String providerOverride = readString(itemSection, "currency-provider", "").trim().toLowerCase(Locale.ROOT).replace('_', '-');
      if (!providerOverride.isEmpty() && !Settings.currencyProviderTypes.containsKey(providerOverride)) {
         report.warn(source.describe("items." + itemId + ".currency-provider"), "currency provider '" + providerOverride + "' is not enabled in currency.yml.");
      }
      shopItem.setCurrencyProviderId(providerOverride);
      shopItem.setProviderPrices(this.readProviderPrices(itemSection, source, itemId, report));
      return shopItem;
   }

   private String normalizeSourceProviderId(String providerName) {
      if (providerName == null || providerName.trim().isEmpty()) {
         return null;
      }
      String normalized = providerName.trim().toLowerCase(Locale.ROOT);
      if ("headdatabase".equals(normalized)) {
         return "headdatabase";
      }
      return normalized;
   }

   private Map<String, ProviderPrice> readProviderPrices(ConfigurationSection section, ShopConfigSource source, String itemId, ShopLoadReport report) {
      Map<String, ProviderPrice> prices = new LinkedHashMap<String, ProviderPrice>();
      for(String key : section.getKeys(false)) {
         String normalized = key.toLowerCase(Locale.ROOT).replace('_', '-');
         String suffix = normalized.endsWith("-buy-price") ? "-buy-price" : normalized.endsWith("-sell-price") ? "-sell-price" : null;
         if (suffix == null || "buy-price".equals(normalized) || "sell-price".equals(normalized)) {
            continue;
         }
         String providerId = normalized.substring(0, normalized.length() - suffix.length());
         if (!Settings.currencyProviderTypes.containsKey(providerId)) {
            report.warn(source.describe("items." + itemId + "." + key), "price uses unknown or disabled currency provider '" + providerId + "'.");
         }
      }
      for(String providerId : Settings.currencyProviderTypes.keySet()) {
         String buyPath = providerId + "-buy-price";
         String sellPath = providerId + "-sell-price";
         boolean configured = ConfigurationKeys.isSet(section, buyPath) || ConfigurationKeys.isSet(section, sellPath);
         if (!configured) {
            continue;
         }
         Double buy = this.readOptionalPrice(section, buyPath, source.describe("items." + itemId + "." + buyPath), report);
         Double sell = this.readOptionalPrice(section, sellPath, source.describe("items." + itemId + "." + sellPath), report);
         if (buy != null && sell != null) {
            prices.put(providerId, new ProviderPrice(buy, sell));
         }
      }
      return prices;
   }

   private boolean configureShopItemByType(Shop shop, ShopItem shopItem, ShopItemType itemType, ConfigurationSection itemSection, String itemId, Set<Shop> availableShops) {
      switch (itemType) {
         case ITEM:
            this.configureRegularItem(shopItem, itemSection);
            return true;
         case PERMISSION:
            return this.configurePermissionItem(shop, shopItem, itemSection, itemId);
         case ENCHANTMENT:
            return this.configureEnchantmentItem(shop, shopItem, itemSection, itemId);
         case COMMAND:
            return this.configureCommandItem(shop, shopItem, itemSection, itemId);
         case SHOP_LINK:
            return this.configureShopLinkItem(shop, shopItem, itemSection, itemId, availableShops);
         case SPECIAL:
            return this.configureSpecialItem(shop, shopItem, itemSection, itemId);
         case DUMMY:
            shopItem.setItem(shopItem.getItem());
            shopItem.setPage(1);
            return true;
         default:
            return true;
      }
   }

   private void configureRegularItem(ShopItem shopItem, ConfigurationSection itemSection) {
      shopItem.setStripMeta(readBoolean(itemSection, "strip-item-meta", Settings.defaultItemSettingsStripItemMeta));
      shopItem.setCompareMeta(readBoolean(itemSection, "compare-meta", this.hasConfiguredItemMeta(itemSection) || Settings.defaultItemSettingsCompareMeta));
      shopItem.setCompareModel(readBoolean(itemSection, "compare-model", Settings.defaultItemSettingsCompareModel));
      shopItem.setCompareDamage(readBoolean(itemSection, "compare-damage", this.shouldCompareDamageByDefault(shopItem, itemSection) || Settings.defaultItemSettingsCompareDamage));
      shopItem.setCompareNbt(readBoolean(itemSection, "compare-nbt", this.hasConfiguredNbt(itemSection) || Settings.defaultItemSettingsCompareNbt));
      shopItem.setCompareRepairCost(readBoolean(itemSection, "compare-repair-cost", Settings.defaultItemSettingsCompareRepairCost));
      int maxStackSize = readInt(itemSection, "max-stack-size", -1);
      shopItem.setItemStackSizeCappedAt(maxStackSize > 0 ? maxStackSize : -1);
   }

   private boolean shouldCompareDamageByDefault(ShopItem shopItem, ConfigurationSection itemSection) {
      if (this.hasConfiguredDamage(itemSection)) {
         return true;
      }

      String materialName = readString(itemSection, "material", null);
      String legacyAlias = materialName == null ? null : MaterialNameResolver.describeLegacyAlias(materialName);
      if (legacyAlias != null && legacyAlias.contains(":")) {
         return true;
      }

      ItemStack itemStack = shopItem == null ? null : shopItem.getItem();
      if (itemStack == null) {
         return false;
      }

      try {
         return itemStack.getType().getMaxDurability() <= 0 && itemStack.getDurability() > 0;
      } catch (RuntimeException ignored) {
         return false;
      }
   }

   private boolean configurePermissionItem(Shop shop, ShopItem shopItem, ConfigurationSection itemSection, String itemId) {
      if (!this.plugin.enablePermissions()) {
         this.plugin.warning(Lang.WARN_SHOP_ITEM_PERMISSIONS_DISABLED.format("%shop%", shop.getId(), "%item%", itemId));
         return false;
      }

      List<ShopItemPermission> permissions = this.readItemPermissions(shop, itemSection, itemId);
      if (permissions == null) {
         return false;
      }

      shopItem.setPermissions(permissions);
      shopItem.setForce(itemSection.getBoolean("force"));
      return true;
   }

   private List<ShopItemPermission> readItemPermissions(Shop shop, ConfigurationSection itemSection, String itemId) {
      List<ShopItemPermission> permissions = new ArrayList<ShopItemPermission>();
      if (itemSection.isString("permission")) {
         permissions.add(new ShopItemPermission(itemSection.getString("permission"), null));
         return permissions;
      }
      if (itemSection.isList("permissions")) {
         for(String permission : itemSection.getStringList("permissions")) {
            permissions.add(new ShopItemPermission(permission, null));
         }
         return permissions;
      }
      if (!itemSection.isConfigurationSection("permissions")) {
         this.plugin.warning(Lang.WARN_SHOP_ITEM_MISSING_PERMISSIONS.format("%shop%", shop.getId(), "%item%", itemId));
         return null;
      }

      ConfigurationSection permissionsSection = itemSection.getConfigurationSection("permissions");
      for(String key : permissionsSection.getKeys(false)) {
         String permission = permissionsSection.getString(key + ".permission");
         if (permission == null) {
            this.plugin.warning(Lang.WARN_SHOP_ITEM_MISSING_PERMISSIONS.format("%shop%", shop.getId(), "%item%", itemId));
         } else {
            permissions.add(new ShopItemPermission(permission, permissionsSection.getString(key + ".world")));
         }
      }

      return permissions;
   }

   private boolean configureEnchantmentItem(Shop shop, ShopItem shopItem, ConfigurationSection itemSection, String itemId) {
      Enchantment enchantment;
      int enchantmentLevel;
      int stackSizeLimit;
      try {
         enchantment = EnchantmentNames.getEnchantment(itemSection.getString("enchantment"));
         enchantmentLevel = readInt(itemSection, "enchantment-level", 0);
         stackSizeLimit = readInt(itemSection, "enchantment-stack-size-limit", 0);
      } catch (IllegalArgumentException | NullPointerException exception) {
         this.plugin.warning(Lang.WARN_SHOP_ITEM_INVALID_ENCHANT.format("%shop%", shop.getId(), "%item%", itemId));
         return false;
      }

      if (enchantment == null) {
         this.plugin.warning(Lang.WARN_SHOP_ITEM_INVALID_ENCHANT.format("%shop%", shop.getId(), "%item%", itemId));
         return false;
      }

      shopItem.setEnchantment(enchantment);
      shopItem.setEnchantmentLevel(enchantmentLevel);
      shopItem.setEnchantmentStackSizeLimit(stackSizeLimit);
      return true;
   }

   private boolean configureCommandItem(Shop shop, ShopItem shopItem, ConfigurationSection itemSection, String itemId) {
      List<String> commands;
      try {
         commands = itemSection.getStringList("commands");
      } catch (NullPointerException exception) {
         this.plugin.warning(Lang.WARN_SHOP_ITEM_MISSING_COMMANDS.format("%shop%", shop.getId(), "%item%", itemId));
         return false;
      }

      shopItem.setRequireInventorySpace(readBoolean(itemSection, "require-inventory-space", false));
      shopItem.setCommands(commands);
      shopItem.setRunSingleCommand(readBoolean(itemSection, "run-single-command", false));
      shopItem.setRunCommandsAsBuyer(readBoolean(itemSection, "run-as-buyer", false));
      shopItem.setCommandsLimit(readInt(itemSection, "commands-limit", shopItem.getItem().getAmount()));
      return true;
   }

   private boolean configureShopLinkItem(Shop shop, ShopItem shopItem, ConfigurationSection itemSection, String itemId, Set<Shop> availableShops) {
      String linkedShopId = itemSection.getString("link.shop", itemSection.getString("shop"));
      int linkedPage = itemSection.getInt("link.page", 1);
      Shop linkedShop = linkedShopId == null ? null : this.findShop(availableShops, linkedShopId);
      if (linkedShop == null) {
         this.plugin.warning(Lang.WARN_SHOP_ITEM_INVALID_LINK.format("%shop%", shop.getId(), "%item%", itemId));
         return false;
      }

      if (linkedPage < 1 || linkedPage > linkedShop.getPages() && linkedPage != 1) {
         this.plugin.warning(Lang.WARN_SHOP_ITEM_INVALID_LINK_PAGE.format("%shop%", shop.getId(), "%item%", itemId));
         linkedPage = 1;
      }

      shopItem.setShopLink(new ShopLink(linkedShopId, linkedPage));
      shopItem.setPage(1);
      return true;
   }

   private boolean configureSpecialItem(Shop shop, ShopItem shopItem, ConfigurationSection itemSection, String itemId) {
      GuiSpecialElementType specialElementType;
      try {
         String specialType = itemSection.getString("special");
         specialElementType = specialType == null ? null : GuiSpecialElementType.getType(specialType.trim());
         if (specialElementType == null) {
            throw new IllegalArgumentException("Invalid special type");
         }
      } catch (IllegalArgumentException exception) {
         this.plugin.warning(Lang.WARN_SHOP_ITEM_INVALID_SPECIAL.format("%shop%", shop.getId(), "%item%", itemId));
         return false;
      }

      GuiSpecialElement specialElement = Settings.getGuiSpecialElement(specialElementType);
      if (specialElement == null) {
         specialElement = this.createFallbackSpecialElement(specialElementType);
         if (specialElement == null) {
            this.plugin.warning(Lang.WARN_SHOP_ITEM_INVALID_SPECIAL.format("%shop%", shop.getId(), "%item%", itemId));
            return false;
         }
      }

      shopItem.setSpecialElement(specialElement);
      shopItem.setItem(specialElement.getItemStack());
      shopItem.setPage(1);
      return true;
   }

   private GuiSpecialElement createFallbackSpecialElement(GuiSpecialElementType type) {
      if (type != GuiSpecialElementType.BALANCE) {
         return null;
      }

      ItemStack itemStack = new ItemStack(Material.EMERALD, 1);
      ItemMeta itemMeta = itemStack.getItemMeta();
      if (itemMeta != null) {
         itemMeta.setDisplayName(ChatUtils.fixColors("&aBalance"));
         itemMeta.setLore(java.util.Collections.singletonList(ChatUtils.fixColors("&7Balance: &a%balance%")));
         itemStack.setItemMeta(itemMeta);
      }
      return new GuiSpecialElement(type, itemStack);
   }

   private void applySharedShopItemOptions(Shop shop, ShopItem shopItem, ConfigurationSection itemSection, String itemId, ShopConfigSource source, ShopLoadReport report) {
      shopItem.setPlaceholder(this.loadPlaceholderItem(shopItem, itemSection, itemId, source, report));
      shopItem.setCloseGuiOnClick(readBoolean(itemSection, "close-gui-on-click", false));
      shopItem.setEnableBuyGUI(readBoolean(itemSection, "enable-buy-gui", shop.isEnableBuyGUI()));
      shopItem.setEnableSellGUI(readBoolean(itemSection, "enable-sell-gui", shop.isEnableSellGUI()));
      shopItem.setEnableBuyMoreGUI(readBoolean(itemSection, "enable-buy-more-gui", shop.isEnableBuyMoreGUI()));
      shopItem.setEnableSellMoreGUI(readBoolean(itemSection, "enable-sell-more-gui", shop.isEnableSellMoreGUI()));
      shopItem.setMessageBuy(readString(itemSection, "message-buy", shop.getMessageBuy()));
      shopItem.setMessageSell(readString(itemSection, "message-sell", shop.getMessageSell()));
      shopItem.setMessageSellAll(readString(itemSection, "message-sell-all", shop.getMessageSellAll()));
      shopItem.setMessageCannotAfford(readString(itemSection, "message-cannot-afford", shop.getMessageCannotAfford()));
      shopItem.setSellLimitMoney(itemSection.getDouble("maximum.money.by.selling.player.can.make", -1.0D));
      shopItem.setSellLimitItems(itemSection.getInt("maximum.items.player.can.sell", -1));
      shopItem.setRequiredPermissions(this.readRequiredPermissions(shopItem.getType(), itemSection));
      shopItem.setPermissionDeniedLore(this.readStringListValue(itemSection, "permission-denied-lore"));
      shopItem.setBelowLore(this.readStringListValue(itemSection, "below-lore", "below_lore"));
      this.applyOptionalStringList(itemSection, "commands-on-click", shopItem::setCommandsOnClick);
      this.applyOptionalStringList(itemSection, "commands-on-buy", shopItem::setCommandsOnBuy);
      this.applyOptionalStringList(itemSection, "commands-on-sell", shopItem::setCommandsOnSell);
      this.applyOptionalStringList(itemSection, "commands-on-click-console", shopItem::setCommandsOnClickConsole);
      this.applyOptionalStringList(itemSection, "commands-on-buy-console", shopItem::setCommandsOnBuyConsole);
      this.applyOptionalStringList(itemSection, "commands-on-sell-console", shopItem::setCommandsOnSellConsole);
   }

   private ItemStack loadPlaceholderItem(ShopItem shopItem, ConfigurationSection itemSection, String itemId, ShopConfigSource source, ShopLoadReport report) {
      if (!itemSection.isConfigurationSection("placeholder")) {
         return shopItem.getItem().clone();
      }

      try {
         return ItemUtils.loadItemStackFromConfig(itemSection, "placeholder");
      } catch (ItemLoadException exception) {
         report.warn(source.describe("items." + itemId + ".placeholder"), "invalid placeholder item, using primary item instead: " + exception.getMessage());
         return shopItem.getItem().clone();
      }
   }

   private void applyOptionalStringList(ConfigurationSection section, String path, Consumer<List<String>> consumer) {
      List<String> values = this.readStringListValue(section, path);
      if (!values.isEmpty()) {
         consumer.accept(values);
      }
   }

   private List<String> readRequiredPermissions(ShopItemType itemType, ConfigurationSection section) {
      List<String> permissions = this.readStringListValue(section, "required-permissions");
      if (!permissions.isEmpty()) {
         return permissions;
      }

      if (itemType == ShopItemType.SHOP_LINK) {
         return this.readStringListValue(section, "permission", "permissions");
      }

      return Collections.emptyList();
   }

   private List<String> readStringListValue(ConfigurationSection section, String... keys) {
      for(String key : keys) {
         if (ConfigurationKeys.isList(section, key)) {
            return new ArrayList<>(ConfigurationKeys.getStringList(section, key));
         }

         if (ConfigurationKeys.isString(section, key)) {
            return Collections.singletonList(ConfigurationKeys.getString(section, key));
         }
      }

      return Collections.emptyList();
   }

   private boolean hasConfiguredItemMeta(ConfigurationSection section) {
      return ConfigurationKeys.isString(section, "display-name")
         || section.isString("name")
         || section.isList("lore")
         || section.isList("enchantments")
         || section.isList("flags")
         || ConfigurationKeys.isList(section, "item-flags")
         || section.isString("color")
         || section.isConfigurationSection("patterns")
         || section.isConfigurationSection("potion")
         || section.isBoolean("unbreakable")
         || ConfigurationKeys.isString(section, "music-instrument")
         || ConfigurationKeys.getSection(section, "armor-trim") != null
         || section.isString("skin")
         || section.isString("owner")
         || ConfigurationKeys.isString(section, "skull-owner")
         || ConfigurationKeys.isString(section, "head-owner")
         || ConfigurationKeys.getSection(section, "firework-effects") != null
         || ConfigurationKeys.isString(section, "firework-color")
         || ConfigurationKeys.isString(section, "firework-fade-color");
   }

   private boolean hasConfiguredDamage(ConfigurationSection section) {
      return section.isSet("damage");
   }

   private boolean hasConfiguredNbt(ConfigurationSection section) {
      for(String key : section.getKeys(false)) {
         if (key != null && key.toLowerCase(Locale.ROOT).startsWith("nbt_")) {
            return true;
         }
      }

      return false;
   }

   private List<ShopItem> expandShopItemPagesAndSlots(ShopItem template, List<Integer> pages, List<Integer> slots) {
      List<ShopItem> expandedItems = new ArrayList<ShopItem>();
      for(int page : pages) {
         for(int slot : slots) {
            ShopItem shopItem = new ShopItem(template);
            shopItem.setPage(page);
            shopItem.setSlot(slot);
            expandedItems.add(shopItem);
         }
      }
      return expandedItems;
   }

   private void assignPaginatedShopItemSlots(Shop shop, List<ShopItem> paginatedShopItems) {
      if (paginatedShopItems.isEmpty()) {
         return;
      }

      PaginationLayout layout = shop.getPaginationLayout();
      PaginationLayout.PageWindow initialWindow = layout.windowFor("shop-item-slots", 0, paginatedShopItems.size(), Collections.emptyList());
      if (initialWindow.getSlots().isEmpty()) {
         return;
      }

      for(int requestedPage = 0; requestedPage <= initialWindow.getMaxPage(); requestedPage++) {
         PaginationLayout.PageWindow window = layout.windowFor("shop-item-slots", requestedPage, paginatedShopItems.size(), Collections.emptyList());
         List<Integer> pageSlots = window.getSlots();
         int pageOffset = 0;
         for(int itemIndex = window.getStart(); itemIndex < window.getEnd() && pageOffset < pageSlots.size(); itemIndex++) {
            ShopItem item = paginatedShopItems.get(itemIndex);
            item.setPage(window.getPage() + 1);
            item.setSlot(pageSlots.get(pageOffset++));
         }
      }
   }

   private boolean usesPaginatedShopLayout(Shop shop, List<ShopItem> shopItems) {
      if (shopItems == null || shopItems.isEmpty()) {
         return false;
      }

      for(ShopItem shopItem : shopItems) {
         if (!this.usesPaginatedShopLayout(shop, shopItem.getType())) {
            return false;
         }
      }

      return true;
   }

   private boolean usesPaginatedShopLayout(Shop shop, ShopItemType itemType) {
      return itemType != null && this.isPaginatedTransactionalType(itemType) && shop != null && shop.getPaginationLayout().hasFamily("shop-item-slots");
   }

   private boolean isPaginatedTransactionalType(ShopItemType itemType) {
      return itemType == ShopItemType.ITEM || itemType == ShopItemType.PERMISSION || itemType == ShopItemType.ENCHANTMENT || itemType == ShopItemType.COMMAND;
   }

   private ShopItemType resolveShopItemType(String rawType) {
      String normalized = rawType == null ? "" : rawType.trim().toUpperCase(Locale.ROOT).replace("-", "_");
      if ("SHOP_ITEM".equals(normalized)) {
         return ShopItemType.ITEM;
      }
      if ("CUSTOM".equals(normalized)) {
         return ShopItemType.DUMMY;
      }
      if ("SHOP_CATEGORY".equals(normalized)) {
         return ShopItemType.SHOP_LINK;
      }
      return ShopItemType.getType(rawType);
   }

   private Shop findShop(Set<Shop> shops, String shopId) {
      for(Shop shop : shops) {
         if (shop.getId().equalsIgnoreCase(shopId)) {
            return shop;
         }
      }
      return null;
   }

   private Double readOptionalPrice(ConfigurationSection section, String path, String label, ShopLoadReport report) {
      String resolvedPath = resolvePath(section, path);
      if (resolvedPath == null || !section.isSet(resolvedPath)) {
         return 0.0D;
      }

      double price = section.getDouble(resolvedPath);
      if (!Double.isFinite(price) || price < 0.0D) {
         report.warn(label, "invalid negative price. Omit the key to disable this transaction direction.");
         return null;
      }
      return price;
   }

   private static boolean readBoolean(ConfigurationSection section, String path, boolean fallback) {
      String resolvedPath = resolvePath(section, path);
      return resolvedPath == null ? fallback : section.getBoolean(resolvedPath, fallback);
   }

   private static int readInt(ConfigurationSection section, String path, int fallback) {
      String resolvedPath = resolvePath(section, path);
      return resolvedPath == null ? fallback : section.getInt(resolvedPath, fallback);
   }

   private static String readString(ConfigurationSection section, String path, String fallback) {
      String resolvedPath = resolvePath(section, path);
      return resolvedPath == null ? fallback : section.getString(resolvedPath, fallback);
   }

   private static String resolvePath(ConfigurationSection section, String path) {
      if (section == null || path == null || !ConfigurationKeys.isSet(section, path)) {
         return null;
      }
      return ConfigurationKeys.find(section, path);
   }

   private static boolean isNumericItemId(String itemId) {
      return itemId != null && itemId.matches("\\d+");
   }

   private static boolean isMenuOnlyItemType(String rawType) {
      if (rawType == null) {
         return false;
      }

      String normalized = rawType.trim().toUpperCase(Locale.ROOT).replace('-', '_');
      return "CUSTOM".equals(normalized) || "SHOP_CATEGORY".equals(normalized) || "PREVIOUS_PAGE".equals(normalized) || "NEXT_PAGE".equals(normalized) || "BACK".equals(normalized) || "SORT_CYCLE".equals(normalized) || "FAVORITE_ITEM".equals(normalized) || "RECENT_ITEM".equals(normalized) || "SEARCH_ITEM".equals(normalized) || "SELL_SLOT".equals(normalized) || "SELL_ITEM".equals(normalized) || "SELL_SUMMARY".equals(normalized) || "SEARCH".equals(normalized) || "AMOUNT_INPUT".equals(normalized) || "AMOUNT_CONTROL".equals(normalized);
   }

   private static boolean isMenuOnlyShopEntry(String itemId, ConfigurationSection itemSection) {
      if (isMenuOnlyItemType(itemSection.getString("type"))) {
         return true;
      }

      if (isImplicitStaticMenuEntry(itemSection)) {
         return true;
      }

      if (itemSection == null || itemId == null) {
         return false;
      }

      String normalizedId = itemId.trim().toLowerCase(Locale.ROOT);
      if (!normalizedId.equals("back") && !normalizedId.equals("previous-page") && !normalizedId.equals("next-page")) {
         return false;
      }

      return ConfigurationKeys.isSet(itemSection, "click-actions")
         || ConfigurationKeys.isSet(itemSection, "left-click-actions")
         || ConfigurationKeys.isSet(itemSection, "right-click-actions")
         || ConfigurationKeys.isSet(itemSection, "shift-left-click-actions")
         || ConfigurationKeys.isSet(itemSection, "shift-right-click-actions")
         || ConfigurationKeys.isSet(itemSection, "middle-click-actions");
   }

   private static boolean isImplicitStaticMenuEntry(ConfigurationSection itemSection) {
      if (itemSection == null) {
         return false;
      }

      String rawType = itemSection.getString("type");
      if (rawType != null && !rawType.trim().isEmpty()) {
         return false;
      }

      if (!ConfigurationKeys.isSet(itemSection, "material")) {
         return false;
      }

      if (!ConfigurationKeys.isSet(itemSection, "slot") && !ConfigurationKeys.isSet(itemSection, "slots")) {
         return false;
      }

      return !ConfigurationKeys.isSet(itemSection, "buy-price")
         && !ConfigurationKeys.isSet(itemSection, "sell-price")
         && !ConfigurationKeys.isSet(itemSection, "currency-provider")
         && !ConfigurationKeys.isSet(itemSection, "commands")
         && !ConfigurationKeys.isSet(itemSection, "permission")
         && !ConfigurationKeys.isSet(itemSection, "permissions")
         && !ConfigurationKeys.isSet(itemSection, "enchantment")
         && !ConfigurationKeys.isSet(itemSection, "special")
         && !ConfigurationKeys.isSet(itemSection, "shop")
         && !ConfigurationKeys.isSet(itemSection, "category")
         && !ConfigurationKeys.isSet(itemSection, "link.shop")
         && !ConfigurationKeys.isSet(itemSection, "link.page");
   }

   private void collectCompatibilityWarnings(ConfigurationSection itemSection, String path, ShopLoadReport report) {
      for(CompatibilityWarning warning : this.itemFeatureSupport.inspect(itemSection, path)) {
         report.warn(warning.getPath(), warning.getMessage());
      }
   }
}
