package com.zamin.zaminshop.service.input;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;

final class ChatInputBackend implements InputBackend {
   private final MenuInputService service;

   ChatInputBackend(MenuInputService service) {
      this.service = service;
   }

   @Override
   public InputMode mode() {
      return InputMode.CHAT;
   }

   @Override
   public InputBackendAvailability availability(InputSession session) {
      return InputBackendAvailability.available();
   }

   @Override
   public void open(InputSession session) {
      this.service.detachSourceMenu(session);
      session.getPlayer().closeInventory();
      this.service.sendChatPrompt(session);
      session.setTimeoutTask(
         this.service.getPlugin().scheduler().runAtEntityLater(
            session.getPlayer(),
            ignored -> this.service.handleTimeout(session),
            Math.max(20L, this.service.chatTimeoutSeconds() * 20L)
         )
      );
      this.service.finishBackendTransition(session);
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
      session.cancelTimeout();
   }

   @Override
   public void clearPlayer(Player player) {
   }

   @Override
   public void shutdown() {
   }
}
