package net.zaminmc.zaminshop.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class HookReflectionTest {
   @Test
   void resolvesMethodsDeclaredWithAnInterfaceParameter() {
      InterfaceTarget target = new InterfaceTarget();

      Object result = HookReflection.invoke(target, "read",
            new Class[]{ConcreteValue.class}, new ConcreteValue("value"));

      assertEquals("value", result);
   }

   @Test
   void resolvesPrimitiveAndBoxedParameterTypes() {
      PrimitiveTarget target = new PrimitiveTarget();

      Object result = HookReflection.invoke(target, "doubleValue",
            new Class[]{Integer.class}, Integer.valueOf(4));

      assertEquals(Integer.valueOf(8), result);
   }

   @Test
   void nullTargetYieldsNullWithoutTouchingReflection() {
      assertNull(HookReflection.invoke(null, "anything"));
   }

   @Test
   void missingMethodYieldsNullInsteadOfThrowing() {
      assertTrue(HookReflection.invoke(new InterfaceTarget(), "doesNotExist") == null);
      assertTrue(HookReflection.invoke(new InterfaceTarget(), "read", new Class[0]) == null);
   }

   @Test
   void invokeStaticResolvesStaticMethodsAndFailsGracefully() {
      assertEquals("static-value", HookReflection.invokeStatic(StaticTarget.class.getName(), "staticRead", new Class[0]));
      assertNull(HookReflection.invokeStatic("definitely.not.a.RealClass", "anything", new Class[0]));
      assertNull(HookReflection.invokeStatic(StaticTarget.class.getName(), "missing", new Class[0]));
      // an instance method invoked statically fails exactly like the previous Method.invoke(null, ...) path
      assertNull(HookReflection.invokeStatic(StaticTarget.class.getName(), "instanceRead", new Class[0]));
   }

   @Test
   void classAvailabilityProbesAreHermeticAndRepeatable() {
      assertTrue(HookReflection.isClassAvailable(StaticTarget.class.getName()));
      assertFalse(HookReflection.isClassAvailable("definitely.not.a.RealClass"));
      // repeated probes must not throw and must not flip (absence stays absence)
      assertFalse(HookReflection.isClassAvailable("definitely.not.a.RealClass"));
   }

   @Test
   void invalidationCycleKeepsTheFacadeWorking() {
      Object first = HookReflection.invokeStatic(StaticTarget.class.getName(), "staticRead", new Class[0]);
      assertEquals("static-value", first);

      // a reload must be able to drop every cached resolution...
      HookReflection.invalidateProviders();
      HookReflection.invalidatePlugin("SomeProviderThatIsNotInstalled");

      // ...without breaking subsequent hook calls: everything re-resolves lazily
      assertEquals("static-value", HookReflection.invokeStatic(StaticTarget.class.getName(), "staticRead", new Class[0]));
      assertTrue(HookReflection.isClassAvailable(StaticTarget.class.getName()));
      assertFalse(HookReflection.isClassAvailable("definitely.not.a.RealClass"));
   }

   @Test
   void unwrapOptionalFlattensProviderOptionals() {
      assertNull(HookReflection.unwrapOptional(Optional.empty()));
      assertEquals("x", HookReflection.unwrapOptional(Optional.of("x")));
      assertEquals("raw", HookReflection.unwrapOptional("raw"));
      assertNull(HookReflection.unwrapOptional(null));
   }

   public static final class StaticTarget {
      public static String staticRead() {
         return "static-value";
      }

      public String instanceRead() {
         return "instance-value";
      }
   }

   private interface Value {
      String value();
   }

   private static final class ConcreteValue implements Value {
      private final String value;

      private ConcreteValue(String value) {
         this.value = value;
      }

      @Override
      public String value() {
         return this.value;
      }
   }

   public static final class InterfaceTarget {
      public String read(Value value) {
         return value.value();
      }
   }

   public static final class PrimitiveTarget {
      public int doubleValue(int value) {
         return value * 2;
      }
   }
}
