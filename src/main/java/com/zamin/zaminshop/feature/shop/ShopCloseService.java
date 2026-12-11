package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.data.Callback;
import com.zamin.zaminshop.gui.menu.MenuSession;
import com.zamin.zaminshop.gui.menu.ShopMenuSession;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.util.InventoryUtils;
import com.zamin.zaminshop.util.InventoryViewAccess;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class ShopCloseService {

    private final ZaminShopPlugin plugin;

    public ShopCloseService(ZaminShopPlugin plugin) {
        this.plugin = plugin;
    }

    public void closeAllGuis() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            closeGui(player);
        }
    }

    public void closeGui(final Player player) {
        if (!plugin.getPlayerManager().isPlayerLoaded(player)) {
            return;
        }

        final Inventory openInventory = InventoryViewAccess.getTopInventory(player);
        plugin.getPlayerManager().handlePlayerData(player, new Callback<PlayerData>() {
            @Override
            public void onSuccess(PlayerData playerData) {
                if (!playerData.hasOpenMenu()) {
                    return;
                }

                if (playerData.getOpenMenu().getType() != MenuSession.MenuType.SHOP) {
                    InventoryUtils.suppressBackOnClose(player);
                    player.closeInventory();
                    return;
                }

                ShopMenuSession session = (ShopMenuSession) playerData.getOpenMenu();
                if (session.getShopInventory() == null) {
                    return;
                }

                for (Inventory shopInventory : session.getShopInventory().values()) {
                    if (InventoryUtils.compareInventories(openInventory, shopInventory)) {
                        InventoryUtils.suppressBackOnClose(player);
                        player.closeInventory();
                        return;
                    }
                }
            }

            @Override
            public void onFailure(PlayerData playerData) {
            }
        });
    }
}
