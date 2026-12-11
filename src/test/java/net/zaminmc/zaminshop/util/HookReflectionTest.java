package net.zaminmc.zaminshop.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
