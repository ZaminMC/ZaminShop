package com.zamin.zaminshop.bootstrap.listener;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.EventExecutor;

public final class PrepareInventoryBridge {
   private PrepareInventoryBridge() {
   }

   public static void register(ZaminShopPlugin plugin) {
      if (plugin == null || Bukkit.getServer() == null) {
         return;
      }

      try {
         Class<?> rawEventType = Class.forName("org.bukkit.event.inventory.PrepareAnvilEvent");
         if (!Event.class.isAssignableFrom(rawEventType)) {
            return;
         }

         @SuppressWarnings("unchecked")
         Class<? extends Event> eventType = (Class<? extends Event>)rawEventType;
         Bukkit.getPluginManager().registerEvent(
            eventType,
            new Listener() {
            },
            EventPriority.HIGHEST,
            new EventExecutor() {
               @Override
               public void execute(Listener listener, Event event) {
                  if (plugin.getMenuInputService() != null) {
                     plugin.getMenuInputService().handlePrepareInventory(event);
                  }
               }
            },
            plugin,
            false
         );
      } catch (ClassNotFoundException ignored) {
      }
   }
}
