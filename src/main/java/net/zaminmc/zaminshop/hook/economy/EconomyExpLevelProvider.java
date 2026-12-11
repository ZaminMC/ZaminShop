package net.zaminmc.zaminshop.hook.economy;

import org.bukkit.entity.Player;

public class EconomyExpLevelProvider extends EconomyProvider {
   public EconomyExpLevelProvider() {
      this.currencyPrefix = "";
      this.currencySuffix = " exp levels";
   }

   public String getName() {
      return "Exp Levels";
   }

   public double getBalance(Player player) {
      return (double)player.getLevel();
   }

   protected void depositInternal(Player player, double amount) {
      player.setLevel(this.addLevels(player.getLevel(), amount));
   }

   protected void withdrawInternal(Player player, double amount) {
      player.setLevel(this.removeLevels(player.getLevel(), amount));
   }

   private int addLevels(int currentLevel, double amount) {
      return currentLevel + this.toWholeLevels(amount);
   }

   private int removeLevels(int currentLevel, double amount) {
      return currentLevel - this.toWholeLevels(amount);
   }

   private int toWholeLevels(double amount) {
      return (int)Math.floor(amount);
   }
}
