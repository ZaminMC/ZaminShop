package net.zaminmc.zaminshop.config;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.menu.MenuSettings;
import net.zaminmc.zaminshop.config.menu.MenuWithItemSettings;
import net.zaminmc.zaminshop.exception.item.ItemLoadException;
import net.zaminmc.zaminshop.util.ConfigLog;
import net.zaminmc.zaminshop.util.ItemUtils;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

final class MenuRuntimeSettingsLoader {
   private MenuRuntimeSettingsLoader() {
   }

   static MenuRuntimeSettingsLoadResult load(
      FileConfiguration guiConfiguration,
      FileConfiguration amountSelectorConfiguration,
      FileConfiguration bulkBuyConfiguration,
      FileConfiguration bulkSellConfiguration
   ) {
      MenuWithItemSettings amountSelectorSettings = new MenuWithItemSettings(amountSelectorConfiguration, "amount-selector");
      MenuSettings bulkBuySettings = new MenuSettings(bulkBuyConfiguration, "bulk-buy");
      MenuSettings bulkSellSettings = new MenuSettings(bulkSellConfiguration, "bulk-sell");
      TransactionFailureFeedbackSettings transactionFailureFeedback = TransactionFailureFeedbackSettings.load(guiConfiguration);
      ItemStack shopMenuFillItem = new ItemStack(Material.AIR, 1);

      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (plugin != null
         && plugin.getMenuRegistry() != null
         && plugin.getMenuRegistry().get("shop-directory") != null
         && plugin.getMenuRegistry().get("shop-directory").getItems().get("filler") != null
         && plugin.getMenuRegistry().get("shop-directory").getItems().get("filler").getItemSpec() != null) {
         try {
            YamlConfiguration yaml = new YamlConfiguration();
            ConfigurationSection section = yaml.createSection("item");
            net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition filler = plugin.getMenuRegistry().get("shop-directory").getItems().get("filler");
            section.set("material", filler.getItemSpec().getMaterial());
            section.set("damage", filler.getItemSpec().getDamage());
            section.set("quantity", filler.getItemSpec().getQuantity());
            section.set("name", filler.getItemSpec().getName());
            section.set("lore", filler.getItemSpec().getLore());
            section.set("glow", filler.getItemSpec().isGlow());
            section.set("item_flags", filler.getItemSpec().getFlags());
            if (filler.getItemSpec().getCustomModelData() != null) {
               section.set("custom-model-data", filler.getItemSpec().getCustomModelData());
            }

            shopMenuFillItem = ItemUtils.loadItemStackFromConfig(yaml, "item");
         } catch (ItemLoadException exception) {
            ConfigLog.warnItemLoad("items.filler", exception);
         }
      }

      return new MenuRuntimeSettingsLoadResult(amountSelectorSettings, bulkBuySettings, bulkSellSettings, transactionFailureFeedback, shopMenuFillItem);
   }
}
