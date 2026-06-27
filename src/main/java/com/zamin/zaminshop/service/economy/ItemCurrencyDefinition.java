package com.zamin.zaminshop.service.economy;

import com.zamin.zaminshop.util.ItemUtils;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

/**
 * Immutable definition of ZaminShop's inventory-backed currency.
 *
 * <p>Values are converted to integer atomic units at load time. Requiring a
 * denomination worth one atomic unit guarantees that change can always be
 * represented exactly.</p>
 */
public final class ItemCurrencyDefinition {
   private static final int MAX_DECIMAL_PLACES = 6;
   private static final long MAX_SAFE_DENOMINATION_VALUE = Long.MAX_VALUE / (36L * 64L);
   private final String displayName;
   private final int decimalPlaces;
   private final List<Denomination> denominations;

   ItemCurrencyDefinition(String displayName, int decimalPlaces, List<Denomination> denominations) {
      this.displayName = displayName;
      this.decimalPlaces = decimalPlaces;
      this.denominations = Collections.unmodifiableList(new ArrayList<Denomination>(denominations));
   }

   /**
    * Loads and validates an item currency from the main configuration.
    *
    * @param root main configuration root
    * @return validated currency definition
    * @throws IllegalArgumentException when the currency cannot operate safely
    */
   public static ItemCurrencyDefinition load(ConfigurationSection root) {
      return load(root, true);
   }

   /**
    * Validates currency structure and values without creating runtime items.
    *
    * @param root main configuration root
    * @throws IllegalArgumentException when the definition is unsafe
    */
   public static void validateConfiguration(ConfigurationSection root) {
      load(root, false);
   }

   private static ItemCurrencyDefinition load(ConfigurationSection root, boolean loadItems) {
      ConfigurationSection currency = root == null ? null : root.getConfigurationSection("providers.item");
      if (currency == null && root != null) {
         currency = root.getConfigurationSection("item-currency");
      }
      if (currency == null) {
         throw new IllegalArgumentException("item-currency section is missing");
      }

      int decimalPlaces = currency.getInt("decimal-places", 0);
      if (decimalPlaces < 0 || decimalPlaces > MAX_DECIMAL_PLACES) {
         throw new IllegalArgumentException("item-currency.decimal-places must be between 0 and " + MAX_DECIMAL_PLACES);
      }

      long unit = powerOfTen(decimalPlaces);
      String displayName = nonBlank(currency.getString("display-name"), "Coins");
      ConfigurationSection configuredDenominations = currency.getConfigurationSection("denominations");
      if (configuredDenominations == null || configuredDenominations.getKeys(false).isEmpty()) {
         throw new IllegalArgumentException("item-currency.denominations must contain at least one denomination");
      }

      List<Denomination> denominations = new ArrayList<Denomination>();
      for (String id : configuredDenominations.getKeys(false)) {
         ConfigurationSection denomination = configuredDenominations.getConfigurationSection(id);
         if (denomination == null) {
            throw new IllegalArgumentException("item-currency.denominations." + id + " must be a section");
         }

         long atomicValue = parseAtomicValue(denomination.get("value"), decimalPlaces, unit, "item-currency.denominations." + id + ".value");
         if (atomicValue > MAX_SAFE_DENOMINATION_VALUE) {
            throw new IllegalArgumentException("item-currency.denominations." + id + ".value is too large");
         }
         ConfigurationSection itemSection = denomination.getConfigurationSection("item");
         if (itemSection == null) {
            throw new IllegalArgumentException("item-currency.denominations." + id + ".item is missing");
         }

         if (loadItems) {
            ItemStack item;
            try {
               item = ItemUtils.loadItemStackFromSection(itemSection, "item-currency.denominations." + id + ".item");
            } catch (RuntimeException exception) {
               throw new IllegalArgumentException("item-currency.denominations." + id + ".item could not be loaded: " + safeMessage(exception), exception);
            }
            if (item == null || item.getType() == Material.AIR) {
               throw new IllegalArgumentException("item-currency.denominations." + id + ".item resolved to air");
            }

            item = item.clone();
            item.setAmount(1);
            for (Denomination existing : denominations) {
               if (existing.matches(item)) {
                  throw new IllegalArgumentException("item-currency.denominations." + id + ".item duplicates denomination '" + existing.getId() + "'");
               }
            }
            denominations.add(new Denomination(id, atomicValue, item));
         } else {
            denominations.add(new Denomination(id, atomicValue, new ItemStack(Material.STONE)));
         }
      }

      denominations.sort(Comparator.comparingLong(Denomination::getAtomicValue).reversed());
      if (denominations.get(denominations.size() - 1).getAtomicValue() != 1L) {
         throw new IllegalArgumentException("item-currency requires a denomination worth one atomic unit");
      }
      return new ItemCurrencyDefinition(displayName, decimalPlaces, denominations);
   }

