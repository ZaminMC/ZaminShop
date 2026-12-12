package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemberFinderTest {
   @Test
   void findsUniqueFieldAcrossHierarchy() {
      // protected visibility excludes the private hiddenBaseStamp, leaving baseTicket unique
      ResolutionResult<Field> result = MemberFinder.findField(ReflectFixtures.DerivedGate.class,
            FieldMatcher.newBuilder().typeExact(int.class).requireInstance()
                  .requireVisibilityAtLeast(Visibility.PROTECTED).build(), AccessPolicy.FORCE_ACCESS);

      assertTrue(result.isResolved());
      assertEquals("baseTicket", result.getValue().getName());
      assertEquals(ReflectFixtures.BaseGate.class, result.getValue().getDeclaringClass());
   }

   @Test
   void prefersMostDerivedDeclarationForShadowedFields() {
      ResolutionResult<Field> result = MemberFinder.findField(ReflectFixtures.ShadowDerived.class,
            FieldMatcher.newBuilder().typeExact(int.class).requireInstance().build(), AccessPolicy.FORCE_ACCESS);

      assertTrue(result.isResolved());
      assertEquals(ReflectFixtures.ShadowDerived.class, result.getValue().getDeclaringClass());
   }

   @Test
   void notFoundCarriesScanDiagnostics() {
      ResolutionResult<Field> result = MemberFinder.findField(ReflectFixtures.MixedMembers.class,
            FieldMatcher.newBuilder().typeExact(double.class).build(), AccessPolicy.FORCE_ACCESS);

      assertEquals(ResolutionStatus.NOT_FOUND, result.getStatus());
      assertTrue(result.getDiagnostic().contains("no field matching"));
      assertTrue(result.getDiagnostic().contains("members scanned"));
   }

   @Test
   void publicOnlyPolicyExcludesPrivateMembers() {
      ResolutionResult<Method> publicOnly = MemberFinder.findMethod(ReflectFixtures.MixedMembers.class,
            MethodMatcher.newBuilder().parameterExactArray(int.class, int.class).returnTypeExact(int.class).build(),
            AccessPolicy.PUBLIC_ONLY);
      assertEquals(ResolutionStatus.NOT_FOUND, publicOnly.getStatus());

      ResolutionResult<Method> forceAccess = MemberFinder.findMethod(ReflectFixtures.MixedMembers.class,
            MethodMatcher.newBuilder().parameterExactArray(int.class, int.class).returnTypeExact(int.class).build(),
            AccessPolicy.FORCE_ACCESS);
      assertTrue(forceAccess.isResolved());
      assertEquals("secretAddition", forceAccess.getValue().getName());
   }

   @Test
   void disambiguatesOverloadsByExactParameterType() {
      ResolutionResult<Method> result = MemberFinder.findMethod(ReflectFixtures.OverloadedHolder.class,
            MethodMatcher.newBuilder().parameterExactType(Integer.class).returnTypeExact(String.class).build(),
            AccessPolicy.PUBLIC_ONLY);

      assertTrue(result.isResolved());
      assertSame(Integer.class, result.getValue().getParameterTypes()[0]);
   }

   @Test
   void ambiguousWhenMultipleCandidatesAreEquallySpecific() {
      ResolutionResult<Method> result = MemberFinder.findMethod(ReflectFixtures.AmbiguousHolder.class,
            MethodMatcher.newBuilder().parameterCount(1).parameterSubtypeOf(Number.class)
                  .returnTypeExact(int.class).build(), AccessPolicy.PUBLIC_ONLY);

      assertEquals(ResolutionStatus.AMBIGUOUS, result.getStatus());
      assertEquals(2, result.getCandidates().size());
      assertTrue(result.getDiagnostic().contains("tighten the contract"));
   }

   @Test
   void tighteningTheContractResolvesFormerAmbiguity() {
      ResolutionResult<Method> result = MemberFinder.findMethod(ReflectFixtures.AmbiguousHolder.class,
            MethodMatcher.newBuilder().parameterExactType(Double.class).returnTypeExact(int.class).build(),
            AccessPolicy.PUBLIC_ONLY);

      assertTrue(result.isResolved());
      assertEquals("transform", result.getValue().getName());
      assertSame(Double.class, result.getValue().getParameterTypes()[0]);
   }

   @Test
   void exactTypeMatchBeatsAssignableMatch() {
      // IntegerSupplier declares a covariant Integer return; NumberSupplier declares Number.
      // The contract accepts a Number subtype; the exact Number declaration ranks above the
      // covariant assignable one because exactness outranks declaration depth.
      ResolutionResult<Method> result = MemberFinder.findMethod(ReflectFixtures.IntegerSupplier.class,
            MethodMatcher.newBuilder().parameterCount(0).returnTypeSubtypeOf(Number.class).build(),
            AccessPolicy.PUBLIC_ONLY);

      assertTrue(result.isResolved());
      assertSame(Number.class, result.getValue().getReturnType());
      assertEquals(ReflectFixtures.NumberSupplier.class, result.getValue().getDeclaringClass());
   }

   @Test
   void preferredNameBreaksTiesWithoutFiltering() {
      MethodMatcher structural = MethodMatcher.newBuilder()
            .parameterExactArray(long.class)
            .returnTypeExact(int.class)
            .build();
      ResolutionResult<Method> ambiguous = MemberFinder.findMethod(ReflectFixtures.TwinMethods.class, structural, AccessPolicy.PUBLIC_ONLY);
      assertEquals(ResolutionStatus.AMBIGUOUS, ambiguous.getStatus());

      MethodMatcher withPreference = MethodMatcher.newBuilder()
            .parameterExactArray(long.class)
            .returnTypeExact(int.class)
            .preferNames("computeBeta")
            .build();
      ResolutionResult<Method> resolved = MemberFinder.findMethod(ReflectFixtures.TwinMethods.class, withPreference, AccessPolicy.PUBLIC_ONLY);
      assertTrue(resolved.isResolved());
      assertEquals("computeBeta", resolved.getValue().getName());
   }

   @Test
   void staticAndInstanceFiltersSelectTheRightOverloadShape() {
      ResolutionResult<Method> staticMethod = MemberFinder.findMethod(ReflectFixtures.MixedMembers.class,
            MethodMatcher.newBuilder().requireStatic().returnTypeExact(String.class).parameterCount(0).build(),
            AccessPolicy.FORCE_ACCESS);
      assertTrue(staticMethod.isResolved());
      assertEquals("staticLabel", staticMethod.getValue().getName());

      ResolutionResult<Method> instanceMethod = MemberFinder.findMethod(ReflectFixtures.MixedMembers.class,
            MethodMatcher.newBuilder().requireInstance().returnTypeExact(String.class).parameterCount(0).build(),
            AccessPolicy.PUBLIC_ONLY);
      assertTrue(instanceMethod.isResolved());
      assertEquals("instanceLabel", instanceMethod.getValue().getName());
   }

   @Test
   void findsConstructorBySignatureAndReportsAmbiguityOtherwise() {
      ResolutionResult<Constructor<?>> resolved = MemberFinder.findConstructor(ReflectFixtures.ConstructorVariants.class,
            MethodMatcher.newBuilder().parameterExactArray(String.class, int.class).build(), AccessPolicy.PUBLIC_ONLY);
      assertTrue(resolved.isResolved());
      assertEquals(2, resolved.getValue().getParameterCount());

      ResolutionResult<Constructor<?>> ambiguous = MemberFinder.findConstructor(ReflectFixtures.ConstructorVariants.class,
            MethodMatcher.newBuilder().parameterCount(1).parameterSubtypeOf(Object.class).build(), AccessPolicy.PUBLIC_ONLY);
      assertEquals(ResolutionStatus.AMBIGUOUS, ambiguous.getStatus());
      assertEquals(2, ambiguous.getCandidates().size());
   }

   @Test
   void notFoundConstructorCarriesScanCount() {
      ResolutionResult<Constructor<?>> result = MemberFinder.findConstructor(ReflectFixtures.ConstructorVariants.class,
            MethodMatcher.newBuilder().parameterExactArray(double.class).build(), AccessPolicy.PUBLIC_ONLY);

      assertEquals(ResolutionStatus.NOT_FOUND, result.getStatus());
      assertTrue(result.getDiagnostic().contains("constructors scanned"));
   }
}
