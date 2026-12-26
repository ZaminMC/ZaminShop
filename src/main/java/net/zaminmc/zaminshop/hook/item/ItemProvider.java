package net.zaminmc.zaminshop.hook.item;

import java.util.Objects;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public abstract class ItemProvider {
   protected boolean ready = true;
   protected final String name;

   protected ItemProvider(String name) {
      this.name = Objects.requireNonNull(name, "name");
   }

   public abstract boolean isValidItem(ItemStack itemStack);

   public abstract ItemStack loadItem(ConfigurationSection itemConfig);

   public abstract boolean compare(ItemStack configuredItem, ItemStack playerItem);

   public String describeMaterial(ItemStack itemStack) {
      return null;
   }

   public boolean isReady() {
      return this.ready;
   }

   /**
    * Gives providers backed by a late-loading API a chance to reconnect.
    * Most providers are ready as soon as their plugin is enabled.
    */
   public void refresh() {
   }

   public String getName() {
      return this.name;
   }

   public boolean equals(Object other) {
      if (this == other) {
         return true;
      }
      if (other == null || getClass() != other.getClass()) {
         return false;
      }

      ItemProvider provider = (ItemProvider) other;
      return ready == provider.ready && name.equals(provider.name);
   }

   public int hashCode() {
      return Objects.hash(ready, name);
   }
}

