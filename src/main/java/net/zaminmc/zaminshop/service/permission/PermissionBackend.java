package net.zaminmc.zaminshop.service.permission;

import org.bukkit.entity.Player;

interface PermissionBackend {
   boolean playerHas(String worldName, Player player, String permission);

   boolean playerAdd(String worldName, Player player, String permission);

   String getProviderName();
}
