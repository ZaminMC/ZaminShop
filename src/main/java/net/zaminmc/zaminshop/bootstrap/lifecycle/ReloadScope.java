package net.zaminmc.zaminshop.bootstrap.lifecycle;

public final class ReloadScope {
   public static enum Kind {
      STARTUP,
      FULL,
      SHOP,
      CATEGORY
   }

   private final Kind kind;
   private final String targetId;

   private ReloadScope(Kind kind, String targetId) {
      this.kind = kind;
      this.targetId = targetId == null ? "" : targetId;
   }

   public static ReloadScope startup() {
      return new ReloadScope(Kind.STARTUP, "");
   }

   public static ReloadScope full() {
      return new ReloadScope(Kind.FULL, "");
   }

   public static ReloadScope shop() {
      return new ReloadScope(Kind.SHOP, "");
   }

   public static ReloadScope category(String categoryId) {
      return new ReloadScope(Kind.CATEGORY, categoryId);
   }

   public Kind getKind() {
      return this.kind;
   }

   public String getTargetId() {
      return this.targetId;
   }

   public boolean isStartup() {
      return this.kind == Kind.STARTUP;
   }

   public boolean isFull() {
      return this.kind == Kind.FULL || this.kind == Kind.STARTUP;
   }

   public String describe() {
      switch(this.kind) {
      case STARTUP:
         return "startup";
      case FULL:
         return "all";
      case SHOP:
         return "shop";
      case CATEGORY:
         return this.targetId.isEmpty() ? "category" : "category " + this.targetId;
      default:
         return this.kind.name().toLowerCase(java.util.Locale.ROOT);
      }
   }
}
