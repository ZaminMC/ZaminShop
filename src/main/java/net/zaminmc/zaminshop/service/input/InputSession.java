package net.zaminmc.zaminshop.service.input;

import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.gui.menu.AmountSelectorMenu;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import net.zaminmc.zaminshop.service.player.PlayerData;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

final class InputSession {
   private final Player player;
   private final PlayerData playerData;
   private final MenuSession sourceSession;
   private final InputPurpose purpose;
   private final InputMode requestedMode;
   private final Shop scopeShop;
   private final String shopPackId;
   private final ShopItem shopItem;
   private final int currentAmount;
   private final long sourceConfigSnapshotVersion;
   private final long sourceMenuRuntimeGeneration;
   private final String sourceSessionId;
   private CompletableFuture<Void> timeoutTask;
   private InputMode resolvedMode;
   private Inventory backendInventory;
   private String latestText;
   private Location signLocation;
   private boolean paperVirtualSign;
   private boolean completed;

   InputSession(Player player, PlayerData playerData, MenuSession sourceSession, InputPurpose purpose, InputMode requestedMode, Shop scopeShop, String shopPackId, ShopItem shopItem, int currentAmount) {
      this.player = player;
      this.playerData = playerData;
      this.sourceSession = sourceSession;
      this.purpose = purpose;
      this.requestedMode = requestedMode;
      this.scopeShop = scopeShop;
      this.shopPackId = shopPackId;
      this.shopItem = shopItem;
      this.currentAmount = currentAmount;
      this.sourceConfigSnapshotVersion = sourceSession == null ? 0L : sourceSession.getConfigSnapshotVersion();
      this.sourceMenuRuntimeGeneration = sourceSession == null ? 0L : sourceSession.getMenuRuntimeGeneration();
      this.sourceSessionId = sourceSession == null ? "" : sourceSession.getSessionId();
      this.latestText = "";
   }

   Player getPlayer() {
      return this.player;
   }

   PlayerData getPlayerData() {
      return this.playerData;
   }

   MenuSession getSourceSession() {
      return this.sourceSession;
   }

   InputPurpose getPurpose() {
      return this.purpose;
   }

   InputMode getRequestedMode() {
      return this.requestedMode;
   }

   Shop getScopeShop() {
      return this.scopeShop;
   }

   String getShopPackId() {
      return this.shopPackId;
   }

   ShopItem getShopItem() {
      return this.shopItem;
   }

   int getCurrentAmount() {
      return this.currentAmount;
   }

   long getSourceConfigSnapshotVersion() {
      return this.sourceConfigSnapshotVersion;
   }

   long getSourceMenuRuntimeGeneration() {
      return this.sourceMenuRuntimeGeneration;
   }

   String getSourceSessionId() {
      return this.sourceSessionId;
   }

   CompletableFuture<Void> getTimeoutTask() {
      return this.timeoutTask;
   }

   void setTimeoutTask(CompletableFuture<Void> timeoutTask) {
      this.timeoutTask = timeoutTask;
   }

   void cancelTimeout() {
      if (this.timeoutTask != null) {
         this.timeoutTask.cancel(false);
         this.timeoutTask = null;
      }
   }

   InputMode getResolvedMode() {
      return this.resolvedMode;
   }

   void setResolvedMode(InputMode resolvedMode) {
      this.resolvedMode = resolvedMode;
   }

   Inventory getBackendInventory() {
      return this.backendInventory;
   }

   void setBackendInventory(Inventory backendInventory) {
      this.backendInventory = backendInventory;
   }

   String getLatestText() {
      return this.latestText;
   }

   void setLatestText(String latestText) {
      this.latestText = latestText == null ? "" : latestText;
   }

   Location getSignLocation() {
      return this.signLocation;
   }

   void setSignLocation(Location signLocation) {
      this.signLocation = signLocation;
   }

   boolean isPaperVirtualSign() {
      return this.paperVirtualSign;
   }

   void setPaperVirtualSign(boolean paperVirtualSign) {
      this.paperVirtualSign = paperVirtualSign;
   }

   boolean isCompleted() {
      return this.completed;
   }

   void markCompleted() {
      this.completed = true;
   }

   void resetTransientState() {
      this.backendInventory = null;
      this.latestText = "";
      this.signLocation = null;
      this.paperVirtualSign = false;
      this.cancelTimeout();
   }

   ShopManager.ShopAction action() {
      return this.sourceSession instanceof AmountSelectorMenu ? ((AmountSelectorMenu)this.sourceSession).getActionType() : ShopManager.ShopAction.BUY;
   }
}
