package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.gui.menu.ShopDirectorySession;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class ShopNavigationService {

    private final ShopDirectoryMenu directoryMenu;

    public ShopNavigationService(ShopDirectoryMenu directoryMenu) {
        this.directoryMenu = directoryMenu;
    }

    public void loadDirectory() {
        directoryMenu.load();
    }

    public ShopDirectoryEntry getDirectoryEntryBySlot(int slot) {
        return directoryMenu.getDirectoryEntryBySlot(slot);
    }

    public String getShopIdBySlot(int slot) {
        return directoryMenu.getShopIdBySlot(slot);
    }

    public Inventory getDirectoryInventory(Player player) {
        return directoryMenu.getInventory(player);
    }

    public void applyDirectorySession(ShopDirectorySession session) {
        directoryMenu.applySession(session);
    }
}
