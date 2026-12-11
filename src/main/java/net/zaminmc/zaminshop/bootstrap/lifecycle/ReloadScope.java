package net.zaminmc.zaminshop.bootstrap.lifecycle;

public final class ReloadScope {
   public static enum Kind {
      STARTUP,
      FULL,
      SHOP_PACK,
      CATEGORY
   }

   private final Kind kind;
   private final String shopPackId;
   private final String categoryId;

   private ReloadScope(Kind kind, String shopPackId, String categoryId) {
      this.kind = kind;
      this.shopPackId = shopPackId == null ? "" : shopPackId;
      this.categoryId = categoryId == null ? "" : categoryId;
   }

   public static ReloadScope startup() {
      return new ReloadScope(Kind.STARTUP, "", "");
   }

   public static ReloadScope full() {
      return new ReloadScope(Kind.FULL, "", "");
   }

   public static ReloadScope shopPack(String shopPackId) {
      return new ReloadScope(Kind.SHOP_PACK, shopPackId, "");
   }

   public static ReloadScope category(String shopPackId, String categoryId) {
      return new ReloadScope(Kind.CATEGORY, shopPackId, categoryId);
   }

   public Kind getKind() {
      return this.kind;
   }

   public String getShopPackId() {
      return this.shopPackId;
   }

   public String getCategoryId() {
      return this.categoryId;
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
      case SHOP_PACK:
         return this.shopPackId.isEmpty() ? "shop" : "shop " + this.shopPackId;
      case CATEGORY:
         if (this.shopPackId.isEmpty() && this.categoryId.isEmpty()) {
            return "category";
         }

         if (this.categoryId.isEmpty()) {
            return "category " + this.shopPackId;
         }

         return "category " + this.shopPackId + "/" + this.categoryId;
      default:
         return this.kind.name().toLowerCase(java.util.Locale.ROOT);
      }
   }
}
