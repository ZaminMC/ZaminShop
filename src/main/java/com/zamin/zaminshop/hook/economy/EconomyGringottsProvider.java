package com.zamin.zaminshop.hook.economy;

import com.zamin.zaminshop.util.Constants;
import com.zamin.zaminshop.util.HookReflection;
import java.util.UUID;
import org.bukkit.entity.Player;

public class EconomyGringottsProvider extends EconomyProvider {
   private final Object eco;

   public EconomyGringottsProvider(Object eco) {
      if (eco == null) {
         throw new IllegalStateException("Gringotts economy API is not available");
      }
      this.eco = eco;
      this.currencyPrefix = "";
      this.currencySuffix = " " + this.currencyName();
   }

   @Override
   public String getName() {
      return Constants.PLUGIN_GRINGOTTS;
   }

   @Override
   public double getBalance(Player player) {
      Object balance = HookReflection.invoke(this.account(player), "balance");
      return balance instanceof Number ? ((Number)balance).doubleValue() : 0.0D;
   }

   @Override
   protected void depositInternal(Player player, double amount) {
      HookReflection.invoke(this.account(player), "deposit", new Class[]{Double.TYPE}, amount);
   }

   @Override
   protected void withdrawInternal(Player player, double amount) {
      HookReflection.invoke(this.account(player), "withdraw", new Class[]{Double.TYPE}, amount);
   }

   private Object account(Player player) {
      return HookReflection.invoke(this.eco, "player", new Class[]{UUID.class}, player.getUniqueId());
   }

   private String currencyName() {
      Object currency = HookReflection.invoke(this.eco, "currency");
      Object pluralName = HookReflection.invoke(currency, "getNamePlural");
      return pluralName instanceof String ? (String)pluralName : "currency";
   }
}
