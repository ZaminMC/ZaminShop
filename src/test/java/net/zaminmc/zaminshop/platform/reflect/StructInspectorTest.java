package net.zaminmc.zaminshop.platform.reflect;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StructInspectorTest {
   @Test
   void enumeratesInstanceFieldsOfTheWholeHierarchyDerivedFirst() {
      StructInspector inspector = StructInspector.of(ReflectFixtures.DerivedGate.class);

      assertEquals(3, inspector.size());
      assertEquals("derivedWeight", inspector.fieldAt(0).getName());
      assertEquals(ReflectFixtures.DerivedGate.class, inspector.fieldAt(0).getDeclaringClass());
      assertEquals("baseTicket", inspector.fieldAt(1).getName());
      assertEquals(ReflectFixtures.BaseGate.class, inspector.fieldAt(1).getDeclaringClass());
      assertEquals("hiddenBaseStamp", inspector.fieldAt(2).getName());
   }

   @Test
   void excludesStaticFieldsAndHonorsSuperclassStop() {
      StructInspector inspector = StructInspector.of(ReflectFixtures.MixedMembers.class);
      List<StructField> fields = inspector.getFields();
      for (StructField field : fields) {
         assertFalse(field.isStatic());
      }

      StructInspector stopped = StructInspector.of(ReflectFixtures.DerivedGate.class, ReflectFixtures.BaseGate.class);
      assertEquals(1, stopped.size());
      assertEquals("derivedWeight", stopped.fieldAt(0).getName());
   }

   @Test
   void bindsToInstancesAndReadsAndWritesByIndex() {
      StructInspector inspector = StructInspector.of(ReflectFixtures.DerivedGate.class);
      ReflectFixtures.DerivedGate first = new ReflectFixtures.DerivedGate();
      ReflectFixtures.DerivedGate second = new ReflectFixtures.DerivedGate();

      StructInstance boundFirst = inspector.bind(first);
      boundFirst.write(0, Double.valueOf(1.5));
      boundFirst.write(1, Integer.valueOf(7));
      first.derivedWeight = boundFirst.readAs(0, Double.class).doubleValue();

      assertEquals(Double.valueOf(1.5), boundFirst.read(0));
      assertEquals(Integer.valueOf(7), boundFirst.read(1));
      assertEquals(1.5, first.derivedWeight, 0.0001);
      assertEquals(0.0, second.derivedWeight, 0.0001);
   }

   @Test
   void metadataIsImmutableAndReusedAcrossInstances() {
      StructInspector inspector = StructInspector.of(ReflectFixtures.DerivedGate.class);
      ReflectFixtures.DerivedGate firstTarget = new ReflectFixtures.DerivedGate();
      ReflectFixtures.DerivedGate secondTarget = new ReflectFixtures.DerivedGate();
      StructInstance first = inspector.bind(firstTarget);
      StructInstance second = inspector.bind(secondTarget);

      // the same immutable metadata object backs both bound instances
      assertSame(inspector.fieldAt(0), second.getInspector().fieldAt(0));
      assertSame(inspector.getFields(), inspector.getFields());

      first.write(0, Double.valueOf(9.0));
      assertEquals(Double.valueOf(9.0), second.getInspector().fieldAt(0).read(first.getTarget()));
      assertEquals(Double.valueOf(0.0), second.getInspector().fieldAt(0).read(second.getTarget()));
   }

   @Test
   void selectNarrowsByCommonTypeWithoutReResolving() {
      StructInspector inspector = StructInspector.of(ReflectFixtures.DerivedGate.class);

      // boxing-aware: double and int both count as Number subtypes
      StructInspector numbers = inspector.select(Number.class);
      assertEquals(3, numbers.size());

      StructInspector strings = inspector.select(String.class);
      assertEquals(0, strings.size());

      StructInspector integersOnly = inspector.select(Integer.class);
      assertEquals(2, integersOnly.size());
      assertEquals("baseTicket", integersOnly.fieldAt(0).getName());
      assertEquals("hiddenBaseStamp", integersOnly.fieldAt(1).getName());

      // narrowed views share the original metadata objects
      assertSame(inspector.fieldAt(1), integersOnly.fieldAt(0));
   }

   @Test
   void indexOfWithMatcherUsesFinderRankingAndAmbiguityRules() {
      StructInspector inspector = StructInspector.of(ReflectFixtures.DerivedGate.class);

      ResolutionResult<Integer> unique = inspector.indexOf(FieldMatcher.newBuilder().typeExact(int.class).requireInstance()
            .requireVisibilityAtLeast(Visibility.PROTECTED).build());
      assertTrue(unique.isResolved());
      assertEquals(1, unique.getValue().intValue());

      ResolutionResult<Integer> missing = inspector.indexOf(FieldMatcher.newBuilder().typeExact(long.class).build());
      assertEquals(ResolutionStatus.NOT_FOUND, missing.getStatus());

      // the two same-depth int fields tie on every ranking key and must be reported, not first-matched
      ResolutionResult<Integer> ambiguous = inspector.indexOf(FieldMatcher.newBuilder().typeExact(int.class).requireInstance().build());
      assertEquals(ResolutionStatus.AMBIGUOUS, ambiguous.getStatus());
      assertEquals(2, ambiguous.getCandidates().size());
   }

   @Test
   void bindRejectsNullAndForeignTypes() {
      StructInspector inspector = StructInspector.of(ReflectFixtures.DerivedGate.class);

      assertThrows(IllegalArgumentException.class, () -> inspector.bind(null));
      assertThrows(IllegalArgumentException.class, () -> inspector.bind(new ReflectFixtures.ShadowDerived()));
   }

   @Test
   void readAsRejectsWrongExpectedType() {
      StructInspector inspector = StructInspector.of(ReflectFixtures.DerivedGate.class);
      ReflectFixtures.DerivedGate target = new ReflectFixtures.DerivedGate();
      target.derivedWeight = 2.0;
      StructInstance bound = inspector.bind(target);

      assertThrows(ClassCastException.class, () -> bound.readAs(0, Integer.class));
      assertEquals(Double.valueOf(2.0), bound.readAs(0, Double.class));
   }

   @Test
   void fieldWithDeniedAccessorReportsAccessDeniedOnReadAndWrite() throws Exception {
      java.lang.reflect.Field reflected = ReflectFixtures.MixedMembers.class.getDeclaredField("instanceValue");
      StructField denied = new StructField(reflected, ResolutionResult.<FieldAccessor>accessDenied("simulated JVM refusal"));

      assertTrue(denied.describe().contains("instanceValue"));
      ReflectionAccessException readFailure = assertThrows(ReflectionAccessException.class, () -> denied.read(null));
      assertEquals(ResolutionStatus.ACCESS_DENIED, readFailure.getStatus());
      ReflectionAccessException writeFailure = assertThrows(ReflectionAccessException.class, () -> denied.write(null, Integer.valueOf(1)));
      assertEquals(ResolutionStatus.ACCESS_DENIED, writeFailure.getStatus());
      assertFalse(denied.isReadable());
      assertFalse(denied.isWritable());
   }
}
