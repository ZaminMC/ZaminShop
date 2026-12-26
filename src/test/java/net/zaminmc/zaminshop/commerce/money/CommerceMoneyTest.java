package net.zaminmc.zaminshop.commerce.money;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the authoritative money type: commerce persistence must never lose
 * precision through floating-point. {@code CommerceMoney} stores integer minor
 * units and every conversion happens through an exact decimal representation.
 */
class CommerceMoneyTest {

   @Test
   void ofMinorKeepsScaleOnDecimalConversion() {
      CommerceMoney money = CommerceMoney.ofMinor(2550L, 2);

      assertEquals(2550L, money.getMinorUnits());
      assertEquals(2, money.getDecimalPlaces());
      assertEquals(new BigDecimal("25.50"), money.toBigDecimal());
      assertEquals(25.50D, money.toDouble(), 0.0D);
   }

   @Test
   void exactDoubleConversionIsExactAtConfiguredScale() {
      CommerceMoney money = CommerceMoney.exact(25.50D, 2);

      assertEquals(2550L, money.getMinorUnits());
   }

   @Test
   void floatingPointNoiseIsRejectedInsteadOfSilentlyRounded() {
      // 0.1 + 0.2 becomes 0.30000000000000004; its canonical decimal representation
      // carries more precision than the currency scale, so converting it must fail
      // loudly rather than rounding money silently.
      assertThrows(ArithmeticException.class, () -> CommerceMoney.exact(0.1D + 0.2D, 2));
      assertEquals(30L, CommerceMoney.exact(0.3D, 2).getMinorUnits(), "the exact decimal value converts cleanly");
   }

   @Test
   void exactRejectsAmountsBeyondConfiguredPrecisionInsteadOfRoundingSilently() {
      assertThrows(ArithmeticException.class, () -> CommerceMoney.exact(0.005D, 2));
      assertThrows(ArithmeticException.class, () -> CommerceMoney.exact(new BigDecimal("0.005"), 2));
   }

   @Test
   void exactRejectsNonFiniteDoubles() {
      assertThrows(IllegalArgumentException.class, () -> CommerceMoney.exact(Double.NaN, 2));
      assertThrows(IllegalArgumentException.class, () -> CommerceMoney.exact(Double.POSITIVE_INFINITY, 2));
   }

   @Test
   void addAndSubtractStayExact() {
      CommerceMoney base = CommerceMoney.ofMinor(1000L, 2);

      assertEquals(1500L, base.add(CommerceMoney.ofMinor(500L, 2)).getMinorUnits());
      assertEquals(250L, base.subtract(CommerceMoney.ofMinor(750L, 2)).getMinorUnits());
   }

   @Test
   void overflowAndUnderflowThrowInsteadOfWrapping() {
      CommerceMoney max = CommerceMoney.ofMinor(Long.MAX_VALUE, 2);
      CommerceMoney one = CommerceMoney.ofMinor(1L, 2);
      CommerceMoney min = CommerceMoney.ofMinor(Long.MIN_VALUE, 2);

      assertThrows(ArithmeticException.class, () -> max.add(one));
      assertThrows(ArithmeticException.class, () -> min.subtract(one));
   }

   @Test
   void operationsRequireTheSameScale() {
      CommerceMoney twoDecimals = CommerceMoney.ofMinor(100L, 2);
      CommerceMoney zeroDecimals = CommerceMoney.ofMinor(100L, 0);

      assertThrows(IllegalArgumentException.class, () -> twoDecimals.add(zeroDecimals));
      assertThrows(IllegalArgumentException.class, () -> twoDecimals.subtract(zeroDecimals));
      assertThrows(IllegalArgumentException.class, () -> twoDecimals.compareTo(zeroDecimals));
   }

   @Test
   void taxRoundsHalfUpInMinorUnits() {
      CommerceMoney price = CommerceMoney.ofMinor(1005L, 2);

      assertEquals(33L, price.tax(333).getMinorUnits(), "1005 * 333 / 10000 = 33.4665 -> 33 half-up");
      assertEquals(17L, CommerceMoney.ofMinor(334L, 2).tax(500).getMinorUnits(), "334 * 500 / 10000 = 16.7 -> 17 half-up");
   }

   @Test
   void taxRejectsRatesOutsideBasisPointRange() {
      CommerceMoney price = CommerceMoney.ofMinor(100L, 2);

      assertThrows(IllegalArgumentException.class, () -> price.tax(-1));
      assertThrows(IllegalArgumentException.class, () -> price.tax(10001));
   }

   @Test
   void signAndComparisonUseMinorUnits() {
      CommerceMoney positive = CommerceMoney.ofMinor(1L, 2);
      CommerceMoney zero = CommerceMoney.ofMinor(0L, 2);
      CommerceMoney negative = CommerceMoney.ofMinor(-1L, 2);

      assertFalse(positive.isNegative());
      assertFalse(positive.isZero());
      assertTrue(zero.isZero());
      assertTrue(negative.isNegative());
      assertTrue(positive.compareTo(zero) > 0);
      assertEquals(0, zero.compareTo(CommerceMoney.ofMinor(0L, 2)));
   }

   @Test
   void equalityIsScaleSensitive() {
      assertEquals(CommerceMoney.ofMinor(100L, 2), CommerceMoney.ofMinor(100L, 2));
      assertTrue(!CommerceMoney.ofMinor(100L, 2).equals(CommerceMoney.ofMinor(100L, 0)));
   }
}
