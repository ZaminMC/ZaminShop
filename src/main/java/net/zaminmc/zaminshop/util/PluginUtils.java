package net.zaminmc.zaminshop.util;

import java.lang.reflect.Field;
import java.util.Map;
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

   private static PluginManager safePluginManager() {
      // Bukkit.getServer() is null in headless contexts such as unit tests and
      // very early bootstrap; treat that as "no plugins installed" instead of
      // crashing the caller.
      return Bukkit.getServer() == null ? null : Bukkit.getPluginManager();
   }

   public static boolean isPluginInstalled(String pluginName) {
      PluginManager pluginManager = safePluginManager();
      if (pluginManager == null) {
         return false;
      }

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
      PluginManager pluginManager = safePluginManager();
      if (pluginManager == null) {
         return false;
      }

      Plugin plugin = pluginManager.getPlugin(pluginName);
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
      PluginCommand pluginCommand = plugin.getServer().getPluginCommand(commandName);
      if (pluginCommand == null) {
         plugin.getLogger().warning("Cannot unregister missing command: " + commandName);
         return;
      }

      try {
         CommandMap commandMap = getCommandMap();
         Map<String, org.bukkit.command.Command> knownCommands = getKnownCommands();
         String pluginPrefix = plugin.getName().toLowerCase();

         knownCommands.remove(commandName);
         knownCommands.remove(pluginPrefix + ":" + commandName);

         for(String alias : pluginCommand.getAliases()) {
            knownCommands.remove(alias);
            knownCommands.remove(pluginPrefix + ":" + alias);
         }

         boolean unregistered = pluginCommand.unregister(commandMap);
         if (unregistered) {
            plugin.getLogger().info("Successfully unregistered command: " + pluginCommand.getName());
         } else {
            plugin.getLogger().warning("Failed to unregister command: " + pluginCommand.getName());
         }
      } catch (ReflectiveOperationException exception) {
         plugin.getLogger().log(Level.WARNING, "Something went wrong while trying to unregister command: " + commandName, exception);
      }
   }

   public static void unregisterKnownCommand(String commandName) {
      unregisterKnownCommand(commandName, null);
   }

   /**
    * Removes command-map entries only when they belong to the expected command.
    * This is required for fallback registrations where another plugin owns the
    * plain label and ZaminShop receives only a namespaced mapping.
    *
    * @param commandName root command label
    * @param expectedCommand command instance registered by ZaminShop, or
    *                        {@code null} to retain the previous broad behavior
    */
   public static void unregisterKnownCommand(String commandName, org.bukkit.command.Command expectedCommand) {
      if (commandName == null || commandName.trim().isEmpty()) {
         return;
      }

      String normalized = commandName.trim().toLowerCase();
      try {
         Map<String, org.bukkit.command.Command> knownCommands = getKnownCommands();
         org.bukkit.command.Command command = knownCommands.get(normalized);
         if (expectedCommand == null || command == expectedCommand) {
            knownCommands.remove(normalized);
         }

         String namespaced = "zaminshop:" + normalized;
         org.bukkit.command.Command namespacedCommand = knownCommands.get(namespaced);
         if (expectedCommand == null || namespacedCommand == expectedCommand) {
            knownCommands.remove(namespaced);
         }

         command = expectedCommand == null ? command : expectedCommand;
         if (command != null) {
            command.unregister(getCommandMap());
         }
      } catch (ReflectiveOperationException ignored) {
      }
   }

   private static boolean classExists(String className) {
      return HookReflection.isClassAvailable(className);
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


