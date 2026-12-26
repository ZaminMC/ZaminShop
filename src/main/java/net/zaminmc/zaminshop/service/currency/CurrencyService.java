package net.zaminmc.zaminshop.service.currency;

import java.math.BigDecimal;
import java.math.RoundingMode;
import net.zaminmc.zaminshop.config.Settings;

public final class CurrencyService {
   private CurrencyService() {
   }

   public static CurrencyValue normalizePrice(double value) {
      return normalize(value, true);
   }

   public static CurrencyValue normalizeTransactionPrice(double value, boolean payout) {
      BigDecimal decimal;

      try {
         decimal = BigDecimal.valueOf(value);
      } catch (NumberFormatException exception) {
         return CurrencyValue.invalid("value could not be converted safely");
      }

      return normalize(value, true, resolveTransactionRoundingMode(decimal, payout), false);
   }

   public static CurrencyValue normalizeBalance(double value) {
      if (!Settings.currencySafetyEnabled) {
         return CurrencyValue.valid(value);
      } else if (!Settings.currencySafetyNormalizePlayerBalancesForChecks && Double.isFinite(value)) {
         return CurrencyValue.valid(Math.max(value, 0.0D));
      } else {
         return normalize(value, false);
      }
   }

   public static boolean hasEnough(double normalizedBalance, double normalizedPrice) {
      return BigDecimal.valueOf(normalizedBalance).compareTo(BigDecimal.valueOf(normalizedPrice)) >= 0;
   }

   private static CurrencyValue normalize(double value, boolean transactionValue) {
      return normalize(value, transactionValue, RoundingMode.HALF_UP, Settings.currencySafetyRejectPricesWithTooManyDecimals);
   }

   private static CurrencyValue normalize(double value, boolean transactionValue, RoundingMode roundingMode, boolean rejectExcessPrecision) {
      if (!Settings.currencySafetyEnabled) {
         return CurrencyValue.valid(value);
      } else if (isNegativeZero(value)) {
         return CurrencyValue.invalid("negative zero is not allowed");
      } else if (Settings.currencySafetyBlockNaNInfinity && !Double.isFinite(value)) {
         return CurrencyValue.invalid("value is not finite");
      } else {
         BigDecimal decimal;

         try {
            decimal = BigDecimal.valueOf(value);
         } catch (NumberFormatException exception) {
            return CurrencyValue.invalid("value could not be converted safely");
         }

         if (transactionValue && decimal.signum() < 0) {
            return CurrencyValue.invalid("value cannot be negative");
         } else if (!transactionValue && decimal.signum() < 0) {
            decimal = BigDecimal.ZERO;
         }

         if (rejectExcessPrecision && decimal.scale() > Settings.currencySafetyDecimalPlaces) {
            return CurrencyValue.invalid("value has more than " + Settings.currencySafetyDecimalPlaces + " decimal places");
         }

         decimal = decimal.setScale(Settings.currencySafetyDecimalPlaces, roundingMode);
         BigDecimal maximum = BigDecimal.valueOf(Settings.currencySafetyMaxTransactionValue);
         if (transactionValue && decimal.signum() > 0 && decimal.compareTo(BigDecimal.valueOf(Settings.currencySafetyMinimumTransactionValue)) < 0) {
            return CurrencyValue.invalid("value is below the minimum transaction value");
         } else if (decimal.compareTo(maximum) > 0) {
            return CurrencyValue.invalid("value exceeds the configured maximum");
         } else {
            return CurrencyValue.valid(decimal.doubleValue());
         }
      }
   }

   private static boolean isNegativeZero(double value) {
      return Double.doubleToRawLongBits(value) == Double.doubleToRawLongBits(-0.0D);
   }

   private static RoundingMode resolveTransactionRoundingMode(BigDecimal decimal, boolean payout) {
      if (payout) {
         return RoundingMode.DOWN;
      }

      int extraPrecision = Math.max(0, decimal.scale() - Settings.currencySafetyDecimalPlaces);
      return extraPrecision > 1 ? RoundingMode.UP : RoundingMode.HALF_UP;
   }

   public static final class CurrencyValue {
      private final boolean valid;
      private final double value;
      private final String reason;

      private CurrencyValue(boolean valid, double value, String reason) {
         this.valid = valid;
         this.value = value;
         this.reason = reason;
      }

      public static CurrencyValue valid(double value) {
         return new CurrencyValue(true, value, (String)null);
      }

      public static CurrencyValue invalid(String reason) {
         return new CurrencyValue(false, 0.0D, reason);
      }

      public boolean isValid() {
         return this.valid;
      }

      public double getValue() {
         return this.value;
      }

      public String getReason() {
         return this.reason;
      }
   }
}
