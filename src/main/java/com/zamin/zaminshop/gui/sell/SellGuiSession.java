package com.zamin.zaminshop.gui.sell;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.Inventory;

public class SellGuiSession {
   private final UUID playerId;
   private final UUID sessionId;
   private final Inventory inventory;
   private final Set<Integer> sellSlots;
   private final String sourceShopPackId;
   private final String sourceMenuId;
   private final AtomicBoolean processing = new AtomicBoolean(false);

   public SellGuiSession(UUID playerId, UUID sessionId, Inventory inventory, Set<Integer> sellSlots, String sourceShopPackId, String sourceMenuId) {
      this.playerId = playerId;
      this.sessionId = sessionId;
      this.inventory = inventory;
      this.sellSlots = sellSlots;
      this.sourceShopPackId = sourceShopPackId == null ? "" : sourceShopPackId;
      this.sourceMenuId = sourceMenuId == null ? "" : sourceMenuId;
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

   public String getSourceShopPackId() {
      return this.sourceShopPackId;
   }

   public String getSourceMenuId() {
      return this.sourceMenuId;
   }

   public boolean matches(PlayerInventoryAccess access) {
      return access != null && this.matches(access.getPlayerId(), access.getInventory());
   }

   public boolean matches(UUID playerId, Inventory inventory) {
      if (playerId == null || inventory == null || !this.playerId.equals(playerId) || this.inventory != inventory) {
         return false;
      }

      InventoryHolder holder = inventory.getHolder();
      return holder instanceof SellGuiHolder && this.sessionId.equals(((SellGuiHolder)holder).getSessionId());
   }

   public boolean beginProcessing() {
      return this.processing.compareAndSet(false, true);
   }

   static final class PlayerInventoryAccess {
      private final UUID playerId;
      private final Inventory inventory;

      PlayerInventoryAccess(UUID playerId, Inventory inventory) {
         this.playerId = playerId;
         this.inventory = inventory;
      }

      UUID getPlayerId() {
         return this.playerId;
      }

      Inventory getInventory() {
         return this.inventory;
      }
   }
}
