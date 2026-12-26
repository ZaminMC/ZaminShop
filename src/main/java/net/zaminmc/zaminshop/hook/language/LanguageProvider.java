package net.zaminmc.zaminshop.hook.language;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public abstract class LanguageProvider {
   public abstract String getItemName(ItemStack itemStack, Player viewer);

   public boolean canTranslateFor(Player viewer) {
      return viewer != null;
   }
}


