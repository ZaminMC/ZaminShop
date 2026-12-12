package net.zaminmc.zaminshop.platform.reflect;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Synthetic fixture classes for the reflect subsystem tests. The "provider" pair deliberately
 * uses entirely different member names while sharing one structural contract, proving that
 * resolution works without names. Static nested classes keep reflection free of synthetic
 * outer-instance members.
 */
final class ReflectFixtures {
   private ReflectFixtures() {
   }

   /** Provider shape A: structural contract with names that appear nowhere else. */
   static class LegacyProvider {
      private int storedQuantity;
      private String legacyTag;

      public int fetchQuantity(long itemId) {
         return this.storedQuantity;
      }

      protected String resolveTag(int slot) {
         return this.legacyTag;
      }
   }

   /** Provider shape B: same structure as {@link LegacyProvider}, different member names. */
   static class ModernProvider {
      private int slotCount;
      private String displayLabel;

      public int readCount(long handle) {
         return this.slotCount;
      }

      protected String computeCaption(int position) {
         return this.displayLabel;
      }
   }

   static class BaseGate {
      protected int baseTicket;
      private int hiddenBaseStamp;
      public String unlock(long key) {
         return "gate:" + key;
      }
   }

   static class DerivedGate extends BaseGate {
      public double derivedWeight;
   }

   static class ShadowBase {
      public int token = 1;
   }

   static class ShadowDerived extends ShadowBase {
      public int token = 2;
   }

   static class MixedMembers {
      public static int sharedCounter;
      private static String staticLabelValue = "static-label";
      public int instanceValue;

      public static String staticLabel() {
         return staticLabelValue;
      }

      public String instanceLabel() {
         return "instance-label";
      }

      private int secretAddition(int left, int right) {
         return left + right;
      }
   }

   static class AmbiguousHolder {
      public int transform(Integer input) {
         return 1;
      }

      public int transform(Double input) {
         return 2;
      }
   }

   static class OverloadedHolder {
      public String pick(Integer value) {
         return "integer";
      }

      public String pick(String value) {
         return "string";
      }

      public String pick(Number value) {
         return "number";
      }
   }

   static class NumberSupplier {
      public Number value() {
         return Integer.valueOf(7);
      }
   }

   static class IntegerSupplier extends NumberSupplier {
      @Override
      public Integer value() {
         return Integer.valueOf(8);
      }
   }

   static class TwinMethods {
      public int computeAlpha(long id) {
         return 1;
      }

      public int computeBeta(long id) {
         return 2;
      }
   }

   static class ConstructorVariants {
      public final int a;
      public final String b;

      public ConstructorVariants() {
         this.a = 0;
         this.b = "none";
      }

      public ConstructorVariants(int a) {
         this.a = a;
         this.b = "int";
      }

      public ConstructorVariants(Integer a) {
         this.a = a.intValue();
         this.b = "boxed";
      }

      public ConstructorVariants(String b, int a) {
         this.a = a;
         this.b = b;
      }
   }

   static class SealedConstructor {
      private SealedConstructor() {
      }
   }

   static class FinalHolder {
      public static final String PLATE = "plate";
      private final int stamp;
      private int mutable;

      FinalHolder() {
         this.stamp = 11;
      }
   }

   enum Color {
      RED, GREEN
   }

   static class NotAnEnum {
   }

   interface NamedEngine {
      String engineName();
   }

   static class BasicEngine implements NamedEngine {
      @Override
      public String engineName() {
         return "basic";
      }
   }

   interface EchoA {
      String echoName();
   }

   interface EchoB {
      String echoName();
   }

   abstract static class EchoHolder implements EchoA, EchoB {
   }

   /** Locator that counts lookups, for resolve-once verification. */
   static final class CountingLocator implements ClassLocator {
      private final ClassLoader delegate;
      final AtomicInteger lookups = new AtomicInteger();

      CountingLocator(ClassLoader delegate) {
         this.delegate = delegate;
      }

      @Override
      public Class<?> locate(String binaryName) {
         this.lookups.incrementAndGet();
         try {
            return Class.forName(binaryName, false, this.delegate);
         } catch (ClassNotFoundException absent) {
            return null;
         }
      }
   }

   /** Locator that always fails with a linkage error. */
   static final class BrokenLocator implements ClassLocator {
      @Override
      public Class<?> locate(String binaryName) {
         throw new NoClassDefFoundError("simulated broken dependency for " + binaryName);
      }
   }
}
