package net.zaminmc.zaminshop.gui.sell;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.canonical.CanonicalSoundSpec;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult.ShopTransactionResultType;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.gui.menu.ZMenuActionParser;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import net.zaminmc.zaminshop.gui.menu.model.ZAction;
import net.zaminmc.zaminshop.gui.menu.model.ZActionType;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilityDetector;
import net.zaminmc.zaminshop.platform.sound.ResolvedSound;
import net.zaminmc.zaminshop.platform.sound.SoundResolver;
import net.zaminmc.zaminshop.security.permission.PermissionManager;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.InventoryUtils;
import net.zaminmc.zaminshop.util.InventoryViewAccess;
import net.zaminmc.zaminshop.util.ItemUtils;
import net.zaminmc.zaminshop.util.NmsUtils;
import net.zaminmc.zaminshop.util.NmsVersion;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public class SellGuiManager {
   private final ZaminShopPlugin main;
   private final Map<UUID, SellGuiSession> sessions = new ConcurrentHashMap<>();

   public SellGuiManager(ZaminShopPlugin main) {
      this.main = main;
   }

   public void open(Player player) {
      this.open(player, (MenuSession)null);
   }

   public void open(Player player, MenuSession sourceSession) {
      this.open(player, sourceSession == null ? null : sourceSession.getShopPackId(), sourceSession == null ? null : sourceSession.getMenuId());
   }

   public void open(Player player, String sourceShopPackId, String sourceMenuId) {
      SellGuiConfig config = this.getRuntimeConfig();
      if (config == null) {
         this.main.warning("Warning: sell GUI is unavailable because the active menu runtime does not contain 'sell'.");
         this.main.getNotificationService().send(player, NotificationKey.SELL_GUI_DISABLED, Lang.MSG_SELLGUI_DISABLED.toMsg());
         return;
      }
      if (!config.isEnabled()) {
         this.main.getNotificationService().send(player, NotificationKey.SELL_GUI_DISABLED, this.formatMessage(player, config, "disabled", Lang.MSG_SELLGUI_DISABLED.toMsg(), null));
         return;
      }

      String permission = config.getPermission();
      if (permission != null && !permission.trim().isEmpty() && !PermissionManager.hasPermission(player, permission)) {
         this.main.getNotificationService().send(player, NotificationKey.NO_PERMISSION, Lang.MSG_NOACCESS.toMsg());
         return;
      }

      UUID sessionId = UUID.randomUUID();
      SellGuiHolder holder = new SellGuiHolder(player.getUniqueId(), sessionId);
      String title = ChatUtils.fixColors(PlaceholderUtils.apply(player, config.getTitle()));
      if (!NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9) && title.length() > 32) {
         title = title.substring(0, 32);
      }

      Inventory inventory = Bukkit.createInventory(holder, config.getSize(), title);
      holder.setInventory(inventory);
      this.renderStaticItems(player, inventory, config);
      SellGuiSession session = new SellGuiSession(player.getUniqueId(), sessionId, inventory, config.getSellSlots(), sourceShopPackId, sourceMenuId);
      this.sessions.put(player.getUniqueId(), session);
      this.refreshSummaryItems(player, session, config);
      if (this.main.getGuiOwnedItemService() != null) {
         this.main.getGuiOwnedItemService().markInventory(inventory);
      }

      this.playSound(player, config, "open");
      player.openInventory(inventory);
   }

   public boolean isSellGui(Inventory inventory) {
      return inventory != null && inventory.getHolder() instanceof SellGuiHolder;
   }

   public void handleClick(InventoryClickEvent event) {
      event.setCancelled(true);
      if (!(event.getWhoClicked() instanceof Player)) {
         return;
      }

      Player player = (Player)event.getWhoClicked();
      Inventory topInventory = InventoryViewAccess.getTopInventory(event);
      SellGuiSession session = this.getSession(player, topInventory);
      if (session == null) {
         return;
      }

      SellGuiConfig config = this.getRuntimeConfig();
      if (config == null) {
         player.closeInventory();
         return;
      }
      String permission = config.getPermission();
      if (permission != null && !permission.trim().isEmpty()
         && !PermissionManager.hasPermission(player, permission)) {
         this.main.warningStatus("GUI security", player.getName() + " | sell GUI permission changed");
         player.closeInventory();
         return;
      }
      if (this.isBlockedClick(event, topInventory == null ? 0 : topInventory.getSize(), config)) {
         return;
      }

      int topSize = topInventory == null ? 0 : topInventory.getSize();
      int rawSlot = event.getRawSlot();
      if (rawSlot < topSize) {
         this.handleTopClick(event, player, session, config, rawSlot);
      } else {
         this.handlePlayerInventoryClick(event, player, session, config);
      }

      ZaminShopPlugin.scheduler().runAtEntityLater(player, ignored -> this.refreshSummaryItems(player, session, config), 1L);
   }

   public void handleDrag(InventoryDragEvent event) {
      if (!(event.getWhoClicked() instanceof Player)) {
         event.setCancelled(true);
         return;
      }

      Player player = (Player)event.getWhoClicked();
      Inventory topInventory = InventoryViewAccess.getTopInventory(event);
      SellGuiSession session = this.getSession(player, topInventory);
      if (session == null) {
         event.setCancelled(true);
         return;
      }

      SellGuiConfig config = this.getRuntimeConfig();
      if (config == null) {
         event.setCancelled(true);
         return;
      }
      int topSize = topInventory == null ? 0 : topInventory.getSize();
      Set<Integer> targetSlots = new LinkedHashSet<Integer>();
      for (int rawSlot : event.getRawSlots()) {
         if (rawSlot >= topSize) {
            continue;
         }
         if (!config.isAllowDragIntoSellSlots() || !session.isSellSlot(rawSlot) || config.getCustomItem(rawSlot) != null) {
            event.setCancelled(true);
            this.rejectInvalidItem(player, config);
            return;
         }
         targetSlots.add(rawSlot);
      }

      if (targetSlots.isEmpty()) {
         return;
      }

      ItemStack oldCursor = event.getOldCursor();
      if (!this.isSellable(player, oldCursor)) {
         event.setCancelled(true);
         this.rejectInvalidItem(player, config);
         return;
      }

      event.setCancelled(true);
      for (Map.Entry<Integer, ItemStack> entry : event.getNewItems().entrySet()) {
         int rawSlot = entry.getKey();
         if (rawSlot < 0 || rawSlot >= topSize || !session.isSellSlot(rawSlot) || config.getCustomItem(rawSlot) != null) {
            continue;
         }
         session.getInventory().setItem(rawSlot, entry.getValue() == null ? null : entry.getValue().clone());
      }

      player.setItemOnCursor(event.getCursor());
      player.updateInventory();
      ZaminShopPlugin.scheduler().runAtEntityLater(player, ignored -> this.refreshSummaryItems(player, session, config), 1L);
   }

   public void handleClose(InventoryCloseEvent event) {
      if (!(event.getPlayer() instanceof Player)) {
         return;
      }

      Player player = (Player)event.getPlayer();
      SellGuiSession session = this.getSession(player, event.getInventory());
      if (session == null || !session.beginProcessing()) {
         return;
      }

      this.sessions.remove(player.getUniqueId());
      SellGuiConfig config = this.getRuntimeConfig();
      if (config == null) {
         this.returnAllSellSlotItems(player, session);
         return;
      }
      if (config.isSellOnClose()) {
         this.processClose(player, session, config);
      } else {
         this.returnAllSellSlotItems(player, session);
      }
   }

   public void handleQuit(Player player) {
      SellGuiSession session = this.sessions.remove(player.getUniqueId());
      if (session != null && session.beginProcessing()) {
         SellGuiConfig config = this.getRuntimeConfig();
         if (config == null) {
            this.returnAllSellSlotItems(player, session);
         } else {
            this.processClose(player, session, config);
         }
      }

      if (this.main.getGuiOwnedItemService() != null) {
         this.main.getGuiOwnedItemService().sanitizePlayerInventory(player);
      }
   }

   public void clearSessions() {
      for (SellGuiSession session : this.sessions.values()) {
         Player player = Bukkit.getPlayer(session.getPlayerId());
         if (player != null && player.isOnline() && session.beginProcessing()) {
            this.returnAllSellSlotItems(player, session);
         }
      }
      this.sessions.clear();
   }

   private SellGuiConfig getRuntimeConfig() {
      return this.main.getSellGuiRuntimeConfig();
   }

   private void handleTopClick(InventoryClickEvent event, Player player, SellGuiSession session, SellGuiConfig config, int rawSlot) {
      SellGuiConfig.CustomItem customItem = config.getCustomItem(rawSlot);
      if (customItem != null) {
         this.executeCustomActions(player, session, config, customItem, event.getClick());
         return;
      }

      if (!session.isSellSlot(rawSlot)) {
         return;
      }

      if (this.tryPlaceCursorItem(event, player, session, config, rawSlot)) {
         player.updateInventory();
         return;
      }

      ItemStack current = event.getCurrentItem();
      if (this.main.getGuiOwnedItemService() != null && this.main.getGuiOwnedItemService().shouldRemoveAsLeakedGuiItem(current)) {
         event.setCurrentItem(null);
         player.updateInventory();
         return;
      }

      if (current == null || current.getType() == Material.AIR) {
         return;
      }

      this.returnSellSlotItem(player, session, rawSlot, current);
   }

   private void handlePlayerInventoryClick(InventoryClickEvent event, Player player, SellGuiSession session, SellGuiConfig config) {
      if (this.hasCursorItem(event)) {
         if (this.main.getGuiOwnedItemService() != null && this.main.getGuiOwnedItemService().sanitizeCursor(player)) {
            player.updateInventory();
         }

         return;
      }

      ItemStack current = event.getCurrentItem();
      if (this.main.getGuiOwnedItemService() != null && this.main.getGuiOwnedItemService().shouldRemoveAsLeakedGuiItem(current)) {
         event.setCurrentItem(null);
         player.updateInventory();
         return;
      }

      if (current == null || current.getType() == Material.AIR) {
         return;
      }

      if (!this.isSellable(player, current)) {
         this.rejectInvalidItem(player, config);
         return;
      }

      if (!config.isAllowShiftClick() && event.isShiftClick()) {
         return;
      }

      ItemStack moving = current.clone();
      int leftover = this.addToSellSlots(session.getInventory(), session, moving);
      if (leftover == current.getAmount()) {
         return;
      }

      if (leftover <= 0) {
         event.setCurrentItem(null);
      } else {
         ItemStack remaining = current.clone();
         remaining.setAmount(leftover);
         event.setCurrentItem(remaining);
      }

      player.updateInventory();
   }

   private boolean tryPlaceCursorItem(InventoryClickEvent event, Player player, SellGuiSession session, SellGuiConfig config, int rawSlot) {
      ItemStack cursor = event.getCursor();
      if (cursor == null || cursor.getType() == Material.AIR) {
         return false;
      }

      if (!this.isSellable(player, cursor)) {
         this.rejectInvalidItem(player, config);
         return true;
      }

      ItemStack existing = session.getInventory().getItem(rawSlot);
      if (existing != null && existing.getType() != Material.AIR && !existing.isSimilar(cursor)) {
         this.rejectInvalidItem(player, config);
         return true;
      }

      int maxStack = Math.min(cursor.getMaxStackSize(), 64);
      int currentAmount = existing == null || existing.getType() == Material.AIR ? 0 : existing.getAmount();
      int movable = Math.min(cursor.getAmount(), Math.max(0, maxStack - currentAmount));
      if (movable <= 0) {
         return true;
      }

      ItemStack placed = existing == null || existing.getType() == Material.AIR ? cursor.clone() : existing.clone();
      placed.setAmount(currentAmount + movable);
      session.getInventory().setItem(rawSlot, placed);

      int remaining = cursor.getAmount() - movable;
      if (remaining <= 0) {
         event.setCursor(null);
      } else {
         ItemStack cursorRemainder = cursor.clone();
         cursorRemainder.setAmount(remaining);
         event.setCursor(cursorRemainder);
      }
      return true;
   }

   private boolean hasCursorItem(InventoryClickEvent event) {
      ItemStack cursor = event.getCursor();
      return cursor != null && cursor.getType() != Material.AIR;
   }

   private void returnSellSlotItem(Player player, SellGuiSession session, int rawSlot, ItemStack current) {
      ItemStack moving = current.clone();
      Map<Integer, ItemStack> leftovers = player.getInventory().addItem(moving);
      if (leftovers.isEmpty()) {
         session.getInventory().clear(rawSlot);
      } else {
         ItemStack remaining = leftovers.values().iterator().next();
         session.getInventory().setItem(rawSlot, remaining);
      }

      player.updateInventory();
   }

   private boolean isBlockedClick(InventoryClickEvent event, int topSize, SellGuiConfig config) {
      ClickType click = event.getClick();
      if (click == ClickType.DOUBLE_CLICK
            || click == ClickType.NUMBER_KEY
            || click == ClickType.CREATIVE
            || click == ClickType.MIDDLE
            || click == ClickType.DROP
            || click == ClickType.CONTROL_DROP
            || click == ClickType.UNKNOWN
            || "SWAP_OFFHAND".equalsIgnoreCase(click.name())) {
         return true;
      }

      InventoryAction action = event.getAction();
      if (action == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
         return !(config.isAllowShiftClick() && event.getRawSlot() >= topSize && event.isShiftClick());
      }
      return action == InventoryAction.COLLECT_TO_CURSOR || action == InventoryAction.HOTBAR_SWAP || action == InventoryAction.HOTBAR_MOVE_AND_READD || action == InventoryAction.UNKNOWN;
   }

   private int addToSellSlots(Inventory inventory, SellGuiSession session, ItemStack item) {
      int remaining = item.getAmount();
      for(int slot : session.getSellSlots()) {
         if (remaining <= 0) {
            break;
         }

         ItemStack existing = inventory.getItem(slot);
         int maxStack = Math.min(item.getMaxStackSize(), 64);
         if (existing == null || existing.getType() == Material.AIR) {
            int moved = Math.min(remaining, maxStack);
            ItemStack placed = item.clone();
            placed.setAmount(moved);
            inventory.setItem(slot, placed);
            remaining -= moved;
         } else if (existing.isSimilar(item) && existing.getAmount() < maxStack) {
            int moved = Math.min(remaining, maxStack - existing.getAmount());
            existing.setAmount(existing.getAmount() + moved);
            remaining -= moved;
         }
      }

      return remaining;
   }

   private void processClose(Player player, SellGuiSession session, SellGuiConfig config) {
      int soldAmount = 0;
      int failedAmount = 0;
      double soldMoney = 0.0D;
      Map<String, SoldLineSummary> soldLines = new LinkedHashMap<>();

      for(int slot : session.getSellSlots()) {
         ItemStack item = session.getInventory().getItem(slot);
         if (item == null || item.getType() == Material.AIR) {
            continue;
         }

         session.getInventory().clear(slot);
         SellAttemptResult result = this.sellStack(player, item.clone(), config);
         soldAmount += result.soldAmount;
         soldMoney += result.soldMoney;
         failedAmount += result.failedAmount;
         if (result.soldAmount > 0 && result.itemName != null && !result.itemName.trim().isEmpty()) {
            // Keep the close summary readable by grouping identical sold items together.
            SoldLineSummary summary = soldLines.computeIfAbsent(result.itemName, ignored -> new SoldLineSummary(result.itemName));
            summary.add(result.soldAmount, result.soldMoney);
         }
      }

      Map<String, String> placeholders = new HashMap<>();
      placeholders.put("%amount%", String.valueOf(soldAmount));
      placeholders.put("%items%", String.valueOf(soldAmount));
      placeholders.put("%money%", ChatUtils.formatCurrencyString(soldMoney));
      placeholders.put("%failed%", String.valueOf(failedAmount));
      placeholders.put("%player%", player.getName());
      placeholders.put("%shop%", "global");

      if (soldAmount > 0) {
         player.sendMessage(this.formatMessage(player, config, "sold", Lang.MSG_SELLGUI_SOLD.toMsg(), placeholders));
         this.sendSoldLineSummary(player, config, soldLines);
         this.playSound(player, config, "sold");
      }

      if (failedAmount > 0) {
         this.sendMessageLines(player, config, "inventoryFullReturned", this.main.getLanguageManager().getStringList("MSG.SELLGUI.RETURNED"), placeholders);
      }
   }

   private SellAttemptResult sellStack(Player player, ItemStack stack, SellGuiConfig config) {
      ShopItem shopItem = this.main.getShopManager().findShopItemByItemStack(player, stack, true);
      if (shopItem == null || shopItem.getSellPrice(player) <= 0.0D) {
         this.returnItem(player, stack);
         return new SellAttemptResult(0, 0.0D, stack.getAmount(), null);
      }

      String soldItemName = this.resolveItemName(player, shopItem, stack);

      int amount = stack.getAmount();
      ShopTransactionResult transactionResult = this.main.getTransactionService().handleItemSellFromContainer(player, shopItem, stack.clone(), amount, false, false, false);
      if (transactionResult.getResult() == ShopTransactionResultType.SUCCESS) {
         int leftover = Math.max(0, amount - transactionResult.getAmount());
         if (leftover > 0) {
            ItemStack returned = stack.clone();
            returned.setAmount(leftover);
            this.returnItem(player, returned);
         }

         return new SellAttemptResult(transactionResult.getAmount(), transactionResult.getPrice(), leftover, soldItemName);
      }

      this.returnItem(player, stack);
      return new SellAttemptResult(0, 0.0D, stack.getAmount(), null);
   }

   private void returnAllSellSlotItems(Player player, SellGuiSession session) {
      for(int slot : session.getSellSlots()) {
         ItemStack item = session.getInventory().getItem(slot);
         if (item != null && item.getType() != Material.AIR) {
            session.getInventory().clear(slot);
            this.returnItem(player, item.clone());
         }
      }
   }

   private void returnItem(Player player, ItemStack item) {
      if (item == null || item.getType() == Material.AIR) {
         return;
      }

      Map<Integer, ItemStack> leftovers = player.getInventory().addItem(item.clone());
      for(ItemStack leftover : leftovers.values()) {
         player.getWorld().dropItemNaturally(player.getLocation(), leftover);
      }

      player.updateInventory();
   }

   private boolean isSellable(Player player, ItemStack item) {
      if (item == null || item.getType() == Material.AIR || !this.main.getShopManager().areShopsLoaded()) {
         return false;
      }

      ShopItem shopItem = this.main.getShopManager().findShopItemByItemStack(player, item, true);
      return shopItem != null && shopItem.getSellPrice(player) > 0.0D;
   }

   private SellGuiSession getSession(Player player, Inventory inventory) {
      if (player == null || inventory == null) {
         return null;
      }

      InventoryHolder holder = inventory.getHolder();
      if (!(holder instanceof SellGuiHolder)) {
         return null;
      }

      SellGuiHolder sellGuiHolder = (SellGuiHolder)holder;
      SellGuiSession session = this.sessions.get(player.getUniqueId());
      if (session == null
         || !player.getUniqueId().equals(sellGuiHolder.getPlayerId())
         || !player.getUniqueId().equals(session.getPlayerId())
         || !sellGuiHolder.getSessionId().equals(session.getSessionId())) {
         return null;
      }

      return session;
   }

   private void renderStaticItems(Player player, Inventory inventory, SellGuiConfig config) {
      for(SellGuiConfig.CustomItem item : config.getCustomItems().values()) {
         if (!"SELL_SUMMARY".equals(item.getType())) {
            ItemStack rendered = this.renderConfiguredItem(player, item, java.util.Collections.<String, String>emptyMap());
            if (rendered == null) {
               continue;
            }
            if (this.main.getGuiOwnedItemService() != null) {
               rendered = this.main.getGuiOwnedItemService().mark(rendered);
            }

            inventory.setItem(item.getSlot(), rendered);
         }
      }
   }

   private void refreshSummaryItems(Player player, SellGuiSession session, SellGuiConfig config) {
      SellSummary summary = this.calculateSummary(player, session);
      Map<String, String> placeholders = new HashMap<>();
      placeholders.put("%money%", ChatUtils.formatCurrencyString(summary.money));
      placeholders.put("%amount%", String.valueOf(summary.amount));
      placeholders.put("%items%", String.valueOf(summary.amount));
      placeholders.put("%failed%", String.valueOf(summary.failed));
      placeholders.put("%player%", player.getName());
      placeholders.put("%shop%", "global");

      for(SellGuiConfig.CustomItem item : config.getCustomItems().values()) {
         if ("SELL_SUMMARY".equals(item.getType())) {
            ItemStack rendered = this.renderConfiguredItem(player, item, placeholders);
            if (rendered == null) {
               continue;
            }
            if (this.main.getGuiOwnedItemService() != null) {
               rendered = this.main.getGuiOwnedItemService().mark(rendered);
            }

            session.getInventory().setItem(item.getSlot(), rendered);
         }
      }
   }

   private ItemStack renderConfiguredItem(Player player, SellGuiConfig.CustomItem item, Map<String, String> placeholders) {
      if (item == null) {
         return null;
      }

      if (item.getDefinition() != null && item.getDefinition().getSourceSection() != null && item.getDefinition().getItemSpec() != null) {
         ItemStack rendered = net.zaminmc.zaminshop.gui.menu.ConfiguredItemRenderer.render(
            player,
            item.getDefinition().getSourceSection(),
            item.getDefinition().getItemSpec(),
            placeholders == null ? java.util.Collections.<String, String>emptyMap() : placeholders
         );
         if (rendered != null) {
            return ItemUtils.applyViewerPlaceholders(player, rendered, placeholders == null ? java.util.Collections.<String, String>emptyMap() : placeholders);
         }
      }

      return item.getItem() == null ? null : ItemUtils.applyViewerPlaceholders(player, item.getItem().clone(), placeholders == null ? java.util.Collections.<String, String>emptyMap() : placeholders);
   }

   private SellSummary calculateSummary(Player player, SellGuiSession session) {
      int amount = 0;
      int failed = 0;
      double money = 0.0D;
      for(int slot : session.getSellSlots()) {
         ItemStack item = session.getInventory().getItem(slot);
         if (item == null || item.getType() == Material.AIR) {
            continue;
         }

         ShopItem shopItem = this.main.getShopManager().findShopItemByItemStack(player, item, true);
         if (shopItem == null || shopItem.getSellPrice(player) <= 0.0D) {
            failed += item.getAmount();
         } else {
            amount += item.getAmount();
            money += shopItem.getSellPriceForAmount(player, item.getAmount());
         }
      }

      return new SellSummary(amount, money, failed);
   }

   private void rejectInvalidItem(Player player, SellGuiConfig config) {
      this.main.getNotificationService().send(player, NotificationKey.SELL_GUI_INVALID_ITEM, this.formatMessage(player, config, "invalidItem", Lang.MSG_SELLGUI_INVALID_ITEM.toMsg(), null));
      this.playSound(player, config, "invalidItem");
   }

   private void executeCustomActions(Player player, SellGuiSession session, SellGuiConfig config, SellGuiConfig.CustomItem customItem, ClickType clickType) {
      String click = clickType == null ? "left" : clickType.name().toLowerCase(Locale.ROOT);
      for(String action : customItem.getClickActions(click)) {
         ZAction parsed = ZMenuActionParser.parse(action);
         if (parsed.getType() == ZActionType.UNKNOWN) {
            continue;
         }

         switch (parsed.getType()) {
            case CLOSE:
               ZaminShopPlugin.scheduler().runAtEntity(player, ignored -> player.closeInventory());
               break;
            case OPEN:
               this.openTarget(player, session, parsed.getArgument());
               break;
            case MESSAGE:
               player.sendMessage(ChatUtils.fixColors(PlaceholderUtils.apply(player, parsed.getArgument())));
               break;
            case BROADCAST:
               Bukkit.broadcastMessage(ChatUtils.fixColors(PlaceholderUtils.apply(player, parsed.getArgument())));
               break;
            case CONSOLE:
               ZaminShopPlugin.scheduler().runNextTick(ignored -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), stripLeadingSlash(PlaceholderUtils.apply(player, parsed.getArgument()))));
               break;
            case PLAYER:
               ZaminShopPlugin.scheduler().runAtEntity(player, ignored -> Bukkit.dispatchCommand(player, stripLeadingSlash(PlaceholderUtils.apply(player, parsed.getArgument()))));
               break;
            case CHAT:
               ZaminShopPlugin.scheduler().runAtEntity(player, ignored -> player.chat(PlaceholderUtils.apply(player, parsed.getArgument())));
               break;
            case SOUND:
            case RAWSOUND:
               this.playConfiguredSound(player, parsed.getArgument());
               break;
            default:
               break;
         }
      }
   }

   private void openTarget(Player player, SellGuiSession session, String target) {
      if (target == null || target.trim().isEmpty()) {
         return;
      }

      ZaminShopPlugin.scheduler().runAtEntity(player, ignored -> {
         String normalized = target.trim();
         if ("favorites".equalsIgnoreCase(normalized) || "favorite".equalsIgnoreCase(normalized) || "fav".equalsIgnoreCase(normalized)) {
            this.main.getShopManager().openFavorites(player);
         } else if ("recent".equalsIgnoreCase(normalized) || "history".equalsIgnoreCase(normalized) || "transactions".equalsIgnoreCase(normalized)) {
            this.main.getShopManager().openRecentTransactions(player);
         } else if ("main".equalsIgnoreCase(normalized) || "shop".equalsIgnoreCase(normalized) || "shop-directory".equalsIgnoreCase(normalized) || "categories".equalsIgnoreCase(normalized)) {
            if (session != null && session.getSourceShopPackId() != null && !session.getSourceShopPackId().trim().isEmpty()) {
               this.main.getShopManager().openShopPackMain(player, session.getSourceShopPackId(), false, session.getSourceMenuId());
            } else {
               this.main.getShopManager().openShopDirectory(player);
            }
         } else if ("sell".equalsIgnoreCase(normalized)) {
            this.open(player, session == null ? null : session.getSourceShopPackId(), session == null ? null : session.getSourceMenuId());
         } else if (this.main.getMenuRegistry() != null && this.main.getMenuRegistry().get(normalized.toLowerCase(Locale.ROOT)) != null) {
            this.main.getShopManager().openConfiguredMenu(player, normalized.toLowerCase(Locale.ROOT), session == null ? "sell" : session.getSourceMenuId());
         } else if (this.main.getShopManager().resolveShop(normalized, session == null ? this.main.getShopManager().getDefaultShopPackId() : session.getSourceShopPackId()) != null) {
            this.main.getShopManager().openShopMenu(player, normalized, session == null ? this.main.getShopManager().getDefaultShopPackId() : session.getSourceShopPackId(), true);
         }
      });
   }

   private void playConfiguredSound(Player player, String argument) {
      if (argument == null || argument.trim().isEmpty()) {
         return;
      }

      String[] parts = argument.trim().split("\\s+");
      float volume = 1.0F;
      float pitch = 1.0F;
      if (parts.length >= 2) {
         try {
            volume = Float.parseFloat(parts[1]);
         } catch (NumberFormatException ignored) {
         }
      }
      if (parts.length >= 3) {
         try {
            pitch = Float.parseFloat(parts[2]);
         } catch (NumberFormatException ignored) {
         }
      }

      this.playSound(player, parts[0], volume, pitch);
   }

   private static String stripLeadingSlash(String command) {
      return command != null && command.startsWith("/") ? command.substring(1) : command;
   }

   private String formatMessage(Player player, SellGuiConfig config, String key, String fallback, Map<String, String> placeholders) {
      return ChatUtils.fixColors(PlaceholderUtils.apply(player, config.getMessage(key, fallback), placeholders));
   }

   private void sendMessageLines(Player player, SellGuiConfig config, String key, List<String> fallback, Map<String, String> placeholders) {
      for(String line : config.getMessageLines(key, fallback)) {
         String rendered = ChatUtils.fixColors(PlaceholderUtils.apply(player, line, placeholders));
         if (rendered != null && !rendered.trim().isEmpty()) {
            player.sendMessage(rendered);
         }
      }
   }

   private void sendSoldLineSummary(Player player, SellGuiConfig config, Map<String, SoldLineSummary> soldLines) {
      if (soldLines.isEmpty()) {
         return;
      }

      List<String> template = this.main.getLanguageManager().getStringList("MSG.SELLGUI.SOLD.LINES");
      for(SoldLineSummary summary : soldLines.values()) {
         Map<String, String> placeholders = new HashMap<>();
         placeholders.put("%amount%", String.valueOf(summary.amount));
         placeholders.put("%item%", summary.itemName);
         placeholders.put("%money%", ChatUtils.formatCurrencyString(summary.money));
         this.sendMessageLines(player, config, "soldLines", template, placeholders);
      }
   }

   private String resolveItemName(Player player, ShopItem shopItem, ItemStack stack) {
      ItemStack reference = shopItem == null ? stack : (shopItem.getPlaceholder() == null ? shopItem.getItem() : shopItem.getPlaceholder());
      return ItemUtils.formatItemName(reference == null ? stack : reference, player);
   }

   private void playSound(Player player, SellGuiConfig config, String key) {
      SellGuiConfig.GuiSound sound = config.getSound(key);
      if (sound != null && sound.isEnabled()) {
         this.playSound(player, sound.getSound(), sound.getVolume(), sound.getPitch());
      }
   }

   private void playSound(Player player, String soundName, float volume, float pitch) {
      if (soundName == null || soundName.trim().isEmpty()) {
         return;
      }

      ResolvedSound resolvedSound = (new SoundResolver((new ServerCapabilityDetector()).detect())).resolve(new CanonicalSoundSpec(soundName));
      if (resolvedSound == null) {
         return;
      }

      if (resolvedSound.isModern()) {
         player.playSound(player.getLocation(), resolvedSound.getModernSoundKey(), volume, pitch);
      } else {
         player.playSound(player.getLocation(), resolvedSound.getLegacySound(), volume, pitch);
      }
   }

   private static final class SellAttemptResult {
      private final int soldAmount;
      private final double soldMoney;
      private final int failedAmount;
      private final String itemName;

      private SellAttemptResult(int soldAmount, double soldMoney, int failedAmount, String itemName) {
         this.soldAmount = soldAmount;
         this.soldMoney = soldMoney;
         this.failedAmount = failedAmount;
         this.itemName = itemName;
      }
   }

   private static final class SellSummary {
      private final int amount;
      private final double money;
      private final int failed;

      private SellSummary(int amount, double money, int failed) {
         this.amount = amount;
         this.money = money;
         this.failed = failed;
      }
   }

   private static final class SoldLineSummary {
      private final String itemName;
      private int amount;
      private double money;

      private SoldLineSummary(String itemName) {
         this.itemName = itemName;
      }

      private void add(int soldAmount, double soldMoney) {
         this.amount += soldAmount;
         this.money += soldMoney;
      }
   }
}
