package com.zamin.zaminshop.gui.sell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFactory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SellGuiItemMoverTest {

   @Test
   void fillsEmptySellSlot() {
      ensureBukkitItemFactory();
      Inventory inventory = mockInventory();
      SellGuiSession session = new SellGuiSession(UUID.randomUUID(), UUID.randomUUID(), inventory, Collections.singleton(0), "", "");
      ItemStack item = new ItemStack(Material.STONE, 16);

      int leftover = SellGuiItemMover.addToSellSlots(inventory, session, item);

      assertEquals(0, leftover);
      assertNotNull(inventory.getItem(0));
      assertEquals(16, inventory.getItem(0).getAmount());
   }

   @Test
   void stacksIntoExistingSlotBeforeUsingNextSlot() {
      ensureBukkitItemFactory();
      Inventory inventory = mockInventory();
      ItemStack existing = mockStackingItem(48);
      inventory.setItem(0, existing);
      LinkedHashSet<Integer> slots = new LinkedHashSet<>();
      slots.add(0);
      slots.add(1);
      SellGuiSession session = new SellGuiSession(UUID.randomUUID(), UUID.randomUUID(), inventory, slots, "", "");
      ItemStack item = new ItemStack(Material.STONE, 32);

      int leftover = SellGuiItemMover.addToSellSlots(inventory, session, item);

      assertEquals(0, leftover);
      assertEquals(64, existing.getAmount());
      assertEquals(16, inventory.getItem(1).getAmount());
   }

   @Test
   void returnsLeftoverWhenSellSlotsAreFull() {
      ensureBukkitItemFactory();
      Inventory inventory = mockInventory();
      ItemStack existing = mockStackingItem(64);
      inventory.setItem(0, existing);
      SellGuiSession session = new SellGuiSession(UUID.randomUUID(), UUID.randomUUID(), inventory, Collections.singleton(0), "", "");
      ItemStack item = new ItemStack(Material.STONE, 10);

      int leftover = SellGuiItemMover.addToSellSlots(inventory, session, item);

      assertEquals(10, leftover);
      assertEquals(64, existing.getAmount());
   }

   private static Inventory mockInventory() {
      Inventory inventory = mock(Inventory.class);
      Map<Integer, ItemStack> contents = new HashMap<>();
      when(inventory.getItem(anyInt())).thenAnswer(invocation -> contents.get(invocation.getArgument(0)));
      doAnswer(invocation -> {
         Integer slot = invocation.getArgument(0);
         ItemStack item = invocation.getArgument(1);
         if (item == null) {
            contents.remove(slot);
         } else {
            contents.put(slot, item);
         }
         return null;
      }).when(inventory).setItem(anyInt(), org.mockito.ArgumentMatchers.any());
      return inventory;
   }

   private static ItemStack mockStackingItem(int amount) {
      ItemStack existing = mock(ItemStack.class);
      int[] currentAmount = new int[]{amount};
      when(existing.getType()).thenReturn(Material.STONE);
      when(existing.getAmount()).thenAnswer(invocation -> currentAmount[0]);
      when(existing.isSimilar(org.mockito.ArgumentMatchers.any(ItemStack.class))).thenReturn(true);
      doAnswer(invocation -> {
         currentAmount[0] = invocation.getArgument(0);
         return null;
      }).when(existing).setAmount(org.mockito.ArgumentMatchers.anyInt());
      return existing;
   }

   private static void ensureBukkitItemFactory() {
      if (Bukkit.getServer() != null) {
         return;
      }

      Server server = Mockito.mock(Server.class);
      ItemFactory itemFactory = Mockito.mock(ItemFactory.class);
      when(server.getItemFactory()).thenReturn(itemFactory);

      try {
         java.lang.reflect.Field field = Bukkit.class.getDeclaredField("server");
         field.setAccessible(true);
         field.set(null, server);
      } catch (ReflectiveOperationException exception) {
         throw new AssertionError(exception);
      }
   }
}
