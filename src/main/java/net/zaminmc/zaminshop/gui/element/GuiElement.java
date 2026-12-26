package net.zaminmc.zaminshop.gui.element;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public abstract class GuiElement {
   protected ItemStack itemStack;
   protected ItemStack placeholderItemStack;
   protected ItemStack fillItem;

   public ItemStack getItemStack() {
      return this.itemStack;
   }

   public void setItemStack(ItemStack itemStack) {
      this.itemStack = itemStack;
   }

   public ItemStack getPlaceholderItemStack() {
      if (this.placeholderItemStack != null) {
         return this.placeholderItemStack;
      }

      this.placeholderItemStack = this.itemStack == null ? null : this.itemStack.clone();
      return this.placeholderItemStack;
   }

   public void setPlaceholderItemStack(ItemStack placeholderItemStack) {
      this.placeholderItemStack = placeholderItemStack;
   }

   public ItemStack getFillItem() {
      return this.fillItem;
   }

   public void setFillItem(ItemStack fillItem) {
      this.fillItem = fillItem;
   }

   public GuiElement replacePlaceholder(String placeholder, String replacement) {
      return this.replaceNamePlaceholder(placeholder, replacement).replaceLorePlaceholder(placeholder, replacement);
   }

   public GuiElement replaceNamePlaceholder(String placeholder, String replacement) {
      ItemStack placeholderStack = this.getPlaceholderItemStack();
      if (placeholderStack == null) {
         return this;
      } else {
         ItemMeta itemMeta = placeholderStack.getItemMeta();
         if (itemMeta == null) {
            return this;
         } else {
            String displayName = itemMeta.getDisplayName();
            if (displayName != null) {
               itemMeta.setDisplayName(ChatUtils.fixColors(PlaceholderUtils.apply(null, displayName, Collections.singletonMap(placeholder, replacement))));
               placeholderStack.setItemMeta(itemMeta);
            }

            return this;
         }
      }
   }

   public GuiElement replaceLorePlaceholder(String placeholder, String replacement) {
      ItemStack placeholderStack = this.getPlaceholderItemStack();
      if (placeholderStack == null) {
         return this;
      } else {
         ItemMeta itemMeta = placeholderStack.getItemMeta();
         if (itemMeta != null && itemMeta.hasLore()) {
            List<String> lore = itemMeta.getLore();
            if (lore == null) {
               return this;
            } else {
               List<String> renderedLore = new ArrayList<>();

               for(String line : lore) {
                  renderedLore.add(ChatUtils.fixColors(PlaceholderUtils.apply(null, line, Collections.singletonMap(placeholder, replacement))));
               }

               itemMeta.setLore(renderedLore);
               placeholderStack.setItemMeta(itemMeta);
               return this;
            }
         } else {
            return this;
         }
      }
   }

   public GuiElement replaceFromItem(ItemStack sourceItem) {
      ItemStack replacementItem = sourceItem.clone();
      ItemMeta replacementMeta = replacementItem.getItemMeta();
      if (this.getPlaceholderItemStack().hasItemMeta()) {
         if (this.getPlaceholderItemStack().getItemMeta().hasDisplayName()) {
            replacementMeta.setDisplayName(this.getPlaceholderItemStack().getItemMeta().getDisplayName());
         }

         if (this.getPlaceholderItemStack().getItemMeta().hasLore()) {
            replacementMeta.setLore(this.getPlaceholderItemStack().getItemMeta().getLore());
         }
      }

      replacementItem.setItemMeta(replacementMeta);
      replacementItem.setAmount(this.getPlaceholderItemStack().getAmount());
      this.placeholderItemStack = replacementItem;
      return this;
   }
}


