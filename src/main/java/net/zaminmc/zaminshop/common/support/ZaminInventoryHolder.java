package net.zaminmc.zaminshop.common.support;

import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class ZaminInventoryHolder implements InventoryHolder {
   private final Inventory inventory;
   private final String title;
   private UUID viewerId;
   private String sessionId;

   public ZaminInventoryHolder(int size, String title) {
      this.title = title;
      this.inventory = Bukkit.createInventory(this, size, title);
   }

   ZaminInventoryHolder(Inventory inventory, String title) {
      this.inventory = inventory;
      this.title = title;
   }

   @Override
   public Inventory getInventory() {
      return this.inventory;
   }

   public String getTitle() {
      return this.title;
   }

   public int getSize() {
      return this.inventory.getSize();
   }

   /**
    * Binds the holder to the server-side menu session immediately before open.
    *
    * @param viewerId intended viewer
    * @param sessionId trusted session identifier
    */
   public void bindSession(UUID viewerId, String sessionId) {
      this.viewerId = viewerId;
      this.sessionId = sessionId;
   }

   /**
    * Verifies that this holder belongs to the supplied player and session.
    *
    * @param viewerId current viewer
    * @param sessionId active server-side session identifier
    * @return whether both identities match
    */
   public boolean matchesSession(UUID viewerId, String sessionId) {
      return this.viewerId != null && this.viewerId.equals(viewerId)
         && this.sessionId != null && this.sessionId.equals(sessionId);
   }

   @Override
   public String toString() {
      return "ZaminInventoryHolder{title='" + this.title + "', size=" + this.inventory.getSize()
         + ", sessionBound=" + (this.sessionId != null) + "}";
   }
}


