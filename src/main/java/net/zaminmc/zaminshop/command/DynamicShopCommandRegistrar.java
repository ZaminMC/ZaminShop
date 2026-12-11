package net.zaminmc.zaminshop.command;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopPackDefinition;
import net.zaminmc.zaminshop.gui.menu.ZMenuRegistry;
import net.zaminmc.zaminshop.util.PluginUtils;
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
   private final CommandRegistrationBackend commandBackend;
   private final Map<String, Command> registeredCommands = new LinkedHashMap<>();

   public DynamicShopCommandRegistrar(ZaminShopPlugin plugin) {
      this(plugin, new BukkitCommandRegistrationBackend(plugin));
   }

   DynamicShopCommandRegistrar(ZaminShopPlugin plugin, CommandRegistrationBackend commandBackend) {
      this.plugin = plugin;
      this.commandBackend = commandBackend;
   }

   public void reload(Map<String, ShopPackDefinition> packsById, ZMenuRegistry menuRegistry, Set<Shop> shops, ZaminShopCommand executor, ZaminShopTabCompleterService tabCompleter) {
      this.unregisterAll();
      if ((packsById == null || packsById.isEmpty()) && (menuRegistry == null || menuRegistry.getMenus().isEmpty()) && (shops == null || shops.isEmpty())) {
         return;
      }

      Map<String, String> resolvedRoots = new LinkedHashMap<>();
      if (packsById != null) {
         for(ShopPackDefinition pack : packsById.values()) {
            boolean registerCommand = menuRegistry != null && menuRegistry.get(pack.getMenuId()) != null && menuRegistry.get(pack.getMenuId()).isRegisterCommand();
            this.registerCommands(pack.getCommandLabels(), registerCommand, "shop pack '" + pack.getId() + "'", resolvedRoots, executor, tabCompleter);
         }
      }

      if (menuRegistry != null) {
         for(Map.Entry<String, net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition> entry : menuRegistry.getMenus().entrySet()) {
            if (entry.getKey() != null && entry.getKey().startsWith("shop-pack:")) {
               continue;
            }

            this.registerCommands(entry.getValue().getOpenCommands(), entry.getValue().isRegisterCommand(), "menu '" + entry.getKey() + "'", resolvedRoots, executor, tabCompleter);
         }
      }

      if (shops != null) {
         for(Shop shop : shops) {
            if (shop != null && shop.getMenuDefinition() != null) {
               this.registerCommands(shop.getMenuDefinition().getOpenCommands(), shop.getMenuDefinition().isRegisterCommand(), "shop '" + shop.getId() + "'", resolvedRoots, executor, tabCompleter);
            }
         }
      }
   }

   private void registerCommands(Iterable<String> commandTexts, boolean registerCommand, String owner, Map<String, String> resolvedRoots, ZaminShopCommand executor, ZaminShopTabCompleterService tabCompleter) {
      if (commandTexts == null) {
         return;
      }

      for(String commandText : commandTexts) {
         String rootLabel = rootLabel(commandText);
         if (rootLabel.isEmpty()) {
            continue;
         }

         String existingOwner = resolvedRoots.putIfAbsent(rootLabel, owner);
         if (existingOwner != null) {
            this.plugin.warning(this.formatWarning(Lang.WARN_COMMAND_ROOT_DUPLICATE, rootLabel, existingOwner, owner));
            continue;
         }

         if (!registerCommand) {
            continue;
         }

         if (this.commandBackend.isRegistered(rootLabel)) {
            if (!isHandledByBuiltInRoot(rootLabel)) {
               this.plugin.warning(this.formatWarning(Lang.WARN_COMMAND_ROOT_CONFLICT, rootLabel, "", owner));
            }
            continue;
         }

         DynamicShopCommand command = new DynamicShopCommand(rootLabel, executor, tabCompleter);
         if (registerCommand(command)) {
            this.registeredCommands.put(rootLabel, command);
         }
      }
   }

   public void unregisterAll() {
      if (this.registeredCommands.isEmpty()) {
         return;
      }

      for(Map.Entry<String, Command> entry : new ArrayList<>(this.registeredCommands.entrySet())) {
         this.commandBackend.unregister(entry.getKey(), entry.getValue());
      }
      this.registeredCommands.clear();
   }

   public List<String> getRegisteredLabels() {
      return Collections.unmodifiableList(new ArrayList<>(this.registeredCommands.keySet()));
   }

   private boolean registerCommand(Command command) {
      try {
         this.commandBackend.register(command);
         return true;
      } catch (ReflectiveOperationException exception) {
         this.plugin.getLogger().warning(Lang.WARN_DYNAMIC_COMMAND_REGISTER_FAILED.format("%command%", command.getName(), "%reason%", exception.getMessage()));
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

   private static String rootLabel(String value) {
      String normalized = normalize(value);
      if (normalized.isEmpty()) {
         return "";
      }

      int separator = normalized.indexOf(' ');
      return separator < 0 ? normalized : normalized.substring(0, separator);
   }

   private static boolean isHandledByBuiltInRoot(String rootLabel) {
      return "shop".equals(rootLabel) || "zaminshop".equals(rootLabel) || "zshop".equals(rootLabel) || "zhop".equals(rootLabel);
   }

   private String formatWarning(Lang template, String command, String existing, String target) {
      return template.toString().replace("%command%", command).replace("%existing%", existing).replace("%target%", target);
   }

   interface CommandRegistrationBackend {
      boolean isRegistered(String label);

      void register(Command command) throws ReflectiveOperationException;

      void unregister(String label, Command command);
   }

   private static final class BukkitCommandRegistrationBackend implements CommandRegistrationBackend {
      private final ZaminShopPlugin plugin;

      private BukkitCommandRegistrationBackend(ZaminShopPlugin plugin) {
         this.plugin = plugin;
      }

      @Override
      public boolean isRegistered(String label) {
         return PluginUtils.isCommandRegistered(label);
      }

      @Override
      public void register(Command command) throws ReflectiveOperationException {
         CommandMap commandMap = getCommandMap();
         commandMap.register(this.plugin.getName().toLowerCase(Locale.ROOT), command);
      }

      @Override
      public void unregister(String label, Command command) {
         PluginUtils.unregisterKnownCommand(label, command);
      }

      private static CommandMap getCommandMap() throws ReflectiveOperationException {
         Field commandMapField = Bukkit.getServer().getClass().getDeclaredField("commandMap");
         commandMapField.setAccessible(true);
         return (CommandMap)commandMapField.get(Bukkit.getServer());
      }
   }
}
