package com.zamin.zaminshop.gui.sell;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.canonical.CanonicalSoundSpec;
import com.zamin.zaminshop.feature.shop.ShopTransactionResult;
import com.zamin.zaminshop.feature.shop.ShopTransactionResult.ShopTransactionResultType;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.gui.menu.ZMenuActionParser;
import com.zamin.zaminshop.gui.menu.MenuSession;
import com.zamin.zaminshop.gui.menu.model.ZAction;
import com.zamin.zaminshop.gui.menu.model.ZActionType;
import com.zamin.zaminshop.platform.capability.ServerCapabilityDetector;
import com.zamin.zaminshop.platform.sound.ResolvedSound;
import com.zamin.zaminshop.platform.sound.SoundResolver;
import com.zamin.zaminshop.security.permission.PermissionManager;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.InventoryUtils;
import com.zamin.zaminshop.util.InventoryViewAccess;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.NmsUtils;
import com.zamin.zaminshop.util.NmsVersion;
import com.zamin.zaminshop.util.PlaceholderUtils;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
      SellGuiConfig config = SellGuiConfig.load(this.main);
      if (!config.isEnabled()) {
         player.sendMessage(this.formatMessage(player, config, "disabled", "&cThe sell GUI is disabled.", null));
         return;
      }

      String permission = config.getPermission();
      if (permission != null && !permission.trim().isEmpty() && !PermissionManager.hasPermission(player, permission)) {
         player.sendMessage(Lang.MSG_NOACCESS.toMsg());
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

      SellGuiConfig config = SellGuiConfig.load(this.main);
      if (this.isUnsafeClick(event)) {
         return;
      }

      int topSize = topInventory == null ? 0 : topInventory.getSize();
      int rawSlot = event.getRawSlot();
      if (rawSlot < topSize) {
         this.handleTopClick(event, player, session, config, rawSlot);
      } else {
         this.handlePlayerInventoryClick(event, player, session, config);
      }

      this.main.getServer().getScheduler().runTask(this.main, () -> this.refreshSummaryItems(player, session, config));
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

      SellGuiConfig config = SellGuiConfig.load(this.main);
      int topSize = topInventory == null ? 0 : topInventory.getSize();
      for(int rawSlot : event.getRawSlots()) {
         if (rawSlot < topSize) {
            event.setCancelled(true);
            this.rejectInvalidItem(player, config);
            return;
         }
      }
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
      SellGuiConfig config = SellGuiConfig.load(this.main);
      if (config.isSellOnClose()) {
         this.processClose(player, session, config);
      } else {
         this.returnAllSellSlotItems(player, session);
      }
   }

   public void handleQuit(Player player) {
      SellGuiSession session = this.sessions.remove(player.getUniqueId());
      if (session != null && session.beginProcessing()) {
         this.processClose(player, session, SellGuiConfig.load(this.main));
      }

      if (this.main.getGuiOwnedItemService() != null) {
         this.main.getGuiOwnedItemService().sanitizePlayerInventory(player);
      }
   }

   public void clearSessions() {
      this.sessions.clear();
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

      if (this.hasCursorItem(event)) {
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

   private boolean isUnsafeClick(InventoryClickEvent event) {
      ClickType click = event.getClick();
      if (click == ClickType.DOUBLE_CLICK || click == ClickType.NUMBER_KEY || click == ClickType.CREATIVE || click == ClickType.UNKNOWN) {
         return true;
      }

      InventoryAction action = event.getAction();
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
         player.sendMessage(this.formatMessage(player, config, "sold", "&aSold &f%amount%x &aitems for &6%money%&a.", placeholders));
         this.sendSoldLineSummary(player, config, soldLines);
         this.playSound(player, config, "sold");
      }

      if (failedAmount > 0) {
         this.sendMessageLines(player, config, "inventoryFullReturned", java.util.Collections.singletonList("&eSome items were returned because they could not be sold."), placeholders);
      }
   }

   private SellAttemptResult sellStack(Player player, ItemStack stack, SellGuiConfig config) {
      if (!this.isSellable(player, stack)) {
         this.returnItem(player, stack);
         return new SellAttemptResult(0, 0.0D, stack.getAmount(), null);
      }

      ShopItem shopItem = this.main.getShopManager().findShopItemByItemStack(player, stack, true);
      if (shopItem == null || shopItem.getSellPrice(player) <= 0.0D) {
         this.returnItem(player, stack);
         return new SellAttemptResult(0, 0.0D, stack.getAmount(), null);
      }

      String soldItemName = this.resolveItemName(player, shopItem, stack);

      int amount = stack.getAmount();
      ItemStack deposit = stack.clone();
      deposit.setAmount(amount);
      int leftover = InventoryUtils.addItemToInventoryExact(player, deposit, Math.min(deposit.getMaxStackSize(), 64));
      int availableToSell = amount - leftover;
      if (availableToSell <= 0) {
         this.returnItem(player, stack);
         return new SellAttemptResult(0, 0.0D, amount, null);
      }

      ShopTransactionResult transactionResult = this.main.getShopManager().handleItemSell(player, shopItem, availableToSell, false, false);
      if (transactionResult.getResult() == ShopTransactionResultType.SUCCESS) {
         if (leftover > 0) {
            ItemStack returned = stack.clone();
            returned.setAmount(leftover);
            this.returnItem(player, returned);
         }

         return new SellAttemptResult(transactionResult.getAmount(), transactionResult.getPrice(), leftover, soldItemName);
      }

      if (leftover > 0) {
         ItemStack returned = stack.clone();
         returned.setAmount(leftover);
         this.returnItem(player, returned);
      }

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
      if (session == null || !sellGuiHolder.getSessionId().equals(session.getSessionId())) {
         return null;
      }

      return session;
   }

   private void renderStaticItems(Player player, Inventory inventory, SellGuiConfig config) {
      for(SellGuiConfig.CustomItem item : config.getCustomItems().values()) {
         if (!"SELL_SUMMARY".equals(item.getType())) {
            ItemStack rendered = ItemUtils.applyViewerPlaceholders(player, item.getItem().clone());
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
            ItemStack rendered = ItemUtils.applyViewerPlaceholders(player, item.getItem().clone(), placeholders);
            if (this.main.getGuiOwnedItemService() != null) {
               rendered = this.main.getGuiOwnedItemService().mark(rendered);
            }

            session.getInventory().setItem(item.getSlot(), rendered);
         }
      }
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
      player.sendMessage(this.formatMessage(player, config, "invalidItem", "&cYou cannot sell this item here.", null));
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
               this.main.getServer().getScheduler().runTask(this.main, player::closeInventory);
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
               this.main.getServer().getScheduler().runTask(this.main, () -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), stripLeadingSlash(PlaceholderUtils.apply(player, parsed.getArgument()))));
               break;
            case PLAYER:
               this.main.getServer().getScheduler().runTask(this.main, () -> Bukkit.dispatchCommand(player, stripLeadingSlash(PlaceholderUtils.apply(player, parsed.getArgument()))));
               break;
            case CHAT:
               this.main.getServer().getScheduler().runTask(this.main, () -> player.chat(PlaceholderUtils.apply(player, parsed.getArgument())));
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

      this.main.getServer().getScheduler().runTask(this.main, () -> {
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

      List<String> template = java.util.Collections.singletonList("&8• &f%amount%x &7%item% &8→ &a%money%");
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
