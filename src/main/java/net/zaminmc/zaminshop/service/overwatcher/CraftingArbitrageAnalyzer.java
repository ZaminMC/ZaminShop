package net.zaminmc.zaminshop.service.overwatcher;

import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.service.currency.CurrencyService;
import net.zaminmc.zaminshop.service.currency.CurrencyService.CurrencyValue;
import net.zaminmc.zaminshop.service.currency.CurrencyResolutionService;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

final class CraftingArbitrageAnalyzer {
   private final List<CraftingConversionRule> conversionRules;

   CraftingArbitrageAnalyzer() {
      this(defaultRules());
   }

   CraftingArbitrageAnalyzer(List<CraftingConversionRule> conversionRules) {
      this.conversionRules = conversionRules == null ? Collections.<CraftingConversionRule>emptyList() : conversionRules;
   }

   List<CraftingArbitrageOpportunity> analyze(Collection<Shop> shops) {
      return this.analyze(shops, null);
   }

   List<CraftingArbitrageOpportunity> analyze(Collection<Shop> shops, CurrencyResolutionService resolver) {
      if (shops == null || shops.isEmpty() || this.conversionRules.isEmpty()) {
         return Collections.emptyList();
      }

      Map<Material, List<ShopItem>> sellableItemsByMaterial = this.indexSellableItems(shops);
      List<CraftingArbitrageOpportunity> opportunities = new ArrayList<CraftingArbitrageOpportunity>();

      for(Shop shop : shops) {
         if (shop == null) {
            continue;
         }

         for(ShopItem sourceItem : shop.getShopItems()) {
            if (sourceItem == null || sourceItem.getType() != ShopItemType.ITEM || this.materialOf(sourceItem) == null) {
               continue;
            }

            Material sourceMaterial = this.materialOf(sourceItem);
            if (sourceMaterial == null) {
               continue;
            }

            for(CraftingConversionRule rule : this.conversionRules) {
               if (rule.getSourceMaterial() != sourceMaterial) {
                  continue;
               }

               List<ShopItem> sellTargets = sellableItemsByMaterial.get(rule.getResultMaterial());
               if (sellTargets == null || sellTargets.isEmpty()) {
                  continue;
               }

               for(ShopItem sellTarget : sellTargets) {
                  if (sellTarget == null) {
                     continue;
                  }
                  for(String providerId : commonProviders(sourceItem, sellTarget, resolver)) {
                     double sourceCost = resolver == null
                        ? sourceItem.getBuyPriceForAmount(rule.getSourceAmount())
                        : sourceItem.getBuyPriceForAmount(rule.getSourceAmount(), providerId);
                     double craftedRevenue = resolver == null
                        ? sellTarget.getSellPriceForAmount(rule.getResultAmount())
                        : sellTarget.getSellPriceForAmount(rule.getResultAmount(), providerId);
                     if (!isProfitable(sourceCost, craftedRevenue)) {
                        continue;
                     }
                     opportunities.add(new CraftingArbitrageOpportunity(sourceItem, sellTarget, rule, sourceCost, craftedRevenue, providerId));
                  }
               }
            }
         }
      }

      return opportunities;
   }

   private Map<Material, List<ShopItem>> indexSellableItems(Collection<Shop> shops) {
      Map<Material, List<ShopItem>> sellableItemsByMaterial = new LinkedHashMap<Material, List<ShopItem>>();

      for(Shop shop : shops) {
         if (shop == null) {
            continue;
         }

         for(ShopItem item : shop.getShopItems()) {
            if (item == null || item.getType() != ShopItemType.ITEM || this.materialOf(item) == null) {
               continue;
            }

            Material material = this.materialOf(item);
            if (material == null) {
               continue;
            }

            sellableItemsByMaterial.computeIfAbsent(material, ignored -> new ArrayList<ShopItem>()).add(item);
         }
      }

      return sellableItemsByMaterial;
   }

   private boolean isBuyableRegularItem(ShopItem item) {
      return item != null && item.getType() == ShopItemType.ITEM && item.getBuyPrice() > 0.0D && this.materialOf(item) != null;
   }

   private boolean isSellableRegularItem(ShopItem item) {
      return item != null && item.getType() == ShopItemType.ITEM && item.getSellPrice() > 0.0D && this.materialOf(item) != null;
   }

   private Material materialOf(ShopItem item) {
      ItemStack itemStack = item == null ? null : item.getItem();
      Material material = itemStack == null ? null : itemStack.getType();
      return material == Material.AIR ? null : material;
   }

   private static List<CraftingConversionRule> defaultRules() {
      List<CraftingConversionRule> rules = new ArrayList<CraftingConversionRule>();
      // These are the high-value compaction families that most often create
      // economy loopholes across otherwise unrelated categories.
      addCompactionRules(rules, Material.DIAMOND, Material.DIAMOND_BLOCK);
      addCompactionRules(rules, Material.EMERALD, Material.EMERALD_BLOCK);
      addCompactionRules(rules, Material.GOLD_INGOT, Material.GOLD_BLOCK);
      addCompactionRules(rules, Material.IRON_INGOT, Material.IRON_BLOCK);
      addCompactionRules(rules, Material.REDSTONE, Material.REDSTONE_BLOCK);
      addCompactionRules(rules, Material.COAL, Material.COAL_BLOCK);
      addCompactionRules(rules, Material.WHEAT, Material.HAY_BLOCK);
      return Collections.unmodifiableList(rules);
   }

