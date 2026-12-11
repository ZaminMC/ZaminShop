package net.zaminmc.zaminshop.hook.economy;

import net.zaminmc.zaminshop.util.Constants;
import net.zaminmc.zaminshop.util.HookReflection;
import org.bukkit.entity.Player;

public class EconomyVotingPluginProvider extends EconomyProvider {
   private static final String HOOKS_CLASS = "com.bencodez.votingplugin.VotingPluginHooks";
   private final Object userManager;

   public EconomyVotingPluginProvider() {
      this.configurePointCurrency();
      Object hooks = HookReflection.invokeStatic(HOOKS_CLASS, "getInstance", new Class[0]);
      this.userManager = HookReflection.invoke(hooks, "getUserManager");
      if (this.userManager == null) {
         throw new IllegalStateException("VotingPlugin API is not available");
      }
   }

   @Override
   public String getName() {
      return Constants.PLUGIN_VOTINGPLUGIN;
   }

   @Override
   public double getBalance(Player player) {
      Object points = HookReflection.invoke(this.user(player), "getPoints");
      return points instanceof Number ? ((Number)points).doubleValue() : 0.0D;
   }

   @Override
   protected void depositInternal(Player player, double amount) {
      HookReflection.invoke(this.user(player), "addPoints", new Class[]{Integer.TYPE}, this.toPointAmount(amount, false));
   }

   @Override
   protected void withdrawInternal(Player player, double amount) {
      HookReflection.invoke(this.user(player), "removePoints", new Class[]{Integer.TYPE}, this.toPointAmount(amount, true));
   }

   private void configurePointCurrency() {
      this.currencyPrefix = "";
      this.currencySuffix = " points";
   }

   private Object user(Player player) {
      return HookReflection.invoke(this.userManager, "getVotingPluginUser", new Class[]{Player.class}, player);
   }

   private int toPointAmount(double amount, boolean charge) {
      return (int) toWholeUnitAmount(amount, charge);
   }
}
