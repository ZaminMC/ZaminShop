package net.zaminmc.zaminshop.feature.shop.item;

public enum ShopItemType {
   ITEM,
   PERMISSION,
   ENCHANTMENT,
   COMMAND,
   SPECIAL,
   SHOP_LINK,
   DUMMY;

   public static ShopItemType getType(String name) {
      if (name != null) {
         String normalizedName = normalize(name);
         for(ShopItemType itemType : values()) {
            if (normalize(itemType.name()).equals(normalizedName)) {
               return itemType;
            }
         }
      }

      throw new IllegalArgumentException("Invalid ShopItemType name: " + name);
   }

   private static String normalize(String value) {
      return value.replace("_", "").toUpperCase();
   }
}


