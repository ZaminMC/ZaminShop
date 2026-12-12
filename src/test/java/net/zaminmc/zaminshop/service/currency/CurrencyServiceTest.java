package net.zaminmc.zaminshop.service.currency;

import net.zaminmc.zaminshop.config.Settings;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CurrencyServiceTest {
   @BeforeEach
   void setUp() {
      Settings.currencySafetyEnabled = true;
      Settings.currencySafetyRejectPricesWithTooManyDecimals = true;
      Settings.currencySafetyNormalizePlayerBalancesForChecks = true;
      Settings.currencySafetyBlockNaNInfinity = true;
      Settings.currencySafetyDecimalPlaces = 2;
      Settings.currencySafetyMinimumTransactionValue = 0.01D;
      Settings.currencySafetyMaxTransactionValue = 1.0E12D;
   }

   @Test
   void normalizePriceRejectsTinyValue() {
      CurrencyService.CurrencyValue result = CurrencyService.normalizePrice(0.0000000000000001D);
      assertFalse(result.isValid());
   }

   @Test
   void normalizePriceRejectsNonFiniteValues() {
      assertFalse(CurrencyService.normalizePrice(Double.NaN).isValid());
      assertFalse(CurrencyService.normalizePrice(Double.POSITIVE_INFINITY).isValid());
   }

   @Test
   void normalizePriceRejectsNegativeZero() {
      assertFalse(CurrencyService.normalizePrice(-0.0D).isValid());
   }

   @Test
   void normalizePriceRejectsExcessPrecision() {
      assertFalse(CurrencyService.normalizePrice(444.999999999999D).isValid());
   }

   @Test
   void normalizeTransactionPriceRoundsBuysHalfUpToTwoDecimals() {
      CurrencyService.CurrencyValue result = CurrencyService.normalizeTransactionPrice(25.245D, false);
      assertTrue(result.isValid());
      assertEquals(25.25D, result.getValue());

      result = CurrencyService.normalizeTransactionPrice(13.451D, false);
      assertTrue(result.isValid());
      assertEquals(13.45D, result.getValue());

      result = CurrencyService.normalizeTransactionPrice(24.6125D, false);
      assertTrue(result.isValid());
      assertEquals(24.62D, result.getValue());
   }

   @Test
   void normalizeTransactionPriceRoundsSellsDownToTwoDecimals() {
      CurrencyService.CurrencyValue result = CurrencyService.normalizeTransactionPrice(25.249D, true);
      assertTrue(result.isValid());
      assertEquals(25.24D, result.getValue());

      result = CurrencyService.normalizeTransactionPrice(13.451D, true);
      assertTrue(result.isValid());
      assertEquals(13.45D, result.getValue());

      result = CurrencyService.normalizeTransactionPrice(24.6199D, true);
      assertTrue(result.isValid());
      assertEquals(24.61D, result.getValue());
   }

   @Test
   void normalizeBalanceDoesNotRoundIntoAffordability() {
      CurrencyService.CurrencyValue balance = CurrencyService.normalizeBalance(14.4300000000000001D);
      CurrencyService.CurrencyValue price = CurrencyService.normalizePrice(14.44D);
      assertTrue(balance.isValid());
      assertTrue(price.isValid());
      assertEquals(14.43D, balance.getValue());
      assertFalse(CurrencyService.hasEnough(balance.getValue(), price.getValue()));
   }

   @Test
   void transactionPriceRejectsNegativeValues() {
      assertFalse(CurrencyService.normalizeTransactionPrice(-5.0D, false).isValid(), "charges cannot be negative");
      assertFalse(CurrencyService.normalizeTransactionPrice(-5.0D, true).isValid(), "payouts cannot be negative");
      assertFalse(CurrencyService.normalizeTransactionPrice(-0.0D, false).isValid(), "negative zero is rejected for charges too");
   }

   @Test
   void subMinorUnitPricesNormalizeToZeroInsteadOfBeingRejected() {
      // The transaction path rounds first (reject-excess-precision is off for
      // computed prices) and the minimum-value guard only applies to values
      // that still carry a non-zero amount after rounding.
      CurrencyService.CurrencyValue charge = CurrencyService.normalizeTransactionPrice(0.001D, false);
      assertTrue(charge.isValid());
      assertEquals(0.0D, charge.getValue(), "0.001 rounds to one-cent scale as 0.00: no charge, no rejection");

      CurrencyService.CurrencyValue payout = CurrencyService.normalizeTransactionPrice(0.009999D, true);
      assertTrue(payout.isValid());
      assertEquals(0.0D, payout.getValue(), "a payout rounding below one minor unit pays nothing");

      CurrencyService.CurrencyValue roundedUp = CurrencyService.normalizeTransactionPrice(0.006D, false);
      assertTrue(roundedUp.isValid());
      assertEquals(0.01D, roundedUp.getValue(), "HALF_UP lifts values at half a minor unit to the minimum");
   }

   @Test
   void transactionPriceAcceptsTheExactMinimum() {
      CurrencyService.CurrencyValue result = CurrencyService.normalizeTransactionPrice(0.01D, false);
      assertTrue(result.isValid());
      assertEquals(0.01D, result.getValue());
   }

   @Test
   void transactionPriceRejectsValuesAboveTheMaximum() {
      assertFalse(CurrencyService.normalizeTransactionPrice(2.0E12D, false).isValid(), "above the 1.0E12 maximum");
      assertFalse(CurrencyService.normalizeTransactionPrice(2.0E12D, true).isValid());
   }

   @Test
   void chargesWithMoreThanOneExtraDecimalRoundUp() {
      CurrencyService.CurrencyValue result = CurrencyService.normalizeTransactionPrice(0.011001D, false);
      assertTrue(result.isValid());
      assertEquals(0.02D, result.getValue(), "extra precision beyond one digit rounds away from zero for charges");
   }

   @Test
   void chargesWithOneExtraDecimalRoundHalfUp() {
      CurrencyService.CurrencyValue result = CurrencyService.normalizeTransactionPrice(10.115D, false);
      assertTrue(result.isValid());
      assertEquals(10.12D, result.getValue());
   }

   @Test
   void payoutsAlwaysRoundDownRegardlessOfExtraPrecision() {
      CurrencyService.CurrencyValue result = CurrencyService.normalizeTransactionPrice(10.119999D, true);
      assertTrue(result.isValid());
      assertEquals(10.11D, result.getValue(), "a payout can never round up to mint money");
   }

   @Test
   void hasEnoughUsesDecimalComparisonNotDoubleComparison() {
      assertTrue(CurrencyService.hasEnough(0.30000000000000004D, 0.30D), "0.1+0.2 style balance noise must still afford an exact 0.3 price");
      assertFalse(CurrencyService.hasEnough(0.2999999999999999D, 0.30D));
   }

   @Test
   void normalizeBalanceClampsNegativeBalancesToZero() {
      CurrencyService.CurrencyValue balance = CurrencyService.normalizeBalance(-20.0D);
      assertTrue(balance.isValid());
      assertEquals(0.0D, balance.getValue());
   }

   @Test
   void normalizeBalanceKeepsValueUnclampedWhenSafetyNormalizationDisabled() {
      Settings.currencySafetyEnabled = true;
      Settings.currencySafetyNormalizePlayerBalancesForChecks = false;
      CurrencyService.CurrencyValue balance = CurrencyService.normalizeBalance(3.123456789D);
      assertTrue(balance.isValid());
      assertEquals(3.123456789D, balance.getValue());
   }
}
