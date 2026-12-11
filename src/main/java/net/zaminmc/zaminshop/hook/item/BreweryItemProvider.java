package net.zaminmc.zaminshop.hook.item;

import com.dre.brewery.Brew;
import com.dre.brewery.api.BreweryApi;
import com.dre.brewery.recipe.BRecipe;
import net.zaminmc.zaminshop.util.Constants;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class BreweryItemProvider extends ItemProvider {
   public BreweryItemProvider() {
      super(Constants.PLUGIN_BREWERYX);
   }

   public boolean isValidItem(ItemStack itemStack) {
      return itemStack != null && BreweryApi.isBrew(itemStack);
   }

   public ItemStack loadItem(ConfigurationSection itemConfig) {
      ConfigurationSection breweryConfig = itemConfig.getConfigurationSection("brewery");
      if (breweryConfig == null) {
         return null;
      }

      String recipeName = breweryConfig.getString("recipe");
      if (recipeName == null || !breweryConfig.isSet("quality")) {
         return null;
      }

      int quality = breweryConfig.getInt("quality");
      BRecipe recipe = BreweryApi.getRecipeMatch(recipeName);
      return recipe == null ? null : recipe.createBrew(quality).createItem(recipe);
   }

   public boolean compare(ItemStack configuredItem, ItemStack playerItem) {
      if (!this.isValidItem(configuredItem) || !this.isValidItem(playerItem)) {
         return true;
      }

      Brew configuredBrew = BreweryApi.getBrew(configuredItem);
      Brew playerBrew = BreweryApi.getBrew(playerItem);
      return configuredBrew.getQuality() == playerBrew.getQuality()
            && configuredBrew.getCurrentRecipe().getRecipeName().equals(playerBrew.getCurrentRecipe().getRecipeName());
   }

   @Override
   public String describeMaterial(ItemStack itemStack) {
      if (!this.isValidItem(itemStack)) {
         return null;
      }

      Brew brew = BreweryApi.getBrew(itemStack);
      if (brew == null || brew.getCurrentRecipe() == null || brew.getCurrentRecipe().getRecipeName() == null) {
         return null;
      }

      return "brewery-" + brew.getCurrentRecipe().getRecipeName() + ":" + brew.getQuality();
   }
}
