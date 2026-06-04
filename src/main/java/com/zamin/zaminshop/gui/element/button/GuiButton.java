package com.zamin.zaminshop.gui.element.button;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Collections;
import com.zamin.zaminshop.gui.element.GuiElementInInventory;
import org.bukkit.inventory.ItemStack;

public class GuiButton extends GuiElementInInventory {
   private String id;
   private Map<GuiButtonValueType, Integer> values;
   private int priority;

   public GuiButton(List<Integer> slots, String id, ItemStack itemStack, int value) {
      super(slots);
      this.id = id;
      this.values = new HashMap<>(Collections.singletonMap(GuiButtonValueType.VALUE, value));
      this.itemStack = itemStack;
      this.priority = Integer.MAX_VALUE;
   }

   public GuiButton(int slot, String id, ItemStack itemStack, int value) {
      this(Collections.singletonList(slot), id, itemStack, value);
   }

   public GuiButton(String id, ItemStack itemStack, List<Integer> slots) {
      this(slots, id, itemStack, -1);
   }

   public GuiButton(String id, ItemStack itemStack, int slot) {
      this(Collections.singletonList(slot), id, itemStack, -1);
   }

   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
   }

   public List<Integer> getSlots() {
      return this.slots;
   }

   public int getSlot() {
      return this.slots.get(0);
   }

   public void setSlot(int slot) {
      this.slots = Collections.singletonList(slot);
   }

   public void setSlots(List<Integer> slots) {
      this.slots = slots;
   }

   /** @deprecated */
   @Deprecated
   public int getValue() {
      return this.values.get(GuiButtonValueType.VALUE);
   }

   /** @deprecated */
   @Deprecated
   public void setValue(int value) {
      this.values.put(GuiButtonValueType.VALUE, value);
   }

   public Integer getValue(GuiButtonValueType valueType) {
      return this.values.get(valueType);
   }

   public Map<GuiButtonValueType, Integer> getValues() {
      return this.values;
   }

   public int getPriority() {
      return this.priority;
   }

   public void setPriority(int priority) {
      this.priority = priority;
   }

   public void addValue(GuiButtonValueType valueType, int value) {
      this.values.put(valueType, value);
   }

   public void setValues(Map<GuiButtonValueType, Integer> values) {
      this.values = values;
   }

   public int getItemQuantityValue(int stackSize) {
      Integer multiplier = this.getValue(GuiButtonValueType.VALUE);
      Integer fixedQuantity = this.getValue(GuiButtonValueType.QUANTITY);
      Integer stackCount = this.getValue(GuiButtonValueType.STACKS);
      if (stackCount != null) {
         return stackCount * stackSize;
      }
      if (fixedQuantity != null) {
         return fixedQuantity;
      }
      return multiplier != null ? multiplier * stackSize : 0;
   }
}


