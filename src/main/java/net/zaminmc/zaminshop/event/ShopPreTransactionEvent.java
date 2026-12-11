package net.zaminmc.zaminshop.event;

import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class ShopPreTransactionEvent extends Event implements Cancellable {
   private static final HandlerList HANDLERS = new HandlerList();

   private final ShopManager.ShopAction shopAction;
   private final ShopItem shopItem;
   private final Player player;

   private boolean cancelled;
   private int amount;
   private double price;

   public ShopPreTransactionEvent(ShopManager.ShopAction shopAction, ShopItem shopItem, Player player, int amount, double price) {
      this.shopAction = shopAction;
      this.shopItem = shopItem;
      this.player = player;
      this.amount = amount;
      this.price = price;
   }

   public static HandlerList getHandlerList() {
      return HANDLERS;
   }

   public HandlerList getHandlers() {
      return HANDLERS;
   }

   public boolean isCancelled() {
      return this.cancelled;
   }

   public void setCancelled(boolean cancelled) {
      this.cancelled = cancelled;
   }

   public ShopItem getShopItem() {
      return this.shopItem;
   }

   public ShopManager.ShopAction getShopAction() {
      return this.shopAction;
   }

   public ShopManager.ShopAction getAction() {
      return this.shopAction;
   }

   public Player getPlayer() {
      return this.player;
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
}


