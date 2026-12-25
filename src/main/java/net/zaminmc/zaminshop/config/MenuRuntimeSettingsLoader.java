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

      // The shop-menu filler is an optional legacy override (pre-DeluxeMenus shop
      // layouts). A config that does not define it is valid and must start up with
      // the AIR default; only a present-but-broken entry fails loudly below.
      if (guiConfiguration.isConfigurationSection("shop-menu.filler.item")) {
         ItemStack filler = ItemUtils.loadItemStackFromConfig(guiConfiguration, "shop-menu.filler.item");
         if (filler != null && filler.getType() != Material.AIR) {
            shopMenuFillItem = filler;
         }
      }

      return new MenuRuntimeSettingsLoadResult(transactionFailureFeedback, shopMenuFillItem);
   }
}
