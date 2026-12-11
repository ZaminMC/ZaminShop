package net.zaminmc.zaminshop.platform.nbt;

public enum NbtTagType {
   BYTE,
   SHORT,
   INT,
   LONG,
   FLOAT,
   DOUBLE,
   BYTE_ARRAY,
   STRING,
   STRING_ARRAY("values"),
   COMPOUND("children"),
   INT_ARRAY;

   private final String valuePath;

   NbtTagType() {
      this("value");
   }

   NbtTagType(String valuePath) {
      this.valuePath = valuePath;
   }

   public String getValuePath() {
      return this.valuePath;
   }

   public boolean storesNestedTags() {
      return this == COMPOUND;
   }
}
