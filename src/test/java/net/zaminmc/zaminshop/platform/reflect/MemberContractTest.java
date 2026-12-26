package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemberContractTest {
   private Field field(String name, Class<?> owner) throws NoSuchFieldException {
      return owner.getDeclaredField(name);
   }

   private Method method(String name, Class<?> owner, Class<?>... parameters) throws NoSuchMethodException {
      return owner.getDeclaredMethod(name, parameters);
   }

   @Test
   void fieldContractMatchesByTypeRelationRegardlessOfName() throws Exception {
      FieldMatcher contract = FieldMatcher.newBuilder().typeExact(int.class).requireInstance().build();

      assertTrue(contract.matches(this.field("storedQuantity", ReflectFixtures.LegacyProvider.class)));
      assertTrue(contract.matches(this.field("slotCount", ReflectFixtures.ModernProvider.class)));
      assertFalse(contract.matches(this.field("legacyTag", ReflectFixtures.LegacyProvider.class)));
   }

   @Test
   void fieldContractHonorsStaticInstanceAndFinality() throws Exception {
      assertTrue(FieldMatcher.newBuilder().requireStatic().build()
            .matches(this.field("sharedCounter", ReflectFixtures.MixedMembers.class)));
      assertFalse(FieldMatcher.newBuilder().requireInstance().build()
            .matches(this.field("sharedCounter", ReflectFixtures.MixedMembers.class)));
      assertTrue(FieldMatcher.newBuilder().requireStatic().requireFinal().build()
            .matches(this.field("PLATE", ReflectFixtures.FinalHolder.class)));
      assertFalse(FieldMatcher.newBuilder().requireStatic().forbidFinal().build()
            .matches(this.field("PLATE", ReflectFixtures.FinalHolder.class)));
   }

   @Test
   void fieldContractHonorsVisibilityLevels() throws Exception {
      assertTrue(FieldMatcher.newBuilder().requireVisibilityAtLeast(Visibility.PROTECTED).build()
            .matches(this.field("baseTicket", ReflectFixtures.BaseGate.class)));
      assertFalse(FieldMatcher.newBuilder().requireVisibilityAtLeast(Visibility.PACKAGE_PRIVATE).build()
            .matches(this.field("hiddenBaseStamp", ReflectFixtures.BaseGate.class)));
      assertTrue(FieldMatcher.newBuilder().requireVisibilityAtLeast(Visibility.PRIVATE).build()
            .matches(this.field("hiddenBaseStamp", ReflectFixtures.BaseGate.class)));
   }

   @Test
   void fieldContractHonorsDeclaringClass() throws Exception {
      assertTrue(FieldMatcher.newBuilder().declaringClassIs(ReflectFixtures.BaseGate.class).build()
            .matches(this.field("baseTicket", ReflectFixtures.BaseGate.class)));
      assertFalse(FieldMatcher.newBuilder().declaringClassIs(ReflectFixtures.DerivedGate.class).build()
            .matches(this.field("baseTicket", ReflectFixtures.BaseGate.class)));
      assertTrue(FieldMatcher.newBuilder().declaringClassExtends(ReflectFixtures.BaseGate.class).build()
            .matches(this.field("baseTicket", ReflectFixtures.BaseGate.class)));
   }

   @Test
   void fieldContractRequireNameIsHardConstraintAndPreferenceIsNot() throws Exception {
      assertTrue(FieldMatcher.newBuilder().requireName("token").build()
            .matches(this.field("token", ReflectFixtures.ShadowBase.class)));
      assertFalse(FieldMatcher.newBuilder().requireName("token").build()
            .matches(this.field("instanceValue", ReflectFixtures.MixedMembers.class)));
      // a preferred name that does not match must not invalidate a structurally fine field
      assertTrue(FieldMatcher.newBuilder().preferNames("not-this-name").build()
            .matches(this.field("instanceValue", ReflectFixtures.MixedMembers.class)));
   }

   @Test
   void methodContractMatchesBySignatureRegardlessOfName() throws Exception {
      MethodMatcher contract = MethodMatcher.newBuilder()
            .parameterExactArray(long.class)
            .returnTypeExact(int.class)
            .requireVisibilityAtLeast(Visibility.PUBLIC)
            .build();

      assertTrue(contract.matches(this.method("fetchQuantity", ReflectFixtures.LegacyProvider.class, long.class)));
      assertTrue(contract.matches(this.method("readCount", ReflectFixtures.ModernProvider.class, long.class)));
      assertFalse(contract.matches(this.method("resolveTag", ReflectFixtures.LegacyProvider.class, int.class)));
   }

   @Test
   void methodContractTreatsPrimitiveAndBoxedParametersAsEqual() throws Exception {
      MethodMatcher byBoxed = MethodMatcher.newBuilder().parameterExactType(Integer.class).build();
      MethodMatcher byPrimitive = MethodMatcher.newBuilder().parameterExactType(int.class).build();
      Method secret = this.method("secretAddition", ReflectFixtures.MixedMembers.class, int.class, int.class);

      assertTrue(byBoxed.matches(secret));
      assertTrue(byPrimitive.matches(secret));
   }

   @Test
   void methodContractHonorsStaticInstanceAndParameterPositions() throws Exception {
      assertTrue(MethodMatcher.newBuilder().requireStatic().build()
            .matches(this.method("staticLabel", ReflectFixtures.MixedMembers.class)));
      assertFalse(MethodMatcher.newBuilder().requireInstance().build()
            .matches(this.method("staticLabel", ReflectFixtures.MixedMembers.class)));
      assertTrue(MethodMatcher.newBuilder().parameterExactType(int.class, 1).build()
            .matches(this.method("secretAddition", ReflectFixtures.MixedMembers.class, int.class, int.class)));
      assertFalse(MethodMatcher.newBuilder().parameterExactType(long.class, 1).build()
            .matches(this.method("secretAddition", ReflectFixtures.MixedMembers.class, int.class, int.class)));
      assertTrue(MethodMatcher.newBuilder().parameterCount(2).build()
            .matches(this.method("secretAddition", ReflectFixtures.MixedMembers.class, int.class, int.class)));
      assertFalse(MethodMatcher.newBuilder().parameterCount(1).build()
            .matches(this.method("secretAddition", ReflectFixtures.MixedMembers.class, int.class, int.class)));
   }

   @Test
   void methodContractReturnRelationsIncludeVoid() throws Exception {
      Method label = this.method("instanceLabel", ReflectFixtures.MixedMembers.class);

      assertTrue(MethodMatcher.newBuilder().returnTypeExact(String.class).build().matches(label));
      assertTrue(MethodMatcher.newBuilder().returnTypeSubtypeOf(CharSequence.class).build().matches(label));
      assertFalse(MethodMatcher.newBuilder().returnTypeExact(void.class).build().matches(label));
      assertFalse(MethodMatcher.newBuilder().returnTypeExact(int.class).build().matches(label));
   }

   @Test
   void methodContractMatchesConstructorsIgnoringReturnConstraints() throws Exception {
      MethodMatcher contract = MethodMatcher.newBuilder()
            .parameterExactArray(int.class)
            .returnTypeExact(String.class)
            .build();

      assertTrue(contract.matchesConstructor(ReflectFixtures.ConstructorVariants.class.getDeclaredConstructor(int.class)));
      assertFalse(contract.matchesConstructor(ReflectFixtures.ConstructorVariants.class.getDeclaredConstructor()));
   }

   @Test
   void classContractRequiresEveryConstraintAtOnce() {
      ClassMatcher fullContract = ClassMatcher.newBuilder()
            .requiresField(FieldMatcher.newBuilder().typeExact(int.class).requireInstance())
            .requiresMethod(MethodMatcher.newBuilder().parameterExactArray(long.class).returnTypeExact(int.class)
                  .requireVisibilityAtLeast(Visibility.PUBLIC))
            .requiresMethod(MethodMatcher.newBuilder().parameterExactArray(int.class).returnTypeExact(String.class)
                  .requireVisibilityAtLeast(Visibility.PROTECTED))
            .build();

      // both provider shapes satisfy the same structural contract with different member names
      assertTrue(fullContract.matches(ReflectFixtures.LegacyProvider.class));
      assertTrue(fullContract.matches(ReflectFixtures.ModernProvider.class));

      // a class with a matching field but no matching method fails: one member never validates a class
      ClassMatcher missingMethod = ClassMatcher.newBuilder()
            .requiresField(FieldMatcher.newBuilder().typeExact(int.class).requireInstance())
            .requiresMethod(MethodMatcher.newBuilder().parameterExactArray(double.class))
            .build();
      assertFalse(missingMethod.matches(ReflectFixtures.LegacyProvider.class));

      // superclass and interface requirements
      ClassMatcher withHierarchy = ClassMatcher.newBuilder()
            .requiresField(FieldMatcher.newBuilder().typeExact(double.class).requireInstance())
            .extendsClass(ReflectFixtures.BaseGate.class)
            .build();
      assertTrue(withHierarchy.matches(ReflectFixtures.DerivedGate.class));

      ClassMatcher wrongSuperclass = ClassMatcher.newBuilder()
            .extendsClass(ReflectFixtures.ShadowBase.class)
            .build();
      assertFalse(wrongSuperclass.matches(ReflectFixtures.DerivedGate.class));
   }
}
