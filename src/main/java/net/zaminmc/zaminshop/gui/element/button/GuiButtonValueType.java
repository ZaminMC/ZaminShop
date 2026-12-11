package net.zaminmc.zaminshop.gui.element.button;

public enum GuiButtonValueType {
   VALUE("value"),
   STACKS("stacks"),
   QUANTITY("quantity");

   private final String valuePath;

   private GuiButtonValueType() {
      this("value");
   }

   private GuiButtonValueType(String valuePath) {
      this.valuePath = valuePath;
   }

   public String getValuePath() {
      return this.valuePath;
   }

}


