package com.zamin.zaminshop.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.junit.jupiter.api.Test;

class PluginUtilsCommandLifecycleTest {

   @Test
   void registerPluginCommandAppliesPluginYmlMetadata() throws Exception {
      Plugin plugin = mock(Plugin.class);
      when(plugin.getName()).thenReturn("ZaminShop");
      Server server = mock(Server.class);
      CommandMap commandMap = new SimpleCommandMap(server);

      Map<String, Object> commandDefinition = new HashMap<>();
      commandDefinition.put("description", "Sell items through ZaminShop");
      commandDefinition.put("usage", "/sell <hand|all>");
      commandDefinition.put("aliases", Arrays.asList("handall", "sellall"));
      commandDefinition.put("permission", "zaminshop.sellgui");

      PluginCommand pluginCommand = PluginUtils.registerPluginCommand(commandMap, plugin, "sell", commandDefinition);

      assertNotNull(pluginCommand);
      assertEquals("Sell items through ZaminShop", pluginCommand.getDescription());
      assertEquals("/sell <hand|all>", pluginCommand.getUsage());
      assertEquals(Arrays.asList("handall", "sellall"), pluginCommand.getAliases());
      assertEquals("zaminshop.sellgui", pluginCommand.getPermission());

      Map<String, Command> knownCommands = knownCommands(commandMap);
      assertTrue(knownCommands.containsKey("sell"));
      assertTrue(knownCommands.containsKey("handall"));
      assertTrue(knownCommands.containsKey("sellall"));
   }

   @Test
   void unregisterPluginCommandRemovesRootAndAliases() throws Exception {
      Plugin plugin = mock(Plugin.class);
      when(plugin.getName()).thenReturn("ZaminShop");
      Server server = mock(Server.class);
      CommandMap commandMap = new SimpleCommandMap(server);

      Map<String, Object> commandDefinition = new HashMap<>();
      commandDefinition.put("aliases", Arrays.asList("handall", "sellall"));

      PluginCommand pluginCommand = PluginUtils.registerPluginCommand(commandMap, plugin, "sell", commandDefinition);
      Map<String, Command> knownCommands = knownCommands(commandMap);

      assertTrue(knownCommands.containsKey("sell"));
      assertTrue(knownCommands.containsKey("handall"));

      boolean unregistered = PluginUtils.unregisterPluginCommand(commandMap, knownCommands, plugin, pluginCommand);

      assertTrue(unregistered);
      assertFalse(knownCommands.containsKey("sell"));
      assertFalse(knownCommands.containsKey("handall"));
      assertFalse(knownCommands.containsKey("sellall"));
      assertFalse(knownCommands.containsKey("zaminshop:sell"));
   }

   @Test
   void ensureCommandRegisteredReturnsNullWhenCommandIsNotOwnedByPlugin() {
      Plugin plugin = mock(Plugin.class);
      PluginDescriptionFile description = new PluginDescriptionFile("ZaminShop", "1.0.0", "com.zamin.zaminshop.bootstrap.ZaminShopPlugin");

      when(plugin.getName()).thenReturn("ZaminShop");
      when(plugin.getDescription()).thenReturn(description);

      Server server = mock(Server.class);
      Plugin otherPlugin = mock(Plugin.class);
      PluginCommand existingCommand = mock(PluginCommand.class);
      when(existingCommand.getPlugin()).thenReturn(otherPlugin);
      when(server.getPluginCommand("sell")).thenReturn(existingCommand);
      when(plugin.getServer()).thenReturn(server);

      assertNull(PluginUtils.ensureCommandRegistered(plugin, "sell"));
   }

   @SuppressWarnings("unchecked")
   private static Map<String, Command> knownCommands(CommandMap commandMap) throws Exception {
      Field field = SimpleCommandMap.class.getDeclaredField("knownCommands");
      field.setAccessible(true);
      return (Map<String, Command>) field.get(commandMap);
   }
}
