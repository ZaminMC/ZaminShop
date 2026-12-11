package net.zaminmc.zaminshop.api;

/**
 * Static access helper for the new ZaminShop API facade.
 */
public final class ZaminShop {
    private static final ZaminShopAPI API = new DefaultZaminShopAPI();

    private ZaminShop() {
    }

    public static ZaminShopAPI getApi() {
        return API;
    }
}


