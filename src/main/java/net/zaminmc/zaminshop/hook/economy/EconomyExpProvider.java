package net.zaminmc.zaminshop.hook.economy;

import org.bukkit.entity.Player;

public class EconomyExpProvider extends EconomyProvider {
   public EconomyExpProvider() {
      this.currencyPrefix = "";
      this.currencySuffix = " exp";
   }

   public static void setTotalExperience(Player player, int totalExperience) {
      if (totalExperience < 0) {
         throw new IllegalArgumentException("Experience is negative!");
      }

      player.setExp(0.0F);
      player.setLevel(0);
      player.setTotalExperience(0);
      int remainingExperience = totalExperience;
      while(remainingExperience > 0) {
         int levelExperience = getExpAtLevel(player);
         remainingExperience -= levelExperience;
         if (remainingExperience >= 0) {
            player.giveExp(levelExperience);
         } else {
            remainingExperience += levelExperience;
            player.giveExp(remainingExperience);
            remainingExperience = 0;
         }
      }
   }

   private static int getExpAtLevel(Player player) {
      return getExpAtLevel(player.getLevel());
   }

   public static int getExpAtLevel(int level) {
      if (level <= 15) {
         return 2 * level + 7;
      }
      return level <= 30 ? 5 * level - 38 : 9 * level - 158;
   }

   public static int getTotalExperience(Player player) {
      int totalExperience = Math.round((float)getExpAtLevel(player) * player.getExp());
      for(int level = player.getLevel(); level > 0; level--) {
         totalExperience += getExpAtLevel(level);
      }

      return totalExperience < 0 ? Integer.MAX_VALUE : totalExperience;
   }

   public static int getExpUntilNextLevel(Player player) {
      int currentLevelExperience = Math.round((float)getExpAtLevel(player) * player.getExp());
      return getExpAtLevel(player.getLevel()) - currentLevelExperience;
   }

   public String getName() {
      return "Exp";
   }

   public double getBalance(Player player) {
      return (double)getTotalExperience(player);
   }

   protected void depositInternal(Player player, double amount) {
      setTotalExperience(player, getTotalExperience(player) + (int)amount);
   }

   protected void withdrawInternal(Player player, double amount) {
      int currentExperience = getTotalExperience(player);
      setTotalExperience(player, Math.max(0, currentExperience - (int)amount));
   }
}
