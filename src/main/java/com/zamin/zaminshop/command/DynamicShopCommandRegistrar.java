package com.zamin.zaminshop.command;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.ShopPackDefinition;
import com.zamin.zaminshop.util.PluginUtils;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;

public class DynamicShopCommandRegistrar {
   private final ZaminShopPlugin plugin;
   private final Map<String, Command> registeredCommands = new LinkedHashMap<>();

   public DynamicShopCommandRegistrar(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   public void reload(Map<String, ShopPackDefinition> packsById, ZaminShopCommand executor, ZaminShopTabCompleterService tabCompleter) {
      this.unregisterAll();
      if (packsById == null || packsById.isEmpty()) {
         return;
      }

      Map<String, String> resolvedMappings = new LinkedHashMap<>();
      for(ShopPackDefinition pack : packsById.values()) {
         Set<String> commands = pack.getCommandLabels();
         if (commands == null) {
            continue;
         }

         for(String commandLabel : commands) {
            String normalized = normalize(commandLabel);
            if (normalized.isEmpty()) {
               continue;
            }

            String existingPack = resolvedMappings.putIfAbsent(normalized, pack.getId());
            if (existingPack != null) {
               this.plugin.warning("Warning: command '" + normalized + "' is already registered to shop pack '" + existingPack + "'. Skipping duplicate registration from shop pack '" + pack.getId() + "'.");
               continue;
            }

            if ("shop".equals(normalized) || "zaminshop".equals(normalized) || "zshop".equals(normalized) || "zhop".equals(normalized) || "sell".equals(normalized)) {
               continue;
            }

            if (PluginUtils.isCommandRegistered(normalized)) {
               this.plugin.warning("Warning: shop open command '" + normalized + "' is already registered by another command source. Skipping dynamic registration for shop pack '" + pack.getId() + "'.");
               continue;
            }

            DynamicShopCommand command = new DynamicShopCommand(normalized, executor, tabCompleter);
            if (registerCommand(command)) {
               this.registeredCommands.put(normalized, command);
            }
         }
      }
   }

   public void unregisterAll() {
      if (this.registeredCommands.isEmpty()) {
         return;
      }

      for(String label : new ArrayList<>(this.registeredCommands.keySet())) {
         PluginUtils.unregisterKnownCommand(label);
      }
      this.registeredCommands.clear();
   }

   public List<String> getRegisteredLabels() {
      return Collections.unmodifiableList(new ArrayList<>(this.registeredCommands.keySet()));
   }

   private boolean registerCommand(Command command) {
      try {
         CommandMap commandMap = getCommandMap();
         commandMap.register(this.plugin.getName().toLowerCase(Locale.ROOT), command);
         return true;
      } catch (ReflectiveOperationException exception) {
         this.plugin.getLogger().warning("Failed to register dynamic shop command '" + command.getName() + "': " + exception.getMessage());
         return false;
      }
   }

   private static CommandMap getCommandMap() throws ReflectiveOperationException {
      Field commandMapField = Bukkit.getServer().getClass().getDeclaredField("commandMap");
      commandMapField.setAccessible(true);
      return (CommandMap)commandMapField.get(Bukkit.getServer());
   }

   private static String normalize(String value) {
      if (value == null) {
         return "";
      }

      String normalized = value.trim().toLowerCase(Locale.ROOT);
      return normalized.startsWith("/") ? normalized.substring(1) : normalized;
   }
}
