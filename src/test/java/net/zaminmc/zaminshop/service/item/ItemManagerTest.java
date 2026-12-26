package net.zaminmc.zaminshop.service.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.hook.item.ItemProvider;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

class ItemManagerTest {
   @Test
   void keepsRetryableProvidersRegistered() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      ItemManager manager = new ItemManager(plugin);
      LateProvider provider = new LateProvider();
      manager.registerItemProvider(provider, false);

      manager.setup();

      assertEquals(1, manager.getItemProviders().size());
      assertNull(manager.loadItem(mock(ConfigurationSection.class)));
      verify(plugin).debug("Items | LateProvider is installed but its API is not ready yet. ZaminShop will retry automatically.");
      verify(plugin, never()).warning("Could not enable LateProvider item support yet: its API is not ready. ZaminShop will retry automatically.");

      provider.available = true;
      manager.setup();
      manager.setup();

      assertEquals(1, manager.getItemProviders().size());
      assertEquals(3, provider.refreshCount);
      verify(plugin).debug("Items | enabled provider LateProvider");
      verify(plugin, times(1)).debug("Items | LateProvider is installed but its API is not ready yet. ZaminShop will retry automatically.");
   }

   private static final class LateProvider extends ItemProvider {
      private boolean available;
      private int refreshCount;

      private LateProvider() {
         super("LateProvider");
         this.ready = false;
      }

      @Override
      public void refresh() {
         this.refreshCount++;
         this.ready = this.available;
      }

      @Override
      public boolean isValidItem(ItemStack itemStack) {
         return false;
      }

      @Override
      public ItemStack loadItem(ConfigurationSection itemConfig) {
         throw new AssertionError("An unready provider must not be called");
      }

      @Override
      public boolean compare(ItemStack configuredItem, ItemStack playerItem) {
         return false;
      }
   }
}
