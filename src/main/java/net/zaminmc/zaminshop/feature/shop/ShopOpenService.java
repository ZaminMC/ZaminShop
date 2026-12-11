package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import net.zaminmc.zaminshop.gui.menu.ShopMenuSession;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.service.sound.SoundAction;
import net.zaminmc.zaminshop.util.InventoryUtils;
import java.util.Collections;
import java.util.logging.Level;
import org.bukkit.entity.Player;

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
        openShopMenu(player, shopId, null, 1, directAccess);
    }

    public void openShopMenu(Player player, String shopId, int page, boolean directAccess) {
        openShopMenu(player, shopId, null, page, directAccess);
    }

    public void openShopMenu(Player player, String shopId, String shopPackId, boolean directAccess) {
        openShopMenu(player, shopId, shopPackId, 1, directAccess);
    }

    public void openShopMenu(Player player, String shopId, String shopPackId, int page, boolean directAccess) {
        openShopMenu(player, shopId, shopPackId, page, directAccess, null);
    }

    public void openShopMenu(Player player, String shopId, String shopPackId, int page, boolean directAccess, MenuSession sourceSession) {
        Shop shop = shopManager.resolveShop(shopId, shopPackId);
        if (shop == null) {
            this.notice(player, NotificationKey.INVALID_SHOP, Lang.MSG_INVALIDSHOP.toMsg().replace("%shop%", shopId));
            return;
        }
        openShopMenu(player, shop, page, directAccess, sourceSession);
    }

    public void openShopMenu(Player player, Shop shop, boolean directAccess) {
        openShopMenu(player, shop, 1, directAccess);
    }

    public void openShopMenu(Player player, Shop shop, int page, boolean directAccess) {
        openShopMenu(player, shop, page, directAccess, null);
    }

    public void openShopMenu(Player player, Shop shop, int page, boolean directAccess, MenuSession sourceSession) {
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

        if (plugin.getPlaceholderContextService() != null) {
            plugin.getPlaceholderContextService().updateMenuContext(player, MenuSession.MenuType.SHOP.name(), shop, page, null);
        }

        if (!permissionService.hasWorldBypass(player) && permissionService.isWorldBlocked(player, shop)) {
            this.notice(player, NotificationKey.SHOP_WORLD_BLOCKED, Lang.MSG_WORLDBLACKLISTED.toMsg().replace("%shop%", shop.getName()));
            return;
        }

        plugin.getSoundManager().playSound(player, SoundAction.SHOP_OPEN);
        ShopMenuSession session = new ShopMenuSession(player, playerData, MenuSession.MenuType.SHOP, shop, Collections.emptyMap(), page);
        session.setShopPackId(shop.getPackId());
        this.applyBackTarget(session, sourceSession);
        InventoryUtils.openInventory(player, playerData, shopManager.renderShopInventory(player, session), session);
    }

    private void applyBackTarget(ShopMenuSession targetSession, MenuSession sourceSession) {
        if (targetSession == null || sourceSession == null) {
            return;
        }

        targetSession.setPreviousMenuType(sourceSession.getType());
        if (sourceSession instanceof ShopMenuSession) {
            ShopMenuSession sourceShopSession = (ShopMenuSession)sourceSession;
            if (sourceShopSession.getShop() != null) {
                if (targetSession.getShop() != null
                    && targetSession.getShop().getId().equalsIgnoreCase(sourceShopSession.getShop().getId())
                    && equalsIgnoreCase(targetSession.getShop().getPackId(), sourceShopSession.getShopPackId())) {
                    targetSession.setPreviousMenuType(sourceShopSession.getPreviousMenuType());
                    targetSession.setPreviousMenuId(sourceShopSession.getPreviousMenuId());
                    targetSession.setPreviousShopId(sourceShopSession.getPreviousShopId());
                    targetSession.setPreviousShopPackId(sourceShopSession.getPreviousShopPackId());
                    targetSession.setPreviousShopPage(sourceShopSession.getPreviousShopPage());
                    return;
                }

                targetSession.setPreviousShopId(sourceShopSession.getShop().getId());
                targetSession.setPreviousShopPackId(sourceShopSession.getShopPackId());
                targetSession.setPreviousShopPage(sourceShopSession.getCurrentPage());
                return;
            }
        }

        targetSession.setPreviousMenuId(sourceSession.getMenuId());
        targetSession.setPreviousShopPackId(sourceSession.getShopPackId());
    }

    private boolean equalsIgnoreCase(String left, String right) {
        if (left == null || right == null) {
            return left == null && right == null;
        }

        return left.equalsIgnoreCase(right);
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
