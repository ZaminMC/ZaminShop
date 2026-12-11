package net.zaminmc.zaminshop.command;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.ShopPackDefinition;
import net.zaminmc.zaminshop.gui.menu.ZMenuRegistry;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition;
import net.zaminmc.zaminshop.gui.pagination.PaginationLayout;
import java.io.File;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.command.Command;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class DynamicShopCommandRegistrarTest {
   @Test
   void startupOnlyCommandsAreUnregisteredOnReloadAndDisable() {
      RecordingCommandBackend backend = new RecordingCommandBackend();
      DynamicShopCommandRegistrar registrar = new DynamicShopCommandRegistrar(mock(ZaminShopPlugin.class), backend);
      ZaminShopCommand executor = mock(ZaminShopCommand.class);
      ZaminShopTabCompleterService tabCompleter = mock(ZaminShopTabCompleterService.class);

      ShopPackDefinition pack = new ShopPackDefinition("survival", "Survival", "survival", "main.yml", new File("survival"));
      pack.replaceCommandLabels(Collections.singleton("shop"));
      Map<String, ShopPackDefinition> packs = new LinkedHashMap<String, ShopPackDefinition>();
      packs.put(pack.getId(), pack);

      Map<String, ZMenuDefinition> menuDefinitions = new LinkedHashMap<String, ZMenuDefinition>();
      menuDefinitions.put(pack.getMenuId(), new ZMenuDefinition(pack.getMenuId(), "Shop", 54, false, 0, true, Collections.singletonList("shop"), Collections.<String>emptyList(), Collections.<String>emptyList(), null, Collections.emptyMap(), PaginationLayout.empty()));
      ZMenuRegistry menuRegistry = ZMenuRegistry.replaceMenus(null, menuDefinitions, Collections.<String>emptyList());

      registrar.reload(packs, menuRegistry, Collections.emptySet(), executor, tabCompleter);
      Command reloadCommand = backend.registered.get("shop");
      assertEquals(Collections.singletonList("shop"), registrar.getRegisteredLabels());

      registrar.reload(Collections.emptyMap(), null, Collections.emptySet(), executor, tabCompleter);
      assertSame(reloadCommand, backend.unregistered.get("shop"));
      assertTrue(registrar.getRegisteredLabels().isEmpty());

      registrar.reload(packs, menuRegistry, Collections.emptySet(), executor, tabCompleter);
      Command disableCommand = backend.registered.get("shop");
      registrar.unregisterAll();
      assertSame(disableCommand, backend.unregistered.get("shop"));
      assertTrue(registrar.getRegisteredLabels().isEmpty());
   }

   private static final class RecordingCommandBackend implements DynamicShopCommandRegistrar.CommandRegistrationBackend {
      private final Map<String, Command> registered = new LinkedHashMap<String, Command>();
      private final Map<String, Command> unregistered = new LinkedHashMap<String, Command>();

      @Override
      public boolean isRegistered(String label) {
         return this.registered.containsKey(label);
      }

      @Override
      public void register(Command command) {
         this.registered.put(command.getName(), command);
      }

      @Override
      public void unregister(String label, Command command) {
         this.unregistered.put(label, command);
         this.registered.remove(label);
      }
   }
}
