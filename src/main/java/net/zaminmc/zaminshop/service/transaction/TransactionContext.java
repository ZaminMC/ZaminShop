package net.zaminmc.zaminshop.service.transaction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;

public class TransactionContext {
   private final String transactionId;
   private final Player player;
   private final ShopManager.ShopAction action;
   private final ShopItem shopItem;
   private final long startedAtNanos;
   private final List<TransactionState> timeline;
   private TransactionState state;
   private int amount;
   private double price;
   private String failureReason;
   private String currencyProviderId;
   private String originalCurrencyProviderId;
   private EconomyProvider economyProvider;
   private EconomyProvider originalEconomyProvider;
   // Rollback data for the emergency path in ShopTransactionService. Handlers set
   // these while the player's inventory or balance is in a mutated state and clear
   // them once delivery completes, so an unexpected exception can be undone.
   private ItemStack[] inventorySnapshot;
   private double moneyPaid;

   public TransactionContext(String transactionId, Player player, ShopManager.ShopAction action, ShopItem shopItem, int amount) {
      this.transactionId = transactionId;
      this.player = player;
      this.action = action;
      this.shopItem = shopItem;
      this.amount = amount;
      this.startedAtNanos = System.nanoTime();
      this.timeline = new ArrayList<>();
      this.state = TransactionState.CREATED;
      this.timeline.add(TransactionState.CREATED);
   }

   public String getTransactionId() {
      return this.transactionId;
   }

   public Player getPlayer() {
      return this.player;
   }

   public ShopManager.ShopAction getAction() {
      return this.action;
   }

   public ShopItem getShopItem() {
      return this.shopItem;
   }

   public TransactionState getState() {
      return this.state;
   }

   public int getAmount() {
      return this.amount;
   }

   public void setAmount(int amount) {
      this.amount = amount;
   }

   public double getPrice() {
      return this.price;
   }

   public void setPrice(double price) {
      this.price = price;
   }

   public String getFailureReason() {
      return this.failureReason;
   }

   public void setFailureReason(String failureReason) {
      this.failureReason = failureReason;
   }

   public String getCurrencyProviderId() {
      return this.currencyProviderId;
   }

   public void setCurrencyProviderId(String currencyProviderId) {
      this.currencyProviderId = currencyProviderId;
      if (this.originalCurrencyProviderId == null || this.originalCurrencyProviderId.isEmpty()) {
         this.originalCurrencyProviderId = currencyProviderId;
      }
   }

   public EconomyProvider getEconomyProvider() {
      return this.economyProvider;
   }

   public void setEconomyProvider(EconomyProvider economyProvider) {
      this.economyProvider = economyProvider;
      if (this.originalEconomyProvider == null) {
         this.originalEconomyProvider = economyProvider;
      }
   }

   public String getOriginalCurrencyProviderId() {
      return this.originalCurrencyProviderId;
   }

   public EconomyProvider getOriginalEconomyProvider() {
      return this.originalEconomyProvider;
   }

   public void advanceTo(TransactionState nextState) {
      if (this.state != nextState) {
         this.state = nextState;
         this.timeline.add(nextState);
      }
   }

   public List<TransactionState> getTimeline() {
      return Collections.unmodifiableList(this.timeline);
   }

   public ItemStack[] getInventorySnapshot() {
      return this.inventorySnapshot;
   }

   public void setInventorySnapshot(ItemStack[] inventorySnapshot) {
      this.inventorySnapshot = inventorySnapshot;
   }

   public double getMoneyPaid() {
      return this.moneyPaid;
   }

   public void markMoneyPaid(double amount) {
      this.moneyPaid = amount;
   }

   public void clearRollbackData() {
      this.inventorySnapshot = null;
      this.moneyPaid = 0.0D;
   }

   public long getDurationMillis() {
      return (System.nanoTime() - this.startedAtNanos) / 1000000L;
   }

   public String describeTimeline() {
      return this.timeline.toString();
   }
}
