package com.zamin.zaminshop.service.input;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;

final class UnavailableInputBackend implements InputBackend {
   private final InputMode mode;
   private final String reasonKey;
   private final String message;

   UnavailableInputBackend(InputMode mode, String reasonKey, String message) {
      this.mode = mode;
      this.reasonKey = reasonKey;
      this.message = message;
   }

   @Override
   public InputMode mode() {
      return this.mode;
   }

   @Override
   public InputBackendAvailability availability(InputSession session) {
      return InputBackendAvailability.unavailable(this.reasonKey, this.message);
   }

   @Override
   public void open(InputSession session) {
   }

   @Override
   public boolean handleInventoryClick(InventoryClickEvent event, InputSession session) {
      return false;
   }

   @Override
   public boolean handleInventoryClose(InventoryCloseEvent event, InputSession session) {
      return false;
   }

   @Override
   public void handlePrepareInventory(Object event, InputSession session) {
   }

   @Override
   public void cancel(InputSession session, InputCancelReason reason) {
   }

   @Override
   public void clearPlayer(Player player) {
   }

   @Override
   public void shutdown() {
   }
}
