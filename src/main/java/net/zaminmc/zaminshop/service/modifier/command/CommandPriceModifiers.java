package net.zaminmc.zaminshop.service.modifier.command;

import java.util.HashMap;
import java.util.Map;
import net.zaminmc.zaminshop.service.modifier.PriceModifierActionType;
import net.zaminmc.zaminshop.service.modifier.PriceModifierEntry;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;

public class CommandPriceModifiers {
   private PriceModifierEntry globalModifier;
   private Map<String, PriceModifierEntry> shopModifiers;
   private Map<String, Map<String, PriceModifierEntry>> itemModifiers;

   public CommandPriceModifiers(
         PriceModifierEntry globalModifier,
         Map<String, PriceModifierEntry> shopModifiers,
         Map<String, Map<String, PriceModifierEntry>> itemModifiers) {
      this.globalModifier = globalModifier;
      this.shopModifiers = shopModifiers;
      this.itemModifiers = itemModifiers;
   }

   public PriceModifierEntry getGlobalModifier() {
      return this.globalModifier;
   }

   public Map<String, PriceModifierEntry> getShopModifiers() {
      return this.shopModifiers;
   }

   public Map<String, Map<String, PriceModifierEntry>> getItemModifiers() {
      return this.itemModifiers;
   }

   public double getItemModifier(ShopItem shopItem, PriceModifierActionType actionType) {
      Shop shop = shopItem.getShop();
      Map<String, PriceModifierEntry> modifiersForShop = this.itemModifiers.get(shop.getId());
      if (modifiersForShop != null && modifiersForShop.containsKey(shopItem.getId())) {
         return modifiersForShop.get(shopItem.getId()).get(actionType);
      }

      PriceModifierEntry shopModifier = this.shopModifiers.get(shop.getId());
      return shopModifier != null ? shopModifier.get(actionType) : this.globalModifier.get(actionType);
   }

   public void setItemModifier(ShopItem shopItem, PriceModifierActionType actionType, double multiplier) {
      Shop shop = shopItem.getShop();
      Map<String, PriceModifierEntry> modifiersForShop = this.itemModifiers.computeIfAbsent(shop.getId(), ignored -> new HashMap<>());
      PriceModifierEntry modifier = modifiersForShop.computeIfAbsent(shopItem.getId(), ignored -> new PriceModifierEntry(new HashMap<>()));
      modifier.set(actionType, multiplier);
   }

   public void resetItemModifier(ShopItem shopItem, PriceModifierActionType actionType) {
      Shop shop = shopItem.getShop();
      Map<String, PriceModifierEntry> modifiersForShop = this.itemModifiers.get(shop.getId());
      if (modifiersForShop == null) {
         return;
      }

      PriceModifierEntry modifier = modifiersForShop.get(shopItem.getId());
      if (modifier == null) {
         return;
      }

      modifier.set(actionType, 1.0D);
      if (modifier.isPrimary()) {
         modifiersForShop.remove(shopItem.getId());
      }
   }

   public double getShopModifier(Shop shop, PriceModifierActionType actionType) {
      PriceModifierEntry shopModifier = this.shopModifiers.get(shop.getId());
      return shopModifier != null ? shopModifier.get(actionType) : this.globalModifier.get(actionType);
   }

   public void setShopModifier(Shop shop, PriceModifierActionType actionType, double multiplier) {
      PriceModifierEntry modifier = this.shopModifiers.computeIfAbsent(shop.getId(), ignored -> new PriceModifierEntry(new HashMap<>()));
      modifier.set(actionType, multiplier);
   }

   public void resetShopModifier(Shop shop, PriceModifierActionType actionType) {
      PriceModifierEntry modifier = this.shopModifiers.get(shop.getId());
      if (modifier == null) {
         return;
      }

      modifier.set(actionType, 1.0D);
      if (modifier.isPrimary()) {
         this.shopModifiers.remove(shop.getId());
      }
   }

   public double getGlobalModifier(PriceModifierActionType actionType) {
      return this.globalModifier.get(actionType);
   }

   public void setGlobalModifier(PriceModifierActionType actionType, double multiplier) {
      this.globalModifier.set(actionType, multiplier);
   }

   public void resetGlobalModifier(PriceModifierActionType actionType) {
      this.globalModifier.set(actionType, 1.0D);
   }
}


