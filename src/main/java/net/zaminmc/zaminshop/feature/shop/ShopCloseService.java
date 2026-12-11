package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.service.player.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Closes the menu a player currently has open. Deliberate closes suppress the
 * back-on-close reopen; the tracking cleanup itself runs in the inventory close
 * handling.
 */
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

        try {
            PlayerData playerData = plugin.getPlayerManager().getPlayerData(player);
            if (!playerData.hasOpenMenu()) {
                return;
            }

            if (plugin.getMenuNavigationService() != null) {
                plugin.getMenuNavigationService().suppressCurrentClose(player, playerData);
            }
            player.closeInventory();
        } catch (PlayerDataNotLoadedException ignored) {
        }
    }
}
