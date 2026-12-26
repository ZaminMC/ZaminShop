package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginEnableEvent;

/**
 * Re-runs hook setup when a plugin ZaminShop integrates with enables after
 * ZaminShop itself. Without this, ItemsAdder, PlayerPoints, floodgate, spawner
 * bridges, and friends stay unhooked until a manual reload when they load late.
 *
 * <p>Refreshes are debounced to the next tick so a burst of enable events
 * triggers exactly one refresh pass.</p>
 */
public final class HookLateLoadListener implements Listener {
   private final ZaminShopPlugin plugin;
   private final AtomicBoolean refreshQueued = new AtomicBoolean(false);

   public HookLateLoadListener(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onPluginEnable(PluginEnableEvent event) {
      if (event == null || event.getPlugin() == null || !this.plugin.isEnabled()) {
         return;
      }

      String pluginName = event.getPlugin().getName();
      if (!this.isHookedPlugin(pluginName)) {
         return;
      }

      if (this.refreshQueued.compareAndSet(false, true)) {
         ZaminShopPlugin.scheduler().runNextTick(ignored -> {
            this.refreshQueued.set(false);
            this.plugin.refreshHooksForLatePlugin(pluginName);
         });
      }
   }

   private boolean isHookedPlugin(String pluginName) {
      return net.zaminmc.zaminshop.util.HookedPluginNames.SPAWNER_PLUGINS.contains(pluginName)
         || "PlaceholderAPI".equals(pluginName)
         || "floodgate".equals(pluginName)
         || this.plugin.isHookedPluginName(pluginName);
   }
}
