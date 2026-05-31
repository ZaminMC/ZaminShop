package com.zamin.zaminshop.service.currency;

import com.zamin.zaminshop.config.Settings;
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
   void normalizeBalanceDoesNotRoundIntoAffordability() {
      CurrencyService.CurrencyValue balance = CurrencyService.normalizeBalance(14.4300000000000001D);
      CurrencyService.CurrencyValue price = CurrencyService.normalizePrice(14.44D);
      assertTrue(balance.isValid());
      assertTrue(price.isValid());
      assertEquals(14.43D, balance.getValue());
      assertFalse(CurrencyService.hasEnough(balance.getValue(), price.getValue()));
   }
}
