package net.zaminmc.zaminshop.commerce.money;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Immutable currency value stored as integer minor units.
 *
 * <p>Commerce persistence never uses floating-point values as an authority.
 * Conversion to {@code double} exists only for compatibility with legacy
 * economy provider APIs.</p>
 */
public final class CommerceMoney implements Comparable<CommerceMoney> {
   private final long minorUnits;
   private final int decimalPlaces;

   private CommerceMoney(long minorUnits, int decimalPlaces) {
      if (decimalPlaces < 0 || decimalPlaces > 8) {
         throw new IllegalArgumentException("decimalPlaces must be between 0 and 8");
      }
      this.minorUnits = minorUnits;
      this.decimalPlaces = decimalPlaces;
   }

   /**
    * Creates a value from already-normalized minor units.
    *
    * @param minorUnits integer minor units
    * @param decimalPlaces currency precision
    * @return immutable money value
    */
   public static CommerceMoney ofMinor(long minorUnits, int decimalPlaces) {
      return new CommerceMoney(minorUnits, decimalPlaces);
   }

   /**
    * Converts a decimal amount to exact minor units.
    *
    * @param amount decimal amount
    * @param decimalPlaces currency precision
    * @return exact money value
    * @throws ArithmeticException when the amount exceeds the configured
    * precision or supported range
    */
   public static CommerceMoney exact(BigDecimal amount, int decimalPlaces) {
      if (amount == null) {
         throw new IllegalArgumentException("amount is required");
      }
      long minor = amount.movePointRight(decimalPlaces).setScale(0, RoundingMode.UNNECESSARY).longValueExact();
      return new CommerceMoney(minor, decimalPlaces);
   }

   /**
    * Converts a legacy double through its canonical decimal representation.
    *
    * @param amount legacy provider amount
    * @param decimalPlaces currency precision
    * @return exact money value
    */
   public static CommerceMoney exact(double amount, int decimalPlaces) {
      if (!Double.isFinite(amount)) {
         throw new IllegalArgumentException("amount must be finite");
      }
      return exact(BigDecimal.valueOf(amount), decimalPlaces);
   }

   public long getMinorUnits() {
      return this.minorUnits;
   }

   public int getDecimalPlaces() {
      return this.decimalPlaces;
   }

   public BigDecimal toBigDecimal() {
      return BigDecimal.valueOf(this.minorUnits, this.decimalPlaces);
   }

   public double toDouble() {
      return this.toBigDecimal().doubleValue();
   }

   public boolean isNegative() {
      return this.minorUnits < 0L;
   }

   public boolean isZero() {
      return this.minorUnits == 0L;
   }

   public CommerceMoney add(CommerceMoney other) {
      this.requireSameScale(other);
      return new CommerceMoney(Math.addExact(this.minorUnits, other.minorUnits), this.decimalPlaces);
   }

   public CommerceMoney subtract(CommerceMoney other) {
      this.requireSameScale(other);
      return new CommerceMoney(Math.subtractExact(this.minorUnits, other.minorUnits), this.decimalPlaces);
   }

   /**
    * Calculates tax in basis points using half-up rounding.
    *
    * @param basisPoints tax rate where 100 basis points equals one percent
    * @return tax amount
    */
   public CommerceMoney tax(int basisPoints) {
      if (basisPoints < 0 || basisPoints > 10000) {
         throw new IllegalArgumentException("basisPoints must be between 0 and 10000");
      }
      BigDecimal tax = BigDecimal.valueOf(this.minorUnits)
         .multiply(BigDecimal.valueOf(basisPoints))
         .divide(BigDecimal.valueOf(10000L), 0, RoundingMode.HALF_UP);
      return new CommerceMoney(tax.longValueExact(), this.decimalPlaces);
   }

   @Override
   public int compareTo(CommerceMoney other) {
      this.requireSameScale(other);
      return Long.compare(this.minorUnits, other.minorUnits);
   }

   private void requireSameScale(CommerceMoney other) {
      if (other == null || this.decimalPlaces != other.decimalPlaces) {
         throw new IllegalArgumentException("Money values use different decimal places");
      }
   }

   @Override
   public boolean equals(Object object) {
      if (this == object) {
         return true;
      }
      if (!(object instanceof CommerceMoney)) {
         return false;
      }
      CommerceMoney other = (CommerceMoney)object;
      return this.minorUnits == other.minorUnits && this.decimalPlaces == other.decimalPlaces;
   }

   @Override
   public int hashCode() {
      int result = Long.hashCode(this.minorUnits);
      return 31 * result + this.decimalPlaces;
   }

   @Override
   public String toString() {
      return this.toBigDecimal().toPlainString();
   }
}
