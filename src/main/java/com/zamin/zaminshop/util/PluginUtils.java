package com.zamin.zaminshop.util;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

public final class PluginUtils {
   private PluginUtils() {
   }

   public static boolean isPluginInstalled(String pluginName) {
      PluginManager pluginManager = Bukkit.getPluginManager();
      if (Constants.PLUGIN_CUSTOMITEMS.equals(pluginName)) {
         return pluginManager.getPlugin(Constants.PLUGIN_CUSTOMITEMS) != null
               && classExists("com.jojodmo.customitems.api.CustomItemsAPI");
      }

      if (Constants.PLUGIN_MYTHICMOBS.equals(pluginName)) {
         return pluginManager.getPlugin(Constants.PLUGIN_MYTHICMOBS) != null
               && classExists("io.lumine.mythic.bukkit.MythicBukkit");
      }

      return pluginManager.getPlugin(pluginName) != null;
   }

   public static boolean isPluginEnabled(String pluginName) {
      Plugin plugin = Bukkit.getPluginManager().getPlugin(pluginName);
      return plugin != null && plugin.isEnabled();
   }

   public static boolean isPluginInstalledAndEnabled(String pluginName) {
      return isPluginInstalled(pluginName) && isPluginEnabled(pluginName);
   }

   public static boolean isCommandRegistered(String commandName) {
      if (commandName == null || commandName.trim().isEmpty()) {
         return false;
      }

      String normalizedCommand = commandName.trim().toLowerCase();
      try {
         Map<String, org.bukkit.command.Command> knownCommands = getKnownCommands();
         return knownCommands.containsKey(normalizedCommand);
      } catch (ReflectiveOperationException exception) {
         return Bukkit.getPluginCommand(normalizedCommand) != null;
      }
   }

   public static void unregisterCommand(Plugin plugin, String commandName) {
      unregisterCommand(plugin, commandName, true);
   }

   public static void unregisterCommand(Plugin plugin, String commandName, boolean warnIfMissing) {
      PluginCommand pluginCommand = plugin.getServer().getPluginCommand(commandName);
      if (pluginCommand == null) {
         if (warnIfMissing) {
            plugin.getLogger().warning("Cannot unregister missing command: " + commandName);
         }
         return;
      }

      try {
         CommandMap commandMap = getCommandMap();
         Map<String, org.bukkit.command.Command> knownCommands = getKnownCommands();
         boolean unregistered = unregisterPluginCommand(commandMap, knownCommands, plugin, pluginCommand);
         if (unregistered) {
            plugin.getLogger().info("Successfully unregistered command: " + pluginCommand.getName());
         } else {
            plugin.getLogger().warning("Failed to unregister command: " + pluginCommand.getName());
         }
      } catch (ReflectiveOperationException exception) {
         plugin.getLogger().log(Level.WARNING, "Something went wrong while trying to unregister command: " + commandName, exception);
      }
   }

   public static PluginCommand ensureCommandRegistered(Plugin plugin, String commandName) {
      if (commandName == null || commandName.trim().isEmpty()) {
         return null;
      }

      String normalizedCommand = commandName.trim().toLowerCase(Locale.ROOT);
      PluginCommand existingCommand = plugin.getServer().getPluginCommand(normalizedCommand);
      if (existingCommand != null) {
         return existingCommand.getPlugin() == plugin ? existingCommand : null;
      }

      Map<String, Map<String, Object>> commandDefinitions = plugin.getDescription().getCommands();
      if (commandDefinitions == null) {
         return null;
      }

      Map<String, Object> commandDefinition = commandDefinitions.get(normalizedCommand);
      if (commandDefinition == null) {
         return null;
      }

      try {
         CommandMap commandMap = getCommandMap();
         return registerPluginCommand(commandMap, plugin, normalizedCommand, commandDefinition);
      } catch (ReflectiveOperationException exception) {
         plugin.getLogger().log(Level.WARNING, "Failed to re-register plugin command: " + normalizedCommand, exception);
         return null;
      }
   }

   public static void unregisterKnownCommand(String commandName) {
      if (commandName == null || commandName.trim().isEmpty()) {
         return;
      }

      String normalized = commandName.trim().toLowerCase();
      try {
         Map<String, org.bukkit.command.Command> knownCommands = getKnownCommands();
         org.bukkit.command.Command command = knownCommands.remove(normalized);
         if (command != null) {
            command.unregister(getCommandMap());
         }

         knownCommands.remove("zaminshop:" + normalized);
      } catch (ReflectiveOperationException ignored) {
      }
   }

