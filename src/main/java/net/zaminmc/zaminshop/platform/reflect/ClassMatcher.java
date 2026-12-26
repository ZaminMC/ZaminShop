package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Combined structural contract for a class. The class validates only when <em>every</em> attached
 * requirement holds: each required field contract must be satisfied by at least one field, each
 * required method or constructor contract by at least one member (different members may satisfy
 * different contracts), and the superclass and interface requirements, when configured, must be
 * met. A single matching member therefore never validates a class; all constraints must hold
 * simultaneously.
 * <p>
 * Validation is a plain boolean by design; the explicit {@link ResolutionResult} reporting lives
 * in {@link MemberFinder} and {@link ClassResolver}, which also produce diagnostics for failures.
 * Instances are immutable and thread-safe; build them with {@link #newBuilder()}.
 */
public final class ClassMatcher {
   private final List<FieldMatcher> requiredFields;
   private final List<MethodMatcher> requiredMethods;
   private final List<MethodMatcher> requiredConstructors;
   private final Class<?> requiredSuperclass;
   private final List<Class<?>> requiredInterfaces;

   private ClassMatcher(Builder builder) {
      this.requiredFields = new ArrayList<FieldMatcher>(builder.requiredFields);
      this.requiredMethods = new ArrayList<MethodMatcher>(builder.requiredMethods);
      this.requiredConstructors = new ArrayList<MethodMatcher>(builder.requiredConstructors);
      this.requiredSuperclass = builder.requiredSuperclass;
      this.requiredInterfaces = new ArrayList<Class<?>>(builder.requiredInterfaces);
   }

   public static Builder newBuilder() {
      return new Builder();
   }

   /**
    * Validates the candidate against every requirement, scanning declared members of the whole
    * hierarchy with {@link AccessPolicy#FORCE_ACCESS} (structural contracts usually target
    * non-public internals).
    *
    * @param candidate the class to validate
    * @return {@code true} when every requirement holds
    */
   public boolean matches(Class<?> candidate) {
      return this.matches(candidate, AccessPolicy.FORCE_ACCESS);
   }

   /**
    * Validates the candidate against every requirement, scanning declared members of the whole
    * hierarchy under the given access policy.
    *
    * @param candidate the class to validate
    * @param policy    which members may be considered
    * @return {@code true} when every requirement holds
    */
   public boolean matches(Class<?> candidate, AccessPolicy policy) {
      List<Field> fields = MemberFinder.declaredFieldsOfHierarchy(candidate, policy);
      for (FieldMatcher required : this.requiredFields) {
         if (!anyFieldMatches(fields, required)) {
            return false;
         }
      }

      List<Method> methods = MemberFinder.declaredMethodsOfHierarchy(candidate, policy);
      for (MethodMatcher required : this.requiredMethods) {
         if (!anyMethodMatches(methods, required)) {
            return false;
         }
      }

      List<Constructor<?>> constructors = Arrays.<Constructor<?>>asList(candidate.getDeclaredConstructors());
      for (MethodMatcher required : this.requiredConstructors) {
         boolean found = false;
         for (Constructor<?> constructor : constructors) {
            if (required.matchesConstructor(constructor)) {
               found = true;
               break;
            }
         }
         if (!found) {
            return false;
         }
      }

      if (this.requiredSuperclass != null && !isAssignableInHierarchy(candidate.getSuperclass(), this.requiredSuperclass)) {
         return false;
      }
      for (Class<?> required : this.requiredInterfaces) {
         if (!required.isAssignableFrom(candidate)) {
            return false;
         }
      }
      return true;
   }

   private static boolean anyFieldMatches(List<Field> fields, FieldMatcher required) {
      for (Field field : fields) {
         if (required.matches(field)) {
            return true;
         }
      }
      return false;
   }

   private static boolean anyMethodMatches(List<Method> methods, MethodMatcher required) {
      for (Method method : methods) {
         if (required.matches(method)) {
            return true;
         }
      }
      return false;
   }

   private static boolean isAssignableInHierarchy(Class<?> actual, Class<?> required) {
      if (required.isAssignableFrom(actual)) {
         return true;
      }
      if (actual == null || !actual.isInterface()) {
         return false;
      }
      for (Class<?> parent : actual.getInterfaces()) {
         if (isAssignableInHierarchy(parent, required)) {
            return true;
         }
      }
      return false;
   }

   /** Readable summary of the requirements, used in diagnostics of failed resolutions. */
   public String describe() {
      StringBuilder description = new StringBuilder("class[");
      for (FieldMatcher field : this.requiredFields) {
         description.append(field.describe()).append(' ');
      }
      for (MethodMatcher method : this.requiredMethods) {
         description.append(method.describe()).append(' ');
      }
      for (MethodMatcher constructor : this.requiredConstructors) {
         description.append(constructor.describe()).append(' ');
      }
      if (this.requiredSuperclass != null) {
         description.append("extends ").append(this.requiredSuperclass.getName()).append(' ');
      }
      for (Class<?> required : this.requiredInterfaces) {
         description.append("implements ").append(required.getName()).append(' ');
      }
      return description.append(']').toString();
   }

   public static final class Builder {
      private final List<FieldMatcher> requiredFields = new ArrayList<FieldMatcher>();
      private final List<MethodMatcher> requiredMethods = new ArrayList<MethodMatcher>();
      private final List<MethodMatcher> requiredConstructors = new ArrayList<MethodMatcher>();
      private Class<?> requiredSuperclass;
      private final List<Class<?>> requiredInterfaces = new ArrayList<Class<?>>();

      private Builder() {
      }

      /** Requires at least one field satisfying the contract. */
      public Builder requiresField(FieldMatcher field) {
         this.requiredFields.add(field);
         return this;
      }

      /** Convenience overload taking a field builder. */
      public Builder requiresField(FieldMatcher.Builder field) {
         return this.requiresField(field.build());
      }

      /** Requires at least one method satisfying the contract. */
      public Builder requiresMethod(MethodMatcher method) {
         this.requiredMethods.add(method);
         return this;
      }

      /** Convenience overload taking a method builder. */
      public Builder requiresMethod(MethodMatcher.Builder method) {
         return this.requiresMethod(method.build());
      }

      /** Requires at least one constructor satisfying the contract. */
      public Builder requiresConstructor(MethodMatcher constructor) {
         this.requiredConstructors.add(constructor);
         return this;
      }

      /** Convenience overload taking a method builder used as constructor contract. */
      public Builder requiresConstructor(MethodMatcher.Builder constructor) {
         return this.requiresConstructor(constructor.build());
      }

      /** Requires the class to extend the given superclass directly or transitively. */
      public Builder extendsClass(Class<?> superclass) {
         this.requiredSuperclass = superclass;
         return this;
      }

      /** Requires the class to implement the given interface directly or transitively. */
      public Builder implementsInterface(Class<?> interfaceType) {
         this.requiredInterfaces.add(interfaceType);
         return this;
      }

      public ClassMatcher build() {
         return new ClassMatcher(this);
      }
   }
}
