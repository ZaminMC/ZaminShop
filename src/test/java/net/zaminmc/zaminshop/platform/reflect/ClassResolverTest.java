package net.zaminmc.zaminshop.platform.reflect;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClassResolverTest {
   private final ClassLoader testLoader = ReflectFixtures.class.getClassLoader();

   @Test
   void detectsLegacyVersionedLayoutFromAnchor() {
      ClassResolver resolver = new ClassResolver(ClassLocator.forClassLoader(this.testLoader),
            () -> org.bukkit.craftbukkit.v1_20_R1.CraftFakeServer.class);

      ResolutionResult<ServerLayout> layout = resolver.layout();
      assertTrue(layout.isResolved());
      assertEquals("org.bukkit.craftbukkit.v1_20_R1", layout.getValue().getCraftbukkitPackage());
      assertEquals("v1_20_R1", layout.getValue().getVersionToken());
      assertTrue(layout.getValue().isVersioned());
      assertEquals("net.minecraft.server.v1_20_R1", layout.getValue().getNmsRoots().get(0));
   }

   @Test
   void detectsModernUnversionedLayoutFromAnchor() {
      ClassResolver resolver = new ClassResolver(ClassLocator.forClassLoader(this.testLoader),
            () -> org.bukkit.craftbukkit.CraftModernServer.class);

      ResolutionResult<ServerLayout> layout = resolver.layout();
      assertTrue(layout.isResolved());
      assertEquals("org.bukkit.craftbukkit", layout.getValue().getCraftbukkitPackage());
      assertNull(layout.getValue().getVersionToken());
      assertEquals("net.minecraft", layout.getValue().getNmsRoots().get(0));
   }

   @Test
   void layoutProbeFailureIsUnsupportedAndCached() {
      ClassResolver resolver = new ClassResolver(ClassLocator.forClassLoader(this.testLoader), () -> null);

      ResolutionResult<ServerLayout> layout = resolver.layout();
      assertEquals(ResolutionStatus.UNSUPPORTED, layout.getStatus());

      ResolutionResult<Class<?>> classes = resolver.craftbukkitClass("entity.CraftFakePlayer");
      assertEquals(ResolutionStatus.UNSUPPORTED, classes.getStatus());
   }

   @Test
   void resolvesCraftbukkitClassesRelativeToTheDiscoveredRoot() {
      ClassResolver resolver = new ClassResolver(ClassLocator.forClassLoader(this.testLoader),
            () -> org.bukkit.craftbukkit.v1_20_R1.CraftFakeServer.class);

      ResolutionResult<Class<?>> player = resolver.craftbukkitClass("entity.CraftFakePlayer");
      assertTrue(player.isResolved());
      assertEquals("org.bukkit.craftbukkit.v1_20_R1.entity.CraftFakePlayer", player.getValue().getName());
   }

   @Test
   void probesNmsRootsInOrderIncludingFlatFallback() {
      ClassResolver resolver = new ClassResolver(ClassLocator.forClassLoader(this.testLoader),
            () -> org.bukkit.craftbukkit.v1_20_R1.CraftFakeServer.class);

      ResolutionResult<Class<?>> versioned = resolver.nmsClass("NmsFakeServer");
      assertTrue(versioned.isResolved());
      assertEquals("net.minecraft.server.v1_20_R1.NmsFakeServer", versioned.getValue().getName());

      ResolutionResult<Class<?>> flat = resolver.nmsClass("LegacyFlatServer");
      assertTrue(flat.isResolved());
      assertEquals("net.minecraft.server.LegacyFlatServer", flat.getValue().getName());

      ResolutionResult<Class<?>> missing = resolver.nmsClass("NoSuchServerClass");
      assertEquals(ResolutionStatus.NOT_FOUND, missing.getStatus());
      assertEquals(2, missing.getCandidates().size());
      assertTrue(missing.getCandidates().get(0).contains("net.minecraft.server.v1_20_R1"));
   }

   @Test
   void modernLayoutResolvesSubpackagePaths() {
      ClassResolver resolver = new ClassResolver(ClassLocator.forClassLoader(this.testLoader),
            () -> org.bukkit.craftbukkit.CraftModernServer.class);

      ResolutionResult<Class<?>> player = resolver.nmsClass("server.level.ModernServerPlayer");
      assertTrue(player.isResolved());
      assertEquals("net.minecraft.server.level.ModernServerPlayer", player.getValue().getName());
   }

   @Test
   void aliasesAreProbedBeforeTheRoots() {
      Map<String, String> aliases = new HashMap<String, String>();
      aliases.put("TheServer", "net.minecraft.server.v1_20_R1.NmsFakeServer");
      ClassResolver resolver = new ClassResolver(ClassLocator.forClassLoader(this.testLoader),
            () -> org.bukkit.craftbukkit.v1_20_R1.CraftFakeServer.class, aliases);

      ResolutionResult<Class<?>> aliased = resolver.nmsClass("TheServer");
      assertTrue(aliased.isResolved());
      assertEquals("net.minecraft.server.v1_20_R1.NmsFakeServer", aliased.getValue().getName());
   }

   @Test
   void linkageFailureIsReportedInsteadOfSilentAbsence() {
      ClassResolver resolver = new ClassResolver(new ReflectFixtures.BrokenLocator(),
            () -> org.bukkit.craftbukkit.v1_20_R1.CraftFakeServer.class);

      ResolutionResult<Class<?>> result = resolver.craftbukkitClass("entity.CraftFakePlayer");
      assertEquals(ResolutionStatus.LINKAGE_FAILURE, result.getStatus());
      assertTrue(result.getDiagnostic().contains("failed to load"));
   }

   @Test
   void classResolutionIsCachedPerResolverInstance() {
      ReflectFixtures.CountingLocator locator = new ReflectFixtures.CountingLocator(this.testLoader);
      ClassResolver resolver = new ClassResolver(locator, () -> org.bukkit.craftbukkit.v1_20_R1.CraftFakeServer.class);

      ResolutionResult<Class<?>> first = resolver.craftbukkitClass("entity.CraftFakePlayer");
      ResolutionResult<Class<?>> second = resolver.craftbukkitClass("entity.CraftFakePlayer");
      assertSame(first, second);
      assertEquals(1, locator.lookups.get());
   }

   @Test
   void derivesClassFromMethodReturnTypeAnchor() {
      ClassResolver resolver = new ClassResolver(ClassLocator.forClassLoader(this.testLoader),
            () -> org.bukkit.craftbukkit.v1_20_R1.CraftFakeServer.class);

      ResolutionResult<Class<?>> derived = resolver.classFromMethodReturnType(
            org.bukkit.craftbukkit.v1_20_R1.CraftFakeServer.class,
            MethodMatcher.newBuilder().parameterCount(0).requireVisibilityAtLeast(Visibility.PUBLIC).build());

      assertTrue(derived.isResolved());
      assertEquals(net.minecraft.server.v1_20_R1.NmsFakeServer.class, derived.getValue());
   }

   @Test
   void derivesClassFromFieldTypeAnchor() {
      ClassResolver resolver = new ClassResolver(ClassLocator.forClassLoader(this.testLoader),
            () -> org.bukkit.craftbukkit.CraftModernServer.class);

      ResolutionResult<Class<?>> derived = resolver.classFromFieldType(
            org.bukkit.craftbukkit.CraftModernServer.class,
            FieldMatcher.newBuilder().requireName("activePlayer").build());

      assertTrue(derived.isResolved());
      assertEquals(net.minecraft.server.level.ModernServerPlayer.class, derived.getValue());
   }

   @Test
   void memberAnchorsPropagateFinderOutcomes() {
      ClassResolver resolver = new ClassResolver(ClassLocator.forClassLoader(this.testLoader),
            () -> org.bukkit.craftbukkit.v1_20_R1.CraftFakeServer.class);

      ResolutionResult<Class<?>> missing = resolver.classFromMethodReturnType(
            org.bukkit.craftbukkit.v1_20_R1.CraftFakeServer.class,
            MethodMatcher.newBuilder().parameterExactArray(double.class, double.class, double.class).build());
      assertEquals(ResolutionStatus.NOT_FOUND, missing.getStatus());
   }

   @Test
   void nearestMatchingSupertypeFindsInterfacesStructurally() {
      ClassResolver resolver = new ClassResolver(ClassLocator.forClassLoader(this.testLoader),
            () -> org.bukkit.craftbukkit.v1_20_R1.CraftFakeServer.class);

      ClassMatcher contract = ClassMatcher.newBuilder()
            .requiresMethod(MethodMatcher.newBuilder().requireName("engineName")
                  .declaringClassIs(ReflectFixtures.NamedEngine.class).build())
            .build();

      ResolutionResult<Class<?>> found = resolver.nearestMatchingSupertype(ReflectFixtures.BasicEngine.class, contract, 4);
      assertTrue(found.isResolved());
      assertEquals(ReflectFixtures.NamedEngine.class, found.getValue());
   }

   @Test
   void nearestMatchingSupertypeReportsAmbiguityWithoutFirstMatchFallback() {
      ClassResolver resolver = new ClassResolver(ClassLocator.forClassLoader(this.testLoader),
            () -> org.bukkit.craftbukkit.v1_20_R1.CraftFakeServer.class);

      ClassMatcher contract = ClassMatcher.newBuilder()
            .requiresMethod(MethodMatcher.newBuilder().requireName("echoName").build())
            .build();

      ResolutionResult<Class<?>> ambiguous = resolver.nearestMatchingSupertype(ReflectFixtures.EchoHolder.class, contract, 4);
      assertEquals(ResolutionStatus.AMBIGUOUS, ambiguous.getStatus());
      assertEquals(2, ambiguous.getCandidates().size());
   }

   @Test
   void nearestMatchingSupertypeReportsNotFoundWithinDepth() {
      ClassResolver resolver = new ClassResolver(ClassLocator.forClassLoader(this.testLoader),
            () -> org.bukkit.craftbukkit.v1_20_R1.CraftFakeServer.class);

      ClassMatcher impossible = ClassMatcher.newBuilder()
            .requiresMethod(MethodMatcher.newBuilder().requireName("noSuchEngineMethod").build())
            .build();

      ResolutionResult<Class<?>> missing = resolver.nearestMatchingSupertype(ReflectFixtures.BasicEngine.class, impossible, 2);
      assertEquals(ResolutionStatus.NOT_FOUND, missing.getStatus());
      assertTrue(missing.getDiagnostic().contains("within depth 2"));
   }
}
