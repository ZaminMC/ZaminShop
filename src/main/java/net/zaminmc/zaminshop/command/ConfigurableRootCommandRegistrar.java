package net.zaminmc.zaminshop.command;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.zaminmc.zaminshop.util.PluginUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandMap;
import org.bukkit.command.TabCompleter;

public final class ConfigurableRootCommandRegistrar {
   private final ZaminShopPlugin plugin;
   private final Map<String, Command> registeredCommands = new LinkedHashMap<String, Command>();

   public ConfigurableRootCommandRegistrar(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   public void reload(String owner, Iterable<String> labels, String description, String usage, CommandExecutor executor, TabCompleter tabCompleter) {
      this.unregister(owner);
      if (labels == null) {
         return;
      }

      for (String value : labels) {
         String label = normalize(value);
         if (label.isEmpty()) {
            continue;
         }
         ConfigurableRootCommand command = new ConfigurableRootCommand(label, description, usage, executor, tabCompleter);
         if (this.register(command)) {
            this.registeredCommands.put(ownerKey(owner, label), command);
         }
      }
   }

   public void unregister(String owner) {
      String prefix = ownerKey(owner, "");
      for (Map.Entry<String, Command> entry : new ArrayList<Map.Entry<String, Command>>(this.registeredCommands.entrySet())) {
         if (!entry.getKey().startsWith(prefix)) {
            continue;
         }
         PluginUtils.unregisterKnownCommand(entry.getValue().getName(), entry.getValue());
         this.registeredCommands.remove(entry.getKey());
      }
   }

   public void unregisterAll() {
      for (Map.Entry<String, Command> entry : new ArrayList<Map.Entry<String, Command>>(this.registeredCommands.entrySet())) {
         PluginUtils.unregisterKnownCommand(entry.getValue().getName(), entry.getValue());
         this.registeredCommands.remove(entry.getKey());
      }
   }

   private boolean register(Command command) {
      try {
         CommandMap commandMap = getCommandMap();
         commandMap.register(this.plugin.getName().toLowerCase(Locale.ROOT), command);
         return true;
      } catch (ReflectiveOperationException exception) {
         this.plugin.getLogger().warning("Could not register command '" + command.getName() + "': " + exception.getMessage());
         return false;
      }
   }

   private static String normalize(String value) {
      if (value == null) {
         return "";
      }
      String normalized = value.trim().toLowerCase(Locale.ROOT);
      return normalized.startsWith("/") ? normalized.substring(1) : normalized;
   }

   private static String ownerKey(String owner, String label) {
      return normalize(owner) + ":" + normalize(label);
   }

   private static CommandMap getCommandMap() throws ReflectiveOperationException {
      Field commandMapField = Bukkit.getServer().getClass().getDeclaredField("commandMap");
      commandMapField.setAccessible(true);
      return (CommandMap) commandMapField.get(Bukkit.getServer());
   }
}
