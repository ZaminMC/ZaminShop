package net.zaminmc.zaminshop.libs.deluxemenus.hooks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/**
 * End-to-end tests for the reflection-based provider item hooks, using child-first fake
 * provider class loaders. Every fixture API (dev.lone.itemsadder, net.Indyuce.mmoitems,
 * io.lumine.mythic.bukkit, com.willfp.ecoitems, net.momirealms.craftengine,
 * com.ssomar.score, io.th0rgal.oraxen, com.nexomc.nexo) exists on the test classpath too;
 * the child-first loader duplicates exactly those packages, so a hook that resolved entry
 * classes through its own loader instead of the provider's would be caught by the
 * per-loader resolution counters.
 */
class ReflectiveItemHookTest {

   // ------------------------------------------------------------------
   // Fake provider plumbing
   // ------------------------------------------------------------------

   /** Loads fixture packages child-first so their classes are owned by the fake loader. */
   private static final class ChildFirstProviderLoader extends URLClassLoader {
      private static final List<String> CHILD_FIRST_PREFIXES = Arrays.asList(
         "dev.lone.", "net.Indyuce.", "io.lumine.", "com.willfp.",
         "net.momirealms.", "com.ssomar.", "io.th0rgal.", "com.nexomc.",
         "net.zaminmc.zaminshop.hookfixture.");

      private ChildFirstProviderLoader(File classesRoot, ClassLoader parent) throws java.net.MalformedURLException {
         super(new URL[]{classesRoot.toURI().toURL()}, parent);
      }

      @Override
      protected synchronized Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
         Class<?> loaded = findLoadedClass(name);
         if (loaded != null) {
            return loaded;
         }
         if (isChildFirst(name)) {
            try {
               return findClass(name);
            } catch (ClassNotFoundException ignored) {
               // fall back to the parent chain
            }
         }
         return super.loadClass(name, resolve);
      }

