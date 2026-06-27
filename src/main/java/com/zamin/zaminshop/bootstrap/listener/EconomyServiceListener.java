package com.zamin.zaminshop.bootstrap.listener;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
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
      if (event == null || event.getProvider() == null || event.getProvider().getService() != Economy.class) {
         return;
      }

      this.plugin.refreshVaultEconomyProvider();
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onServiceUnregister(ServiceUnregisterEvent event) {
      if (event == null || event.getProvider() == null || event.getProvider().getService() != Economy.class) {
         return;
      }

      this.plugin.refreshVaultEconomyProvider();
   }
}
