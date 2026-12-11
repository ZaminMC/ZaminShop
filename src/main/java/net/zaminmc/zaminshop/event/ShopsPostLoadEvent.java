package net.zaminmc.zaminshop.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class ShopsPostLoadEvent extends Event {
   private static final HandlerList HANDLER_LIST = new HandlerList();
   private final long completedAtMillis;

   public ShopsPostLoadEvent() {
      this(System.currentTimeMillis());
   }

   public ShopsPostLoadEvent(long completedAtMillis) {
      this.completedAtMillis = completedAtMillis;
   }

   public static HandlerList getHandlerList() {
      return HANDLER_LIST;
   }

   public long getCompletedAtMillis() {
      return this.completedAtMillis;
   }

   @Override
   public HandlerList getHandlers() {
      return HANDLER_LIST;
   }
}


