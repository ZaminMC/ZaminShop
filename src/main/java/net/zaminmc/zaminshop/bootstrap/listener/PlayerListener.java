package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.common.support.ZaminInventoryHolder;
import net.zaminmc.zaminshop.webhook.ShopWebhookEvent;
import net.zaminmc.zaminshop.event.ShopPostTransactionEvent;
import net.zaminmc.zaminshop.event.ShopPreTransactionEvent;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.gui.click.GuiClickAction;
import net.zaminmc.zaminshop.gui.menu.BulkAmountSelectorMenu;
import net.zaminmc.zaminshop.gui.menu.AmountSelectorMenu;
import net.zaminmc.zaminshop.gui.menu.ConfiguredListMenu;
import net.zaminmc.zaminshop.gui.menu.CustomMenuSession;
import net.zaminmc.zaminshop.gui.menu.CurrencySelectionMenu;
import net.zaminmc.zaminshop.gui.menu.FavoritesSession;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import net.zaminmc.zaminshop.gui.menu.RecentTransactionsSession;
import net.zaminmc.zaminshop.gui.menu.SearchResultsSession;
import net.zaminmc.zaminshop.gui.menu.ShopMenuSession;
import net.zaminmc.zaminshop.gui.menu.ShopDirectorySession;
import net.zaminmc.zaminshop.gui.menu.ZMenuActionParser;
import net.zaminmc.zaminshop.gui.menu.ZMenuLoader;
import net.zaminmc.zaminshop.config.canonical.CanonicalSoundSpec;
import net.zaminmc.zaminshop.gui.menu.model.ZAction;
import net.zaminmc.zaminshop.gui.menu.model.ZActionType;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilityDetector;
import net.zaminmc.zaminshop.platform.sound.ResolvedSound;
import net.zaminmc.zaminshop.platform.sound.SoundResolver;
import net.zaminmc.zaminshop.security.permission.PermissionManager;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.feature.shop.ShopDirectoryEntry;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.ShopPackDefinition;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemPermission;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.feature.shop.item.ShopLink;
import net.zaminmc.zaminshop.service.recent.RecentTransactionAction;
import net.zaminmc.zaminshop.service.sound.SoundAction;
import net.zaminmc.zaminshop.service.blocklink.BlockLinkService;
import net.zaminmc.zaminshop.service.blocklink.BlockPosition;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.InventoryUtils;
import net.zaminmc.zaminshop.util.InventoryViewAccess;
import net.zaminmc.zaminshop.util.ItemUtils;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
import net.zaminmc.zaminshop.util.PluginUtils;
import com.tcoded.folialib.impl.PlatformScheduler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
public class PlayerListener implements Listener {
   private ZaminShopPlugin main;
   private PlatformScheduler scheduler;
   private PlayerConnectionHandler connectionHandler;
   private InventoryClickHandler inventoryClickHandler;
   private AmountMenuClickHandler amountMenuClickHandler;
   private ConfiguredMenuActionHandler configuredMenuActionHandler;
   private GuiTransactionFailureFeedback transactionFailureFeedback;
   private InventoryCloseHandler inventoryCloseHandler;
   private InventoryDragHandler inventoryDragHandler;
   private GuiOwnedItemEventHandler guiOwnedItemEventHandler;
   private CommandPreprocessHandler commandPreprocessHandler;
   private PlayerQuitHandler playerQuitHandler;
   private BlockLinkInteractionHandler blockLinkInteractionHandler;

   public PlayerListener(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.scheduler = ZaminShopPlugin.scheduler();
      this.connectionHandler = new PlayerConnectionHandler(plugin, this.scheduler, this::sanitizeEscapedGuiItems);
      this.inventoryClickHandler = new InventoryClickHandler(plugin, this.scheduler, this::dispatchMenuClick, this::clickBuyItem, this::clickSellItem);
      this.transactionFailureFeedback = new GuiTransactionFailureFeedback(plugin, this.scheduler);
      this.configuredMenuActionHandler = new ConfiguredMenuActionHandler(plugin, this.scheduler, this.transactionFailureFeedback);
      this.amountMenuClickHandler = new AmountMenuClickHandler(this.configuredMenuActionHandler::handle);
      this.inventoryCloseHandler = new InventoryCloseHandler(plugin, this::sanitizeEscapedGuiItems, this.configuredMenuActionHandler::executeCloseActions, this::handleMenuClosed);
      this.inventoryDragHandler = new InventoryDragHandler(plugin);
      this.guiOwnedItemEventHandler = new GuiOwnedItemEventHandler(plugin);
      this.commandPreprocessHandler = new CommandPreprocessHandler(plugin);
      this.playerQuitHandler = new PlayerQuitHandler(plugin, this.transactionFailureFeedback, this.connectionHandler::handleQuit);
      this.blockLinkInteractionHandler = new BlockLinkInteractionHandler(plugin);
   }

   @EventHandler
   public void onPlayerJoin(PlayerJoinEvent event) {
      this.connectionHandler.handleJoin(event.getPlayer());
   }

   @EventHandler
   public void onPlayerQuit(PlayerQuitEvent event) {
      if (this.main.getMenuInputService() != null) {
         this.main.getMenuInputService().clearPlayer(event.getPlayer());
      }
      if (this.main.getMenuNavigationService() != null) {
         this.main.getMenuNavigationService().clearPlayer(event.getPlayer());
      }
      this.playerQuitHandler.handle(event.getPlayer());
   }

   @EventHandler
   public void onPlayerKick(PlayerKickEvent event) {
      if (this.main.getMenuInputService() != null) {
         this.main.getMenuInputService().clearPlayer(event.getPlayer());
      }
      if (this.main.getMenuNavigationService() != null) {
         this.main.getMenuNavigationService().clearPlayer(event.getPlayer());
      }
   }

   @EventHandler
   public void onPlayerTeleport(PlayerTeleportEvent event) {
      if (this.main.getMenuInputService() != null) {
         this.main.getMenuInputService().handlePlayerStateChange(event.getPlayer());
      }
   }

