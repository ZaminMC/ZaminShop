package net.zaminmc.zaminshop.config.menu;

import java.util.List;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition;
import org.bukkit.configuration.file.FileConfiguration;

public class MenuWithItemSettings extends MenuSettings {
   private boolean replaceLore;
   private List<String> lore;
   private int itemSlot;
   private int itemPriority;
   private ZMenuItemDefinition selectedItemDefinition;

   public MenuWithItemSettings(String menuId) {
      super(menuId);
      this.load(null, menuId);
   }

   public MenuWithItemSettings(FileConfiguration config, String menuId) {
      super(config, menuId);
      this.load(config, menuId);
   }

   public boolean isReplaceLore() {
      return this.replaceLore;
   }

   public void setReplaceLore(boolean replaceLore) {
      this.replaceLore = replaceLore;
   }

   public List<String> getLore() {
      return this.lore;
   }

   public void setLore(List<String> lore) {
      this.lore = lore;
   }

   public int getItemSlot() {
      return this.itemSlot;
   }

   public void setItemSlot(int itemSlot) {
      this.itemSlot = itemSlot;
   }

   public int getItemPriority() {
      return this.itemPriority;
   }

   public void setItemPriority(int itemPriority) {
      this.itemPriority = itemPriority;
   }

   public ZMenuItemDefinition getSelectedItemDefinition() {
      return this.selectedItemDefinition;
   }

   private void load(FileConfiguration config, String menuId) {
      ZMenuDefinition definition = this.resolveMenuDefinition(menuId);
      this.replaceLore = false;
      this.lore = java.util.Collections.emptyList();
      this.itemSlot = config == null ? 0 : config.getInt(menuId + ".itemSlot", 0);
      this.itemPriority = Integer.MAX_VALUE;
      this.selectedItemDefinition = null;
      if (definition != null) {
         ZMenuItemDefinition selectedItem = definition.getItems().get("selected-item");
         if (selectedItem != null && !selectedItem.getSlots().isEmpty()) {
            this.itemSlot = selectedItem.getSlots().get(0);
            this.itemPriority = selectedItem.getPriority();
            this.selectedItemDefinition = selectedItem;
         }
      }
   }
}
