package net.zaminmc.zaminshop.service.limit;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SellLimitServiceTest {

   private ZaminShopPlugin plugin;
   private SellLimitService service;
   private Player player;
   private ShopItem shopItem;
   private Shop shop;
   private UUID playerId;

   @BeforeEach
   void setUp(@TempDir Path tempDir) {
      this.plugin = mock(ZaminShopPlugin.class);
      when(this.plugin.getDataFolder()).thenReturn(tempDir.toFile());
      when(this.plugin.getLogger()).thenReturn(Logger.getLogger("SellLimitTestLogger"));

      Settings.sellLimitsEnabled = true;
      Settings.sellLimitsDailyEnabled = true;
      Settings.sellLimitsWeeklyEnabled = true;
      Settings.sellLimitsDailyMaxMoney = 1000.0D;
      Settings.sellLimitsDailyMaxItems = 100;
      Settings.sellLimitsWeeklyMaxMoney = 5000.0D;
      Settings.sellLimitsWeeklyMaxItems = 500;
      Settings.sellLimitsResetTimezone = "UTC";

      this.service = new SellLimitService(this.plugin);

      this.playerId = UUID.randomUUID();
      this.player = mock(Player.class);
      when(this.player.getUniqueId()).thenReturn(this.playerId);

      this.shop = mock(Shop.class);
      when(this.shop.getId()).thenReturn("ores");

      this.shopItem = mock(ShopItem.class);
      when(this.shopItem.getShop()).thenReturn(this.shop);
      when(this.shopItem.getId()).thenReturn("diamond");
      when(this.shopItem.getSellLimitMoney()).thenReturn(-1.0D);
      when(this.shopItem.getSellLimitItems()).thenReturn(-1);
   }

   @AfterEach
   void tearDown() {
      if (this.service != null) {
         this.service.shutdown();
      }
      Settings.sellLimitsEnabled = false;
      Settings.sellLimitsDailyEnabled = false;
      Settings.sellLimitsWeeklyEnabled = false;
      Settings.sellLimitsDailyMaxMoney = 50000.0D;
      Settings.sellLimitsWeeklyMaxMoney = 500000.0D;
      Settings.sellLimitsDailyMaxItems = 50000;
      Settings.sellLimitsWeeklyMaxItems = 500000;
      Settings.sellLimitsResetTimezone = "server";
   }

   @Test
   @DisplayName("checkSell allows transactions when sell limits are disabled")
   void checkSellAllowsWhenFeatureDisabled() {
      Settings.sellLimitsEnabled = false;

      SellLimitCheckResult result = this.service.checkSell(this.player, this.shopItem, 500, 100000.0D);

      assertTrue(result.isAllowed());
   }

   @Test
   @DisplayName("checkSell allows transactions with null player or null shopItem")
   void checkSellAllowsNullInputs() {
      assertTrue(this.service.checkSell(null, this.shopItem, 10, 50.0D).isAllowed());
      assertTrue(this.service.checkSell(this.player, null, 10, 50.0D).isAllowed());
   }

   @Test
   @DisplayName("checkSell enforces global daily money limit")
   void checkSellEnforcesDailyMoneyLimit() {
      Settings.sellLimitsDailyMaxMoney = 500.0D;

      SellLimitCheckResult allowed = this.service.checkSell(this.player, this.shopItem, 1, 400.0D);
      assertTrue(allowed.isAllowed());

      this.service.recordSell(this.player, this.shopItem, 1, 400.0D);

      SellLimitCheckResult blocked = this.service.checkSell(this.player, this.shopItem, 1, 150.0D);
      assertFalse(blocked.isAllowed());
      assertEquals("daily", blocked.getPeriod());
      assertEquals("global money limit reached", blocked.getReason());
      assertEquals(100.0D, blocked.getRemainingMoney(), 0.001);
   }

   @Test
   @DisplayName("checkSell enforces global daily item count limit")
   void checkSellEnforcesDailyItemLimit() {
      Settings.sellLimitsDailyMaxItems = 50;

      this.service.recordSell(this.player, this.shopItem, 40, 100.0D);

      SellLimitCheckResult blocked = this.service.checkSell(this.player, this.shopItem, 15, 20.0D);
      assertFalse(blocked.isAllowed());
      assertEquals("daily", blocked.getPeriod());
      assertEquals("global item limit reached", blocked.getReason());
      assertEquals(10, blocked.getRemainingItems());
   }

   @Test
   @DisplayName("checkSell enforces per-item sell money limit")
   void checkSellEnforcesPerItemMoneyLimit() {
      when(this.shopItem.getSellLimitMoney()).thenReturn(200.0D);

      this.service.recordSell(this.player, this.shopItem, 2, 150.0D);

      SellLimitCheckResult blocked = this.service.checkSell(this.player, this.shopItem, 1, 60.0D);
      assertFalse(blocked.isAllowed());
      assertEquals("daily", blocked.getPeriod());
      assertEquals("item money limit reached", blocked.getReason());
      assertEquals(50.0D, blocked.getRemainingMoney(), 0.001);
   }

   @Test
   @DisplayName("checkSell enforces per-item sell quantity limit")
   void checkSellEnforcesPerItemQuantityLimit() {
      when(this.shopItem.getSellLimitItems()).thenReturn(10);

      this.service.recordSell(this.player, this.shopItem, 8, 80.0D);

      SellLimitCheckResult blocked = this.service.checkSell(this.player, this.shopItem, 3, 30.0D);
      assertFalse(blocked.isAllowed());
      assertEquals("daily", blocked.getPeriod());
      assertEquals("item quantity limit reached", blocked.getReason());
      assertEquals(2, blocked.getRemainingItems());
   }

   @Test
   @DisplayName("checkSell enforces weekly limits when daily limits pass")
   void checkSellEnforcesWeeklyLimits() {
      Settings.sellLimitsDailyMaxMoney = 2000.0D;
      Settings.sellLimitsWeeklyMaxMoney = 1500.0D;

      this.service.recordSell(this.player, this.shopItem, 10, 1200.0D);

      SellLimitCheckResult blocked = this.service.checkSell(this.player, this.shopItem, 5, 400.0D);
      assertFalse(blocked.isAllowed());
      assertEquals("weekly", blocked.getPeriod());
      assertEquals("global money limit reached", blocked.getReason());
      assertEquals(300.0D, blocked.getRemainingMoney(), 0.001);
   }

   @Test
   @DisplayName("recordSell ignores requests when disabled or with null arguments")
   void recordSellIgnoresNullOrDisabled() {
      Settings.sellLimitsEnabled = false;
      this.service.recordSell(this.player, this.shopItem, 10, 50.0D);

      Settings.sellLimitsEnabled = true;
      this.service.recordSell(null, this.shopItem, 10, 50.0D);
      this.service.recordSell(this.player, null, 10, 50.0D);

      SellLimitService.PlayerSellLimitSnapshot snapshot = this.service.getPlayerSnapshot(this.playerId);
      assertEquals(0.0D, snapshot.getDailyMoney());
      assertEquals(0, snapshot.getDailyItemsSold());
   }

   @Test
   @DisplayName("getPlayerSnapshot returns empty for null playerId and computes remaining balances correctly")
   void playerSnapshotCalculations() {
      SellLimitService.PlayerSellLimitSnapshot empty = this.service.getPlayerSnapshot(null);
      assertEquals(0.0D, empty.getDailyMoney());
      assertEquals(-1.0D, empty.getDailyMoneyLimit());
      assertEquals(-1.0D, empty.getDailyMoneyRemaining());
      assertEquals(-1, empty.getDailyItemsRemaining());

      this.service.recordSell(this.player, this.shopItem, 25, 400.0D);

      SellLimitService.PlayerSellLimitSnapshot snapshot = this.service.getPlayerSnapshot(this.playerId);
      assertEquals(400.0D, snapshot.getDailyMoney(), 0.001);
      assertEquals(25, snapshot.getDailyItemsSold());
      assertEquals(400.0D, snapshot.getWeeklyMoney(), 0.001);
      assertEquals(25, snapshot.getWeeklyItemsSold());

      assertEquals(600.0D, snapshot.getDailyMoneyRemaining(), 0.001);
      assertEquals(75, snapshot.getDailyItemsRemaining());
      assertEquals(4600.0D, snapshot.getWeeklyMoneyRemaining(), 0.001);
      assertEquals(475, snapshot.getWeeklyItemsRemaining());
   }

   @Test
   @DisplayName("resolves timezones safely including server, custom, and invalid fallbacks")
   void timezoneFallbackResolution() {
      Settings.sellLimitsResetTimezone = "server";
      SellLimitCheckResult resultServer = this.service.checkSell(this.player, this.shopItem, 1, 10.0D);
      assertTrue(resultServer.isAllowed());

      Settings.sellLimitsResetTimezone = "America/New_York";
      SellLimitCheckResult resultCustom = this.service.checkSell(this.player, this.shopItem, 1, 10.0D);
      assertTrue(resultCustom.isAllowed());

      Settings.sellLimitsResetTimezone = "INVALID/TIMEZONE_NOT_EXIST";
      SellLimitCheckResult resultFallback = this.service.checkSell(this.player, this.shopItem, 1, 10.0D);
      assertTrue(resultFallback.isAllowed());
   }
}
