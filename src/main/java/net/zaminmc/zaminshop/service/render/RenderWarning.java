package net.zaminmc.zaminshop.service.render;

public final class RenderWarning {
   private final int sourceSlot;
   private final String message;

   public RenderWarning(int sourceSlot, String message) {
      this.sourceSlot = sourceSlot;
      this.message = message == null ? "" : message;
   }

   public int getSourceSlot() {
      return this.sourceSlot;
   }

   public String getMessage() {
      return this.message;
   }
}
