package net.zaminmc.zaminshop.command;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.service.language.LanguageManager;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;

class ZaminShopTabCompleterServiceTest {
   @Test
   void adminCompletionIncludesRenderCommand() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      ShopManager shopManager = mock(ShopManager.class);
      when(plugin.getShopManager()).thenReturn(shopManager);
      when(shopManager.isShopCatalogCommand("zaminshop")).thenReturn(false);
      when(plugin.getLanguageManager()).thenReturn(mock(LanguageManager.class));

      CommandSender sender = mock(CommandSender.class);
      when(sender.hasPermission("zaminshop.admin.render")).thenReturn(true);
      when(sender.hasPermission("zaminshop.admin.help")).thenReturn(true);
      when(sender.hasPermission("zaminshop.admin.reload")).thenReturn(true);
      when(sender.hasPermission("zaminshop.admin.diagnostics")).thenReturn(true);
      when(sender.hasPermission("zaminshop.admin.lookup")).thenReturn(true);
      when(sender.hasPermission("zaminshop.admin.language")).thenReturn(true);

      List<String> values = new ZaminShopTabCompleterService(plugin).onTabComplete(sender, mock(Command.class), "zaminshop", new String[] {"r"});

      assertTrue(values.contains("render"));
   }
}
