package com.zamin.zaminshop.gui.sell;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.inventory.Inventory;

public class SellGuiSession {
   private final UUID playerId;
   private final UUID sessionId;
   private final Inventory inventory;
   private final Set<Integer> sellSlots;
   private final AtomicBoolean processing = new AtomicBoolean(false);

   public SellGuiSession(UUID playerId, UUID sessionId, Inventory inventory, Set<Integer> sellSlots) {
      this.playerId = playerId;
      this.sessionId = sessionId;
      this.inventory = inventory;
      this.sellSlots = sellSlots;
   }

   public UUID getPlayerId() {
      return this.playerId;
   }

   public UUID getSessionId() {
      return this.sessionId;
   }

   public Inventory getInventory() {
      return this.inventory;
   }

   public boolean isSellSlot(int slot) {
      return this.sellSlots.contains(slot);
   }

   public Set<Integer> getSellSlots() {
      return this.sellSlots;
   }

   public boolean beginProcessing() {
      return this.processing.compareAndSet(false, true);
   }
}
