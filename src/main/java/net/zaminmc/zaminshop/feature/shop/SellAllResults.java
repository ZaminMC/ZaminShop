package net.zaminmc.zaminshop.feature.shop;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.util.ChatUtils;

public class SellAllResults {
   private final List<SellAllResult> results = new ArrayList<>();

   public List<SellAllResult> getResults() {
      return this.results;
   }

   public void addSellResult(ShopItem shopItem, int quantity, double price) {
      Optional<SellAllResult> existingResult = this.results.stream()
            .filter(result -> result.getShopItem().equals(shopItem))
            .findFirst();

      if (existingResult.isPresent()) {
         SellAllResult result = existingResult.get();
         result.setQuantity(result.getQuantity() + quantity);
         result.setPrice(result.getPrice() + price);
      } else {
         this.results.add(new SellAllResult(shopItem, quantity, price));
      }
   }

   public String getTotalEarningsList() {
      StringBuilder message = new StringBuilder();
      HashMap<EconomyProvider, Double> totalsByEconomy = new HashMap<>();

      for (SellAllResult result : this.results) {
         EconomyProvider economyProvider = result.getShopItem().getShop().getEconomyProvider();
         if (totalsByEconomy.containsKey(economyProvider)) {
            totalsByEconomy.put(economyProvider, totalsByEconomy.get(economyProvider) + result.getPrice());
         } else {
            totalsByEconomy.put(economyProvider, result.getPrice());
         }
      }

      ArrayList<Map.Entry<EconomyProvider, Double>> totals = new ArrayList<>(totalsByEconomy.entrySet());

      for (int index = 0; index < totals.size(); index++) {
         Map.Entry<EconomyProvider, Double> total = totals.get(index);
         message.append(ChatUtils.formatCurrencyString(total.getKey(), total.getValue()));
         if (index < totals.size() - 2) {
            message.append(", ");
         } else if (index == totals.size() - 2) {
            message.append(Lang.MSG_AND);
         }
      }

      return message.toString();
   }
}


