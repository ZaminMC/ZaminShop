package net.zaminmc.zaminshop.platform.item;

import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import net.zaminmc.zaminshop.platform.reflect.PresenceProbe;
import net.zaminmc.zaminshop.platform.reflect.ResolutionResult;
import org.bukkit.MusicInstrument;
import org.bukkit.inventory.meta.BannerMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VersionCapabilityMatrixTest {

   /**
    * Simulates a server runtime by overriding the probe: every listed class, method,
    * enum constant and material is reported present, everything else absent.
    */
   private static final class SimulatedProbe extends PresenceProbe {
      private final Set<String> classes;
      private final Set<String> materials;
      private final Set<String> enumConstants;
      private final Set<String> methods;

      private SimulatedProbe(Set<String> classes, Set<String> materials, Set<String> enumConstants, Set<String> methods) {
         this.classes = classes;
         this.materials = materials;
         this.enumConstants = enumConstants;
         this.methods = methods;
      }

      @Override
      public ResolutionResult<Class<?>> classPresence(String binaryName) {
         return this.classes.contains(binaryName)
            ? ResolutionResult.resolved(loadSilently(binaryName))
            : ResolutionResult.<Class<?>>notFound("simulated absent: " + binaryName);
      }

      @Override
      public boolean materialRegistered(String materialName) {
         return this.materials.contains(materialName);
      }

      @Override
      @SuppressWarnings("unchecked")
      public ResolutionResult<Object> enumConstantPresence(Class<?> enumType, String constantName) {
         if (!this.enumConstants.contains(enumType.getName() + "#" + constantName)) {
            return ResolutionResult.notFound("simulated absent: " + constantName);
         }
         return ResolutionResult.resolved(new Object());
      }

      @Override
      public ResolutionResult<Method> methodPresence(Class<?> owner, String methodName, Class<?>... parameterTypes) {
         String key = owner.getName() + "#" + methodName;
         if (!this.methods.contains(key)) {
            return ResolutionResult.notFound("simulated absent: " + key);
         }
         try {
            return ResolutionResult.resolved(owner.getMethod(methodName, parameterTypes));
         } catch (NoSuchMethodException absentOnHarness) {
            // simulated present but the API does not exist on the test classpath; a structural
            // probe cannot manufacture a member, so treat it as the simulated-absent outcome
            return ResolutionResult.notFound("simulated absent (not on harness): " + key);
         }
      }
   }

   private static Class<?> loadSilently(String binaryName) {
      try {
         return Class.forName(binaryName, false, SimulatedProbe.class.getClassLoader());
      } catch (ClassNotFoundException absent) {
         return SimulatedProbe.class; // placeholder: only presence matters for these probes
      }
   }

   private static SimulatedProbe legacyProbe() {
      // A 1.8.8-like runtime: the legacy registry (generic WOOL) is primary, no modern meta
      // methods, no modern materials, no adventure.
      return new SimulatedProbe(
         Collections.<String>emptySet(),
         new HashSet<>(Collections.singletonList("WOOL")),
         Collections.<String>emptySet(),
         Collections.<String>emptySet());
   }

   private static SimulatedProbe modernProbe() {
      return new SimulatedProbe(
         new HashSet<>(Arrays.asList(
            "org.bukkit.profile.PlayerProfile",
            "org.bukkit.inventory.meta.trim.ArmorTrim",
            "org.bukkit.inventory.meta.BlockStateMeta",
            "org.bukkit.inventory.meta.OminousBottleMeta",
            MusicInstrument.class.getName())),
         new HashSet<>(Arrays.asList("SHIELD", "GOAT_HORN", "OMINOUS_BOTTLE", "SPAWNER")),
         new HashSet<>(Collections.singletonList("org.bukkit.Sound#UI_BUTTON_CLICK")),
         new HashSet<>(Arrays.asList(
            PotionMeta.class.getName() + "#getCustomEffects",
            PotionMeta.class.getName() + "#setBasePotionType",
            ItemMeta.class.getName() + "#hasCustomModelData",
            ItemMeta.class.getName() + "#setAttributeModifiers",
            ItemMeta.class.getName() + "#setUnbreakable",
            BannerMeta.class.getName() + "#addPattern",
            "org.bukkit.Bukkit#createPlayerProfile")));
   }

   @Test
   void legacyRuntimeProbeDisablesEveryProbeBackedCapability() {
      VersionCapabilityMatrix matrix = new VersionCapabilityMatrix(new ServerCapabilities("1.8.8-R0.1-SNAPSHOT", false, true, false, false, false, false, false, false), legacyProbe());

      assertFalse(matrix.supportsPotionMeta());
      assertFalse(matrix.supportsShieldMeta());
      assertFalse(matrix.supportsUnbreakableApi());
      assertFalse(matrix.supportsGoatHorns());
      assertFalse(matrix.supportsArmorTrim());
      assertFalse(matrix.supportsPlayerProfileHeads());
      assertFalse(matrix.supportsModernPotionBaseType());
      assertFalse(matrix.supportsOminousBottleMeta());
      assertFalse(matrix.supportsAttributeModifierReset());
      assertFalse(matrix.supportsLegacySpawnEggEntityTag());
      // pre-flattening registry: banner base colors still go through the meta
      assertFalse(matrix.supportsFlattening());
      assertTrue(matrix.requiresLegacyBannerBaseColor());
   }

   @Test
   void modernRuntimeProbeEnablesProbeBackedCapabilities() {
      ServerCapabilities capabilities = new ServerCapabilities("1.20.6-R0.1-SNAPSHOT", true, false, true, true, true, true, true, true);
      VersionCapabilityMatrix matrix = new VersionCapabilityMatrix(capabilities, modernProbe());

      assertTrue(matrix.supportsPotionMeta());
      assertTrue(matrix.supportsShieldMeta());
      assertTrue(matrix.supportsUnbreakableApi());
      assertTrue(matrix.supportsGoatHorns());
      assertTrue(matrix.supportsArmorTrim());
      assertTrue(matrix.supportsPlayerProfileHeads());
      assertTrue(matrix.supportsModernPotionBaseType());
      assertTrue(matrix.supportsOminousBottleMeta());
      assertTrue(matrix.supportsAttributeModifierReset());
      assertTrue(matrix.supportsBannerMeta());
      // item components stay behind the documented 1.21 version rule: 1.20.6 does not have them
      assertFalse(matrix.supportsItemComponents());
      // modern registry: no legacy banner base colors, no EntityTag spawn eggs
      assertFalse(matrix.requiresLegacyBannerBaseColor());
      assertFalse(matrix.supportsLegacySpawnEggEntityTag());
   }

   @Test
   void itemComponentsFollowTheDocumentedVersionRule() {
      ServerCapabilities componentsEra = new ServerCapabilities("1.21.0-R0.1-SNAPSHOT", true, false, true, true, true, true, true, true);
      assertTrue(new VersionCapabilityMatrix(componentsEra, modernProbe()).supportsItemComponents());

      ServerCapabilities modern = new ServerCapabilities("1.20.6-R0.1-SNAPSHOT", true, false, true, true, true, true, true, true);
      assertFalse(new VersionCapabilityMatrix(modern, modernProbe()).supportsItemComponents());
   }

   @Test
   void legacyEntityTagSpawnEggsNeedTheSpawnerRenameWithoutFlattening() {
      // 1.11-1.12.5 era: legacy registry, SPAWNER renamed, potion meta API available.
      Set<String> eraMaterials = new HashSet<>(Collections.singletonList("SPAWNER"));
      SimulatedProbe eraProbe = new SimulatedProbe(
         Collections.<String>emptySet(),
         eraMaterials,
         Collections.<String>emptySet(),
         new HashSet<>(Collections.singletonList(PotionMeta.class.getName() + "#getCustomEffects")));
      ServerCapabilities era = new ServerCapabilities("1.12.2-R0.1-SNAPSHOT", false, true, false, false, false, false, false, false);
      VersionCapabilityMatrix eraMatrix = new VersionCapabilityMatrix(era, eraProbe);
      assertTrue(eraMatrix.supportsLegacySpawnEggEntityTag());

      // Pre-1.11: MONSTER_EGG still called MOB_SPAWNER, so the EntityTag rule does not apply.
      ServerCapabilities pre = new ServerCapabilities("1.10.2-R0.1-SNAPSHOT", false, true, false, false, false, false, false, false);
      VersionCapabilityMatrix preMatrix = new VersionCapabilityMatrix(pre, legacyProbe());
      assertFalse(preMatrix.supportsLegacySpawnEggEntityTag());

      // 1.13+: per-mob egg materials replaced the EntityTag route.
      ServerCapabilities modern = new ServerCapabilities("1.13.2-R0.1-SNAPSHOT", true, false, false, false, false, false, false, false);
      VersionCapabilityMatrix modernMatrix = new VersionCapabilityMatrix(modern, eraProbe);
      assertFalse(modernMatrix.supportsLegacySpawnEggEntityTag());
   }

   @Test
   void goatHornsGateOnTheMusicInstrumentApiPresenceWithoutLoadingIt() {
      // 1.19-1.19.2 runtime: GOAT_HORN is registered but org.bukkit.MusicInstrument does
      // not exist yet. The capability must report false through the probe seam; a direct
      // MusicInstrument.class reference in the lambda threw NoClassDefFoundError on those
      // servers before the probe seam was ever consulted.
      SimulatedProbe eraProbe = new SimulatedProbe(
         Collections.<String>emptySet(),
         new HashSet<>(Collections.singletonList("GOAT_HORN")),
         Collections.<String>emptySet(),
         Collections.<String>emptySet());
      ServerCapabilities era = new ServerCapabilities("1.19.2-R0.1-SNAPSHOT", true, false, true, true, true, true, true, true);
      VersionCapabilityMatrix matrix = new VersionCapabilityMatrix(era, eraProbe);

      assertFalse(matrix.supportsGoatHorns());
   }

   @Test
   void goatHornProbeCarriesNoConstantPoolClassReferenceToMusicInstrument() throws Exception {
      // The 1.19-1.19.2 enable crash was NoClassDefFoundError: org/bukkit/MusicInstrument
      // raised while evaluating MusicInstrument.class inside supportsGoatHorns(). The
      // guarded probe stores the binary name as a string constant instead: the slashed
      // class reference must be gone from the compiled matrix, the dotted probe name present.
      java.net.URL self = VersionCapabilityMatrix.class.getResource("VersionCapabilityMatrix.class");
      assertNotNull(self, "VersionCapabilityMatrix.class must be readable from the test classpath");
      byte[] bytecode = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(self.toURI()));
      String constantPool = new String(bytecode, java.nio.charset.StandardCharsets.ISO_8859_1);
      assertFalse(constantPool.contains("org/bukkit/MusicInstrument"),
         "supportsGoatHorns must not load org.bukkit.MusicInstrument through a class constant");
      assertTrue(constantPool.contains("org.bukkit.MusicInstrument"),
         "the guarded probe should carry the binary name as a string constant");
   }

   @Test
   void probeOutcomesAreMemoizedPerMatrix() {
      CountingProbe probe = new CountingProbe();
      VersionCapabilityMatrix matrix = new VersionCapabilityMatrix(new ServerCapabilities("1.20.6", true, false, true, true, true, true, true, true), probe);

      assertTrue(matrix.supportsPotionMeta());
      assertTrue(matrix.supportsPotionMeta());
      assertTrue(matrix.supportsPotionMeta());
      org.junit.jupiter.api.Assertions.assertEquals(1, probe.potionMetaLookups);
   }

   private static final class CountingProbe extends PresenceProbe {
      private int potionMetaLookups;

      @Override
      public ResolutionResult<Method> methodPresence(Class<?> owner, String methodName, Class<?>... parameterTypes) {
         if (owner == PotionMeta.class && "getCustomEffects".equals(methodName)) {
            this.potionMetaLookups++;
            try {
               return ResolutionResult.resolved(owner.getMethod(methodName, parameterTypes));
            } catch (NoSuchMethodException absent) {
               return ResolutionResult.notFound("absent");
            }
         }
         return ResolutionResult.notFound("simulated absent");
      }
   }
}
