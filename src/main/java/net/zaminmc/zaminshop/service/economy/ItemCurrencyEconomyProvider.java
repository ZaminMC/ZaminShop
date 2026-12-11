package net.zaminmc.zaminshop.service.economy;

import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.service.economy.ItemCurrencyDefinition.Denomination;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/**
 * Built-in economy backed by exact item denominations in player storage.
 *
 * <p>Every mutation is planned against a snapshot before inventory contents are
 * changed. Armor, off-hand slots, ender chests, nested containers, and cursor
 * items are deliberately excluded.</p>
 */
public final class ItemCurrencyEconomyProvider extends EconomyProvider {
   private static final int STORAGE_SLOTS = 36;
   private final ItemCurrencyDefinition definition;

   /**
    * Creates a provider from a validated currency definition.
    *
    * @param definition physical currency rules
    */
   public ItemCurrencyEconomyProvider(ItemCurrencyDefinition definition) {
      if (definition == null) {
         throw new IllegalArgumentException("Item currency definition is required");
      }
      this.definition = definition;
      this.currencySuffix = " " + definition.getDisplayName();
   }

   @Override
   public String getName() {
      return "ItemCurrency";
   }

   @Override
   public double getBalance(Player player) {
      if (player == null || player.getInventory() == null) {
         return 0.0D;
      }
      return this.definition.toDisplayValue(this.countAtomicValue(this.snapshot(player.getInventory())));
   }

   @Override
   protected void depositInternal(Player player, double amount) {
      this.applyBalanceChange(player, this.definition.toAtomicUnits(amount));
   }

   @Override
   protected void withdrawInternal(Player player, double amount) {
      this.applyBalanceChange(player, -this.definition.toAtomicUnits(amount));
   }

   private void applyBalanceChange(Player player, long atomicDelta) {
      if (atomicDelta == 0L) {
         return;
      }

      PlayerInventory inventory = player.getInventory();
      ItemStack[] before = this.snapshot(inventory);
      long currentValue = this.countAtomicValue(before);
      long targetValue;
      try {
         targetValue = Math.addExact(currentValue, atomicDelta);
      } catch (ArithmeticException exception) {
         throw new IllegalStateException("Item currency balance overflow", exception);
      }
      if (targetValue < 0L) {
         throw new IllegalStateException("Insufficient item currency");
      }

      ItemStack[] planned = this.planInventory(before, targetValue);
      if (planned == null) {
         throw new IllegalStateException("Insufficient inventory space for item currency");
      }
      this.commit(inventory, before, planned);
   }

   private ItemStack[] planInventory(ItemStack[] before, long targetValue) {
      ItemStack[] planned = cloneContents(before);
      for (int slot = 0; slot < planned.length; slot++) {
         if (this.findDenomination(planned[slot]) != null) {
            planned[slot] = null;
         }
      }

      long remaining = targetValue;
      for (Denomination denomination : this.definition.getDenominations()) {
         long itemCount = remaining / denomination.getAtomicValue();
         remaining %= denomination.getAtomicValue();
         while (itemCount > 0L) {
            int slot = firstEmptySlot(planned);
            if (slot < 0) {
               return null;
            }

            ItemStack sample = denomination.createStack(1);
            int stackAmount = (int)Math.min(itemCount, Math.max(1, sample.getMaxStackSize()));
            planned[slot] = denomination.createStack(stackAmount);
            itemCount -= stackAmount;
         }
      }
      return remaining == 0L ? planned : null;
   }

   private long countAtomicValue(ItemStack[] contents) {
      long total = 0L;
      for (ItemStack stack : contents) {
         Denomination denomination = this.findDenomination(stack);
         if (denomination == null) {
            continue;
         }
         try {
            total = Math.addExact(total, Math.multiplyExact(denomination.getAtomicValue(), stack.getAmount()));
         } catch (ArithmeticException exception) {
            throw new IllegalStateException("Item currency balance exceeds supported range", exception);
         }
      }
      return total;
   }

   private Denomination findDenomination(ItemStack stack) {
      if (stack == null || stack.getType() == Material.AIR) {
         return null;
      }
      for (Denomination denomination : this.definition.getDenominations()) {
         if (denomination.matches(stack)) {
            return denomination;
         }
      }
      return null;
   }

   private ItemStack[] snapshot(PlayerInventory inventory) {
      ItemStack[] snapshot = new ItemStack[STORAGE_SLOTS];
      for (int slot = 0; slot < STORAGE_SLOTS; slot++) {
         ItemStack item = inventory.getItem(slot);
         snapshot[slot] = item == null ? null : item.clone();
      }
      return snapshot;
   }

   private void commit(PlayerInventory inventory, ItemStack[] before, ItemStack[] planned) {
      try {
         for (int slot = 0; slot < STORAGE_SLOTS; slot++) {
            inventory.setItem(slot, planned[slot] == null ? null : planned[slot].clone());
         }
      } catch (Throwable error) {
         try {
            for (int slot = 0; slot < STORAGE_SLOTS; slot++) {
               inventory.setItem(slot, before[slot] == null ? null : before[slot].clone());
            }
         } catch (Throwable rollbackError) {
            error.addSuppressed(rollbackError);
         }
         throw new IllegalStateException("Could not commit item currency inventory change", error);
      }
   }

   private static ItemStack[] cloneContents(ItemStack[] contents) {
      ItemStack[] clone = new ItemStack[contents.length];
      for (int index = 0; index < contents.length; index++) {
         clone[index] = contents[index] == null ? null : contents[index].clone();
      }
      return clone;
   }

   private static int firstEmptySlot(ItemStack[] contents) {
      for (int slot = 0; slot < contents.length; slot++) {
         if (contents[slot] == null || contents[slot].getType() == Material.AIR) {
            return slot;
         }
      }
      return -1;
   }
}
