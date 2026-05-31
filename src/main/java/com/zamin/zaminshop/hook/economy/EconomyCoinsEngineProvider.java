package com.zamin.zaminshop.hook.economy;

import com.zamin.zaminshop.util.Constants;
import com.zamin.zaminshop.util.HookReflection;
import org.bukkit.entity.Player;

public class EconomyCoinsEngineProvider extends EconomyProvider {
   private static final String API_CLASS = "su.nightexpress.coinsengine.api.CoinsEngineAPI";

   public EconomyCoinsEngineProvider() {
      this.currencyPrefix = "";
      this.currencySuffix = " coins";
   }

   public String getName() {
      return Constants.PLUGIN_COINSENGINE;
   }

   public double getBalance(Player player) {
      Object currency = this.getDefaultCurrency();
      if (currency == null) {
         return 0.0D;
      }

      Object balance = HookReflection.invokeStatic(API_CLASS, "getBalance", new Class[]{Player.class, currency.getClass()}, player, currency);
      return balance instanceof Number ? ((Number)balance).doubleValue() : 0.0D;
   }

   protected void depositInternal(Player player, double amount) {
      Object currency = this.getDefaultCurrency();
      if (currency != null) {
         this.invokeBalanceMutation("addBalance", player, currency, amount);
      }
   }

   protected void withdrawInternal(Player player, double amount) {
      Object currency = this.getDefaultCurrency();
      if (currency != null) {
         this.invokeBalanceMutation("removeBalance", player, currency, amount);
      }
   }

   private void invokeBalanceMutation(String methodName, Player player, Object currency, double amount) {
      HookReflection.invokeStatic(API_CLASS, methodName, new Class[]{Player.class, currency.getClass(), Double.TYPE}, player, currency, amount);
   }

   private Object getDefaultCurrency() {
      return HookReflection.invokeStatic(API_CLASS, "getCurrency", new Class[]{String.class}, "coins");
   }
}
