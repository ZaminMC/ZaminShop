package net.zaminmc.zaminshop.platform.capability;

import net.zaminmc.zaminshop.platform.reflect.PresenceProbe;
import net.zaminmc.zaminshop.platform.reflect.ResolutionResult;
import org.bukkit.Sound;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The detector must probe every capability on its own against the live API surface.
 * Inference between unrelated capabilities (flattening implies modern sounds, offhand
 * implies long titles) was a bug; these tests pin the independence.
 */
class ServerCapabilityDetectorTest {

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
            ? ResolutionResult.resolved(resolve(binaryName))
            : ResolutionResult.<Class<?>>notFound("simulated absent: " + binaryName);
      }

      private static Class<?> resolve(String binaryName) {
         try {
            return Class.forName(binaryName, false, SimulatedProbe.class.getClassLoader());
         } catch (ClassNotFoundException absent) {
            return SimulatedProbe.class;
         }
      }

      @Override
      public boolean materialRegistered(String materialName) {
         return this.materials.contains(materialName);
      }

      @Override
      public ResolutionResult<Object> enumConstantPresence(Class<?> enumType, String constantName) {
         if (!this.enumConstants.contains(constantName)) {
            return ResolutionResult.notFound("simulated absent: " + constantName);
         }
         return ResolutionResult.resolved(new Object());
      }

      @Override
      public ResolutionResult<Method> methodPresence(Class<?> owner, String methodName, Class<?>... parameterTypes) {
         if (!this.methods.contains(methodName)) {
            return ResolutionResult.notFound("simulated absent: " + methodName);
         }
         try {
            return ResolutionResult.resolved(owner.getMethod(methodName, parameterTypes));
         } catch (NoSuchMethodException absent) {
            return ResolutionResult.notFound("simulated absent (not on harness): " + methodName);
         }
      }
   }

   @Test
   void everyCapabilityIsProbedIndependently() {
      SimulatedProbe probe = new SimulatedProbe(
         new HashSet<>(Arrays.asList("net.md_5.bungee.api.ChatColor", "net.kyori.adventure.text.Component")),
         new HashSet<>(Arrays.asList("RED_WOOL", "COMPOSTER")),
         new HashSet<>(Collections.singletonList("UI_BUTTON_CLICK")),
         new HashSet<>(Arrays.asList("hasCustomModelData", "getItemInOffHand", "of")));

      ServerCapabilities capabilities = new ServerCapabilityDetector(probe).detectFromApi("1.20.4-R0.1-SNAPSHOT", true);

      assertTrue(capabilities.supportsFlattening());
      assertTrue(capabilities.supportsCustomModelData());
      assertTrue(capabilities.supportsHexColors());
      assertTrue(capabilities.supportsModernSounds());
      assertTrue(capabilities.supportsOffhand());
      assertTrue(capabilities.supportsAdventureComponents());
      assertTrue(capabilities.supportsLongInventoryTitles());
      // modern registry only: no generic WOOL, so legacy durability data is gone
      assertFalse(capabilities.supportsLegacyDurabilityData());
      assertEquals("1.20.4-R0.1-SNAPSHOT", capabilities.getServerVersion());
      assertTrue(capabilities.hasLiveServer());
   }

   @Test
   void flatteningDoesNotImplyModernSounds() {
      // A pre-1.9 server could never have RED_WOOL, so this exercises the probe wiring with
      // a hypothetical mixed runtime: modern registry present, sound rename absent.
      SimulatedProbe probe = new SimulatedProbe(
         Collections.<String>emptySet(),
         new HashSet<>(Arrays.asList("RED_WOOL", "WOOL", "COMPOSTER")),
         Collections.<String>emptySet(),
         new HashSet<>(Arrays.asList("hasCustomModelData", "getItemInOffHand", "of")));

      ServerCapabilities capabilities = new ServerCapabilityDetector(probe).detectFromApi("test", true);

      assertTrue(capabilities.supportsFlattening());
      assertFalse(capabilities.supportsModernSounds());
   }

   @Test
   void offhandDoesNotImplyLongInventoryTitles() {
      SimulatedProbe probe = new SimulatedProbe(
         Collections.<String>emptySet(),
         new HashSet<>(Arrays.asList("RED_WOOL")),
         new HashSet<>(Collections.singletonList("UI_BUTTON_CLICK")),
         new HashSet<>(Arrays.asList("hasCustomModelData", "getItemInOffHand", "of")));

      ServerCapabilities capabilities = new ServerCapabilityDetector(probe).detectFromApi("1.13.2", true);

      assertTrue(capabilities.supportsOffhand());
      assertFalse(capabilities.supportsLongInventoryTitles());
   }

   @Test
   void absentApiSurfaceYieldsEveryCapabilityFalse() {
      SimulatedProbe probe = new SimulatedProbe(
         Collections.<String>emptySet(),
         Collections.<String>emptySet(),
         Collections.<String>emptySet(),
         Collections.<String>emptySet());

      ServerCapabilities capabilities = new ServerCapabilityDetector(probe).detectFromApi("unknown", false);

      assertFalse(capabilities.supportsFlattening());
      assertFalse(capabilities.supportsLegacyDurabilityData());
      assertFalse(capabilities.supportsCustomModelData());
      assertFalse(capabilities.supportsHexColors());
      assertFalse(capabilities.supportsModernSounds());
      assertFalse(capabilities.supportsOffhand());
      assertFalse(capabilities.supportsAdventureComponents());
      assertFalse(capabilities.supportsLongInventoryTitles());
      assertFalse(capabilities.hasLiveServer());
   }

   @Test
   void liveProbeOnTheHarnessClasspathReportsModernRegistryFacts() {
      // The harness runs against the 1.20.4 API: the modern registry markers exist and the
      // legacy registry markers do not, which is exactly what the probes must report.
      ServerCapabilityDetector detector = new ServerCapabilityDetector(new PresenceProbe());
      ServerCapabilities capabilities = detector.detectFromApi("harness", false);

      assertTrue(capabilities.supportsFlattening());
      assertFalse(capabilities.supportsLegacyDurabilityData());
      assertTrue(capabilities.supportsLongInventoryTitles());
      assertTrue(capabilities.supportsModernSounds());
      assertTrue(capabilities.supportsOffhand());
      assertTrue(capabilities.supportsCustomModelData());
   }
}