   static PluginCommand registerPluginCommand(CommandMap commandMap, Plugin plugin, String commandName, Map<String, Object> commandDefinition) throws ReflectiveOperationException {
      PluginCommand pluginCommand = createPluginCommand(commandName, plugin);
      applyCommandDefinition(pluginCommand, commandDefinition);
      commandMap.register(plugin.getName().toLowerCase(Locale.ROOT), pluginCommand);
      return pluginCommand;
   }

   static boolean unregisterPluginCommand(CommandMap commandMap, Map<String, org.bukkit.command.Command> knownCommands, Plugin plugin, PluginCommand pluginCommand) {
      String pluginPrefix = plugin.getName().toLowerCase(Locale.ROOT);
      String commandName = pluginCommand.getName().toLowerCase(Locale.ROOT);
      knownCommands.remove(commandName);
      knownCommands.remove(pluginPrefix + ":" + commandName);

      for(String alias : pluginCommand.getAliases()) {
         String normalizedAlias = alias.toLowerCase(Locale.ROOT);
         knownCommands.remove(normalizedAlias);
         knownCommands.remove(pluginPrefix + ":" + normalizedAlias);
      }

      return pluginCommand.unregister(commandMap);
   }

   private static PluginCommand createPluginCommand(String commandName, Plugin plugin) throws ReflectiveOperationException {
      java.lang.reflect.Constructor<PluginCommand> constructor = PluginCommand.class.getDeclaredConstructor(String.class, Plugin.class);
      constructor.setAccessible(true);
      return constructor.newInstance(commandName, plugin);
   }

   private static void applyCommandDefinition(PluginCommand pluginCommand, Map<String, Object> commandDefinition) throws ReflectiveOperationException {
      pluginCommand.setDescription(stringValue(commandDefinition.get("description"), ""));
      pluginCommand.setUsage(stringValue(commandDefinition.get("usage"), ""));
      pluginCommand.setAliases(stringList(commandDefinition.get("aliases")));

      String permission = stringValue(commandDefinition.get("permission"), null);
      if (permission != null && !permission.trim().isEmpty()) {
         pluginCommand.setPermission(permission);
      }

      String permissionMessage = stringValue(commandDefinition.get("permission-message"), null);
      if (permissionMessage != null && !permissionMessage.trim().isEmpty()) {
         setPermissionMessage(pluginCommand, permissionMessage);
      }
   }

   private static void setPermissionMessage(PluginCommand pluginCommand, String permissionMessage) throws ReflectiveOperationException {
      Method method = PluginCommand.class.getMethod("setPermissionMessage", String.class);
      method.invoke(pluginCommand, permissionMessage);
   }

   private static String stringValue(Object value, String fallback) {
      if (value == null) {
         return fallback;
      }

      String stringValue = String.valueOf(value).trim();
      return stringValue.isEmpty() ? fallback : stringValue;
   }

   private static List<String> stringList(Object value) {
      if (value == null) {
         return Collections.emptyList();
      }

      List<String> values = new ArrayList<>();
      if (value instanceof Iterable) {
         for(Object element : (Iterable<?>)value) {
            if (element != null) {
               String normalized = String.valueOf(element).trim();
               if (!normalized.isEmpty()) {
                  values.add(normalized);
               }
            }
         }
      } else {
         String normalized = String.valueOf(value).trim();
         if (!normalized.isEmpty()) {
            values.add(normalized);
         }
      }

      return values;
   }

   private static boolean classExists(String className) {
      try {
         Class.forName(className);
         return true;
      } catch (ClassNotFoundException exception) {
         return false;
      }
   }

   private static CommandMap getCommandMap() throws ReflectiveOperationException {
      Field commandMapField = Bukkit.getServer().getClass().getDeclaredField("commandMap");
      commandMapField.setAccessible(true);
      return (CommandMap)commandMapField.get(Bukkit.getServer());
   }

   @SuppressWarnings("unchecked")
   private static Map<String, org.bukkit.command.Command> getKnownCommands() throws ReflectiveOperationException {
      CommandMap commandMap = getCommandMap();
      if (!(commandMap instanceof SimpleCommandMap)) {
         throw new NoSuchFieldException("knownCommands");
      }

      Field knownCommandsField = SimpleCommandMap.class.getDeclaredField("knownCommands");
      knownCommandsField.setAccessible(true);
      return (Map<String, org.bukkit.command.Command>)knownCommandsField.get(commandMap);
   }
}


