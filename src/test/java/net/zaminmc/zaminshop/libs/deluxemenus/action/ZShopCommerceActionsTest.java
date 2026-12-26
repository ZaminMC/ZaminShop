package net.zaminmc.zaminshop.libs.deluxemenus.action;

import com.tcoded.folialib.impl.PlatformScheduler;
import com.tcoded.folialib.wrapper.task.WrappedTask;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Argument parsing and delegation checks for the {@code [zshop_*]} commerce
 * actions. Menu-opening paths that need a live Bukkit server are covered by the
 * scheduler stub (actions scheduled for the next tick run immediately here);
 * transaction execution itself is synchronous and verified against a mocked
 * {@link ShopManager}, following the Mockito style of ZaminShop's existing tests.
 */
class ZShopCommerceActionsTest {

    private ZaminShopPlugin host;
    private ShopManager shopManager;
    private Player player;
    private ZShopCommerceActions actions;

    private static Field schedulerField;
    private static PlatformScheduler originalScheduler;

    @BeforeEach
    void setUp() throws Exception {
        host = mock(ZaminShopPlugin.class);
        shopManager = mock(ShopManager.class);
        player = mock(Player.class);
        when(host.getShopManager()).thenReturn(shopManager);
        when(host.getLogger()).thenReturn(Logger.getLogger("ZShopCommerceActionsTest"));

        actions = new ZShopCommerceActions(host, shopManager);
        stubSchedulerToRunImmediately();
    }

    @AfterEach
    void tearDown() throws Exception {
        restoreScheduler();
    }

    // ------------------------------------------------------------------
    // Pure argument parsing
    // ------------------------------------------------------------------

    @Test
    void splitArgumentsHandlesBlankAndMultiTokenExecutables() {
        assertArrayEquals(new String[0], ZShopCommerceActions.splitArguments(null));
        assertArrayEquals(new String[0], ZShopCommerceActions.splitArguments(""));
        assertArrayEquals(new String[0], ZShopCommerceActions.splitArguments("   "));
        assertArrayEquals(new String[]{"food"}, ZShopCommerceActions.splitArguments(" food "));
        assertArrayEquals(new String[]{"food", "bread", "3"}, ZShopCommerceActions.splitArguments("food bread 3"));
    }

    @Test
    void mainMenuArgumentMatchesEmptyMainAndMainMenuTokens() {
        assertTrue(ZShopCommerceActions.isMainMenuArgument(null));
        assertTrue(ZShopCommerceActions.isMainMenuArgument(""));
        assertTrue(ZShopCommerceActions.isMainMenuArgument("  "));
        assertTrue(ZShopCommerceActions.isMainMenuArgument("main"));
        assertTrue(ZShopCommerceActions.isMainMenuArgument("MAIN"));
        assertTrue(ZShopCommerceActions.isMainMenuArgument("main-menu"));
        assertFalse(ZShopCommerceActions.isMainMenuArgument("food"));
        assertFalse(ZShopCommerceActions.isMainMenuArgument("main menu"));
    }

    @Test
    void parseAmountOrOneDefaultsInvalidAndMissingValuesToOne() {
        assertEquals(1, ZShopCommerceActions.parseAmountOrOne(null));
        assertEquals(1, ZShopCommerceActions.parseAmountOrOne("not-a-number"));
        assertEquals(1, ZShopCommerceActions.parseAmountOrOne("0"));
        assertEquals(1, ZShopCommerceActions.parseAmountOrOne("-4"));
        assertEquals(1, ZShopCommerceActions.parseAmountOrOne(" 1 "));
        assertEquals(7, ZShopCommerceActions.parseAmountOrOne("7"));
    }

    @Test
    void parseSelectorActionOnlyAcceptsBuyAndSell() {
        assertEquals(ShopManager.ShopAction.BUY, ZShopCommerceActions.parseSelectorAction("buy"));
        assertEquals(ShopManager.ShopAction.SELL, ZShopCommerceActions.parseSelectorAction("SELL"));
        assertNull(ZShopCommerceActions.parseSelectorAction("sellall"));
        assertNull(ZShopCommerceActions.parseSelectorAction(""));
        assertNull(ZShopCommerceActions.parseSelectorAction(null));
    }

    // ------------------------------------------------------------------
    // Category / item resolution and notices
    // ------------------------------------------------------------------

    @Test
    void openCategoryWithoutArgumentOpensTheShopMainMenu() {
        actions.openCategory(player, "");
        actions.openCategory(player, "main");

        verify(shopManager, org.mockito.Mockito.times(2)).openShopMain(player, false, null);
        verify(shopManager, never()).openShopMenu(any(Player.class), any(Shop.class), anyInt(), anyBoolean());
    }

