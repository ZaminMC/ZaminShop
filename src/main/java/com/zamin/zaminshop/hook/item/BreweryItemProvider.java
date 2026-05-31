package com.zamin.zaminshop.hook.item;

import com.dre.brewery.Brew;
import com.dre.brewery.api.BreweryApi;
import com.dre.brewery.recipe.BRecipe;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class BreweryItemProvider extends ItemProvider {
   public BreweryItemProvider() {
      super("Brewery");
   }

   public boolean isValidItem(ItemStack itemStack) {
      Brew brew = itemStack == null ? null : BreweryApi.getBrew(itemStack);
      return brew != null && brew.getCurrentRecipe() != null;
   }

   public ItemStack loadItem(ConfigurationSection itemConfig) {
      ConfigurationSection breweryConfig = itemConfig.getConfigurationSection("brewery");
      if (breweryConfig == null) {
         return null;
      }

      String recipeName = breweryConfig.getString("recipe");
      int quality = breweryConfig.getInt("quality");
      if (recipeName == null || quality == 0) {
         return null;
      }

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
}


