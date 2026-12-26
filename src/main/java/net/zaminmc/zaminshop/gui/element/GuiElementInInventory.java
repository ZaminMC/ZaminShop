package net.zaminmc.zaminshop.gui.element;

import java.util.List;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class GuiElementInInventory extends GuiElement {
   protected List<Integer> slots;

   public GuiElementInInventory(List<Integer> slots) {
      this.slots = slots;
   }

   public List<Integer> getSlots() {
      return this.slots;
   }

   public void setSlots(List<Integer> slots) {
      this.slots = slots;
   }

   public void setSlot(int slot) {
      this.slots = java.util.Collections.singletonList(slot);
   }

   public GuiElementInInventory setInInventory(Inventory inventory) {
      this.setInInventory(inventory, (Material)null);
      return this;
   }

   public GuiElementInInventory setInInventory(Inventory inventory, Material replacementMaterial) {
      ItemStack renderedItem = this.getPlaceholderItemStack();
      if (replacementMaterial != null) {
         renderedItem = renderedItem.clone();
         renderedItem.setType(replacementMaterial);
      }

      renderedItem = this.renderStaticPlaceholders(renderedItem);
      if (ZaminShopPlugin.getInstance() != null && ZaminShopPlugin.getInstance().getGuiOwnedItemService() != null) {
         renderedItem = ZaminShopPlugin.getInstance().getGuiOwnedItemService().mark(renderedItem);
      }

      for(int slot : this.slots) {
         if (slot >= 0 && slot < inventory.getSize()) {
            inventory.setItem(slot, renderedItem == null ? null : renderedItem.clone());
         }
      }

      this.placeholderItemStack = null;
      return this;
   }

   private ItemStack renderStaticPlaceholders(ItemStack itemStack) {
      if (itemStack == null || !itemStack.hasItemMeta()) {
         return itemStack;
      }

      ItemStack rendered = itemStack.clone();
      org.bukkit.inventory.meta.ItemMeta meta = rendered.getItemMeta();
      if (meta == null) {
         return rendered;
      }

      if (meta.hasDisplayName()) {
         meta.setDisplayName(ChatUtils.fixColors(PlaceholderUtils.apply(null, meta.getDisplayName())));
      }

      if (meta.hasLore()) {
         meta.setLore(ChatUtils.fixColors(PlaceholderUtils.apply(null, meta.getLore(), java.util.Collections.emptyMap())));
      }

      rendered.setItemMeta(meta);
      return rendered;
   }

   public GuiElementInInventory setBlankInInventory(Inventory inventory) {
      for(int slot : this.slots) {
         if (slot >= 0) {
            ItemStack blank = this.fillItem != null ? this.fillItem : new ItemStack(Material.AIR, 1);
            if (blank.getType() != Material.AIR && ZaminShopPlugin.getInstance() != null && ZaminShopPlugin.getInstance().getGuiOwnedItemService() != null) {
               blank = ZaminShopPlugin.getInstance().getGuiOwnedItemService().mark(blank);
            }

            inventory.setItem(slot, blank.clone());
         }
      }

      return this;
   }
}


