package net.zaminmc.zaminshop.gui.element.special;

public enum GuiSpecialElementType {
   BALANCE;

   public static GuiSpecialElementType getType(String name) {
      String normalizedName = normalize(name);
      for(GuiSpecialElementType type : values()) {
         if (normalize(type.name()).equals(normalizedName)) {
            return type;
         }
      }

      return null;
   }

   private static String normalize(String value) {
      return value == null ? "" : value.replace("_", "").trim().toUpperCase();
   }
}


