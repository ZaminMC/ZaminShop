package com.zamin.zaminshop.service.risk;

import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.bukkit.inventory.ItemStack;

final class DirectSellArbitrageAnalyzer {
   List<DirectSellArbitrageOpportunity> analyze(Collection<Shop> shops) {
      if (shops == null || shops.isEmpty()) {
         return Collections.emptyList();
      }

      List<DirectSellArbitrageOpportunity> opportunities = new ArrayList<>();
      Set<String> seen = new LinkedHashSet<>();
      for(Shop sourceShop : shops) {
         if (sourceShop == null) {
            continue;
         }

         for(ShopItem sourceItem : sourceShop.getShopItems()) {
            if (!this.isBuyableRegularItem(sourceItem)) {
               continue;
            }

            ItemStack sourceStack = sourceItem.getItem();
            if (sourceStack == null) {
               continue;
            }

            double sourceCost = sourceItem.getBuyPrice();
            int purchasedAmount = Math.max(1, sourceItem.getOriginalStackSize());
            for(Shop targetShop : shops) {
               if (targetShop == null) {
                  continue;
               }

               ShopItem sellTarget = targetShop.findShopItem(sourceStack, true);
               if (!this.isValidSellTarget(sourceItem, sellTarget)) {
                  continue;
               }

               double sellRevenue = sellTarget.getSellPriceForAmount(purchasedAmount);
               if (sellRevenue <= sourceCost) {
                  continue;
               }

               DirectSellArbitrageOpportunity opportunity = new DirectSellArbitrageOpportunity(sourceItem, sellTarget, purchasedAmount, sourceCost, sellRevenue);
               if (seen.add(opportunity.identityKey())) {
                  opportunities.add(opportunity);
               }
            }
         }
      }

      return opportunities;
   }

   private boolean isBuyableRegularItem(ShopItem item) {
      return item != null && item.getType() == ShopItemType.ITEM && item.getBuyPrice() > 0.0D && item.getItem() != null;
   }

   private boolean isValidSellTarget(ShopItem sourceItem, ShopItem sellTarget) {
      if (sellTarget == null || sellTarget.getType() != ShopItemType.ITEM || sellTarget.getSellPrice() <= 0.0D) {
         return false;
      }

      return !sameListing(sourceItem, sellTarget);
   }

   private static boolean sameListing(ShopItem left, ShopItem right) {
      return left != null
         && right != null
         && left.getShop() != null
         && right.getShop() != null
         && left.getShop().getId().equalsIgnoreCase(right.getShop().getId())
         && left.getId().equalsIgnoreCase(right.getId());
   }

   static final class DirectSellArbitrageOpportunity {
      private final ShopItem sourceItem;
      private final ShopItem sellTarget;
      private final int quantity;
      private final double sourceCost;
      private final double sellRevenue;

      DirectSellArbitrageOpportunity(ShopItem sourceItem, ShopItem sellTarget, int quantity, double sourceCost, double sellRevenue) {
         this.sourceItem = sourceItem;
         this.sellTarget = sellTarget;
         this.quantity = quantity;
         this.sourceCost = sourceCost;
         this.sellRevenue = sellRevenue;
      }

      ShopItem getSourceItem() {
         return this.sourceItem;
      }

      ShopItem getSellTarget() {
         return this.sellTarget;
      }

      double getSourceCost() {
         return this.sourceCost;
      }

      double getSellRevenue() {
         return this.sellRevenue;
      }

      String describeReason() {
         double profit = this.sellRevenue - this.sourceCost;
         return String.format(
            Locale.ROOT,
            "buying %s/%s and selling the same item into %s/%s yields %.2f profit for %d item(s)",
            this.sourceItem.getShop().getId(),
            this.sourceItem.getId(),
            this.sellTarget.getShop().getId(),
            this.sellTarget.getId(),
            profit,
            this.quantity
         );
      }

      String identityKey() {
         return this.sourceItem.getShop().getId().toLowerCase(Locale.ROOT)
            + ":" + this.sourceItem.getId().toLowerCase(Locale.ROOT)
            + "->" + this.sellTarget.getShop().getId().toLowerCase(Locale.ROOT)
            + ":" + this.sellTarget.getId().toLowerCase(Locale.ROOT)
            + ":" + this.quantity;
      }
   }
}
