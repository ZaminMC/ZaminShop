package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PresenceProbeTest {
   private final ClassLoader testLoader = ReflectFixtures.class.getClassLoader();
   private final PresenceProbe probe = new PresenceProbe(ClassLocator.forClassLoader(this.testLoader));

   @Test
   void classPresenceReportsFoundMissingAndBroken() {
      assertTrue(this.probe.classPresence("net.zaminmc.zaminshop.platform.reflect.ReflectFixtures").isResolved());
      assertEquals(ResolutionStatus.NOT_FOUND, this.probe.classPresence("com.example.DoesNotExist").getStatus());

      PresenceProbe broken = new PresenceProbe(new ReflectFixtures.BrokenLocator());
      assertEquals(ResolutionStatus.LINKAGE_FAILURE, broken.classPresence("com.example.Broken").getStatus());
   }

   @Test
   void booleanConvenienceMatchesTheResult() {
      assertTrue(this.probe.classPresent("java.lang.String"));
      assertFalse(this.probe.classPresent("com.example.DoesNotExist"));
   }

   @Test
   void firstPresentClassPicksTheFirstAvailableCandidate() {
      ResolutionResult<Class<?>> result = this.probe.firstPresentClass(
            "com.example.MissingFirst", "net.zaminmc.zaminshop.platform.reflect.ReflectFixtures", "java.lang.String");

      assertTrue(result.isResolved());
      assertEquals(ReflectFixtures.class, result.getValue());

      ResolutionResult<Class<?>> none = this.probe.firstPresentClass("com.example.A", "com.example.B");
      assertEquals(ResolutionStatus.NOT_FOUND, none.getStatus());
      assertEquals(2, none.getCandidates().size());
   }

   @Test
   void methodPresenceChecksExactSignatureRegardlessOfVisibility() {
      ResolutionResult<Method> present = this.probe.methodPresence(ReflectFixtures.MixedMembers.class,
            "secretAddition", int.class, int.class);
      assertTrue(present.isResolved());
      assertEquals("secretAddition", present.getValue().getName());

      assertEquals(ResolutionStatus.NOT_FOUND,
            this.probe.methodPresence(ReflectFixtures.MixedMembers.class, "secretAddition", long.class, int.class).getStatus());
      assertEquals(ResolutionStatus.NOT_FOUND,
            this.probe.methodPresence(ReflectFixtures.MixedMembers.class, "noSuchMethod").getStatus());
   }

   @Test
   void methodPresenceFindsInheritedMethods() {
      assertTrue(this.probe.methodPresent(ReflectFixtures.DerivedGate.class, "unlock", long.class));
   }

   @Test
   void enumConstantPresenceReturnsTheConstant() {
      ResolutionResult<Object> red = this.probe.enumConstantPresence(ReflectFixtures.Color.class, "RED");
      assertTrue(red.isResolved());
      assertEquals(ReflectFixtures.Color.RED, red.getValue());

      assertEquals(ResolutionStatus.NOT_FOUND,
            this.probe.enumConstantPresence(ReflectFixtures.Color.class, "BLUE").getStatus());
      assertEquals(ResolutionStatus.UNSUPPORTED,
            this.probe.enumConstantPresence(ReflectFixtures.NotAnEnum.class, "anything").getStatus());
   }

   @Test
   void materialRegistrationIsProbedAgainstTheBukkitRegistry() {
      assertTrue(this.probe.materialRegistered("STONE"));
      assertFalse(this.probe.materialRegistered("ZAMIN_FAKE_MATERIAL"));
   }
}
