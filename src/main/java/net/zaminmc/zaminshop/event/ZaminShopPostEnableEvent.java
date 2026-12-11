package net.zaminmc.zaminshop.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class ZaminShopPostEnableEvent extends Event {
   private static final HandlerList handlers = new HandlerList();

   public static HandlerList getHandlerList() {
      return handlers;
   }

   public HandlerList getHandlers() {
      return handlers;
   }
}