    @Test
    void openCategoryOpensTheResolvedCategory() {
        Shop shop = shopWithItem("food", "bread", ShopItemType.ITEM);
        when(shopManager.resolveShop("food")).thenReturn(shop);

        actions.openCategory(player, "food");

        verify(shopManager).openShopMenu(player, shop, 1, false);
    }

    @Test
    void openCategoryWithUnknownCategoryNotifiesWithoutOpening() {
        when(shopManager.resolveShop("nope")).thenReturn(null);

        actions.openCategory(player, "nope");

        verify(player).sendMessage(any(String.class));
        verify(shopManager, never()).openShopMenu(any(Player.class), any(Shop.class), anyInt(), anyBoolean());
        verify(shopManager, never()).openShopMain(any(Player.class), anyBoolean(), any());
    }

    @Test
    void buyWithUnknownCategoryNotifiesAndNeverTransacts() {
        when(shopManager.resolveShop("nope")).thenReturn(null);

        actions.buy(player, "nope bread 2");

        verify(player).sendMessage(any(String.class));
        verify(shopManager, never()).handleItemBuy(any(Player.class), any(ShopItem.class), anyInt(), anyBoolean(), anyBoolean());
        verify(shopManager, never()).handleCommandBuy(any(Player.class), any(ShopItem.class), anyInt(), anyBoolean(), anyBoolean());
    }

    @Test
    void buyWithUnknownItemNotifiesAndNeverTransacts() {
        Shop shop = shopWithItem("food", "bread", ShopItemType.ITEM);
        when(shopManager.resolveShop("food")).thenReturn(shop);

        actions.buy(player, "food nope");

        verify(player).sendMessage(any(String.class));
        verify(shopManager, never()).handleItemBuy(any(Player.class), any(ShopItem.class), anyInt(), anyBoolean(), anyBoolean());
    }

    @Test
    void buyWithMissingOrMalformedArgumentsDoesNothing() {
        actions.buy(player, null);
        actions.buy(player, "");
        actions.buy(player, "only-category");

        verify(shopManager, never()).handleItemBuy(any(Player.class), any(ShopItem.class), anyInt(), anyBoolean(), anyBoolean());
    }

    // ------------------------------------------------------------------
    // Transaction delegation
    // ------------------------------------------------------------------

    @Test
    void buyDelegatesToShopManagerWithDefaultAmountOne() {
        Shop shop = shopWithItem("food", "bread", ShopItemType.ITEM);
        ShopItem item = shop.getShopItem("bread");
        when(shopManager.resolveShop("food")).thenReturn(shop);

        actions.buy(player, "food bread");

        verify(shopManager).handleItemBuy(player, item, 1, true, true);
    }

    @Test
    void buyParsesTheExplicitAmountAndFallsBackToOne() {
        Shop shop = shopWithItem("food", "bread", ShopItemType.ITEM);
        ShopItem item = shop.getShopItem("bread");
        when(shopManager.resolveShop("food")).thenReturn(shop);

        actions.buy(player, "food bread 5");
        actions.buy(player, "food bread not-a-number");

        verify(shopManager).handleItemBuy(player, item, 5, true, true);
        verify(shopManager).handleItemBuy(player, item, 1, true, true);
    }

    @Test
    void buyRoutesCommandItemsThroughTheCommandBuyService() {
        Shop shop = shopWithItem("food", "rank", ShopItemType.COMMAND);
        ShopItem item = shop.getShopItem("rank");
        when(shopManager.resolveShop("food")).thenReturn(shop);

        actions.buy(player, "food rank 2");

        verify(shopManager).handleCommandBuy(player, item, 2, true, true);
        verify(shopManager, never()).handleItemBuy(any(Player.class), any(ShopItem.class), anyInt(), anyBoolean(), anyBoolean());
    }

    @Test
    void sellOnlyExecutesForRegularItems() {
        Shop shop = shopWithItem("food", "bread", ShopItemType.ITEM);
        ShopItem bread = shop.getShopItem("bread");
        Shop commandShop = shopWithItem("food", "rank", ShopItemType.COMMAND);
        ShopItem rank = commandShop.getShopItem("rank");
        when(shopManager.resolveShop("food")).thenReturn(shop).thenReturn(commandShop);

        actions.sell(player, "food bread 3");
        actions.sell(player, "food rank 3");

        verify(shopManager).handleItemSell(player, bread, 3, true, true, true);
        verify(shopManager, never()).handleItemSell(eq(player), eq(rank), anyInt(), anyBoolean(), anyBoolean(), anyBoolean());
    }

