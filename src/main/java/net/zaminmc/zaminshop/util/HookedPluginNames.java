package net.zaminmc.zaminshop.util;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Plugin names ZaminShop integrates with outside the item provider registry,
 * used by the late-load hook refresh so integrations that enable after
 * ZaminShop are picked up without a manual reload.
 */
public final class HookedPluginNames {
   public static final Set<String> ECONOMY_PLUGINS = new HashSet<>(Arrays.asList(
      Constants.PLUGIN_VAULT,
      Constants.PLUGIN_VAULT_UNLOCKED,
      Constants.PLUGIN_ESSENTIALS,
      Constants.PLUGIN_EXCELLENTECONOMY,
      Constants.PLUGIN_GEMSECONOMY,
      Constants.PLUGIN_MYSQLTOKENS,
      Constants.PLUGIN_PLAYERPOINTS,
      Constants.PLUGIN_TOKENENCHANT,
      Constants.PLUGIN_TOKENMANAGER,
      Constants.PLUGIN_VOTINGPLUGIN
   ));

   public static final Set<String> SPAWNER_PLUGINS = new HashSet<>(Arrays.asList(
      "MineableSpawners",
      "SilkSpawners",
      "ZaminShopMineableSpawnersBridge",
      "ZaminShopSilkSpawnersBridge"
   ));

   private HookedPluginNames() {
   }
}
