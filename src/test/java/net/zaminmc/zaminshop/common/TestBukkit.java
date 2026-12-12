package net.zaminmc.zaminshop.common;

import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.mockito.Mockito;

/**
 * Warms the Bukkit server handle for tests that touch utilities reading the
 * server version (ChatUtils/Lang messages, YAML warnings). The mock server
 * reports a release-safe version string; restoring a null server keeps tests
 * that rely on the missing-server fallbacks hermetic.
 */
public final class TestBukkit {
   private static boolean installed;

   private TestBukkit() {
   }

   public static synchronized void install() {
      if (installed && Bukkit.getServer() != null) {
         return;
      }

      Server server = Mockito.mock(Server.class);
      Mockito.when(server.getBukkitVersion()).thenReturn("1.20.4-R0.1-SNAPSHOT");
      Mockito.when(server.getLogger()).thenReturn(java.util.logging.Logger.getLogger("test"));
      Mockito.when(server.getPluginManager()).thenReturn(Mockito.mock(org.bukkit.plugin.PluginManager.class));
      // ItemStack#hasItemMeta consults the item factory; a stubbed factory answering "no meta"
      // keeps meta-touching tests hermetic regardless of which test installed the server first.
      org.bukkit.inventory.ItemFactory itemFactory = Mockito.mock(org.bukkit.inventory.ItemFactory.class);
      Mockito.when(itemFactory.equals(Mockito.any(org.bukkit.inventory.meta.ItemMeta.class),
            Mockito.any(org.bukkit.inventory.meta.ItemMeta.class))).thenReturn(false);
      Mockito.when(server.getItemFactory()).thenReturn(itemFactory);
      try {
         Bukkit.setServer(server);
         installed = true;
      } catch (IllegalStateException alreadySet) {
         installed = Bukkit.getServer() != null;
      }
   }
}
