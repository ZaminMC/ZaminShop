package com.zamin.zaminshop.common.support;

import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class BInventoryHolder implements InventoryHolder {
   private final Inventory inventory;
   private final String title;

   public BInventoryHolder(int size, String title) {
      this.title = title;
      this.inventory = Bukkit.createInventory(this, size, title);
   }

   @Override
   public Inventory getInventory() {
      return this.inventory;
   }

   public String getTitle() {
      return this.title;
   }

   public int getSize() {
      return this.inventory.getSize();
   }

   @Override
   public String toString() {
      return "BInventoryHolder{title='" + this.title + "', size=" + this.inventory.getSize() + "}";
   }
}


