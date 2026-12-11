package net.zaminmc.zaminshop.libs.deluxemenus.action;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Parsing and registration checks for the {@code [zshop_*]} commerce action types
 * added for the embedded DeluxeMenus engine.
 */
class ActionTypeTest {

    private static final ActionType[] ZSHOP_TYPES = {
            ActionType.ZSHOP_OPEN,
            ActionType.ZSHOP_BACK,
            ActionType.ZSHOP_BUY,
            ActionType.ZSHOP_SELL,
            ActionType.ZSHOP_SELL_ALL,
            ActionType.ZSHOP_AMOUNT_SELECTOR,
            ActionType.ZSHOP_FAVORITES,
            ActionType.ZSHOP_RECENT,
            ActionType.ZSHOP_SEARCH
    };

    @Test
    void everyZShopTypeIsRegisteredUnderItsIdentifier() {
        for (ActionType type : ZSHOP_TYPES) {
            assertTrue(type.getIdentifier().startsWith("[zshop_"), type + " must use the [zshop_] prefix");
            assertEquals(type, ActionType.getByIdentifier(type.getIdentifier()), type.getIdentifier() + " must resolve by identifier");
            assertEquals(type, ActionType.getByName(type.name()), type.name() + " must resolve by name");
        }
    }

    @Test
    void getByStartResolvesEachZShopTypeFromACommand() {
        assertEquals(ActionType.ZSHOP_OPEN, ActionType.getByStart("[zshop_open] food"));
        assertEquals(ActionType.ZSHOP_BACK, ActionType.getByStart("[zshop_back]"));
        assertEquals(ActionType.ZSHOP_BUY, ActionType.getByStart("[zshop_buy] food bread 1"));
        assertEquals(ActionType.ZSHOP_SELL, ActionType.getByStart("[zshop_sell] food bread 1"));
        assertEquals(ActionType.ZSHOP_SELL_ALL, ActionType.getByStart("[zshop_sellall]"));
        assertEquals(ActionType.ZSHOP_SELL_ALL, ActionType.getByStart("[zshop_sellall] food bread"));
        assertEquals(ActionType.ZSHOP_AMOUNT_SELECTOR, ActionType.getByStart("[zshop_amount_selector] buy food bread"));
        assertEquals(ActionType.ZSHOP_FAVORITES, ActionType.getByStart("[zshop_favorites]"));
        assertEquals(ActionType.ZSHOP_RECENT, ActionType.getByStart("[zshop_recent]"));
        assertEquals(ActionType.ZSHOP_SEARCH, ActionType.getByStart("[zshop_search]"));
    }

    @Test
    void noZShopIdentifierIsAPrefixOfAnExistingTypeOrViceVersa() {
        for (ActionType zShopType : ZSHOP_TYPES) {
            for (ActionType other : ActionType.values()) {
                if (other == zShopType) {
                    continue;
                }

                // [zshop_sell]/[zshop_sellall] are the only overlapping pair inside
                // the zshop family; longest-match parsing resolves it, but the
                // legacy engine types must never overlap with the new ones.
                if (other.name().startsWith("ZSHOP_")) {
                    continue;
                }

                assertFalse(other.getIdentifier().startsWith(zShopType.getIdentifier()),
                        zShopType.getIdentifier() + " must not be a prefix of existing type " + other.getIdentifier());
                assertFalse(zShopType.getIdentifier().startsWith(other.getIdentifier()),
                        "existing type " + other.getIdentifier() + " must not be a prefix of " + zShopType.getIdentifier());
            }
        }
    }

    @Test
    void longestPrefixWinsWhenIdentifiersOverlap() {
        // [zshop_sell] is a prefix of [zshop_sellall]; parsing must deterministically
        // pick the longer identifier regardless of enum iteration order.
        assertEquals(ActionType.ZSHOP_SELL_ALL, ActionType.getByStart("[zshop_sellall]"));
        assertEquals(ActionType.ZSHOP_SELL_ALL, ActionType.getByStart("[zshop_sellall] food bread"));
        assertEquals(ActionType.ZSHOP_SELL, ActionType.getByStart("[zshop_sell] food bread"));
    }

    @Test
    void legacyTypesKeepParsingThroughTheSameLookup() {
        assertEquals(ActionType.CONSOLE, ActionType.getByStart("[console] say hi"));
        assertEquals(ActionType.MESSAGE, ActionType.getByStart("[message] hello"));
        assertEquals(ActionType.OPEN_MENU, ActionType.getByStart("[openmenu] some_menu"));
        assertEquals(ActionType.CLOSE, ActionType.getByStart("[close]"));
    }

    @Test
    void unknownPrefixReturnsNull() {
        assertNull(ActionType.getByStart("[not_an_action] x"));
        assertNull(ActionType.getByIdentifier("[zshop_nothing]"));
    }

    @Test
    void zShopUsagesDocumentTheirArguments() {
        for (ActionType type : ZSHOP_TYPES) {
            assertNotNull(type.getUsage());
            assertFalse(type.getUsage().trim().isEmpty(), type + " should document its usage");
        }
    }
}
