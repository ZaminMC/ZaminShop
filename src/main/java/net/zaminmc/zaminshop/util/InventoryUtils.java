package net.zaminmc.zaminshop.util;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.common.support.ZaminInventoryHolder;
import net.zaminmc.zaminshop.service.player.PlayerData;
import com.tcoded.folialib.impl.PlatformScheduler;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class InventoryUtils {
   private static final int PLAYER_STORAGE_SIZE = 36;
   private static final int ARMOR_START_SLOT = 36;
   private static final int ARMOR_END_SLOT = 39;
   private static final int OFFHAND_SLOT = 40;

   private static PlatformScheduler scheduler = ZaminShopPlugin.scheduler();

   public static boolean compareInventories(Inventory firstInventory, Inventory secondInventory) {
      if (firstInventory == null || secondInventory == null) {
         return false;
      }

      return compareInventoriesInternal(firstInventory, secondInventory);
   }

   private static boolean compareInventoriesInternal(Inventory firstInventory, Inventory secondInventory) {
      if (firstInventory == secondInventory) {
         return true;
      }

      if (firstInventory == null || secondInventory == null) {
         return false;
      }

      return firstInventory.getType() == secondInventory.getType()
            && firstInventory.getHolder() instanceof ZaminInventoryHolder
            && secondInventory.getHolder() instanceof ZaminInventoryHolder
            && firstInventory.getHolder() == secondInventory.getHolder();
   }

   /**
    * Opens a ZaminShop-built inventory (sell GUI, currency selection) and
    * records it as the player's open menu. Engine menus track themselves
    * through {@code ShopManager} instead.
    */
   public static void openInventory(Player player, PlayerData playerData, Inventory inventory, String menuId) {
      if (player == null || playerData == null || inventory == null) {
         return;
      }

      playerData.setSwitchingGui(true);
      if (inventory.getHolder() instanceof ZaminInventoryHolder) {
         ((ZaminInventoryHolder) inventory.getHolder()).bindSession(player.getUniqueId(), menuId);
      }

      runTaskSynchronously(player, () -> {
         player.openInventory(inventory);
         playerData.setOpenMenuId(menuId);
      });

      ZaminShopPlugin.scheduler().runAtEntityLater(player, ignored -> {
         if (player.isOnline() && menuId.equals(playerData.getOpenMenuId())) {
            playerData.setSwitchingGui(false);
         }
      }, 2L);
   }

   public static void updateInventory(Player player, PlayerData playerData) {
      runTaskSynchronously(player, () -> {
         if (player != null && !playerData.hasOpenMenu()) {
            player.updateInventory();
         }
      });
   }

   private static void runTaskSynchronously(Player player, Runnable task) {
      scheduler.runAtEntityLater(player, task, 1L);
   }

   public static boolean canPlayerCarryItem(Player player, ItemStack itemStack, boolean checkMaterial, boolean checkDurability, boolean checkName, boolean checkLore, boolean checkEnchantments, int maxStackSize) {
      int remainingAmount = itemStack.getAmount();

      for (int slot = 0; slot < PLAYER_STORAGE_SIZE; slot++) {
         if (remainingAmount <= 0) {
            return true;
         }

         ItemStack inventoryItem = player.getInventory().getItem(slot);
         if (inventoryItem != null && inventoryItem.getType() != Material.AIR) {
            if (ItemUtils.compareItemStacksForStacking(inventoryItem, itemStack)) {
               remainingAmount -= Math.max(0, maxStackSize - inventoryItem.getAmount());
            }
         } else {
            remainingAmount -= maxStackSize;
         }
      }

      return remainingAmount <= 0;
   }

   public static int getPlayersItemAmount(Player player, ItemStack itemStack, boolean checkMaterial, boolean checkDurability, boolean checkName, boolean checkLore, boolean checkEnchantments, boolean skipArmor, boolean skipOffhand) {
      int amount = 0;

      for (int slot = 0; slot < player.getInventory().getSize(); slot++) {
         if ((!skipArmor || slot < ARMOR_START_SLOT || slot > ARMOR_END_SLOT) && (!skipOffhand || slot != OFFHAND_SLOT)) {
            ItemStack inventoryItem = player.getInventory().getItem(slot);
            if (ItemUtils.compareItemStacks(inventoryItem, itemStack, checkMaterial, checkDurability, checkName, checkLore, checkEnchantments)) {
               amount += inventoryItem.getAmount();
            }
         }
      }

      return amount;
   }

   public static int getPlayersItemAmountIgnoringDisplayText(Player player, ItemStack itemStack, boolean checkMaterial, boolean checkDurability, boolean checkName, boolean checkLore, boolean checkEnchantments, boolean skipArmor, boolean skipOffhand) {
      int amount = 0;

      for (int slot = 0; slot < player.getInventory().getSize(); slot++) {
         if ((!skipArmor || slot < ARMOR_START_SLOT || slot > ARMOR_END_SLOT) && (!skipOffhand || slot != OFFHAND_SLOT)) {
            ItemStack inventoryItem = player.getInventory().getItem(slot);
            if (ItemUtils.compareItemStacksIgnoringDisplayText(inventoryItem, itemStack, checkMaterial, checkDurability, checkName, checkLore, checkEnchantments, true)) {
               amount += inventoryItem.getAmount();
            }
         }
      }

      return amount;
   }

   public static int getPlayersItemAmountInHand(Player player, ItemStack itemStack, boolean checkMaterial, boolean checkDurability, boolean checkName, boolean checkLore, boolean checkEnchantments) {
      ItemStack itemInHand = getItemInPlayersMainHand(player);
      return !ItemUtils.compareItemStacks(itemInHand, itemStack, checkMaterial, checkDurability, checkName, checkLore, checkEnchantments)
            ? 0
            : itemInHand.getAmount();
   }

   public static void removeItemFromPlayer(Player player, ItemStack itemStack, int amount, boolean checkMaterial, boolean checkDurability, boolean checkName, boolean checkLore, boolean checkEnchantments) {
      removeItemFromPlayerExact(player, itemStack, amount, checkMaterial, checkDurability, checkName, checkLore, checkEnchantments);
   }

   public static int removeItemFromPlayerExact(Player player, ItemStack itemStack, int amount, boolean checkMaterial, boolean checkDurability, boolean checkName, boolean checkLore, boolean checkEnchantments) {
      return removeItemFromPlayerExact(player, itemStack, amount, checkMaterial, checkDurability, checkName, checkLore, checkEnchantments, false, false);
   }

   public static int removeItemFromPlayerExact(Player player, ItemStack itemStack, int amount, boolean checkMaterial, boolean checkDurability, boolean checkName, boolean checkLore, boolean checkEnchantments, boolean skipArmor, boolean skipOffhand) {
      int remainingAmount = amount;

      for (int slot = 0; slot < player.getInventory().getSize(); slot++) {
         if ((skipArmor && slot >= ARMOR_START_SLOT && slot <= ARMOR_END_SLOT) || (skipOffhand && slot == OFFHAND_SLOT)) {
            continue;
         }
         ItemStack inventoryItem = player.getInventory().getItem(slot);
         if (ItemUtils.compareItemStacks(inventoryItem, itemStack, checkMaterial, checkDurability, checkName, checkLore, checkEnchantments)) {
            if (remainingAmount >= inventoryItem.getAmount()) {
               player.getInventory().clear(slot);
               remainingAmount -= inventoryItem.getAmount();
            } else {
               if (remainingAmount <= 0) {
                  break;
               }

               inventoryItem.setAmount(inventoryItem.getAmount() - remainingAmount);
               remainingAmount = 0;
            }
         }
      }

      player.updateInventory();
      return amount - remainingAmount;
   }

   public static int removeItemFromPlayerExactIgnoringDisplayText(Player player, ItemStack itemStack, int amount, boolean checkMaterial, boolean checkDurability, boolean checkName, boolean checkLore, boolean checkEnchantments, boolean skipArmor, boolean skipOffhand) {
      int remainingAmount = amount;

      for (int slot = 0; slot < player.getInventory().getSize(); slot++) {
         if ((skipArmor && slot >= ARMOR_START_SLOT && slot <= ARMOR_END_SLOT) || (skipOffhand && slot == OFFHAND_SLOT)) {
            continue;
         }

         ItemStack inventoryItem = player.getInventory().getItem(slot);
         if (ItemUtils.compareItemStacksIgnoringDisplayText(inventoryItem, itemStack, checkMaterial, checkDurability, checkName, checkLore, checkEnchantments, true)) {
            if (remainingAmount >= inventoryItem.getAmount()) {
               player.getInventory().clear(slot);
               remainingAmount -= inventoryItem.getAmount();
            } else {
               if (remainingAmount <= 0) {
                  break;
               }

               inventoryItem.setAmount(inventoryItem.getAmount() - remainingAmount);
               remainingAmount = 0;
            }
         }
      }

      player.updateInventory();
      return amount - remainingAmount;
   }

   public static void removeItemFromPlayersHand(Player player, ItemStack itemStack, int amount, boolean checkMaterial, boolean checkDurability, boolean checkName, boolean checkLore, boolean checkEnchantments) {
      removeItemFromPlayersHandExact(player, itemStack, amount, checkMaterial, checkDurability, checkName, checkLore, checkEnchantments);
   }

   public static int removeItemFromPlayersHandExact(Player player, ItemStack itemStack, int amount, boolean checkMaterial, boolean checkDurability, boolean checkName, boolean checkLore, boolean checkEnchantments) {
      ItemStack itemInHand = getItemInPlayersMainHand(player);
      if (ItemUtils.compareItemStacks(itemInHand, itemStack, checkMaterial, checkDurability, checkName, checkLore, checkEnchantments)) {
         int removedAmount = Math.min(amount, itemInHand.getAmount());
         if (amount >= itemInHand.getAmount()) {
            setItemInPlayersMainHand(player, null);
         } else {
            itemInHand.setAmount(itemInHand.getAmount() - amount);
            setItemInPlayersMainHand(player, itemInHand);
         }

         player.updateInventory();
         return removedAmount;
      }

      return 0;
   }

   public static void addItemToInventory(Player player, ItemStack itemStack, int amountPerStack) {
      addItemToInventoryExact(player, itemStack, amountPerStack);
   }

   public static int addItemToInventoryExact(Player player, ItemStack itemStack, int amountPerStack) {
      int remainingAmount = itemStack.getAmount();
      ItemStack stackToAdd = itemStack.clone();
      stackToAdd.setAmount(amountPerStack);

      for (int slot = 0; slot < player.getInventory().getSize(); slot++) {
         if (remainingAmount < 1) {
            return 0;
         }

         ItemStack inventoryItem = player.getInventory().getItem(slot);
         if (inventoryItem != null && inventoryItem.getType() != Material.AIR) {
            if (ItemUtils.compareItemStacksForStacking(inventoryItem, itemStack)) {
               int transferableAmount = Math.min(Math.max(0, amountPerStack - inventoryItem.getAmount()), remainingAmount);
               if (transferableAmount > 0) {
                  ItemStack mergedItem = inventoryItem.clone();
                  mergedItem.setAmount(mergedItem.getAmount() + transferableAmount);
                  player.getInventory().setItem(slot, mergedItem);
                  remainingAmount -= transferableAmount;
               }
            }
         } else {
            if (remainingAmount < amountPerStack) {
               stackToAdd.setAmount(remainingAmount);
               player.getInventory().setItem(slot, stackToAdd.clone());
               player.updateInventory();
               return 0;
            }

            player.getInventory().setItem(slot, stackToAdd.clone());
            remainingAmount -= amountPerStack;
         }
      }

      player.updateInventory();
      return remainingAmount;
   }

   public static int countEmptyInventorySlots(Player player) {
      int emptySlots = 0;

      for (int slot = 0; slot < PLAYER_STORAGE_SIZE; slot++) {
         ItemStack inventoryItem = player.getInventory().getItem(slot);
         if (inventoryItem == null || inventoryItem.getType() == Material.AIR) {
            emptySlots++;
         }
      }

      return emptySlots;
   }

   public static int getCarryCapacity(Player player, ItemStack itemStack, int maxStackSize) {
      if (player == null || itemStack == null || itemStack.getType() == null || itemStack.getType() == Material.AIR) {
         return 0;
      }

      int stackLimit = Math.max(1, maxStackSize);
      int capacity = 0;

      for (int slot = 0; slot < PLAYER_STORAGE_SIZE; slot++) {
         ItemStack inventoryItem = player.getInventory().getItem(slot);
         if (inventoryItem == null || inventoryItem.getType() == Material.AIR) {
            capacity += stackLimit;
            continue;
         }

         if (ItemUtils.compareItemStacksForStacking(inventoryItem, itemStack)) {
            capacity += Math.max(0, stackLimit - inventoryItem.getAmount());
         }
      }

      return Math.max(0, capacity);
   }

   public static ItemStack getItemInPlayersMainHand(Player player) {
      return NmsUtils.isNmsVersionLowerThan(NmsVersion.v1_9) ? player.getItemInHand() : player.getInventory().getItemInMainHand();
   }

   public static void setItemInPlayersMainHand(Player player, ItemStack itemStack) {
      if (NmsUtils.isNmsVersionLowerThan(NmsVersion.v1_9)) {
         player.setItemInHand(itemStack);
      } else {
         player.getInventory().setItemInMainHand(itemStack);
      }
   }

   /**
    * Offhand access for 1.9+; legacy servers have no offhand, so these return
    * empty/no-op instead.
    */
   public static ItemStack getItemInPlayersOffHand(Player player) {
      return NmsUtils.isNmsVersionLowerThan(NmsVersion.v1_9) ? null : player.getInventory().getItemInOffHand();
   }

   public static void setItemInPlayersOffHand(Player player, ItemStack itemStack) {
      if (NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9)) {
         player.getInventory().setItemInOffHand(itemStack);
      }
   }

   public static ItemStack[] cloneInventoryContents(Player player) {
      return cloneItemStackArray(player.getInventory().getContents());
   }

   public static void restoreInventoryContents(Player player, ItemStack[] contents) {
      player.getInventory().setContents(cloneItemStackArray(contents));
      player.updateInventory();
   }

   public static ItemStack[] cloneItemStackArray(ItemStack[] contents) {
      ItemStack[] clonedContents = new ItemStack[contents.length];

      for (int slot = 0; slot < contents.length; slot++) {
         clonedContents[slot] = contents[slot] == null ? null : contents[slot].clone();
      }

      return clonedContents;
   }
}
