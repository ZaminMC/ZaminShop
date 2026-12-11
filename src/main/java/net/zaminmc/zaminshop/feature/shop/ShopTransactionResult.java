package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.transaction.TransactionState;
import org.bukkit.entity.Player;

public class ShopTransactionResult {
   private final ShopManager.ShopAction shopAction;
   private final ShopTransactionResultType result;
   private final ShopItem shopItem;
   private final Player player;
   private final int amount;
   private final double price;
   private final String transactionId;
   private final TransactionState state;
   private final String currencyProviderId;

   public ShopTransactionResult(ShopManager.ShopAction shopAction, ShopTransactionResultType result, ShopItem shopItem, Player player, int amount, double price) {
      this(shopAction, result, shopItem, player, amount, price, null, null, "");
   }

   public ShopTransactionResult(ShopManager.ShopAction shopAction, ShopTransactionResultType result, ShopItem shopItem, Player player, int amount, double price, String transactionId, TransactionState state) {
      this(shopAction, result, shopItem, player, amount, price, transactionId, state, "");
   }

   public ShopTransactionResult(ShopManager.ShopAction shopAction, ShopTransactionResultType result, ShopItem shopItem, Player player, int amount, double price, String transactionId, TransactionState state, String currencyProviderId) {
      this.shopAction = shopAction;
      this.result = result;
      this.shopItem = shopItem;
      this.player = player;
      this.amount = amount;
      this.price = price;
      this.transactionId = transactionId;
      this.state = state;
      this.currencyProviderId = currencyProviderId == null ? "" : currencyProviderId;
   }

   public ShopManager.ShopAction getShopAction() {
      return this.shopAction;
   }

   public ShopTransactionResultType getResult() {
      return this.result;
   }

   public ShopItem getShopItem() {
      return this.shopItem;
   }

   public Player getPlayer() {
      return this.player;
   }

   public int getAmount() {
      return this.amount;
   }

   public double getPrice() {
      return this.price;
   }

   public String getTransactionId() {
      return this.transactionId;
   }

   public TransactionState getState() {
      return this.state;
   }

   public String getCurrencyProviderId() {
      return this.currencyProviderId;
   }

   public enum ShopTransactionResultType {
      SUCCESS,
      FAILURE_CANCELLED,
      FAILURE_LOCKED,
      FAILURE_OVERWATCHER_BLOCKED,
      FAILURE_LIMIT_REACHED,
      FAILURE_PRICE_INVALID,
      FAILURE_NO_MONEY,
      FAILURE_NO_ITEMS,
      FAILURE_FULL_INVENTORY,
      FAILURE_ECONOMY_ERROR,
      FAILURE_ENCHANTMENT_INAPPLICABLE,
      FAILURE_ENCHANTMENT_ALREADY_APPLIED,
      FAILURE_ENCHANTMENT_MAX_AMOUNT,
      FAILURE_ENCHANTMENT_LEVEL_DIFF,
      FAILURE_ENCHANTMENT_TOO_MANY_ITEMS,
      FAILURE_PERMISSION_DISABLED,
      FAILURE_PERMISSION_ALREADY_HAVE
   }
}

