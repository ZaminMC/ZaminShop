package net.zaminmc.zaminshop.hook.economy;

import net.zaminmc.zaminshop.util.Constants;
import net.zaminmc.zaminshop.util.HookReflection;
import org.bukkit.entity.Player;

public class EconomyTokenManagerProvider extends EconomyProvider {
   private final Object tokenManager;

   public EconomyTokenManagerProvider(Object tokenManager) {
      if (tokenManager == null) {
         throw new IllegalStateException("TokenManager API is not available");
      }
      this.tokenManager = tokenManager;
      this.currencyPrefix = "";
      this.currencySuffix = " tokens";
   }

   @Override
   public String getName() {
      return Constants.PLUGIN_TOKENMANAGER;
   }

   @Override
   public double getBalance(Player player) {
      return this.readTokens(player);
   }

   @Override
   protected void depositInternal(Player player, double amount) {
      HookReflection.invoke(this.tokenManager, "addTokens", new Class[]{Player.class, Long.TYPE}, player, this.toTokenAmount(amount, false));
   }

   @Override
   protected void withdrawInternal(Player player, double amount) {
      HookReflection.invoke(this.tokenManager, "removeTokens", new Class[]{Player.class, Long.TYPE}, player, this.toTokenAmount(amount, true));
   }

   private long readTokens(Player player) {
      Object tokens = HookReflection.unwrapOptional(HookReflection.invoke(this.tokenManager, "getTokens", new Class[]{Player.class}, player));
      return tokens instanceof Number ? ((Number)tokens).longValue() : 0L;
   }

   private long toTokenAmount(double amount, boolean charge) {
      return toWholeUnitAmount(amount, charge);
   }
}
