package net.zaminmc.zaminshop.event;

import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult.ShopTransactionResultType;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import java.util.Objects;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class ShopPostTransactionEvent extends Event {
   private static final HandlerList HANDLER_LIST = new HandlerList();

   private final ShopTransactionResult result;

   public ShopPostTransactionEvent(ShopTransactionResult result) {
      this.result = Objects.requireNonNull(result, "result");
   }

   public static HandlerList getHandlerList() {
      return HANDLER_LIST;
   }

   @Override
   public HandlerList getHandlers() {
      return HANDLER_LIST;
   }

   public ShopTransactionResult getResult() {
      return result;
   }

   public ShopTransactionResultType getResultType() {
      return result.getResult();
   }

   public boolean isSuccessful() {
      return getResultType() == ShopTransactionResultType.SUCCESS;
   }

   public Player getPlayer() {
      return result.getPlayer();
   }

   public ShopItem getShopItem() {
      return result.getShopItem();
   }

   public String getTransactionId() {
      return result.getTransactionId();
   }
}


