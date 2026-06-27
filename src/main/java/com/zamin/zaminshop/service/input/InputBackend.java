package com.zamin.zaminshop.service.input;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;

interface InputBackend {
   InputMode mode();

   InputBackendAvailability availability(InputSession session);

   void open(InputSession session) throws Exception;

   boolean handleInventoryClick(InventoryClickEvent event, InputSession session);

   boolean handleInventoryClose(InventoryCloseEvent event, InputSession session);

   void handlePrepareInventory(Object event, InputSession session);

   void cancel(InputSession session, InputCancelReason reason);

   void clearPlayer(Player player);

   void shutdown();
}
