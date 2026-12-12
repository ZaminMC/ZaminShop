package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccessorFactoryTest {
   private final AccessorFactory factory = AccessorFactory.defaultFactory();

   private Field field(String name, Class<?> owner) throws NoSuchFieldException {
      return owner.getDeclaredField(name);
   }

   @Test
   void readsAndWritesPublicInstanceField() throws Exception {
      Field field = this.field("instanceValue", ReflectFixtures.MixedMembers.class);
      FieldAccessor accessor = this.factory.fieldAccessor(field).getValue();

      ReflectFixtures.MixedMembers target = new ReflectFixtures.MixedMembers();
      accessor.set(target, Integer.valueOf(42));
      assertEquals(Integer.valueOf(42), accessor.get(target));
      assertEquals(42, target.instanceValue);
      assertTrue(accessor.isWritable());
   }

   @Test
   void readsAndWritesPrivateInstanceFieldThroughSetAccessible() throws Exception {
      Field field = this.field("mutable", ReflectFixtures.FinalHolder.class);
      ResolutionResult<FieldAccessor> result = this.factory.fieldAccessor(field);

      assertTrue(result.isResolved());
      ReflectFixtures.FinalHolder target = new ReflectFixtures.FinalHolder();
      result.getValue().set(target, Integer.valueOf(5));
      assertEquals(Integer.valueOf(5), result.getValue().get(target));
   }

   @Test
   void readsAndWritesStaticFieldWithNullTarget() throws Exception {
      Field field = this.field("sharedCounter", ReflectFixtures.MixedMembers.class);
      FieldAccessor accessor = this.factory.fieldAccessor(field).getValue();

      accessor.set(null, Integer.valueOf(9));
      assertEquals(Integer.valueOf(9), accessor.get(null));
      assertEquals(9, ReflectFixtures.MixedMembers.sharedCounter);
   }

   @Test
   void staticFinalFieldIsReadOnlyAndDeniesWritesExplicitly() throws Exception {
      Field field = this.field("PLATE", ReflectFixtures.FinalHolder.class);
      ResolutionResult<FieldAccessor> result = this.factory.fieldAccessor(field);

      assertTrue(result.isResolved());
      FieldAccessor accessor = result.getValue();
      assertEquals("plate", accessor.get(null));
      assertFalse(accessor.isWritable());

      ReflectionAccessException denial = assertThrows(ReflectionAccessException.class, () -> accessor.set(null, "other"));
      assertEquals(ResolutionStatus.ACCESS_DENIED, denial.getStatus());
      assertEquals("plate", ReflectFixtures.FinalHolder.PLATE);
   }

   @Test
   void instanceFinalFieldRemainsWritableOnThisJvm() throws Exception {
      Field field = this.field("stamp", ReflectFixtures.FinalHolder.class);
      FieldAccessor accessor = this.factory.fieldAccessor(field).getValue();

      ReflectFixtures.FinalHolder target = new ReflectFixtures.FinalHolder();
      accessor.set(target, Integer.valueOf(77));
      assertEquals(Integer.valueOf(77), accessor.get(target));
   }

   @Test
   void invokesPrivateMethodWithPrimitiveBoxing() throws Exception {
      Method method = ReflectFixtures.MixedMembers.class.getDeclaredMethod("secretAddition", int.class, int.class);
      MethodAccessor accessor = this.factory.methodAccessor(method).getValue();

      ReflectFixtures.MixedMembers target = new ReflectFixtures.MixedMembers();
      assertEquals(Integer.valueOf(15), accessor.invoke(target, Integer.valueOf(6), Integer.valueOf(9)));
   }

   @Test
   void invokesStaticMethodWithoutTarget() throws Exception {
      Method method = ReflectFixtures.MixedMembers.class.getDeclaredMethod("staticLabel");
      MethodAccessor accessor = this.factory.methodAccessor(method).getValue();

      assertEquals("static-label", accessor.invoke(null));
   }

   @Test
   void invocationFailureKeepsTheOriginalCause() throws Exception {
      Method method = String.class.getDeclaredMethod("charAt", int.class);
      MethodAccessor accessor = this.factory.methodAccessor(method).getValue();

      ReflectionAccessException failure = assertThrows(ReflectionAccessException.class,
            () -> accessor.invoke("abc", Integer.valueOf(99)));
      assertTrue(failure.getCause() instanceof StringIndexOutOfBoundsException);
   }

   @Test
   void createsInstancesThroughPublicAndPrivateConstructors() throws Exception {
      Constructor<?> publicCtor = ReflectFixtures.ConstructorVariants.class.getDeclaredConstructor(String.class, int.class);
      ConstructorAccessor accessor = this.factory.constructorAccessor(publicCtor).getValue();
      ReflectFixtures.ConstructorVariants instance = (ReflectFixtures.ConstructorVariants) accessor.newInstance("label", 3);
      assertEquals("label", instance.b);
      assertEquals(3, instance.a);

      Constructor<?> privateCtor = ReflectFixtures.SealedConstructor.class.getDeclaredConstructor();
      ConstructorAccessor sealedAccessor = this.factory.constructorAccessor(privateCtor).getValue();
      assertTrue(sealedAccessor.newInstance() instanceof ReflectFixtures.SealedConstructor);
   }

   @Test
   void reflectiveOnlyFactoryProvidesTheSameBehavior() throws Exception {
      AccessorFactory reflective = AccessorFactory.reflectiveOnly();
      assertEquals(AccessorFactory.AccessMode.REFLECTIVE, reflective.getMode());

      Field field = this.field("instanceValue", ReflectFixtures.MixedMembers.class);
      FieldAccessor accessor = reflective.fieldAccessor(field).getValue();
      ReflectFixtures.MixedMembers target = new ReflectFixtures.MixedMembers();
      accessor.set(target, 3);
      assertEquals(3, target.instanceValue);

      Field staticFinal = this.field("PLATE", ReflectFixtures.FinalHolder.class);
      FieldAccessor readOnly = reflective.fieldAccessor(staticFinal).getValue();
      assertFalse(readOnly.isWritable());
      ReflectionAccessException denial = assertThrows(ReflectionAccessException.class, () -> readOnly.set(null, "x"));
      assertEquals(ResolutionStatus.ACCESS_DENIED, denial.getStatus());
   }

   @Test
   void accessorExposesTheUnderlyingMember() throws Exception {
      Field field = this.field("instanceValue", ReflectFixtures.MixedMembers.class);
      assertSame(field, this.factory.fieldAccessor(field).getValue().getField());

      Method method = ReflectFixtures.MixedMembers.class.getDeclaredMethod("staticLabel");
      assertSame(method, this.factory.methodAccessor(method).getValue().getMethod());

      Constructor<?> constructor = ReflectFixtures.ConstructorVariants.class.getDeclaredConstructor();
      assertSame(constructor, this.factory.constructorAccessor(constructor).getValue().getConstructor());
   }
}
