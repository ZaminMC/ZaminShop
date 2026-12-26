package net.zaminmc.zaminshop.hook.economy;

import net.zaminmc.zaminshop.util.Constants;
import net.zaminmc.zaminshop.util.HookReflection;
import java.util.UUID;
import org.bukkit.entity.Player;

public class EconomyPlayerPointsProvider extends EconomyProvider {
   private final Object api;

   public EconomyPlayerPointsProvider(Object playerPointsApi) {
      if (playerPointsApi == null) {
         throw new IllegalStateException("PlayerPoints API is not available");
      }
      this.api = playerPointsApi;
      this.currencyPrefix = "";
      this.currencySuffix = " points";
   }

   @Override
   public String getName() {
      return Constants.PLUGIN_PLAYERPOINTS;
   }

   @Override
   public double getBalance(Player player) {
      Object balance = HookReflection.invoke(this.api, "look", new Class[]{UUID.class}, player.getUniqueId());
      return balance instanceof Number ? ((Number)balance).doubleValue() : 0.0D;
   }

   @Override
   protected void depositInternal(Player player, double amount) {
      HookReflection.invoke(this.api, "give", new Class[]{UUID.class, Integer.TYPE}, player.getUniqueId(), this.toPointAmount(amount, false));
   }

   @Override
   protected void withdrawInternal(Player player, double amount) {
      HookReflection.invoke(this.api, "take", new Class[]{UUID.class, Integer.TYPE}, player.getUniqueId(), this.toPointAmount(amount, true));
   }

   private int toPointAmount(double amount, boolean charge) {
      return (int) toWholeUnitAmount(amount, charge);
   }
}
