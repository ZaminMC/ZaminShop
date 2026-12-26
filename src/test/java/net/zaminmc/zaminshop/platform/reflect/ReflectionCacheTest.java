package net.zaminmc.zaminshop.platform.reflect;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReflectionCacheTest {
   private Field instanceValueField() throws NoSuchFieldException {
      return ReflectFixtures.MixedMembers.class.getDeclaredField("instanceValue");
   }

   @Test
   void accessorsAreResolvedExactlyOncePerMember() throws Exception {
      ReflectionCache cache = new ReflectionCache(ReflectFixtures.class.getClassLoader());
      Field field = this.instanceValueField();

      ResolutionResult<FieldAccessor> first = cache.fieldAccessor(field, AccessorFactory.defaultFactory());
      assertTrue(first.isResolved());
      ResolutionResult<FieldAccessor> second = cache.fieldAccessor(field, AccessorFactory.defaultFactory());

      assertSame(first, second, "cache must return the identical result object for repeat lookups");
   }

   @Test
   void factoryIsInvokedOnlyOnceForRepeatedLookups() throws Exception {
      ReflectionCache cache = new ReflectionCache(ReflectFixtures.class.getClassLoader());
      Field field = this.instanceValueField();
      FieldAccessor realAccessor = AccessorFactory.defaultFactory().fieldAccessor(field).getValue();
      AccessorFactory factory = Mockito.mock(AccessorFactory.class);
      when(factory.fieldAccessor(any(Field.class))).thenReturn(ResolutionResult.resolved(realAccessor));

      cache.fieldAccessor(field, factory);
      cache.fieldAccessor(field, factory);
      cache.fieldAccessor(field, factory);

      verify(factory, times(1)).fieldAccessor(any(Field.class));
   }

   @Test
   void structInspectorIsBuiltOncePerClass() {
      ReflectionCache cache = new ReflectionCache(ReflectFixtures.class.getClassLoader());

      ResolutionResult<StructInspector> first = cache.structInspector(ReflectFixtures.DerivedGate.class, AccessorFactory.defaultFactory());
      ResolutionResult<StructInspector> second = cache.structInspector(ReflectFixtures.DerivedGate.class, AccessorFactory.defaultFactory());

      assertSame(first, second);
      assertTrue(first.getValue().size() >= 1);
   }

   @Test
   void classLookupsAreCachedIncludingNegativeResults() {
      ReflectionCache cache = new ReflectionCache(ReflectFixtures.class.getClassLoader());
      ReflectFixtures.CountingLocator locator = new ReflectFixtures.CountingLocator(ReflectFixtures.class.getClassLoader());

      ResolutionResult<Class<?>> present = cache.locateClass("net.zaminmc.zaminshop.platform.reflect.ReflectFixtures", locator);
      assertTrue(present.isResolved());
      ResolutionResult<Class<?>> cachedPresent = cache.locateClass("net.zaminmc.zaminshop.platform.reflect.ReflectFixtures", locator);
      assertSame(present, cachedPresent);

      ResolutionResult<Class<?>> absent = cache.locateClass("com.example.DefinitelyMissing", locator);
      assertEquals(ResolutionStatus.NOT_FOUND, absent.getStatus());
      ResolutionResult<Class<?>> cachedAbsent = cache.locateClass("com.example.DefinitelyMissing", locator);
      assertSame(absent, cachedAbsent);

      assertEquals(2, locator.lookups.get(), "each distinct name must be located at most once");
   }

   @Test
   void linkageFailuresAreCachedAndReportedExplicitly() {
      ReflectionCache cache = new ReflectionCache(ReflectFixtures.class.getClassLoader());
      ReflectFixtures.BrokenLocator broken = new ReflectFixtures.BrokenLocator();

      ResolutionResult<Class<?>> first = cache.locateClass("com.example.Broken", broken);
      assertEquals(ResolutionStatus.LINKAGE_FAILURE, first.getStatus());
      assertEquals(ResolutionStatus.LINKAGE_FAILURE, cache.locateClass("com.example.Broken", broken).getStatus());
   }

   @Test
   void trustedMembersGoToTheStrongSegmentAndForeignScopesStaySeparate() throws Exception {
      ClassLoader trustedLoader = ReflectFixtures.class.getClassLoader();
      ReflectionCache cache = new ReflectionCache(trustedLoader);

      cache.fieldAccessor(this.instanceValueField(), AccessorFactory.defaultFactory());
      assertEquals(0, cache.scopedCacheCount(), "trusted members must not create a scoped segment");

      ClassLoader foreignLoader = new ClassLoader() {
      };
      cache.scoped(foreignLoader).fieldAccessor(this.instanceValueField(), AccessorFactory.defaultFactory());
      assertEquals(1, cache.scopedCacheCount(), "scoped segments are created explicitly or for foreign classes");
   }

   @Test
   void invalidateLoaderDropsTheScopedSegmentImmediately() throws Exception {
      ReflectionCache cache = new ReflectionCache(ReflectFixtures.class.getClassLoader());
      ClassLoader foreignLoader = new ClassLoader() {
      };
      ScopedReflectionCache scoped = cache.scoped(foreignLoader);

      ResolutionResult<FieldAccessor> first = scoped.fieldAccessor(this.instanceValueField(), AccessorFactory.defaultFactory());
      assertTrue(first.isResolved());

      scoped.close();
      assertEquals(0, cache.scopedCacheCount());

      ScopedReflectionCache recreated = cache.scoped(foreignLoader);
      ResolutionResult<FieldAccessor> second = recreated.fieldAccessor(this.instanceValueField(), AccessorFactory.defaultFactory());
      assertNotSame(first, second, "after invalidation the accessor must be resolved again");
   }

   @Test
   void scopedCacheClearsEntriesOnInvalidateButKeepsTheSegment() throws Exception {
      ReflectionCache cache = new ReflectionCache(ReflectFixtures.class.getClassLoader());
      ScopedReflectionCache scoped = cache.scoped(new ClassLoader() {
      });

      ResolutionResult<FieldAccessor> first = scoped.fieldAccessor(this.instanceValueField(), AccessorFactory.defaultFactory());
      scoped.invalidate();

      assertEquals(1, cache.scopedCacheCount());
      assertNotSame(first, scoped.fieldAccessor(this.instanceValueField(), AccessorFactory.defaultFactory()));
   }

   @Test
   void invalidateClearsEverything() throws Exception {
      ReflectionCache cache = new ReflectionCache(ReflectFixtures.class.getClassLoader());
      ClassLoader foreignLoader = new ClassLoader() {
      };
      cache.scoped(foreignLoader).fieldAccessor(this.instanceValueField(), AccessorFactory.defaultFactory());

      cache.invalidate();

      assertEquals(0, cache.scopedCacheCount());
      ResolutionResult<FieldAccessor> recreated = cache.fieldAccessor(this.instanceValueField(), AccessorFactory.defaultFactory());
      assertTrue(recreated.isResolved());
   }

   @Test
   void scopedSegmentVanishesWithTheProviderClassLoader() throws Exception {
      ReflectionCache cache = new ReflectionCache(ReflectFixtures.class.getClassLoader());
      ClassLoader providerLoader = new ClassLoader() {
      };
      WeakReference<ClassLoader> reference = new WeakReference<ClassLoader>(providerLoader);

      // cache through the scoped segment without keeping the handle alive
      cache.scoped(providerLoader).fieldAccessor(this.instanceValueField(), AccessorFactory.defaultFactory());
      assertEquals(1, cache.scopedCacheCount());

      providerLoader = null;
      for (int attempt = 0; attempt < 100 && reference.get() != null; attempt++) {
         System.gc();
         Thread.yield();
         try {
            Thread.sleep(10);
         } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            break;
         }
      }
      assertNull(reference.get(), "an unreferenced provider class loader must be collectable");
      assertEquals(0, cache.scopedCacheCount(), "the weak segment must disappear together with the loader");
   }
}
