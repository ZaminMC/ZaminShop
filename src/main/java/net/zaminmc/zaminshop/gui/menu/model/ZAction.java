package net.zaminmc.zaminshop.gui.menu.model;

import java.util.Objects;

public class ZAction {
   private final String raw;
   private final ZActionType type;
   private final String argument;

   public ZAction(String raw, ZActionType type, String argument) {
      this.raw = raw == null ? "" : raw;
      this.type = type == null ? ZActionType.UNKNOWN : type;
      this.argument = argument == null ? "" : argument;
   }

   public String getRaw() {
      return this.raw;
   }

   public ZActionType getType() {
      return this.type;
   }

   public String getArgument() {
      return this.argument;
   }

   public boolean isKnown() {
      return this.type != ZActionType.UNKNOWN;
   }

   @Override
   public boolean equals(Object object) {
      if (this == object) {
         return true;
      }

      if (!(object instanceof ZAction)) {
         return false;
      }

      ZAction action = (ZAction)object;
      return Objects.equals(this.raw, action.raw) && this.type == action.type && Objects.equals(this.argument, action.argument);
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.raw, this.type, this.argument);
   }
}
