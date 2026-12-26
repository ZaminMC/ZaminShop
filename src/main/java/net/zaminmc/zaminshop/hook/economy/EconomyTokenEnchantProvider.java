package net.zaminmc.zaminshop.hook.economy;

import net.zaminmc.zaminshop.util.Constants;
import net.zaminmc.zaminshop.util.HookReflection;
import org.bukkit.entity.Player;

public class EconomyTokenEnchantProvider extends EconomyProvider {
   private static final String API_CLASS = "com.vk2gpz.tokenenchant.api.ITokenEnchant";
   private final Object tokenEnchantApi;

   public EconomyTokenEnchantProvider() {
      this.setTokenCurrencyFormat();
      this.tokenEnchantApi = HookReflection.invokeStatic(API_CLASS, "getInstance", new Class[0]);
      if (this.tokenEnchantApi == null) {
         throw new IllegalStateException("TokenEnchant API is not available");
      }
   }

   public String getName() {
      return Constants.PLUGIN_TOKENENCHANT;
   }

   public double getBalance(Player player) {
      Object balance = HookReflection.invoke(this.tokenEnchantApi, "getTokens", new Class[]{Player.class}, player);
      return balance instanceof Number ? ((Number)balance).doubleValue() : 0.0D;
   }

   protected void depositInternal(Player player, double amount) {
      HookReflection.invoke(this.tokenEnchantApi, "addTokens", new Class[]{Player.class, Double.TYPE}, player, amount);
   }

   protected void withdrawInternal(Player player, double amount) {
      HookReflection.invoke(this.tokenEnchantApi, "removeTokens", new Class[]{Player.class, Double.TYPE}, player, amount);
   }

   private void setTokenCurrencyFormat() {
      this.currencyPrefix = "";
      this.currencySuffix = " tokens";
   }
}
