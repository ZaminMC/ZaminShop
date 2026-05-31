package com.zamin.zaminshop.feature.shop;

import java.util.ArrayList;
import java.util.List;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.gui.element.special.GuiSpecialElement;
import com.tcoded.folialib.impl.PlatformScheduler;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class ShopDirectoryEntry {
   private PlatformScheduler scheduler = ZaminShopPlugin.scheduler();
   private ShopManager.DirectoryEntryType type;
   private ItemStack item;
   private List<Integer> slots;
   private String shopId;
   private GuiSpecialElement specialElement;
   private List<String> commandsOnClick;
   private List<String> commandsOnClickConsole;
   private boolean closeGuiOnClick;

   public ShopDirectoryEntry(ShopManager.DirectoryEntryType type) {
      this(type, null, new ArrayList<Integer>());
   }

   public ShopDirectoryEntry(ShopManager.DirectoryEntryType type, ItemStack item) {
      this(type, item, new ArrayList<Integer>());
   }

   public ShopDirectoryEntry(ShopManager.DirectoryEntryType type, List<Integer> slots) {
      this(type, null, slots);
   }

   public ShopDirectoryEntry(ShopManager.DirectoryEntryType type, ItemStack item, List<Integer> slots) {
      this.type = type;
      this.item = item;
      this.slots = slots == null ? new ArrayList<Integer>() : slots;
      this.commandsOnClick = new ArrayList<String>();
      this.commandsOnClickConsole = new ArrayList<String>();
      this.closeGuiOnClick = false;
   }

   public ShopDirectoryEntry(ShopDirectoryEntry source) {
      this.type = source.type;
      this.item = source.item != null ? source.item.clone() : null;
      this.slots = new ArrayList<Integer>(source.slots);
      this.shopId = source.shopId;
      this.specialElement = source.specialElement;
      this.commandsOnClick = new ArrayList<String>(source.commandsOnClick);
      this.commandsOnClickConsole = new ArrayList<String>(source.commandsOnClickConsole);
      this.closeGuiOnClick = source.closeGuiOnClick;
   }

   public ShopManager.DirectoryEntryType getType() {
      return this.type;
   }

   public void setType(ShopManager.DirectoryEntryType type) {
      this.type = type;
   }

   public ItemStack getItem() {
      return this.item;
   }

   public void setItem(ItemStack item) {
      this.item = item;
   }

   /** @deprecated */
   @Deprecated
   public int getSlot() {
      return (Integer)this.slots.get(0);
   }

   public List<Integer> getSlots() {
      return this.slots;
   }

   /** @deprecated */
   @Deprecated
   public void setSlot(int slot) {
      this.slots.clear();
      this.slots.add(slot);
   }

   public void setSlots(List<Integer> slots) {
      this.slots = slots == null ? new ArrayList<Integer>() : slots;
   }

   public String getShopId() {
      return this.shopId;
   }

   public void setShopId(String shopId) {
      this.shopId = shopId;
   }

   public GuiSpecialElement getSpecialElement() {
      return this.specialElement;
   }

   public void setSpecialElement(GuiSpecialElement specialElement) {
      this.specialElement = specialElement;
   }

   public List<String> getCommandsOnClick() {
      return this.commandsOnClick;
   }

   public void setCommandsOnClick(List<String> commandsOnClick) {
      this.commandsOnClick = commandsOnClick == null ? new ArrayList<String>() : commandsOnClick;
   }

   public List<String> getCommandsOnClickConsole() {
      return this.commandsOnClickConsole;
   }

   public void setCommandsOnClickConsole(List<String> commandsOnClickConsole) {
      this.commandsOnClickConsole = commandsOnClickConsole == null ? new ArrayList<String>() : commandsOnClickConsole;
   }

   public boolean isCloseGuiOnClick() {
      return this.closeGuiOnClick;
   }

   public void setCloseGuiOnClick(boolean closeGuiOnClick) {
      this.closeGuiOnClick = closeGuiOnClick;
   }

   public void executeAllCommands(Player player) {
      for(String command : this.commandsOnClick) {
         this.scheduler.runAtEntity(player, ignored -> Bukkit.dispatchCommand(player, command.replace("%PLAYER%", player.getName())));
      }

      for(String command : this.commandsOnClickConsole) {
         this.scheduler.runNextTick(ignored -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("%PLAYER%", player.getName())));
      }

   }
}


