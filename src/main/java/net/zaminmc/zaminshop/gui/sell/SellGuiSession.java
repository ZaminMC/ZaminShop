package net.zaminmc.zaminshop.gui.sell;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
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

   public boolean beginProcessing() {
      return this.processing.compareAndSet(false, true);
   }
}
