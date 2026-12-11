package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.security.permission.PermissionManager;
import java.util.Locale;
import org.bukkit.entity.Player;

public class ShopPermissionService {

    public boolean hasWorldBypass(Player player) {
        return PermissionManager.hasPermission(player, "zaminshop.player.bypass.world");
    }

    public boolean isWorldBlocked(Player player, Shop shop) {
        String worldName = player.getWorld().getName().toLowerCase(Locale.ROOT);
        if (!shop.getWorldsWhitelist().isEmpty()) {
            return !shop.getWorldsWhitelist().contains(worldName);
        }
        return !shop.getWorldsBlacklist().isEmpty() && shop.getWorldsBlacklist().contains(worldName);
    }
}