   long toAtomicUnits(double amount) {
      if (!Double.isFinite(amount) || amount < 0.0D) {
         throw new IllegalArgumentException("currency amount is invalid");
      }
      try {
         return BigDecimal.valueOf(amount)
            .movePointRight(this.decimalPlaces)
            .setScale(0, RoundingMode.UNNECESSARY)
            .longValueExact();
      } catch (ArithmeticException exception) {
         throw new IllegalArgumentException("currency amount cannot be represented by the configured denominations", exception);
      }
   }

   double toDisplayValue(long atomicValue) {
      return BigDecimal.valueOf(atomicValue).movePointLeft(this.decimalPlaces).doubleValue();
   }

   String getDisplayName() {
      return this.displayName;
   }

   List<Denomination> getDenominations() {
      return this.denominations;
   }

   private static long parseAtomicValue(Object rawValue, int decimalPlaces, long unit, String path) {
      if (rawValue == null) {
         throw new IllegalArgumentException(path + " is missing");
      }
      try {
         BigDecimal value = new BigDecimal(String.valueOf(rawValue));
         if (value.signum() <= 0 || value.scale() > decimalPlaces) {
            throw new IllegalArgumentException(path + " must be positive and use at most " + decimalPlaces + " decimal places");
         }
         return value.multiply(BigDecimal.valueOf(unit)).setScale(0, RoundingMode.UNNECESSARY).longValueExact();
      } catch (NumberFormatException | ArithmeticException exception) {
         throw new IllegalArgumentException(path + " is not a valid currency value", exception);
      }
   }

   private static long powerOfTen(int decimalPlaces) {
      long value = 1L;
      for (int index = 0; index < decimalPlaces; index++) {
         value = Math.multiplyExact(value, 10L);
      }
      return value;
   }

   private static String nonBlank(String value, String fallback) {
      return value == null || value.trim().isEmpty() ? fallback : value.trim();
   }

   private static String safeMessage(RuntimeException exception) {
      return exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
   }

   /**
    * One exact item representation and its value in atomic currency units.
    */
   public static final class Denomination {
      private final String id;
      private final long atomicValue;
      private final ItemStack item;

      /**
       * Creates a denomination used by an item currency.
       *
       * @param id stable configuration identifier
       * @param atomicValue value in the currency's smallest unit
       * @param item exact item representation
       */
      public Denomination(String id, long atomicValue, ItemStack item) {
         if (id == null || id.trim().isEmpty() || atomicValue <= 0L || item == null || item.getType() == Material.AIR) {
            throw new IllegalArgumentException("Invalid item currency denomination");
         }
         this.id = id;
         this.atomicValue = atomicValue;
         this.item = item.clone();
         this.item.setAmount(1);
      }

      /**
       * Returns the stable configuration identifier.
       *
       * @return denomination ID
       */
      public String getId() {
         return this.id;
      }

      /**
       * Returns this denomination's value in the smallest currency unit.
       *
       * @return positive atomic value
       */
      public long getAtomicValue() {
         return this.atomicValue;
      }

      /**
       * Creates a stack preserving the denomination's configured metadata.
       *
       * @param amount stack amount
       * @return cloned denomination stack
       */
      public ItemStack createStack(int amount) {
         ItemStack stack = this.item.clone();
         stack.setAmount(amount);
         return stack;
      }

      /**
       * Checks exact Bukkit item identity while ignoring stack amount.
       *
       * @param candidate inventory item
       * @return whether the item is this denomination
       */
      public boolean matches(ItemStack candidate) {
         if (candidate == null || candidate.getType() == Material.AIR) {
            return false;
         }
         ItemStack normalized = candidate.clone();
         normalized.setAmount(1);
         return this.item.isSimilar(normalized);
      }
   }
}
