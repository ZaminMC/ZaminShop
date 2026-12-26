package net.zaminmc.zaminshop.gui.sell;

import java.util.UUID;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class SellGuiHolder implements InventoryHolder {
   private final UUID playerId;
   private final UUID sessionId;
   private Inventory inventory;

   public SellGuiHolder(UUID playerId, UUID sessionId) {
      this.playerId = playerId;
      this.sessionId = sessionId;
   }

   public UUID getPlayerId() {
      return this.playerId;
   }

   public UUID getSessionId() {
      return this.sessionId;
   }

   public void setInventory(Inventory inventory) {
      this.inventory = inventory;
   }

   @Override
   public Inventory getInventory() {
      return this.inventory;
   }
}
