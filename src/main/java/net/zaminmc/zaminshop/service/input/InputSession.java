package net.zaminmc.zaminshop.service.input;

import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.player.PlayerData;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

final class InputSession {
   private final Player player;
   private final PlayerData playerData;
   private final InputPurpose purpose;
   private final InputMode requestedMode;
   private final Shop scopeShop;
   private final ShopItem shopItem;
   private final int currentAmount;
   /** The trade direction of an AMOUNT session (BUY or SELL). */
   private final ShopManager.ShopAction action;
   /** Engine menu id the input was requested from (used to restore the view). */
   private final String sourceMenuId;
   private CompletableFuture<Void> timeoutTask;
   private InputMode resolvedMode;
   private Inventory backendInventory;
   private String latestText;
   private Location signLocation;
   private boolean paperVirtualSign;
   private boolean completed;

   InputSession(Player player, PlayerData playerData, InputPurpose purpose, InputMode requestedMode, Shop scopeShop, ShopItem shopItem, int currentAmount, ShopManager.ShopAction action, String sourceMenuId) {
      this.player = player;
      this.playerData = playerData;
      this.purpose = purpose;
      this.requestedMode = requestedMode;
      this.scopeShop = scopeShop;
      this.shopItem = shopItem;
      this.currentAmount = currentAmount;
      this.action = action == null ? ShopManager.ShopAction.BUY : action;
      this.sourceMenuId = sourceMenuId == null ? "" : sourceMenuId;
      this.latestText = "";
   }

   Player getPlayer() {
      return this.player;
   }

   PlayerData getPlayerData() {
      return this.playerData;
   }

   ShopManager.ShopAction getAction() {
      return this.action;
   }

   String getSourceMenuId() {
      return this.sourceMenuId;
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

   ShopItem getShopItem() {
      return this.shopItem;
   }

   int getCurrentAmount() {
      return this.currentAmount;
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

}
