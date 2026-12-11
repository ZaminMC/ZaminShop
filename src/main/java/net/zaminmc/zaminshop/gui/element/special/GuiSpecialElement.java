package net.zaminmc.zaminshop.gui.element.special;

import net.zaminmc.zaminshop.gui.element.GuiElementInInventory;
import java.util.Collections;
import org.bukkit.inventory.ItemStack;

public class GuiSpecialElement extends GuiElementInInventory {
   private GuiSpecialElementType specialType;

   public GuiSpecialElement(GuiSpecialElementType type, ItemStack itemStack) {
      super(Collections.singletonList(0));
      this.specialType = type;
      this.itemStack = itemStack;
   }

   public GuiSpecialElementType getType() {
      return this.specialType;
   }

   public void setType(GuiSpecialElementType type) {
      this.specialType = type;
   }

   public ItemStack getItemStack() {
      return this.itemStack;
   }

   public void setItemStack(ItemStack itemStack) {
      this.itemStack = itemStack;
   }
}


