package net.zaminmc.zaminshop.hook.economy;

import net.zaminmc.zaminshop.util.Constants;
import net.zaminmc.zaminshop.util.HookReflection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Connects to ExcellentEconomy without linking its Java 21 API into the
 * Java 8-compatible ZaminShop runtime.
 */
public class EconomyExcellentEconomyProvider extends EconomyProvider {
   private static final String DEFAULT_CURRENCY = "coins";
   private final Object api;

   public EconomyExcellentEconomyProvider(Plugin plugin) {
      this.api = HookReflection.invoke(plugin, "getAPI");
      if (this.api == null) {
         throw new IllegalStateException("ExcellentEconomy API is not available");
      }
      this.currencySuffix = " coins";
   }

   @Override
   public String getName() {
      return Constants.PLUGIN_EXCELLENTECONOMY;
   }

   @Override
   public double getBalance(Player player) {
      Object balance = HookReflection.invoke(this.api, "getBalance",
            new Class[]{Player.class, String.class}, player, DEFAULT_CURRENCY);
      return balance instanceof Number ? ((Number)balance).doubleValue() : 0.0D;
   }

   @Override
   protected void depositInternal(Player player, double amount) {
      Object result = HookReflection.invoke(this.api, "deposit",
            new Class[]{Player.class, String.class, Double.TYPE}, player, DEFAULT_CURRENCY, amount);
      if (!Boolean.TRUE.equals(result)) {
         throw new IllegalStateException("ExcellentEconomy rejected the deposit");
      }
   }

   @Override
   protected void withdrawInternal(Player player, double amount) {
      Object result = HookReflection.invoke(this.api, "withdraw",
            new Class[]{Player.class, String.class, Double.TYPE}, player, DEFAULT_CURRENCY, amount);
      if (!Boolean.TRUE.equals(result)) {
         throw new IllegalStateException("ExcellentEconomy rejected the withdrawal");
      }
   }
}