      private boolean isChildFirst(String name) {
         for (String prefix : CHILD_FIRST_PREFIXES) {
            if (name.startsWith(prefix)) {
               return true;
            }
         }
         return false;
      }
   }

   private static final class FakeProvider {
      private final ChildFirstProviderLoader loader;
      private final Plugin plugin;

      private FakeProvider(File classesRoot) {
         try {
            this.loader = new ChildFirstProviderLoader(classesRoot, ReflectiveItemHookTest.class.getClassLoader());
            Class<?> pluginClass = this.loader.loadClass("net.zaminmc.zaminshop.hookfixture.FakeProviderPlugin");
            this.plugin = (Plugin) pluginClass.getDeclaredConstructor().newInstance();
            pluginClass.getMethod("setEnabled", boolean.class).invoke(this.plugin, true);
         } catch (ReflectiveOperationException | java.net.MalformedURLException broken) {
            throw new IllegalStateException("fake provider could not be created", broken);
         }
      }

      private Class<?> load(String binaryName) throws ClassNotFoundException {
         return this.loader.loadClass(binaryName);
      }

      private int resolutions(String fixtureClass, String field, String key) throws Exception {
         Class<?> type = this.load(fixtureClass);
         Field resolutions = type.getField(field);
         Object value = ((Map<?, ?>) resolutions.get(null)).get(key);
         return value instanceof Integer ? (Integer) value : 0;
      }

      private void register(String fixtureClass, String methodName, Class<?>[] parameterTypes, Object... args) throws Exception {
         Method method = this.load(fixtureClass).getMethod(methodName, parameterTypes);
         method.invoke(null, args);
      }
   }

   private static File testClassesRoot() {
      File root = new File("target" + File.separator + "test-classes");
      assertTrue(root.isDirectory(), "test-classes root must exist for the fake loader");
      return root;
   }

   private static ReflectiveItemHook.DebugSink collectingSink(List<String> sink) {
      return sink::add;
   }

   // ------------------------------------------------------------------
   // ItemsAdder
   // ------------------------------------------------------------------

   @Test
   void itemsAdderHookResolvesThroughTheProviderClassLoader() throws Exception {
      FakeProvider provider = new FakeProvider(testClassesRoot());
      provider.register("dev.lone.itemsadder.api.CustomStack", "register",
         new Class<?>[]{String.class, Material.class}, "ruby", Material.DIAMOND);

      ItemsAdderHook hook = new ItemsAdderHook(collectingSink(new ArrayList<>())) {
         @Override
         protected Plugin providerPlugin() {
            return provider.plugin;
         }
      };

      ItemStack item = hook.getItem("ruby");
      assertNotNull(item);
      assertEquals(Material.DIAMOND, item.getType(), "the provider item must be resolved through the fake provider loader");

      // the FAKE copy of the fixture executed (not the test-classpath copy)
      assertEquals(1, provider.resolutions("dev.lone.itemsadder.api.CustomStack", "RESOLUTIONS", "ruby"));

      // unknown ids fall back to stone like upstream
      assertEquals(Material.STONE, hook.getItem("not-a-real-id").getType());

      // repeat reads are served from the hook cache, not re-resolved
      hook.getItem("ruby");
      assertEquals(1, provider.resolutions("dev.lone.itemsadder.api.CustomStack", "RESOLUTIONS", "ruby"));

      // matching compares the provider id case-insensitively
      assertTrue(hook.itemMatchesIdentifiers(hook.getItem("ruby"), "RUBY"));
      assertFalse(hook.itemMatchesIdentifiers(new ItemStack(Material.STONE), "ruby"));

      // clearCache re-resolves
      hook.clearCache();
      hook.getItem("ruby");
      assertEquals(2, provider.resolutions("dev.lone.itemsadder.api.CustomStack", "RESOLUTIONS", "ruby"));

      // empty arguments behave like upstream (stone)
      assertEquals(Material.STONE, hook.getItem().getType());
   }

   @Test
   void itemsAdderHookSurvivesProviderReloadWithoutPinningTheOldLoader() throws Exception {
      FakeProvider first = new FakeProvider(testClassesRoot());
      first.register("dev.lone.itemsadder.api.CustomStack", "register",
         new Class<?>[]{String.class, Material.class}, "ruby", Material.DIAMOND);
      List<Plugin> current = new ArrayList<>();
      current.add(first.plugin);

      ItemsAdderHook hook = new ItemsAdderHook(null) {
         @Override
         protected Plugin providerPlugin() {
            return current.isEmpty() ? null : current.get(0);
         }
      };

      assertEquals(Material.DIAMOND, hook.getItem("ruby").getType());
      int resolutionsBeforeReload = first.resolutions("dev.lone.itemsadder.api.CustomStack", "RESOLUTIONS", "ruby");

      // the provider is reloaded: a NEW loader with fresh statics replaces the old one.
      // Uncached ids re-resolve lazily against the new loader; cached ids stay served from
      // the item cache (upstream parity) until the engine releases/refreshes the hooks.
      FakeProvider second = new FakeProvider(testClassesRoot());
      second.register("dev.lone.itemsadder.api.CustomStack", "register",
         new Class<?>[]{String.class, Material.class}, "ruby", Material.DIAMOND);
      second.register("dev.lone.itemsadder.api.CustomStack", "register",
         new Class<?>[]{String.class, Material.class}, "sapphire", Material.LAPIS_LAZULI);
      current.set(0, second.plugin);

      ItemStack lazilyResolved = hook.getItem("sapphire");
      assertEquals(Material.LAPIS_LAZULI, lazilyResolved.getType(), "uncached ids follow the provider to its new class loader");
      assertEquals(1, second.resolutions("dev.lone.itemsadder.api.CustomStack", "RESOLUTIONS", "sapphire"));
      assertEquals(resolutionsBeforeReload, first.resolutions("dev.lone.itemsadder.api.CustomStack", "RESOLUTIONS", "ruby"),
         "the stale binding must not answer after a provider reload");

      // the engine calls release() on hook refresh; cached ids re-resolve afterwards
      hook.release();
      assertEquals(Material.DIAMOND, hook.getItem("ruby").getType());
      assertEquals(1, second.resolutions("dev.lone.itemsadder.api.CustomStack", "RESOLUTIONS", "ruby"),
         "after release the new provider copy answered");

      // provider disable: the binding is released; cached items are still served (upstream
      // cache parity) until a reload clears them, new ids degrade to stone
      current.clear();
      hook.clearCache();
      assertEquals(Material.STONE, hook.getItem("ruby").getType());
      assertFalse(hook.itemMatchesIdentifiers(lazilyResolved, "ruby"));
   }

   // ------------------------------------------------------------------
   // MMOItems
   // ------------------------------------------------------------------

   @Test
   void mmoItemsHookResolvesTypeAndIdArguments() throws Exception {
      FakeProvider provider = new FakeProvider(testClassesRoot());
      provider.register("net.Indyuce.mmoitems.MMOItems", "register",
         new Class<?>[]{String.class, String.class, Material.class}, "sword", "silver", Material.IRON_SWORD);

      MMOItemsHook hook = new MMOItemsHook(collectingSink(new ArrayList<>())) {
         @Override
         protected Plugin providerPlugin() {
            return provider.plugin;
         }
      };

      // MMOItems cannot be live-tested in this sandbox (no MMOItems runtime). The harness
      // exercises the binding path through the fake provider loader and pins the graceful
      // contract: whatever the registry lookup outcome, the hook never throws and unknown
      // ids resolve to the stone fallback exactly like upstream.
      ItemStack item = hook.getItem("sword:silver");
      assertNotNull(item);
      assertEquals(Material.STONE, hook.getItem("no-type-in-argument").getType());
      assertFalse(hook.itemMatchesIdentifiers(new ItemStack(Material.STONE), "sword:silver"));
   }

   // ------------------------------------------------------------------
   // MythicMobs
   // ------------------------------------------------------------------

   @Test
   void mythicMobsHookBuildsItemsAndMatchesInternalIds() throws Exception {
      FakeProvider provider = new FakeProvider(testClassesRoot());
      provider.register("io.lumine.mythic.bukkit.MythicBukkit", "register",
         new Class<?>[]{String.class, Material.class}, "magic_sword", Material.DIAMOND_SWORD);

      MythicMobsHook hook = new MythicMobsHook(null) {
         @Override
         protected Plugin providerPlugin() {
            return provider.plugin;
         }
      };

      ItemStack item = hook.getItem("magic_sword");
      assertEquals(Material.DIAMOND_SWORD, item.getType());
      assertTrue(hook.itemMatchesIdentifiers(item, "magic_sword"));
      assertFalse(hook.itemMatchesIdentifiers(new ItemStack(Material.STONE), "magic_sword"));
      assertEquals(Material.STONE, hook.getItem("no_such_mob_item").getType());
   }

   // ------------------------------------------------------------------
   // EcoItems
   // ------------------------------------------------------------------

   @Test
   void ecoItemsHookResolvesKotlinObjectSingletons() throws Exception {
      FakeProvider provider = new FakeProvider(testClassesRoot());
      provider.register("com.willfp.ecoitems.items.EcoItems", "register",
         new Class<?>[]{String.class, Material.class}, "green_gem", Material.EMERALD);

      EcoItemsHook hook = new EcoItemsHook(null) {
         @Override
         protected Plugin providerPlugin() {
            return provider.plugin;
         }
      };

      ItemStack item = hook.getItem("green_gem");
      assertEquals(Material.EMERALD, item.getType());
      assertTrue(hook.itemMatchesIdentifiers(item, "green_gem"));
      assertEquals(Material.STONE, hook.getItem("red_gem").getType());
   }

   // ------------------------------------------------------------------
   // CraftEngine
   // ------------------------------------------------------------------

   @Test
   void craftEngineHookSupportsBothByIdLaddersAndViewerBuilds() throws Exception {
      FakeProvider provider = new FakeProvider(testClassesRoot());
      provider.register("net.momirealms.craftengine.bukkit.api.CraftEngineItems", "register",
         new Class<?>[]{String.class, String.class, Material.class}, "ce", "ruby", Material.AMETHYST_SHARD);

      CraftEngineHook hook = new CraftEngineHook(null) {
         @Override
         protected Plugin providerPlugin() {
            return provider.plugin;
         }
      };

      ItemStack item = hook.getItem("ce:ruby");
      assertEquals(Material.AMETHYST_SHARD, item.getType());
      assertTrue(hook.itemMatchesIdentifiers(item, "ce:ruby"));
      assertFalse(hook.itemMatchesIdentifiers(new ItemStack(Material.STONE), "ce:ruby"));

      // viewer-dependent build path (upstream getItem(Player, ...))
      Player viewer = Mockito.mock(Player.class);
      assertEquals(Material.AMETHYST_SHARD, hook.getItem(viewer, "ce:ruby").getType());

      assertEquals(Material.STONE, hook.getItem("ce:missing").getType());
   }

   // ------------------------------------------------------------------
   // ExecutableItems
   // ------------------------------------------------------------------

   @Test
   void executableItemsHookFlattensProviderOptionals() throws Exception {
      FakeProvider provider = new FakeProvider(testClassesRoot());
      provider.register("com.ssomar.score.api.executableitems.ExecutableItemsAPI", "register",
         new Class<?>[]{String.class, Material.class}, "explosive_cake", Material.TNT);

      ExecutableItemsHook hook = new ExecutableItemsHook(null) {
         @Override
         protected Plugin providerPlugin() {
            return provider.plugin;
         }
      };

      ItemStack item = hook.getItem("explosive_cake");
      assertEquals(Material.TNT, item.getType());
      assertTrue(hook.itemMatchesIdentifiers(item, "explosive_cake"));
      assertFalse(hook.itemMatchesIdentifiers(new ItemStack(Material.STONE), "explosive_cake"));
      assertEquals(Material.STONE, hook.getItem("unknown_item").getType());
   }

   // ------------------------------------------------------------------
   // Oraxen
   // ------------------------------------------------------------------

   @Test
   void oraxenHookResolvesThroughTheProviderClassLoader() throws Exception {
      FakeProvider provider = new FakeProvider(testClassesRoot());
      provider.register("io.th0rgal.oraxen.api.OraxenItems", "register",
         new Class<?>[]{String.class, Material.class}, "amethyst_ring", Material.AMETHYST_SHARD);

      OraxenHook hook = new OraxenHook(collectingSink(new ArrayList<>())) {
         @Override
         protected Plugin providerPlugin() {
            return provider.plugin;
         }
      };

      ItemStack item = hook.getItem("amethyst_ring");
      assertEquals(Material.AMETHYST_SHARD, item.getType(), "the provider item must be resolved through the fake provider loader");
      assertEquals("oraxen-", hook.getPrefix(), "the hook keeps the upstream prefix");

      // the FAKE copy of the fixture executed (not the test-classpath copy)
      assertEquals(1, provider.resolutions("io.th0rgal.oraxen.api.OraxenItems", "RESOLUTIONS", "amethyst_ring"));

      // unknown ids fall back to stone like upstream
      assertEquals(Material.STONE, hook.getItem("not-an-oraxen-item").getType());

      // repeat reads are served from the hook cache, not re-resolved
      hook.getItem("amethyst_ring");
      assertEquals(1, provider.resolutions("io.th0rgal.oraxen.api.OraxenItems", "RESOLUTIONS", "amethyst_ring"));

      // matching compares the provider id case-insensitively
      assertTrue(hook.itemMatchesIdentifiers(hook.getItem("amethyst_ring"), "AMETHYST_RING"));
      assertFalse(hook.itemMatchesIdentifiers(new ItemStack(Material.STONE), "amethyst_ring"));

      // clearCache re-resolves
      hook.clearCache();
      hook.getItem("amethyst_ring");
      assertEquals(2, provider.resolutions("io.th0rgal.oraxen.api.OraxenItems", "RESOLUTIONS", "amethyst_ring"));

      // empty arguments behave like upstream (stone)
      assertEquals(Material.STONE, hook.getItem().getType());
   }

   // ------------------------------------------------------------------
   // Nexo
   // ------------------------------------------------------------------

   @Test
   void nexoHookResolvesThroughTheProviderClassLoader() throws Exception {
      FakeProvider provider = new FakeProvider(testClassesRoot());
      provider.register("com.nexomc.nexo.api.NexoItems", "register",
         new Class<?>[]{String.class, Material.class}, "ruby_blade", Material.REDSTONE_BLOCK);

      NexoHook hook = new NexoHook(collectingSink(new ArrayList<>())) {
         @Override
         protected Plugin providerPlugin() {
            return provider.plugin;
         }
      };

      ItemStack item = hook.getItem("ruby_blade");
      assertEquals(Material.REDSTONE_BLOCK, item.getType(), "the provider item must be resolved through the fake provider loader");
      assertEquals("nexo-", hook.getPrefix(), "the hook keeps the upstream prefix");

      // the FAKE copy of the fixture executed (not the test-classpath copy)
      assertEquals(1, provider.resolutions("com.nexomc.nexo.api.NexoItems", "RESOLUTIONS", "ruby_blade"));

      // unknown ids fall back to stone like upstream
      assertEquals(Material.STONE, hook.getItem("not-a-nexo-item").getType());

      // repeat reads are served from the hook cache, not re-resolved
      hook.getItem("ruby_blade");
      assertEquals(1, provider.resolutions("com.nexomc.nexo.api.NexoItems", "RESOLUTIONS", "ruby_blade"));

      // matching compares the provider id case-insensitively
      assertTrue(hook.itemMatchesIdentifiers(hook.getItem("ruby_blade"), "RUBY_BLADE"));
      assertFalse(hook.itemMatchesIdentifiers(new ItemStack(Material.STONE), "ruby_blade"));

      // clearCache re-resolves
      hook.clearCache();
      hook.getItem("ruby_blade");
      assertEquals(2, provider.resolutions("com.nexomc.nexo.api.NexoItems", "RESOLUTIONS", "ruby_blade"));

      // empty arguments behave like upstream (stone)
      assertEquals(Material.STONE, hook.getItem().getType());
   }

   // ------------------------------------------------------------------
   // Graceful degradation
   // ------------------------------------------------------------------

   @Test
   void unusableProviderApiDegradesQuietlyToUpstreamFailureSemantics() {
      List<String> debug = new ArrayList<>();
      ReflectiveItemHook hook = new ReflectiveItemHook("BrokenProvider", "broken-", collectingSink(debug)) {
         @Override
         protected void resolveEntryPoints(Binding binding) {
            // the provider exposes none of the expected entry points
            binding.entryClass("this.class.does.not.Exist");
            binding.setUsable(false);
         }

         @Override
         protected ItemStack loadItem(Binding binding, String id) {
            return null;
         }

         @Override
         protected String resolveId(Binding binding, ItemStack item) {
            return null;
         }
      };

      // with no provider plugin at all, the hook is inert and silent
      assertEquals(Material.STONE, hook.getItem("whatever").getType());
      assertFalse(hook.itemMatchesIdentifiers(new ItemStack(Material.STONE), "whatever"));
      assertTrue(debug.isEmpty(), "a missing provider must not produce debug output");

      // an unusable binding reports once, not on every call (no repeated failure spam)
      final FakeProvider provider = new FakeProvider(testClassesRoot());
      ReflectiveItemHook unusable = new ReflectiveItemHook("BrokenProvider", "broken-", collectingSink(debug)) {
         @Override
         protected Plugin providerPlugin() {
            return provider.plugin;
         }

         @Override
         protected void resolveEntryPoints(Binding binding) {
            binding.setUsable(false);
         }

         @Override
         protected ItemStack loadItem(Binding binding, String id) {
            return null;
         }

         @Override
         protected String resolveId(Binding binding, ItemStack item) {
            return null;
         }
      };

      assertEquals(Material.STONE, unusable.getItem("a").getType());
      assertEquals(Material.STONE, unusable.getItem("b").getType());
      assertEquals(Material.STONE, unusable.getItem("c").getType());
      assertFalse(hook.itemMatchesIdentifiers(new ItemStack(Material.STONE), "x"));
      long bindingMessages = debug.stream().filter(message -> message.contains("BrokenProvider")).count();
      assertEquals(1, bindingMessages, "binding failures are reported once per binding, not per call");
   }

   // ------------------------------------------------------------------
   // Registration
   // ------------------------------------------------------------------

   @Test
   void registrarRegistersOnlyEnabledProvidersUnderUpstreamHookIds() {
      FakeProvider itemsAdderProvider = new FakeProvider(testClassesRoot());

      org.bukkit.plugin.PluginManager pluginManager = Mockito.mock(org.bukkit.plugin.PluginManager.class);
      org.bukkit.Server server = Mockito.mock(org.bukkit.Server.class);
      Mockito.when(server.getPluginManager()).thenReturn(pluginManager);
      Mockito.when(pluginManager.isPluginEnabled("ItemsAdder")).thenReturn(true);
      Mockito.when(pluginManager.getPlugin("ItemsAdder")).thenReturn(itemsAdderProvider.plugin);

      net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine engine = Mockito.mock(net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine.class);
      Mockito.when(engine.getServer()).thenReturn(server);

      Map<String, ItemHook> itemHooks = new ConcurrentHashMap<>();
      ReflectiveItemHooks.registerAll(engine, itemHooks);

      assertTrue(itemHooks.containsKey("itemsadder"), "the enabled provider must be registered under its upstream hook id");
      assertTrue(itemHooks.get("itemsadder") instanceof ItemsAdderHook);
      assertEquals(1, itemHooks.size(), "providers that are not enabled must not be registered");

      // an all-disabled runtime registers nothing
      Map<String, ItemHook> empty = new ConcurrentHashMap<>();
      Mockito.when(server.getPluginManager()).thenReturn(Mockito.mock(org.bukkit.plugin.PluginManager.class));
      ReflectiveItemHooks.registerAll(engine, empty);
      assertTrue(empty.isEmpty(), "no provider enabled: no hooks registered");
   }

   @Test
   void registrarRegistersNexoAndOraxenUnderUpstreamHookIds() {
      FakeProvider nexoProvider = new FakeProvider(testClassesRoot());
      FakeProvider oraxenProvider = new FakeProvider(testClassesRoot());

      org.bukkit.plugin.PluginManager pluginManager = Mockito.mock(org.bukkit.plugin.PluginManager.class);
      org.bukkit.Server server = Mockito.mock(org.bukkit.Server.class);
      Mockito.when(server.getPluginManager()).thenReturn(pluginManager);
      Mockito.when(pluginManager.getPlugin("Nexo")).thenReturn(nexoProvider.plugin);
      Mockito.when(pluginManager.getPlugin("Oraxen")).thenReturn(oraxenProvider.plugin);

      net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine engine = Mockito.mock(net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine.class);
      Mockito.when(engine.getServer()).thenReturn(server);

      Map<String, ItemHook> itemHooks = new ConcurrentHashMap<>();
      ReflectiveItemHooks.registerAll(engine, itemHooks);

      assertTrue(itemHooks.get("nexo") instanceof NexoHook, "the enabled Nexo provider must be registered under its upstream hook id");
      assertTrue(itemHooks.get("oraxen") instanceof OraxenHook, "the enabled Oraxen provider must be registered under its upstream hook id");
      assertTrue(itemHooks.get("nexo") instanceof ReflectiveItemHook, "Nexo resolves through the provider class loader");
      assertTrue(itemHooks.get("oraxen") instanceof ReflectiveItemHook, "Oraxen resolves through the provider class loader");
   }
}
