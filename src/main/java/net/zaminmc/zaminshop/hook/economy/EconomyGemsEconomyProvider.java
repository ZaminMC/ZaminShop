package net.zaminmc.zaminshop.hook.economy;

import net.zaminmc.zaminshop.util.Constants;
import net.zaminmc.zaminshop.util.HookReflection;
import java.util.UUID;
import org.bukkit.entity.Player;

public class EconomyGemsEconomyProvider extends EconomyProvider {
   private final Object api;

   public EconomyGemsEconomyProvider() {
      try {
         this.api = Class.forName("me.xanium.gemseconomy.api.GemsEconomyAPI").getConstructor().newInstance();
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         throw new IllegalStateException("GemsEconomy API is not available", exception);
      }
      this.currencyPrefix = "";
      this.currencySuffix = " gems";
   }

   @Override
   public String getName() {
      return Constants.PLUGIN_GEMSECONOMY;
   }

   @Override
   public double getBalance(Player player) {
      Object balance = HookReflection.invoke(this.api, "getBalance", new Class[]{UUID.class}, player.getUniqueId());
      return balance instanceof Number ? ((Number)balance).doubleValue() : 0.0D;
   }

   @Override
   protected void depositInternal(Player player, double amount) {
      this.applyBalanceChange(player, amount, true);
   }

   @Override
   protected void withdrawInternal(Player player, double amount) {
      this.applyBalanceChange(player, amount, false);
   }

   private void applyBalanceChange(Player player, double amount, boolean deposit) {
      String methodName = deposit ? "deposit" : "withdraw";
      HookReflection.invoke(this.api, methodName, new Class[]{UUID.class, Double.TYPE}, player.getUniqueId(), amount);
   }
}
