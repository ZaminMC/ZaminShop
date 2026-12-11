package net.zaminmc.zaminshop.service.language;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.logging.Logger;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LanguageManagerTest {
   @TempDir
   Path dataFolder;

   @Test
   void fallsBackWithoutDirtyingOwnerLanguageFiles() throws Exception {
      ZaminShopPlugin plugin = this.mockPlugin();
      LanguageManager manager = new LanguageManager(plugin);
      this.writeLanguage("tr_TR.yml", "language:\n  code: \"tr_TR\"\n  name: \"Turkish\"\nprefix: \"ZaminShop > \"\nmessages:\n  noaccess: \"Yetki yok.\"\n");

      manager.reload("tr_TR");

      assertEquals("Yetki yok.", manager.get("MSG.NOACCESS"));
      assertEquals("Bought %item%.", manager.get("MSG.ITEM.BOUGHT"));
      assertEquals(1, manager.getStringList("HELP.PLAYER").size());
      String original = new String(Files.readAllBytes(this.dataFolder.resolve("lang").resolve("tr_TR.yml")), StandardCharsets.UTF_8);
      assertTrue(!original.contains("MSG.ITEM.BOUGHT"));
      assertTrue(!original.contains("HELP.PLAYER"));
   }

   @Test
   void bundledLanguageFileIsNotRewrittenWhenDefaultsAreMissing() throws Exception {
      ZaminShopPlugin plugin = this.mockPlugin();
      LanguageManager manager = new LanguageManager(plugin);
      this.writeLanguage("en_US.yml", "language:\n  code: \"en_US\"\n  name: \"English\"\nprefix: \"ZaminShop > \"\nmessages:\n  noaccess: \"No access.\"\n");
      String before = new String(Files.readAllBytes(this.dataFolder.resolve("lang").resolve("en_US.yml")), StandardCharsets.UTF_8);

      manager.reload("en_US");

      assertEquals("Bought %item%.", manager.get("MSG.ITEM.BOUGHT"));
      String after = new String(Files.readAllBytes(this.dataFolder.resolve("lang").resolve("en_US.yml")), StandardCharsets.UTF_8);
      assertEquals(before, after);
   }

   @Test
   void returnsReadableMissingMessageWhenFallbackKeyIsMissing() {
      ZaminShopPlugin plugin = this.mockPlugin();
      LanguageManager manager = new LanguageManager(plugin);

      manager.reload("en_US");

      assertEquals("MSG.DOES.NOT.EXIST", manager.get("MSG.DOES.NOT.EXIST"));
   }

   @Test
   void usesFileNameAsAuthoritativeLocaleCodeWhenMetadataIsWrong() throws Exception {
      ZaminShopPlugin plugin = this.mockPluginWithSpanishMetadataBug();
      LanguageManager manager = new LanguageManager(plugin);
      this.writeLanguage("es_ES.yml", "language:\n  code: \"en_US\"\n  name: \"English\"\nprefix: \"ZaminShop > \"\nmessages:\n  noaccess: \"Sin acceso.\"\n");

      manager.reload("en_US");
      assertEquals("No access.", manager.get("MSG.NOACCESS"));

      manager.reload("es_ES");
      assertEquals("Sin acceso.", manager.get("MSG.NOACCESS"));
   }

   @Test
   void resolvesCanonicalGuiKeysDirectly() {
      ZaminShopPlugin plugin = this.mockPluginWithCanonicalGuiKeys();
      LanguageManager manager = new LanguageManager(plugin);

      manager.reload("en_US");

      assertEquals("&ePrevious Page", manager.getIfPresent("GUI.NAVIGATION.PREVIOUS"));
      assertEquals("&7Click here to return", manager.getStringList("GUI.BUTTONS.GO_BACK.LORE").get(0));
      assertEquals(1, manager.getStringList("GUI.ACCESS.ITEM_NOACCESS.LORE").size());
      assertEquals("&cYou do not have permission to use this item.", manager.getStringList("GUI.ACCESS.ITEM_NOACCESS.LORE").get(0));
   }

   @Test
   void returnsSingletonLineWhenMessageKeyIsConfiguredAsString() {
      ZaminShopPlugin plugin = this.mockPlugin();
      LanguageManager manager = new LanguageManager(plugin);

      manager.reload("en_US");

      assertEquals(1, manager.getStringList("MSG.NOACCESS").size());
      assertEquals("No access.", manager.getStringList("MSG.NOACCESS").get(0));
   }

   @Test
   void sendsConfiguredMessageListsAsSeparateLines() {
      ZaminShopPlugin plugin = this.mockPlugin();
      LanguageManager manager = new LanguageManager(plugin);

      manager.reload("en_US");
      java.util.List<String> lines = manager.getFlexibleLines("MSG.MULTI", "%value%", "second");

      assertEquals(Arrays.asList("First line", "The second line"), lines);
   }

   @Test
   void splitsLegacyEmbeddedNewlinesIntoSeparateLines() {
      ZaminShopPlugin plugin = this.mockPlugin();
      LanguageManager manager = new LanguageManager(plugin);

      manager.reload("en_US");
      java.util.List<String> lines = manager.getFlexibleLines("MSG.LEGACY.MULTI");

      assertEquals(Arrays.asList("Line one", "Line two", ""), lines);
   }

   @Test
   void resolvesPrefixPlaceholderFromLanguageMessages() {
      ZaminShopPlugin plugin = this.mockPlugin();
      LanguageManager manager = new LanguageManager(plugin);

      manager.reload("en_US");

      assertEquals("ZaminShop > Manual prefix", manager.get("MSG.PREFIXED"));
   }

   @Test
   void usesFallbackDuringReloadWithoutUnknownLocaleWarnings() throws Exception {
      ZaminShopPlugin plugin = this.mockPlugin();
      LanguageManager manager = new LanguageManager(plugin);
      this.writeLanguage("unknown.yml", "language:\n  code: \"unknown\"\n  name: \"Unknown\"\nprefix: \"ZaminShop > \"\nmessages:\n  noaccess: \"No access.\"\n");

      manager.reload("unknown");
      manager.get("MSG.NUMBERFORMAT.SHORTSCALE.THOUSAND");

      verify(plugin, never()).warning(contains("in unknown.yml. Falling back to en_US.yml."));
   }

   @Test
   void resolvesShortScaleDefaultsWithoutMissingKeyWarnings() {
      ZaminShopPlugin plugin = this.mockPlugin();
      LanguageManager manager = new LanguageManager(plugin);

      manager.reload("en_US");

      assertEquals(" Thousand", manager.get("MSG.NUMBERFORMAT.SHORTSCALE.THOUSAND"));
      verify(plugin, never()).warning(contains("MSG.NUMBERFORMAT.SHORTSCALE.THOUSAND"));
   }

   @Test
   void resolvesHooksHeaderFromFallbackLists() {
      ZaminShopPlugin plugin = this.mockPlugin();
      LanguageManager manager = new LanguageManager(plugin);

      manager.reload("en_US");

      assertEquals(Arrays.asList("&8&m--------------------------------------------------", "&a&lZaminShop &fHooks", "&8&m--------------------------------------------------"), manager.getStringList("MSG.HOOKS.HEADER"));
   }

   private ZaminShopPlugin mockPlugin() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getDataFolder()).thenReturn(this.dataFolder.toFile());
      when(plugin.getLogger()).thenReturn(Logger.getLogger("ZaminShopTest"));
      when(plugin.getResource(anyString())).thenAnswer((invocation) -> {
         String path = invocation.getArgument(0);
         String content;
         if ("lang/en_US.yml".equals(path)) {
            content = "language:\n  code: \"en_US\"\n  name: \"English\"\n  author: \"Zamin\"\nprefix: \"ZaminShop > \"\nmessages:\n  noaccess: \"No access.\"\n  item:\n    bought: \"Bought %item%.\"\n  multi:\n    - \"First line\"\n    - \"The %value% line\"\n  legacy:\n    multi: \"Line one\\nLine two\\n\"\n  prefixed: \"%prefix%Manual prefix\"\nformatting:\n  number:\n    short-scale:\n      thousand: \" Thousand\"\nhelp:\n  player:\n    - \"/shop :: Open shop\"\n";
         } else {
            return null;
         }

         return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
      });
      return plugin;
   }

   private ZaminShopPlugin mockPluginWithSpanishMetadataBug() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getDataFolder()).thenReturn(this.dataFolder.toFile());
      when(plugin.getLogger()).thenReturn(Logger.getLogger("ZaminShopTest"));
      when(plugin.getResource(anyString())).thenAnswer((invocation) -> {
         String path = invocation.getArgument(0);
         String content;
         if ("lang/en_US.yml".equals(path)) {
            content = "language:\n  code: \"en_US\"\n  name: \"English\"\nprefix: \"ZaminShop > \"\nmessages:\n  noaccess: \"No access.\"\n";
         } else {
            return null;
         }

         return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
      });
      return plugin;
   }

   private ZaminShopPlugin mockPluginWithCanonicalGuiKeys() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getDataFolder()).thenReturn(this.dataFolder.toFile());
      when(plugin.getLogger()).thenReturn(Logger.getLogger("ZaminShopTest"));
      when(plugin.getResource(anyString())).thenAnswer((invocation) -> {
         String path = invocation.getArgument(0);
         if (!"lang/en_US.yml".equals(path)) {
            return null;
         }

         String content = "language:\n  code: \"en_US\"\n  name: \"English\"\ngui:\n  access:\n    item-noaccess:\n      lore:\n        - \"&cYou do not have permission to use this item.\"\n  navigation:\n    previous: \"&ePrevious Page\"\n  buttons:\n    go-back:\n      lore:\n        - \"&7Click here to return\"\n        - \"&7to the shop directory\"\n";
         return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
      });
      return plugin;
   }

   private void writeLanguage(String fileName, String content) throws Exception {
      Path langDir = this.dataFolder.resolve("lang");
      Files.createDirectories(langDir);
      Files.write(langDir.resolve(fileName), content.getBytes(StandardCharsets.UTF_8));
   }
}