   private static void addCompactionRules(List<CraftingConversionRule> rules, Material itemMaterial, Material blockMaterial) {
      if (itemMaterial == null || blockMaterial == null || itemMaterial == Material.AIR || blockMaterial == Material.AIR) {
         return;
      }

      rules.addAll(Arrays.asList(
         new CraftingConversionRule(itemMaterial, 9, blockMaterial, 1),
         new CraftingConversionRule(blockMaterial, 1, itemMaterial, 9)
      ));
   }

   private static boolean isProfitable(double sourceCost, double craftedRevenue) {
      CurrencyValue normalizedCost = CurrencyService.normalizeTransactionPrice(sourceCost, false);
      CurrencyValue normalizedRevenue = CurrencyService.normalizeTransactionPrice(craftedRevenue, true);
      return normalizedCost.isValid() && normalizedRevenue.isValid() && normalizedRevenue.getValue() > normalizedCost.getValue();
   }

   private static java.util.Set<String> commonProviders(ShopItem source, ShopItem target, CurrencyResolutionService resolver) {
      java.util.Set<String> providers = new java.util.LinkedHashSet<String>();
      if (resolver == null) {
         providers.add("");
         return providers;
      }
      java.util.Set<String> targetProviders = new java.util.LinkedHashSet<String>();
      for(CurrencyResolutionService.ResolvedCurrency currency : resolver.resolveAvailable(target, ShopManager.ShopAction.SELL)) {
         targetProviders.add(currency.getProviderId());
      }
      for(CurrencyResolutionService.ResolvedCurrency currency : resolver.resolveAvailable(source, ShopManager.ShopAction.BUY)) {
         if (targetProviders.contains(currency.getProviderId())) {
            providers.add(currency.getProviderId());
         }
      }
      return providers;
   }

   static final class CraftingArbitrageOpportunity {
      private final ShopItem sourceItem;
      private final ShopItem sellTarget;
      private final CraftingConversionRule conversionRule;
      private final double sourceCost;
      private final double craftedRevenue;
      private final String providerId;

      CraftingArbitrageOpportunity(ShopItem sourceItem, ShopItem sellTarget, CraftingConversionRule conversionRule, double sourceCost, double craftedRevenue, String providerId) {
         this.sourceItem = sourceItem;
         this.sellTarget = sellTarget;
         this.conversionRule = conversionRule;
         this.sourceCost = sourceCost;
         this.craftedRevenue = craftedRevenue;
         this.providerId = providerId;
      }

      CraftingArbitrageOpportunity(ShopItem sourceItem, ShopItem sellTarget, CraftingConversionRule conversionRule, double sourceCost, double craftedRevenue) {
         this(sourceItem, sellTarget, conversionRule, sourceCost, craftedRevenue, "");
      }

      ShopItem getSourceItem() {
         return this.sourceItem;
      }

      ShopItem getSellTarget() {
         return this.sellTarget;
      }

      CraftingConversionRule getConversionRule() {
         return this.conversionRule;
      }

      double getSourceCost() {
         return this.sourceCost;
      }

      double getCraftedRevenue() {
         return this.craftedRevenue;
      }

      String getProviderId() {
         return this.providerId;
      }

      String describeReason() {
         double profit = this.craftedRevenue - this.sourceCost;
         return String.format(
            Locale.ROOT,
            "buying %s x%d and crafting into %s x%d yields %.2f %s profit against sell target %s/%s",
            this.getConversionRule().getSourceMaterial().name(),
            this.getConversionRule().getSourceAmount(),
            this.getConversionRule().getResultMaterial().name(),
            this.getConversionRule().getResultAmount(),
            profit,
            this.providerId,
            this.getSellTarget().getShop().getId(),
            this.getSellTarget().getId()
         );
      }

      @Override
      public int hashCode() {
         return Objects.hash(this.sourceItem.getShop().getId(), this.sourceItem.getId(), this.sellTarget.getShop().getId(), this.sellTarget.getId(), this.conversionRule.getSourceMaterial(), this.conversionRule.getResultMaterial(), this.sourceCost, this.craftedRevenue, this.providerId);
      }

      @Override
      public boolean equals(Object other) {
         if (this == other) {
            return true;
         }
         if (!(other instanceof CraftingArbitrageOpportunity)) {
            return false;
         }

         CraftingArbitrageOpportunity candidate = (CraftingArbitrageOpportunity)other;
         return Objects.equals(this.sourceItem.getShop().getId(), candidate.sourceItem.getShop().getId())
            && Objects.equals(this.sourceItem.getId(), candidate.sourceItem.getId())
            && Objects.equals(this.sellTarget.getShop().getId(), candidate.sellTarget.getShop().getId())
            && Objects.equals(this.sellTarget.getId(), candidate.sellTarget.getId())
            && this.conversionRule.getSourceMaterial() == candidate.conversionRule.getSourceMaterial()
            && this.conversionRule.getResultMaterial() == candidate.conversionRule.getResultMaterial()
            && Double.compare(this.sourceCost, candidate.sourceCost) == 0
            && Double.compare(this.craftedRevenue, candidate.craftedRevenue) == 0
            && Objects.equals(this.providerId, candidate.providerId);
      }
   }
}
