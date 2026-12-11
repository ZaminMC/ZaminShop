package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.common.support.ZaminInventoryHolder;
import net.zaminmc.zaminshop.webhook.ShopWebhookEvent;
import net.zaminmc.zaminshop.service.blocklink.BlockLinkService;
import net.zaminmc.zaminshop.service.blocklink.BlockPosition;
import net.zaminmc.zaminshop.event.ShopPostTransactionEvent;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.util.ItemUtils;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import com.tcoded.folialib.impl.PlatformScheduler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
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
import org.bukkit.event.entity.PlayerDeathEvent;
public class PlayerListener implements Listener {
   private ZaminShopPlugin main;
   private PlatformScheduler scheduler;
   private PlayerConnectionHandler connectionHandler;
   private InventoryClickHandler inventoryClickHandler;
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
      this.inventoryCloseHandler = new InventoryCloseHandler(plugin, this::sanitizeEscapedGuiItems);
      this.inventoryDragHandler = new InventoryDragHandler(plugin);
      this.inventoryClickHandler = new InventoryClickHandler(plugin, new CurrencySelectionClickHandler(plugin));
      this.guiOwnedItemEventHandler = new GuiOwnedItemEventHandler(plugin);
      this.commandPreprocessHandler = new CommandPreprocessHandler(plugin);
      this.playerQuitHandler = new PlayerQuitHandler(plugin, this.connectionHandler::handleQuit);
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
      org.bukkit.inventory.ItemStack display = item == null ? null : item.getPlaceholder() == null ? item.getItem() : item.getPlaceholder();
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
      values.put("category_id", shop == null || shop.getId() == null ? "unknown" : shop.getId());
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
      return this.prettifyWebhookId(shop.getId());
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

   private void sanitizeEscapedGuiItems(Player player) {
      if (player != null && this.main.getGuiOwnedItemService() != null) {
         this.main.getGuiOwnedItemService().sanitizePlayerInventory(player);
      }
   }
}