    @Test
    void sellAllDelegatesToTheSellAllService() {
        Shop shop = shopWithItem("food", "bread", ShopItemType.ITEM);
        ShopItem item = shop.getShopItem("bread");
        when(shopManager.resolveShop("food")).thenReturn(shop);

        actions.sellAll(player, "food bread");

        verify(shopManager).handleItemSellAll(player, item, true, true);
    }

    @Test
    void sellAllWithoutArgumentsFallsBackSilentlyWhenTheSellGuiIsUnavailable() {
        when(host.getSellGuiManager()).thenReturn(null);

        actions.sellAll(player, "");

        verify(shopManager, never()).handleItemSellAll(any(Player.class), any(ShopItem.class), anyBoolean(), anyBoolean());
    }

    @Test
    void sellAllWithACategoryButNoItemIdIsIgnored() {
        Shop shop = shopWithItem("food", "bread", ShopItemType.ITEM);
        when(shopManager.resolveShop("food")).thenReturn(shop);

        actions.sellAll(player, "food");

        // Malformed usage is silently ignored like ZaminShop's own actions.
        verify(shopManager, never()).handleItemSellAll(any(Player.class), any(ShopItem.class), anyBoolean(), anyBoolean());
    }

    // ------------------------------------------------------------------
    // Menu-open delegation (through the stubbed one-tick scheduler)
    // ------------------------------------------------------------------

    @Test
    void openBackWithoutARecordedTargetFallsBackToTheShopMainMenu() {
        when(host.getPlayerManager()).thenReturn(null);

        actions.openBack(player);

        verify(shopManager).openPreviousMenu(player);
    }

    @Test
    void favoritesRecentAndSearchDelegateToShopManager() {
        actions.openFavorites(player, null);
        actions.openRecent(player, null);
        actions.openSearch(player);

        verify(shopManager).openFavorites(player, null, 1, false);
        verify(shopManager).openRecentTransactions(player, null, 1, false);
        verify(shopManager).requestSearchInput(player, null, null);
    }

    @Test
    void amountSelectorRejectsInvalidModesWithoutOpening() {
        Shop shop = shopWithItem("food", "bread", ShopItemType.ITEM);
        when(shopManager.resolveShop("food")).thenReturn(shop);

        actions.openAmountSelector(player, "sideways food bread");

        verify(player, never()).sendMessage(any(String.class));
        verify(shopManager, never()).openAmountSelectorMenu(any(Player.class), any(Shop.class), any(ShopItem.class), any(ShopManager.ShopAction.class), anyInt());
    }

    @Test
    void amountSelectorNotifiesOnUnknownCategoryOrItem() {
        when(shopManager.resolveShop("nope")).thenReturn(null);
        actions.openAmountSelector(player, "buy nope bread");

        Shop shop = shopWithItem("food", "bread", ShopItemType.ITEM);
        when(shopManager.resolveShop("food")).thenReturn(shop);
        actions.openAmountSelector(player, "buy food nope");

        verify(player, org.mockito.Mockito.times(2)).sendMessage(any(String.class));
        verify(shopManager, never()).openAmountSelectorMenu(any(Player.class), any(Shop.class), any(ShopItem.class), any(ShopManager.ShopAction.class), anyInt());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static Shop shopWithItem(String shopId, String itemId, ShopItemType itemType) {
        Shop shop = new Shop(shopId, shopId, 54, null, Collections.emptyList(), Collections.emptyList());
        ShopItem item = new ShopItem(shop, itemId, itemType);
        shop.setShopItems(new ArrayList<>(Collections.singletonList(item)));
        return shop;
    }

    /**
     * Replaces the host's static Folia scheduler with a mock that runs delayed
     * entity tasks immediately, so one-tick menu opens execute inside the test.
     */
    private static void stubSchedulerToRunImmediately() throws Exception {
        PlatformScheduler scheduler = mock(PlatformScheduler.class);
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(1)).run();
            return mock(WrappedTask.class);
        }).when(scheduler).runAtEntityLater(any(Player.class), any(Runnable.class), anyLong());

        schedulerField = ZaminShopPlugin.class.getDeclaredField("scheduler");
        schedulerField.setAccessible(true);
        originalScheduler = (PlatformScheduler) schedulerField.get(null);
        schedulerField.set(null, scheduler);
    }

    private static void restoreScheduler() throws Exception {
        if (schedulerField != null) {
            schedulerField.set(null, originalScheduler);
            originalScheduler = null;
            schedulerField = null;
        }
    }
}
