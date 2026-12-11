package net.zaminmc.zaminshop.service.currency;

import java.util.LinkedHashMap;
import java.util.Map;
import net.zaminmc.zaminshop.common.support.ZaminInventoryHolder;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;

/**
 * Holder of the currency selection GUI: carries the pending trade request
 * (item, action, amount) and the provider sitting on each clicked slot.
 */
public final class CurrencySelectionHolder extends ZaminInventoryHolder {
   private final ShopItem shopItem;
   private final ShopManager.ShopAction action;
   private final int amount;
   private final Map<Integer, String> providersBySlot = new LinkedHashMap<Integer, String>();

   public CurrencySelectionHolder(int size, String title, ShopItem shopItem, ShopManager.ShopAction action, int amount) {
      super(size, title);
      this.shopItem = shopItem;
      this.action = action;
      this.amount = Math.max(1, amount);
   }

   public ShopItem getShopItem() {
      return this.shopItem;
   }

   public ShopManager.ShopAction getAction() {
      return this.action;
   }

   public int getAmount() {
      return this.amount;
   }

   public String getProviderId(int slot) {
      return this.providersBySlot.get(slot);
   }

   void putProvider(int slot, String providerId) {
      this.providersBySlot.put(slot, providerId);
   }
}
