package net.zaminmc.zaminshop.config;

import net.zaminmc.zaminshop.config.TransactionFailureFeedbackSettings;
import net.zaminmc.zaminshop.util.ItemUtils;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;

/** Loads the menu-related runtime settings (transaction failure feedback, shop filler item). */
final class MenuRuntimeSettingsLoader {
   private MenuRuntimeSettingsLoader() {
   }

   static MenuRuntimeSettingsLoadResult load(FileConfiguration guiConfiguration) {
      TransactionFailureFeedbackSettings transactionFailureFeedback = TransactionFailureFeedbackSettings.load(guiConfiguration);
      ItemStack shopMenuFillItem = new ItemStack(Material.AIR, 1);

      ItemStack filler = ItemUtils.loadItemStackFromConfig(guiConfiguration, "shop-menu.filler.item");
      if (filler != null && filler.getType() != Material.AIR) {
         shopMenuFillItem = filler;
      }

      return new MenuRuntimeSettingsLoadResult(transactionFailureFeedback, shopMenuFillItem);
   }
}