   @EventHandler
   public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
      if (this.main.getMenuInputService() != null) {
         this.main.getMenuInputService().handlePlayerStateChange(event.getPlayer());
      }
   }

   @EventHandler
   public void onPlayerDeath(PlayerDeathEvent event) {
      if (event.getEntity() != null && this.main.getMenuInputService() != null) {
         this.main.getMenuInputService().handlePlayerStateChange(event.getEntity());
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void onPlayerChat(AsyncPlayerChatEvent event) {
      if (this.main.getMenuInputService() != null && this.main.getMenuInputService().handleChatMessage(event.getPlayer(), event.getMessage())) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void onPlayerCommandPreprocess(PlayerCommandPreprocessEvent event) {
      this.commandPreprocessHandler.handle(event);
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = false)
   public void onShopPostTransaction(ShopPostTransactionEvent event) {
      if (this.main.getShopWebhookService() == null || event == null || event.getResult() == null) {
         return;
      }
      ShopTransactionResult result = event.getResult();
      String eventType = this.webhookEventType(result);
      if (eventType == null) {
         return;
      }
      this.main.getShopWebhookService().publish(new ShopWebhookEvent("shop", eventType, this.webhookPlaceholders(result)));
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void onPlayerDropItem(PlayerDropItemEvent event) {
      this.guiOwnedItemEventHandler.handleDrop(event);
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void onPlayerPickupItem(PlayerPickupItemEvent event) {
      this.guiOwnedItemEventHandler.handlePickup(event);
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void onPlayerInteract(PlayerInteractEvent event) {
      if (this.blockLinkInteractionHandler.handle(event)) {
         return;
      }
      this.guiOwnedItemEventHandler.handleInteract(event);
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void onBlockBreak(BlockBreakEvent event) {
      BlockLinkService service = this.main.getBlockLinkService();
      if (service == null || !service.isEnabled()) {
         return;
      }
      BlockPosition position = BlockPosition.from(event.getBlock());
      if (service.getTarget(position) == null) {
         return;
      }
      if (service.shouldPreventBreaking()) {
         event.setCancelled(true);
         return;
      }
      if (service.shouldRemoveOnBreak()) {
         service.remove(position);
      }
   }

   private String webhookEventType(ShopTransactionResult result) {
      if (result.getResult() == ShopTransactionResult.ShopTransactionResultType.SUCCESS) {
         if (result.getShopAction() == ShopManager.ShopAction.BUY) {
            return "purchase";
         }
         if (result.getShopAction() == ShopManager.ShopAction.SELL || result.getShopAction() == ShopManager.ShopAction.SELL_ALL) {
            return "sell";
         }
         return null;
      }
      if (result.getResult() == ShopTransactionResult.ShopTransactionResultType.FAILURE_OVERWATCHER_BLOCKED
         || result.getResult() == ShopTransactionResult.ShopTransactionResultType.FAILURE_LIMIT_REACHED
         || result.getResult() == ShopTransactionResult.ShopTransactionResultType.FAILURE_LOCKED) {
         return "blocked-transaction";
      }
      return null;
   }

   private Map<String, String> webhookPlaceholders(ShopTransactionResult result) {
      Map<String, String> values = new LinkedHashMap<String, String>();
      Player player = result.getPlayer();
      ShopItem item = result.getShopItem();
      Shop shop = item == null ? null : item.getShop();
      ItemStack display = item == null ? null : item.getPlaceholder() == null ? item.getItem() : item.getPlaceholder();
      Location location = player == null ? null : player.getLocation();
      String providerId = normalizeWebhookProviderId(result);
      org.bukkit.configuration.ConfigurationSection providerSection = providerId.isEmpty() ? null : this.main.getConfigCurrency().getConfig().getConfigurationSection("providers." + providerId);
      String currencyDisplayName = this.resolveCurrencyDisplayName(shop, providerSection);
      String currencyPrefix = providerSection == null ? this.resolveCurrencyPrefix(shop) : providerSection.getString("prefix", this.resolveCurrencyPrefix(shop));
      String currencySuffix = providerSection == null ? this.resolveCurrencySuffix(shop) : providerSection.getString("suffix", this.resolveCurrencySuffix(shop));
      String itemName = display == null ? (item == null ? "unknown" : item.getId()) : ItemUtils.formatItemName(display, player);
      String material = display == null ? "unknown" : display.getType().name();
      double unitPrice = result.getAmount() <= 0 ? result.getPrice() : result.getPrice() / (double)result.getAmount();
      String formattedPrice = this.formatWebhookPrice(result.getPrice(), currencyPrefix, currencySuffix);
      String formattedUnitPrice = this.formatWebhookPrice(unitPrice, currencyPrefix, currencySuffix);
      String shopDisplayName = this.resolveWebhookShopDisplayName(shop);
      String categoryDisplayName = this.resolveWebhookCategoryDisplayName(shop);
      values.put("player", player == null ? "Console" : player.getName());
      values.put("uuid", player == null ? "" : player.getUniqueId().toString());
      values.put("item", itemName);
      values.put("material", material);
      values.put("amount", String.valueOf(result.getAmount()));
      values.put("price", formattedPrice);
      values.put("unit_price", formattedUnitPrice);
      values.put("raw_price", String.valueOf(result.getPrice()));
      values.put("currency", currencyDisplayName);
      values.put("currency_id", providerId);
      values.put("currency_type", providerSection == null ? "" : providerSection.getString("type", ""));
      values.put("currency_prefix", currencyPrefix == null ? "" : currencyPrefix);
      values.put("currency_suffix", currencySuffix == null ? "" : currencySuffix);
      values.put("shop", shopDisplayName);
      values.put("shop_id", shop == null ? "unknown" : shop.getId());
      values.put("category", categoryDisplayName);
      values.put("category_id", shop == null || shop.getLocalId() == null ? "unknown" : shop.getLocalId());
      values.put("reason", result.getResult().name().toLowerCase(Locale.ROOT).replace('_', '-'));
      values.put("finding_id", this.priceSafetyFindingId(item));
      values.put("transaction_id", result.getTransactionId() == null ? "" : result.getTransactionId());
      values.put("server", Bukkit.getServer().getName());
      values.put("world", location == null || location.getWorld() == null ? "" : location.getWorld().getName());
      values.put("x", location == null ? "" : String.valueOf(location.getBlockX()));
      values.put("y", location == null ? "" : String.valueOf(location.getBlockY()));
      values.put("z", location == null ? "" : String.valueOf(location.getBlockZ()));
      return values;
   }

   private String normalizeWebhookProviderId(ShopTransactionResult result) {
      if (result != null && result.getCurrencyProviderId() != null && !result.getCurrencyProviderId().trim().isEmpty()) {
         return result.getCurrencyProviderId().trim().toLowerCase(Locale.ROOT);
      }
      ShopItem item = result == null ? null : result.getShopItem();
      Shop shop = item == null ? null : item.getShop();
      if (shop != null && shop.getEconomyProvider() != null && this.main.getEconomyManager() != null) {
         String providerId = this.main.getEconomyManager().getProviderId(shop.getEconomyProvider());
         if (providerId != null && !providerId.trim().isEmpty()) {
            return providerId.trim().toLowerCase(Locale.ROOT);
         }
      }
      return "";
   }

   private String resolveCurrencyDisplayName(Shop shop, org.bukkit.configuration.ConfigurationSection providerSection) {
      if (providerSection != null) {
         String configured = providerSection.getString("display-name", "").trim();
         if (!configured.isEmpty()) {
            return configured;
         }
      }
      return shop == null || shop.getEconomyProvider() == null ? "unknown" : shop.getEconomyProvider().getName();
   }

   private String resolveCurrencyPrefix(Shop shop) {
      return shop == null || shop.getEconomyProvider() == null ? "" : shop.getEconomyProvider().getCurrencyPrefix();
   }

   private String resolveCurrencySuffix(Shop shop) {
      return shop == null || shop.getEconomyProvider() == null ? "" : shop.getEconomyProvider().getCurrencySuffix();
   }

   private String formatWebhookPrice(double amount, String prefix, String suffix) {
      StringBuilder builder = new StringBuilder();
      if (prefix != null) {
         builder.append(prefix);
      }
      builder.append(net.zaminmc.zaminshop.util.ChatUtils.formatDoubleString(amount));
      if (suffix != null) {
         builder.append(suffix);
      }
      return builder.toString();
   }

   private String resolveWebhookShopDisplayName(Shop shop) {
      if (shop == null) {
         return "unknown";
      }
      if (shop.getPackId() != null && !shop.getPackId().trim().isEmpty() && this.main.getShopManager() != null) {
         ShopPackDefinition pack = this.main.getShopManager().getShopPack(shop.getPackId());
         if (pack != null && pack.getDisplayName() != null && !pack.getDisplayName().trim().isEmpty()) {
            return pack.getDisplayName().trim();
         }
      }
      return this.prettifyWebhookId(shop.getId());
   }

   private String resolveWebhookCategoryDisplayName(Shop shop) {
      if (shop == null) {
         return "unknown";
      }
      String name = shop.getName();
      if (name != null) {
         String cleaned = name.replace("%page%", "1").trim();
         if (!cleaned.isEmpty() && !cleaned.equalsIgnoreCase(shop.getId())) {
            return cleaned;
         }
      }
      return this.prettifyWebhookId(shop.getLocalId());
   }

   private String prettifyWebhookId(String value) {
      if (value == null || value.trim().isEmpty()) {
         return "unknown";
      }
      String[] words = value.trim().replace('-', ' ').replace('_', ' ').split("\\s+");
      StringBuilder builder = new StringBuilder();
      for (String word : words) {
         if (word.isEmpty()) {
            continue;
         }
         if (builder.length() > 0) {
            builder.append(' ');
         }
         builder.append(Character.toUpperCase(word.charAt(0)));
         if (word.length() > 1) {
            builder.append(word.substring(1).toLowerCase(Locale.ROOT));
         }
      }
      String prettified = builder.toString().trim();
      if (prettified.endsWith("s") && prettified.length() > 1) {
         return prettified.substring(0, prettified.length() - 1);
      }
      return prettified.isEmpty() ? value : prettified;
   }

   private String priceSafetyFindingId(ShopItem item) {
      if (item == null || this.main.getOverwatcherService() == null) {
         return "";
      }
      net.zaminmc.zaminshop.service.overwatcher.OverwatcherFinding finding = this.main.getOverwatcherService().getItemBlocker(item);
      return finding == null ? "" : finding.getFindingId();
   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void onInventoryClose(InventoryCloseEvent event) {
      if (this.main.getMenuInputService() != null && this.main.getMenuInputService().handleInventoryClose(event)) {
         return;
      }
      this.inventoryCloseHandler.handle(event);
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void onInventoryOpen(InventoryOpenEvent event) {
      if (this.main.getMenuInputService() != null) {
         this.main.getMenuInputService().handleInventoryOpen(event);
      }
   }

   private void handleMenuClosed(Player player, MenuSession session) {
      if (this.main.getMenuInputService() != null) {
         this.main.getMenuInputService().handleMenuClosed(player, session);
      }
      // %storage-buyable% must report 0 once the amount selector is gone instead
      // of a capacity captured during the last render.
      if (this.main.getPlaceholderContextService() != null) {
         this.main.getPlaceholderContextService().clearSelectedItemAt(player);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void onInventoryDrag(InventoryDragEvent event) {
      this.inventoryDragHandler.handle(event);
   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void onInventoryClick(InventoryClickEvent event) {
      this.inventoryClickHandler.handle(event);
   }

   private void dispatchMenuClick(Player player, int rawSlot, ClickType clickType, PlayerData playerData, MenuSession session) {
      switch (session.getType()) {
         case AMOUNT_SELECTION:
            this.amountMenuClickHandler.clickAmountSelector(player, rawSlot, clickType, playerData, session);
            break;
         case AMOUNT_SELECTION_BULK_BUY:
            this.amountMenuClickHandler.clickBulkBuy(player, rawSlot, clickType, playerData, session);
            break;
         case AMOUNT_SELECTION_BULK_SELL:
            this.amountMenuClickHandler.clickBulkSell(player, rawSlot, clickType, playerData, session);
            break;
         case SHOP:
            this.clickShopMenu(player, rawSlot, clickType, playerData, session);
            break;
         case SEARCH_RESULTS:
            this.clickSearchResultsMenu(player, rawSlot, clickType, playerData, session);
            break;
         case FAVORITES:
            this.clickFavoritesMenu(player, rawSlot, clickType, playerData, session);
            break;
         case RECENT_TRANSACTIONS:
            this.clickRecentTransactionsMenu(player, rawSlot, clickType, playerData, session);
            break;
         case CUSTOM:
            this.clickCustomMenu(player, rawSlot, clickType, playerData, session);
            break;
         case CURRENCY_SELECTION:
            this.clickCurrencySelection(player, rawSlot, playerData, (CurrencySelectionMenu)session);
            break;
         default:
            this.clickMainGui(player, rawSlot, playerData, session, clickType);
      }
   }

   private boolean isUnsafeClick(InventoryClickEvent event) {
      return InventoryClickHandler.isUnsafeClick(event);
   }

   private void clickShopMenu(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession menuSession) {
      ShopMenuSession shopSession = (ShopMenuSession)menuSession;
      Shop shop = shopSession.getShop();
      int currentPage = shopSession.getCurrentPage();
      org.bukkit.inventory.Inventory topInventory = InventoryViewAccess.getTopInventory(player);
      if (topInventory != null && slot < topInventory.getSize()) {
         if (this.configuredMenuActionHandler.handle(player, slot, clickType, playerData, menuSession, shopSession.getContextShopItem(slot))) {
            return;
         }

         String actionId = shopSession.getActionId(slot);
         if ("back".equals(actionId)) {
            this.main.getShopManager().openShopDirectory(player, playerData.canBypassShopAccessForCurrentMenu());
            return;
         }

         if ("previous-page".equals(actionId) && currentPage > 1) {
            this.main.getSoundManager().playSound(player, SoundAction.SHOP_SWITCH_PAGE);
            shopSession.setCurrentPage(currentPage - 1);
            InventoryUtils.openInventory(player, playerData, this.main.getShopManager().renderShopInventory(player, shopSession), menuSession);
            return;
         }

         if ("next-page".equals(actionId) && currentPage < shop.getPages()) {
            this.main.getSoundManager().playSound(player, SoundAction.SHOP_SWITCH_PAGE);
            shopSession.setCurrentPage(currentPage + 1);
            InventoryUtils.openInventory(player, playerData, this.main.getShopManager().renderShopInventory(player, shopSession), menuSession);
            return;
         }

         ShopItem shopItem = shopSession.getContextShopItem(slot);
         if (shopItem != null) {
            // The rendered shop menu only binds transactional slots after the access
            // check passes. Trust that bound context here so visible items do not
            // become unclickable because of a second late access check.
            if (this.handleFavoriteToggle(player, clickType, shopItem)) {
               return;
            }

            this.main.getSoundManager().playSound(player, SoundAction.SHOP_SELECT_ITEM);

            for(String playerCommand : shopItem.getCommandsOnClick()) {
               this.scheduler.runAtEntity(player, (task) -> Bukkit.dispatchCommand(player, playerCommand.replace("%PLAYER%", player.getName())));
            }

            for(String consoleCommand : shopItem.getCommandsOnClickConsole()) {
               this.scheduler.runNextTick((task) -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), consoleCommand.replace("%PLAYER%", player.getName())));
            }

            if (shopItem.getType() == ShopItemType.SHOP_LINK) {
               ShopLink shopLink = shopItem.getShopLink();
               this.main.getShopManager().openShopMenu(player, shopLink.getShopId(), shopSession.getShopPackId(), shopLink.getPage(), true, shopSession);
            } else if (shopItem.isCloseGuiOnClick()) {
               this.main.getShopManager().closeGui(player);
            } else if (shopItem.getType() != ShopItemType.SPECIAL) {
               ItemStack itemStack = shopItem.getPlaceholder() == null ? shopItem.getItem().clone() : shopItem.getPlaceholder().clone();
               this.handleShopItemClick(player, slot, clickType, playerData, shopSession, shopItem, itemStack);
            }
         }
      }
   }

   private void clickMainGui(Player player, int slot, PlayerData playerData, MenuSession session, ClickType clickType) {
      if (this.configuredMenuActionHandler.handle(player, slot, clickType, playerData, session, null)) {
         return;
      }

      if (this.main.getShopManager().getDirectoryEntryBySlot(slot) != null) {
         ShopDirectoryEntry directoryEntry = this.main.getShopManager().getDirectoryEntryBySlot(slot);
         if (directoryEntry.isCloseGuiOnClick()) {
            this.main.getShopManager().closeGui(player);
         } else {
            if (directoryEntry.getType() == ShopManager.DirectoryEntryType.SHOP) {
               String shopId = directoryEntry.getShopId();
               directoryEntry.executeAllCommands(player);
               this.main.getShopManager().openShopMenu(player, shopId, this.main.getShopManager().getDefaultShopPackId(), 1, true, session);
            } else if (directoryEntry.getType() == ShopManager.DirectoryEntryType.DUMMY) {
               directoryEntry.executeAllCommands(player);
            }

         }
      }
   }

   private void clickSearchResultsMenu(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession menuSession) {
      SearchResultsSession session = (SearchResultsSession)menuSession;
      ShopItem shopItem = session.getResult(slot);
      if (this.configuredMenuActionHandler.handle(player, slot, clickType, playerData, session, shopItem)) {
         return;
      }

      if (shopItem == null) {
         return;
      }

      if (this.handleFavoriteToggle(player, clickType, shopItem)) {
         return;
      }

      ItemStack itemStack = shopItem.getPlaceholder() == null ? shopItem.getItem().clone() : shopItem.getPlaceholder().clone();
      if (clickType == ClickType.LEFT) {
         switch (shopItem.getType()) {
            case ITEM:
               this.clickBuyItem(player, playerData, shopItem, itemStack);
               break;
            case PERMISSION:
               this.clickBuyPermission(player, playerData, null, shopItem);
               break;
            case ENCHANTMENT:
               this.clickBuyEnchantment(player, playerData, shopItem);
               break;
            case COMMAND:
               this.clickBuyCommand(player, playerData, shopItem, itemStack);
               break;
            default:
               break;
         }
      } else if (clickType == ClickType.RIGHT && shopItem.getType() == ShopItemType.ITEM) {
         this.clickSellItem(player, playerData, shopItem, itemStack);
      }
   }

   private void clickRecentTransactionsMenu(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession menuSession) {
      RecentTransactionsSession session = (RecentTransactionsSession)menuSession;
      ShopItem configuredItem = session.getItem(slot);
      if (this.configuredMenuActionHandler.handle(player, slot, clickType, playerData, session, configuredItem)) {
         return;
      }

      ShopItem shopItem = configuredItem;
      if (shopItem == null) {
         return;
      }

      if (this.handleFavoriteToggle(player, clickType, shopItem)) {
         return;
      }

      ItemStack itemStack = shopItem.getPlaceholder() == null ? shopItem.getItem().clone() : shopItem.getPlaceholder().clone();
      if (session.getAction(slot) == net.zaminmc.zaminshop.service.recent.RecentTransactionAction.SELL && shopItem.getType() == ShopItemType.ITEM) {
         this.clickSellItem(player, playerData, shopItem, itemStack);
      } else {
         switch (shopItem.getType()) {
            case ITEM:
               if (clickType == ClickType.RIGHT) {
                  this.clickSellItem(player, playerData, shopItem, itemStack);
               } else {
                  this.clickBuyItem(player, playerData, shopItem, itemStack);
               }
               break;
            case PERMISSION:
               this.clickBuyPermission(player, playerData, null, shopItem);
               break;
            case ENCHANTMENT:
               this.clickBuyEnchantment(player, playerData, shopItem);
               break;
            case COMMAND:
               this.clickBuyCommand(player, playerData, shopItem, itemStack);
               break;
            default:
               break;
         }
      }
   }

   private void clickFavoritesMenu(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession menuSession) {
      FavoritesSession session = (FavoritesSession)menuSession;
      ShopItem configuredItem = session.getItem(slot);
      if (this.configuredMenuActionHandler.handle(player, slot, clickType, playerData, session, configuredItem)) {
         return;
      }

      ShopItem shopItem = configuredItem;
      if (shopItem == null) {
         return;
      }

      if (clickType == ClickType.SHIFT_LEFT || clickType == ClickType.SHIFT_RIGHT) {
         if (this.main.getFavoriteService().remove(player, shopItem)) {
            player.sendMessage(Lang.MSG_FAVORITE_REMOVED.toMsg().replace("%item%", ItemUtils.formatItemName(shopItem.getPlaceholder() == null ? shopItem.getItem() : shopItem.getPlaceholder(), player)));
         }

         this.main.getShopManager().openFavorites(player);
         return;
      }

      ItemStack itemStack = shopItem.getPlaceholder() == null ? shopItem.getItem().clone() : shopItem.getPlaceholder().clone();
      if (clickType == ClickType.RIGHT && shopItem.getType() == ShopItemType.ITEM) {
         this.clickSellItem(player, playerData, shopItem, itemStack);
      } else {
         switch (shopItem.getType()) {
            case ITEM:
               this.clickBuyItem(player, playerData, shopItem, itemStack);
               break;
            case PERMISSION:
               this.clickBuyPermission(player, playerData, null, shopItem);
               break;
            case ENCHANTMENT:
               this.clickBuyEnchantment(player, playerData, shopItem);
               break;
            case COMMAND:
               this.clickBuyCommand(player, playerData, shopItem, itemStack);
               break;
            default:
               break;
         }
      }
   }

   private void clickCustomMenu(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession session) {
      ShopItem shopItem = session.getContextShopItem(slot);
      if (this.configuredMenuActionHandler.handle(player, slot, clickType, playerData, session, shopItem)) {
         return;
      }

      if (shopItem == null) {
         return;
      }

      String actionId = session.getActionId(slot);
      String dynamicType = session.getContextDynamicType(slot);
      if ((actionId != null && actionId.startsWith("favorite-item:") || "FAVORITES".equalsIgnoreCase(dynamicType)) && (clickType == ClickType.SHIFT_LEFT || clickType == ClickType.SHIFT_RIGHT)) {
         if (this.main.getFavoriteService().remove(player, shopItem)) {
            player.sendMessage(Lang.MSG_FAVORITE_REMOVED.toMsg().replace("%item%", ItemUtils.formatItemName(shopItem.getPlaceholder() == null ? shopItem.getItem() : shopItem.getPlaceholder(), player)));
         }

         this.configuredMenuActionHandler.reopenCurrentList(player, session);
         return;
      }

      if (this.handleFavoriteToggle(player, clickType, shopItem)) {
         return;
      }

      ItemStack itemStack = shopItem.getPlaceholder() == null ? shopItem.getItem().clone() : shopItem.getPlaceholder().clone();
      if ((actionId != null && actionId.startsWith("recent-item:") || "RECENT".equalsIgnoreCase(dynamicType)) && session.getContextRecentAction(slot) == RecentTransactionAction.SELL && shopItem.getType() == ShopItemType.ITEM) {
         this.clickSellItem(player, playerData, shopItem, itemStack);
         return;
      }

      if (clickType == ClickType.RIGHT && shopItem.getType() == ShopItemType.ITEM) {
         this.clickSellItem(player, playerData, shopItem, itemStack);
         return;
      }

      switch (shopItem.getType()) {
         case ITEM:
            this.clickBuyItem(player, playerData, shopItem, itemStack);
            break;
         case PERMISSION:
            this.clickBuyPermission(player, playerData, null, shopItem);
            break;
         case ENCHANTMENT:
            this.clickBuyEnchantment(player, playerData, shopItem);
            break;
         case COMMAND:
            this.clickBuyCommand(player, playerData, shopItem, itemStack);
            break;
         default:
            break;
      }
   }

   private boolean handleFavoriteToggle(Player player, ClickType clickType, ShopItem shopItem) {
      if (!this.isFavoriteClick(clickType) || shopItem == null || !PermissionManager.hasPermission(player, "zaminshop.player.favorite") || !this.main.getShopManager().isSearchableItemType(shopItem)) {
         return false;
      } else {
         if (!this.main.getFavoriteService().isFavorite(player, shopItem) && this.main.getFavoriteService().hasReachedLimit(player)) {
            player.sendMessage(Lang.MSG_FAVORITE_LIMIT_REACHED.toMsg().replace("%limit%", Settings.formatLimit(Settings.resolveFavoriteMenuLimit(player))));
            return true;
         }

         boolean added = this.main.getFavoriteService().toggle(player, shopItem);
         String itemName = ItemUtils.formatItemName(shopItem.getPlaceholder() == null ? shopItem.getItem() : shopItem.getPlaceholder(), player);
         player.sendMessage((added ? Lang.MSG_FAVORITE_ADDED : Lang.MSG_FAVORITE_REMOVED).toMsg().replace("%item%", itemName));
         return true;
      }
   }

   private boolean isFavoriteClick(ClickType clickType) {
      return clickType != null
         && Settings.clickActions.hasClickType(clickType)
         && Settings.clickActions.getGuiClickAction(clickType) == GuiClickAction.FAVORITE;
   }

   private void sanitizeEscapedGuiItems(Player player) {
      if (player != null && this.main.getGuiOwnedItemService() != null) {
         this.main.getGuiOwnedItemService().sanitizePlayerInventory(player);
      }
   }

   private void handleShopItemClick(Player player, int slot, ClickType clickType, PlayerData playerData, ShopMenuSession session, ShopItem shopItem, ItemStack itemStack) {
      Shop shop = shopItem.getShop();
      GuiClickAction action = null;
      if (Settings.clickActions.hasClickType(clickType)) {
         action = Settings.clickActions.getGuiClickAction(clickType);
      }

      if (action != null) {
         if (action == GuiClickAction.BUY) {
            switch (shopItem.getType()) {
               case ITEM:
                  this.clickBuyItem(player, playerData, shopItem, itemStack);
                  break;
               case PERMISSION:
                  this.clickBuyPermission(player, playerData, session, shopItem);
                  break;
               case ENCHANTMENT:
                  this.clickBuyEnchantment(player, playerData, shopItem);
                  break;
               case COMMAND:
                  this.clickBuyCommand(player, playerData, shopItem, itemStack);
                  break;
               default:
                  break;
            }
         } else if (action == GuiClickAction.SELL && shopItem.getType() == ShopItemType.ITEM) {
            this.clickSellItem(player, playerData, shopItem, itemStack);
         } else if (action == GuiClickAction.BUY_ONE) {
            if (shopItem.getType() == ShopItemType.ITEM || shopItem.getType() == ShopItemType.COMMAND) {
               if (!this.main.getCurrencySelectionService().canTransact(player, shopItem, ShopManager.ShopAction.BUY)) {
                  this.notice(player, NotificationKey.ITEM_CANNOT_BUY, Lang.MSG_ITEM_CANNOTBUY.toMsg());
                  return;
               }

               boolean notifyFailure = Settings.transactionFailureFeedback == null || Settings.transactionFailureFeedback.shouldSendMessage();
               ShopTransactionResult result = shopItem.getType() == ShopItemType.ITEM
                  ? this.main.getShopManager().handleItemBuy(player, shopItem, 1, true, notifyFailure)
                  : this.main.getShopManager().handleCommandBuy(player, shopItem, 1, true, notifyFailure);
               this.transactionFailureFeedback.show(player, session, slot, result);
            }
         } else if (action == GuiClickAction.SELL_ALL && shopItem.getType() == ShopItemType.ITEM) {
            if (!Settings.enableSellAll) {
               return;
            }

            if (!this.main.getCurrencySelectionService().canTransact(player, shopItem, ShopManager.ShopAction.SELL_ALL)) {
               this.notice(player, NotificationKey.ITEM_CANNOT_SELL, Lang.MSG_ITEM_CANNOTSELL.toMsg());
               return;
            }

            this.clickSellAllItem(player, playerData, shopItem);
         } else if (action == GuiClickAction.FAVORITE) {
            this.handleFavoriteToggle(player, clickType, shopItem);
         }
      }
   }

   private void clickBuyItem(Player player, PlayerData playerData, ShopItem shopItem, ItemStack itemStack) {
      Shop shop = shopItem.getShop();
      if (this.handleOverwatcherBlockedItem(player, shopItem, ShopManager.ShopAction.BUY)) {
         return;
      } else if (Settings.currencySelectionBeforeAmountSelector
            && this.main.getCurrencySelectionService().shouldSelect(player, shopItem, ShopManager.ShopAction.BUY)
            && this.main.getCurrencySelectionService().open(player, playerData, shopItem, ShopManager.ShopAction.BUY, this.getConfiguredTransactionAmount(shopItem), playerData.getOpenMenu())) {
         return;
      } else if (this.shouldRequirePurchaseConfirmation(playerData, shopItem)) {
         if (this.main.getShopManager().openPurchaseConfirmation(player, playerData, shopItem, this.getConfiguredTransactionAmount(shopItem), ShopManager.ShopAction.BUY, playerData.getOpenMenu())) {
            return;
         }
      } else if (!this.main.getCurrencySelectionService().canTransact(player, shopItem, ShopManager.ShopAction.BUY)) {
         this.notice(player, NotificationKey.ITEM_CANNOT_BUY, Lang.MSG_ITEM_CANNOTBUY.toMsg());
      } else if (Settings.enableBuyGUI && shopItem.isEnableBuyGUI()) {
         MenuSession sourceSession = playerData.getOpenMenu();
         if (Settings.openBulkGuiImmediately && Settings.enableBulkBuyGUI) {
            if (PermissionManager.hasPermission(player, "zaminshop.player.buy-more")) {
               BulkAmountSelectorMenu bulkBuyMenu = new BulkAmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION_BULK_BUY, shop, ShopManager.ShopAction.BUY, shopItem, itemStack, this.main.getShopManager().getBulkBuySettings(shop), this.main.getShopManager().getBulkBuyMenuId(shop));
               bulkBuyMenu.setPreviousRuntimeSession(sourceSession);
               InventoryUtils.openInventory(player, playerData, bulkBuyMenu.getInventory(), bulkBuyMenu);
            } else {
               this.notice(player, NotificationKey.NO_PERMISSION, Lang.MSG_NOACCESS.toMsg());
            }
         } else {
            AmountSelectorMenu amountMenu = new AmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION, shop, ShopManager.ShopAction.BUY, shopItem, itemStack, this.main.getShopManager().getAmountSelectorSettings(shop));
            amountMenu.setPreviousRuntimeSession(sourceSession);
            InventoryUtils.openInventory(player, playerData, amountMenu.getInventory(), amountMenu);
         }

      } else {
         this.main.getShopManager().handleItemBuy(player, shopItem, this.getConfiguredTransactionAmount(shopItem), true);
      }
   }

   private void clickSellItem(Player player, PlayerData playerData, ShopItem shopItem, ItemStack itemStack) {
      Shop shop = shopItem.getShop();
      if (this.handleOverwatcherBlockedItem(player, shopItem, ShopManager.ShopAction.SELL)) {
         return;
      } else if (Settings.currencySelectionBeforeAmountSelector
            && this.main.getCurrencySelectionService().shouldSelect(player, shopItem, ShopManager.ShopAction.SELL)
            && this.main.getCurrencySelectionService().open(player, playerData, shopItem, ShopManager.ShopAction.SELL, this.getConfiguredTransactionAmount(shopItem), playerData.getOpenMenu())) {
         return;
      } else if (!this.main.getCurrencySelectionService().canTransact(player, shopItem, ShopManager.ShopAction.SELL)) {
         this.notice(player, NotificationKey.ITEM_CANNOT_SELL, Lang.MSG_ITEM_CANNOTSELL.toMsg());
      } else if (Settings.enableSellGUI && shopItem.isEnableSellGUI()) {
         MenuSession sourceSession = playerData.getOpenMenu();
         if (Settings.openBulkGuiImmediately && Settings.enableBulkSellGUI) {
            if (PermissionManager.hasPermission(player, "zaminshop.player.sell-more")) {
               BulkAmountSelectorMenu bulkSellMenu = new BulkAmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION_BULK_SELL, shop, ShopManager.ShopAction.SELL, shopItem, itemStack, this.main.getShopManager().getBulkSellSettings(shop), this.main.getShopManager().getBulkSellMenuId(shop));
               bulkSellMenu.setPreviousRuntimeSession(sourceSession);
               InventoryUtils.openInventory(player, playerData, bulkSellMenu.getInventory(), bulkSellMenu);
            } else {
               this.notice(player, NotificationKey.NO_PERMISSION, Lang.MSG_NOACCESS.toMsg());
            }
         } else {
            AmountSelectorMenu amountMenu = new AmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION, shop, ShopManager.ShopAction.SELL, shopItem, itemStack, this.main.getShopManager().getAmountSelectorSettings(shop));
            amountMenu.setPreviousRuntimeSession(sourceSession);
            InventoryUtils.openInventory(player, playerData, amountMenu.getInventory(), amountMenu);
         }

      } else {
         this.main.getShopManager().handleItemSell(player, shopItem, this.getConfiguredTransactionAmount(shopItem), true, true);
      }
   }

   private void clickSellAllItem(Player player, PlayerData playerData, ShopItem shopItem) {
      if (this.handleOverwatcherBlockedItem(player, shopItem, ShopManager.ShopAction.SELL)) {
         return;
      }
      if (this.main.getCurrencySelectionService().shouldSelect(player, shopItem, ShopManager.ShopAction.SELL)
            && this.main.getCurrencySelectionService().open(player, playerData, shopItem, ShopManager.ShopAction.SELL_ALL, 1, playerData.getOpenMenu())) {
         return;
      }
      this.main.getShopManager().handleItemSellAll(player, shopItem, true);
   }

   private void clickCurrencySelection(Player player, int slot, PlayerData playerData, CurrencySelectionMenu session) {
      String providerId = session.getProviderId(slot);
      if (providerId == null) {
         return;
      }
      ShopItem item = session.getShopItem();
      this.main.getCurrencySelectionService().select(player, item, session.getAction(), providerId);
      ItemStack display = item.getPlaceholder() == null ? item.getItem().clone() : item.getPlaceholder().clone();
      if (Settings.currencySelectionBeforeAmountSelector) {
         if (session.getAction() == ShopManager.ShopAction.BUY) {
            switch (item.getType()) {
               case COMMAND:
                  this.clickBuyCommand(player, playerData, item, display);
                  break;
               case PERMISSION:
                  this.clickBuyPermission(player, playerData, this.asShopSession(session.getPreviousRuntimeSession()), item);
                  break;
               case ENCHANTMENT:
                  this.clickBuyEnchantment(player, playerData, item);
                  break;
               default:
                  this.clickBuyItem(player, playerData, item, display);
                  break;
            }
         } else {
            this.clickSellItem(player, playerData, item, display);
         }
         return;
      }

      if (session.getAction() == ShopManager.ShopAction.BUY
            && this.shouldRequirePurchaseConfirmation(playerData, item)
            && this.main.getShopManager().openPurchaseConfirmation(player, playerData, item, session.getAmount(), ShopManager.ShopAction.BUY, session)) {
         return;
      }
      if (session.getAction() == ShopManager.ShopAction.SELL_ALL) {
         this.main.getShopManager().handleItemSellAll(player, item, true);
      } else if (session.getAction() == ShopManager.ShopAction.SELL) {
         this.main.getShopManager().handleItemSell(player, item, session.getAmount(), true, true, true);
      } else if (item.getType() == ShopItemType.COMMAND) {
         this.main.getShopManager().handleCommandBuy(player, item, session.getAmount(), true, true);
      } else if (item.getType() == ShopItemType.PERMISSION) {
         this.main.getShopManager().handlePermissionBuy(player, this.asShopSession(session.getPreviousRuntimeSession()), item);
      } else if (item.getType() == ShopItemType.ENCHANTMENT) {
         this.main.getShopManager().handleEnchantmentBuy(player, item);
      } else {
         this.main.getShopManager().handleItemBuy(player, item, session.getAmount(), true, true);
      }
   }

   private boolean handleOverwatcherBlockedItem(Player player, ShopItem shopItem, ShopManager.ShopAction action) {
      if (this.main.getOverwatcherService() == null || !this.main.getOverwatcherService().isItemBlocked(shopItem)) {
         return false;
      }

      net.zaminmc.zaminshop.service.overwatcher.OverwatcherFinding finding = this.main.getOverwatcherService().getItemBlocker(shopItem);
      if (PermissionManager.hasPermission(player, "zaminshop.admin.*")) {
      String findingId = finding == null ? "unknown" : finding.getFindingId();
      this.notice(player, NotificationKey.OVERWATCHER_BLOCKED, Lang.MSG_OVERWATCHER_BLOCKED_ITEM.toMsg().replace("%findingId%", findingId));
      } else if (action == ShopManager.ShopAction.SELL) {
         this.notice(player, NotificationKey.ITEM_CANNOT_SELL, Lang.MSG_ITEM_CANNOTSELL.toMsg());
      } else {
         this.notice(player, NotificationKey.ITEM_CANNOT_BUY, Lang.MSG_ITEM_CANNOTBUY.toMsg());
      }

      return true;
   }

   private void clickBuyEnchantment(Player player, PlayerData playerData, ShopItem shopItem) {
      if (this.main.getCurrencySelectionService().shouldSelect(player, shopItem, ShopManager.ShopAction.BUY)
            && this.main.getCurrencySelectionService().open(player, playerData, shopItem, ShopManager.ShopAction.BUY, 1, playerData.getOpenMenu())) {
         return;
      }
      this.main.getShopManager().handleEnchantmentBuy(player, shopItem);
   }

   private void clickBuyPermission(Player player, PlayerData playerData, ShopMenuSession shopSession, ShopItem shopItem) {
      if (this.main.getCurrencySelectionService().shouldSelect(player, shopItem, ShopManager.ShopAction.BUY)
            && this.main.getCurrencySelectionService().open(player, playerData, shopItem, ShopManager.ShopAction.BUY, 1, playerData.getOpenMenu())) {
         return;
      }
      this.main.getShopManager().handlePermissionBuy(player, shopSession, shopItem);
   }

   private void clickBuyCommand(Player player, PlayerData playerData, ShopItem shopItem, ItemStack itemStack) {
      Shop shop = shopItem.getShop();
      if (Settings.currencySelectionBeforeAmountSelector
            && this.main.getCurrencySelectionService().shouldSelect(player, shopItem, ShopManager.ShopAction.BUY)
            && this.main.getCurrencySelectionService().open(player, playerData, shopItem, ShopManager.ShopAction.BUY, this.getConfiguredTransactionAmount(shopItem), playerData.getOpenMenu())) {
         return;
      } else if (this.shouldRequirePurchaseConfirmation(playerData, shopItem)) {
         if (this.main.getShopManager().openPurchaseConfirmation(player, playerData, shopItem, this.getConfiguredTransactionAmount(shopItem), ShopManager.ShopAction.BUY, playerData.getOpenMenu())) {
            return;
         }
      }

      if (Settings.enableBuyGUI && shopItem.isEnableBuyGUI()) {
         MenuSession sourceSession = playerData.getOpenMenu();
         if (Settings.openBulkGuiImmediately && Settings.enableBulkBuyGUI) {
            if (PermissionManager.hasPermission(player, "zaminshop.player.buy-more")) {
               BulkAmountSelectorMenu bulkBuyMenu = new BulkAmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION_BULK_BUY, shop, ShopManager.ShopAction.BUY, shopItem, itemStack, this.main.getShopManager().getBulkBuySettings(shop), this.main.getShopManager().getBulkBuyMenuId(shop));
               bulkBuyMenu.setPreviousRuntimeSession(sourceSession);
               InventoryUtils.openInventory(player, playerData, bulkBuyMenu.getInventory(), bulkBuyMenu);
            } else {
               this.notice(player, NotificationKey.NO_PERMISSION, Lang.MSG_NOACCESS.toMsg());
            }
         } else {
            AmountSelectorMenu amountMenu = new AmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION, shop, ShopManager.ShopAction.BUY, shopItem, itemStack, this.main.getShopManager().getAmountSelectorSettings(shop));
            amountMenu.setPreviousRuntimeSession(sourceSession);
            InventoryUtils.openInventory(player, playerData, amountMenu.getInventory(), amountMenu);
         }

      } else {
         this.main.getShopManager().handleCommandBuy(player, shopItem, this.getConfiguredTransactionAmount(shopItem), true);
      }
   }

   private int getConfiguredTransactionAmount(ShopItem shopItem) {
      return Math.min(Math.max(1, shopItem.getOriginalStackSize()), shopItem.getMaxStackSize());
   }

   private ShopMenuSession asShopSession(MenuSession session) {
      return session instanceof ShopMenuSession ? (ShopMenuSession)session : null;
   }

   private void notice(Player player, NotificationKey key, String message) {
      this.main.getNotificationService().send(player, key, message);
   }

   private boolean shouldRequirePurchaseConfirmation(PlayerData playerData, ShopItem shopItem) {
      return playerData != null
            && playerData.getPreferences() != null
            && playerData.getPreferences().isConfirmPurchases()
            && shopItem != null
            && (shopItem.getType() == ShopItemType.ITEM || shopItem.getType() == ShopItemType.COMMAND);
   }

}

