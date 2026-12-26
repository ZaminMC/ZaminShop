package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServiceRegisterEvent;
import org.bukkit.event.server.ServiceUnregisterEvent;

public final class EconomyServiceListener implements Listener {
   private final ZaminShopPlugin plugin;

   public EconomyServiceListener(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onServiceRegister(ServiceRegisterEvent event) {
      if (!this.isEconomyServiceEvent(event == null ? null : event.getProvider())) {
         return;
      }

      this.plugin.refreshVaultEconomyProvider();
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onServiceUnregister(ServiceUnregisterEvent event) {
      if (!this.isEconomyServiceEvent(event == null ? null : event.getProvider())) {
         return;
      }

      this.plugin.refreshVaultEconomyProvider();
   }

   private boolean isEconomyServiceEvent(org.bukkit.plugin.RegisteredServiceProvider<?> provider) {
      if (provider == null || provider.getService() == null) {
         return false;
      }

      Class<?> service = provider.getService();
      return service == Economy.class || "net.milkbowl.vault2.economy.Economy".equals(service.getName());
   }
}
