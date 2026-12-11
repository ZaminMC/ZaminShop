package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.service.sound.SoundAction;
import java.util.logging.Level;
import org.bukkit.entity.Player;

/**
 * Runs the open checks of a category menu and hands over to
 * {@link ShopManager#reopenShopMenu}, which prepares the slot snapshot and
 * opens the engine category menu.
 */
public class ShopOpenService {

    private final ZaminShopPlugin plugin;
    private final ShopManager shopManager;
    private final ShopPermissionService permissionService;

    public ShopOpenService(ZaminShopPlugin plugin, ShopManager shopManager, ShopPermissionService permissionService) {
        this.plugin = plugin;
        this.shopManager = shopManager;
        this.permissionService = permissionService;
    }

    public void openShopMenu(Player player, String shopId, boolean directAccess) {
        openShopMenu(player, shopId, 1, directAccess);
    }

    public void openShopMenu(Player player, String shopId, int page, boolean directAccess) {
        Shop shop = shopManager.resolveShop(shopId);
        if (shop == null) {
            this.notice(player, NotificationKey.INVALID_SHOP, Lang.MSG_INVALIDSHOP.toMsg().replace("%shop%", shopId));
            return;
        }
        openShopMenu(player, shop, page, directAccess);
    }

    public void openShopMenu(Player player, Shop shop, boolean directAccess) {
        openShopMenu(player, shop, 1, directAccess);
    }

    public void openShopMenu(Player player, Shop shop, int page, boolean directAccess) {
        if (!shopManager.areShopsLoaded()) {
            this.notice(player, NotificationKey.SHOP_UNAVAILABLE, plugin.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
            return;
        }

        if (directAccess && shop.isDenyDirectAccess()) {
            this.notice(player, NotificationKey.SHOP_ACCESS_DENIED, Lang.MSG_NODIRECTACCESSTOSHOP.toMsg()
                    .replace("%shop%", shop.getName().replace("%page%", String.valueOf(page))));
            return;
        }

        if (page > shop.getPages()) {
            this.notice(player, NotificationKey.INVALID_PAGE, Lang.MSG_INVALIDPAGE.toMsg()
                    .replace("%shop%", shop.getName().replace("%page%", String.valueOf(page)))
                    .replace("%page%", String.valueOf(page)));
            return;
        }

        PlayerData playerData = getPlayerData(player);
        if (playerData == null) {
            return;
        }

        if (!playerData.canBypassShopAccessForCurrentMenu()
                && (directAccess || !Settings.disableSudoShopPermissionCheck)
                && !shop.hasAccess(player)) {
            this.notice(player, NotificationKey.SHOP_ACCESS_DENIED, Lang.MSG_NOACCESSTOSHOP.toMsg()
                    .replace("%shop%", shop.getName().replace("%page%", "1")));
            return;
        }

        if (!permissionService.hasWorldBypass(player) && permissionService.isWorldBlocked(player, shop)) {
            this.notice(player, NotificationKey.SHOP_WORLD_BLOCKED, Lang.MSG_WORLDBLACKLISTED.toMsg().replace("%shop%", shop.getName()));
            return;
        }

        plugin.getSoundManager().playSound(player, SoundAction.SHOP_OPEN);
        if (plugin.getPlaceholderContextService() != null) {
            plugin.getPlaceholderContextService().updateMenuContext(player, "SHOP", shop, page, null);
        }

        shopManager.reopenShopMenu(player, shop, page);
    }

    private void notice(Player player, NotificationKey key, String message) {
        this.plugin.getNotificationService().send(player, key, message);
    }

    private PlayerData getPlayerData(Player player) {
        try {
            return plugin.getPlayerManager().getPlayerData(player);
        } catch (PlayerDataNotLoadedException exception) {
            plugin.getLogger().log(Level.WARNING, "Tried to open a shop before player data was loaded for " + player.getName() + ".", exception);
            player.sendMessage(Lang.MSG_ERROR.toMsg());
            return null;
        }
    }
}
