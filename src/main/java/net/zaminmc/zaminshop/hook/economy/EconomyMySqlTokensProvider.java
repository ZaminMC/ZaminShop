package net.zaminmc.zaminshop.hook.economy;

import net.zaminmc.zaminshop.util.Constants;
import net.zaminmc.zaminshop.util.HookReflection;
import org.bukkit.entity.Player;

public class EconomyMySqlTokensProvider extends EconomyProvider {
   private static final String TOKENS_CLASS = "me.bukkit.mTokens.Inkzzz.Tokens";
   private final Object api;

   public EconomyMySqlTokensProvider() {
      Object plugin = HookReflection.invokeStatic(TOKENS_CLASS, "getInstance", new Class[0]);
      this.api = HookReflection.invoke(plugin, "getAPI");
      if (this.api == null) {
         throw new IllegalStateException("MySQLTokens API is not available");
      }
      this.currencyPrefix = "";
      this.currencySuffix = " tokens";
   }

   @Override
   public String getName() {
      return Constants.PLUGIN_MYSQLTOKENS;
   }

   @Override
   public double getBalance(Player player) {
      return this.hasTokenAccount(player) ? this.currentTokens(player) : 0.0D;
   }

   @Override
   protected void depositInternal(Player player, double amount) {
      HookReflection.invoke(this.api, "giveTokens", new Class[]{Player.class, Integer.TYPE}, player, this.toWholeTokens(amount, false));
   }

   @Override
   protected void withdrawInternal(Player player, double amount) {
      // The base class verifies the balance afterwards, so an unaffordable take
      // must move nothing. Resetting the account here would wipe the player's
      // whole token balance on any balance drift.
      if ((double) this.currentTokens(player) >= amount) {
         HookReflection.invoke(this.api, "takeTokens", new Class[]{Player.class, Integer.TYPE}, player, this.toWholeTokens(amount, true));
      }
   }

   private boolean hasTokenAccount(Player player) {
      Object result = HookReflection.invoke(this.api, "hasTokens", new Class[]{Player.class}, player);
      return Boolean.TRUE.equals(result);
   }

   private int currentTokens(Player player) {
      Object tokens = HookReflection.invoke(this.api, "getTokens", new Class[]{Player.class}, player);
      return tokens instanceof Number ? ((Number)tokens).intValue() : 0;
   }

   private int toWholeTokens(double amount, boolean charge) {
      return (int) toWholeUnitAmount(amount, charge);
   }
}
