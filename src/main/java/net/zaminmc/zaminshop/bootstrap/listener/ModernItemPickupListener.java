package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.util.NmsUtils;
import net.zaminmc.zaminshop.util.NmsVersion;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;

/**
 * Listens to the modern pickup event that replaced PlayerPickupItemEvent in 1.12.
 * Only registered on 1.12+; legacy servers keep using the old event, and on hybrid
 * versions both fire for the same pickup, which is safe because the handling is
 * idempotent (cancel, then remove the leaked GUI item).
 */
public final class ModernItemPickupListener implements Listener {
   private final GuiOwnedItemEventHandler handler;

   public ModernItemPickupListener(ZaminShopPlugin plugin) {
      this.handler = new GuiOwnedItemEventHandler(plugin);
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void onEntityPickupItem(EntityPickupItemEvent event) {
      if (event.getEntity() instanceof org.bukkit.entity.Player) {
         this.handler.handlePickup((org.bukkit.entity.Player) event.getEntity(), event.getItem());
      }
   }

   public static boolean isSupported() {
      try {
         Class.forName("org.bukkit.event.entity.EntityPickupItemEvent");
         return true;
      } catch (ClassNotFoundException missingOnLegacyVersions) {
         return false;
      }
   }
}
