package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Structural contract for a method or constructor. A member satisfies the contract when every
 * constraint holds at once: each parameter rule finds a parameter of the required type (at a
 * fixed position when one is given), the parameter count matches, the return type relation holds,
 * and the modifier, visibility and declaring-class constraints are met. Preferred names are
 * secondary evidence: they never filter or invalidate a structurally matching member, they only
 * help {@link MemberFinder} disambiguate between equally specific matches.
 * <p>
 * Return-type constraints apply to method matching; when this contract is used against a
 * constructor the return constraint is ignored (constructors declare no return type).
 * <p>
 * Instances are immutable and thread-safe; build them with {@link #newBuilder()}.
 */
public final class MethodMatcher {
   private final List<ParameterRule> parameterRules;
   private final Integer parameterCount;
   private final TypeRelation returnRelation;
   private final Class<?> expectedReturn;
   private final Boolean requireStatic;
   private final Boolean requireFinal;
   private final Visibility minimumVisibility;
   private final Class<?> declaringExact;
   private final Class<?> declaringBase;
   private final List<String> requiredNames;
   private final List<String> preferredNames;

   private MethodMatcher(Builder builder) {
      this.parameterRules = Collections.unmodifiableList(new ArrayList<ParameterRule>(builder.parameterRules));
      this.parameterCount = builder.parameterCount;
      this.returnRelation = builder.returnRelation;
      this.expectedReturn = builder.expectedReturn;
      this.requireStatic = builder.requireStatic;
      this.requireFinal = builder.requireFinal;
      this.minimumVisibility = builder.minimumVisibility;
      this.declaringExact = builder.declaringExact;
      this.declaringBase = builder.declaringBase;
      this.requiredNames = Collections.unmodifiableList(new ArrayList<String>(builder.requiredNames));
      this.preferredNames = Collections.unmodifiableList(new ArrayList<String>(builder.preferredNames));
   }

   public static Builder newBuilder() {
      return new Builder();
   }

   /** {@code true} when the method satisfies every constraint of this contract. */
   public boolean matches(Method method) {
      return this.matchesCore(method.getName(), method.getModifiers(), method.getDeclaringClass(),
            method.getParameterTypes(), method.getReturnType());
   }

   /**
    * {@code true} when the constructor satisfies every constraint of this contract. The return-type
    * constraint, if any, is not evaluated for constructors.
    */
   public boolean matchesConstructor(Constructor<?> constructor) {
      return this.matchesCore(constructor.getDeclaringClass().getName(), constructor.getModifiers(),
            constructor.getDeclaringClass(), constructor.getParameterTypes(), null);
   }

   private boolean matchesCore(String name, int modifiers, Class<?> declaring, Class<?>[] parameterTypes, Class<?> returnType) {
      if (!this.requiredNames.isEmpty() && !this.requiredNames.contains(name)) {
         return false;
      }
      if (!this.matchesParameters(parameterTypes)) {
         return false;
      }
      if (this.expectedReturn != null && returnType != null
            && !this.returnRelation.satisfiedBy(this.expectedReturn, returnType)) {
         return false;
      }
      if (this.requireStatic != null && Modifier.isStatic(modifiers) != this.requireStatic.booleanValue()) {
         return false;
      }
      if (this.requireFinal != null && Modifier.isFinal(modifiers) != this.requireFinal.booleanValue()) {
         return false;
      }
      if (!this.minimumVisibility.satisfiedBy(modifiers)) {
         return false;
      }
      if (this.declaringExact != null && declaring != this.declaringExact) {
         return false;
      }
      return this.declaringBase == null || this.declaringBase.isAssignableFrom(declaring);
   }

   private boolean matchesParameters(Class<?>[] parameterTypes) {
      if (this.parameterCount != null && this.parameterCount.intValue() != parameterTypes.length) {
         return false;
      }
      for (ParameterRule rule : this.parameterRules) {
         if (!rule.satisfiedBy(parameterTypes)) {
            return false;
         }
      }
      return true;
   }

   /**
    * Number of type constraints satisfied by exact equality (parameters plus return type).
    * Used by {@link MemberFinder} so exact structural matches win over assignable ones; higher wins.
    */
   int exactnessScore(Method method) {
      return this.exactnessCore(method.getParameterTypes(), method.getReturnType());
   }

   int exactnessScoreForConstructor(Constructor<?> constructor) {
      return this.exactnessCore(constructor.getParameterTypes(), null);
   }

   private int exactnessCore(Class<?>[] parameterTypes, Class<?> returnType) {
      int score = 0;
      for (ParameterRule rule : this.parameterRules) {
         if (rule.satisfiedExactlyBy(parameterTypes)) {
            score++;
         }
      }
      if (this.expectedReturn != null && returnType != null
            && TypeRelation.box(this.expectedReturn) == TypeRelation.box(returnType)) {
         score++;
      }
      return score;
   }

   /** {@code true} when the member name is one of the preferred names (secondary evidence only). */
   boolean hasPreferredName(String name) {
      return this.preferredNames.contains(name);
   }

   boolean prefersNames() {
      return !this.preferredNames.isEmpty();
   }

   /** Readable summary of the constraints, used in diagnostics of failed resolutions. */
   public String describe() {
      StringBuilder description = new StringBuilder("method[");
      for (ParameterRule rule : this.parameterRules) {
         description.append("param").append(rule.index == null ? "" : "@" + rule.index)
               .append(' ').append(rule.relation).append(' ').append(rule.expectedType.getName()).append("; ");
      }
      if (this.parameterCount != null) {
         description.append("count=").append(this.parameterCount.intValue()).append("; ");
      }
      if (this.expectedReturn != null) {
         description.append("returns ").append(this.returnRelation).append(' ')
               .append(this.expectedReturn.getName()).append("; ");
      }
      if (this.requireStatic != null) {
         description.append(this.requireStatic.booleanValue() ? "static; " : "instance; ");
      }
      if (this.requireFinal != null) {
         description.append(this.requireFinal.booleanValue() ? "final; " : "non-final; ");
      }
      description.append("visibility >= ").append(this.minimumVisibility).append("; ");
      if (!this.requiredNames.isEmpty()) {
         description.append("name in ").append(this.requiredNames).append("; ");
      }
      if (this.declaringExact != null) {
         description.append("declared in ").append(this.declaringExact.getName()).append("; ");
      }
      if (this.declaringBase != null) {
         description.append("declared in subclass of ").append(this.declaringBase.getName()).append("; ");
      }
      if (!this.preferredNames.isEmpty()) {
         description.append("preferred names ").append(this.preferredNames).append("; ");
      }
      return description.append(']').toString();
   }

   /** One parameter expectation: a type relation, optionally pinned to a parameter position. */
   private static final class ParameterRule {
      private final Class<?> expectedType;
      private final TypeRelation relation;
      private final Integer index;

      private ParameterRule(Class<?> expectedType, TypeRelation relation, Integer index) {
         this.expectedType = expectedType;
         this.relation = relation;
         this.index = index;
      }

      private boolean satisfiedBy(Class<?>[] parameterTypes) {
         if (this.index == null) {
            for (Class<?> parameterType : parameterTypes) {
               if (this.relation.satisfiedBy(this.expectedType, parameterType)) {
                  return true;
               }
            }
            return false;
         }
         int position = this.index.intValue();
         return position >= 0 && position < parameterTypes.length
               && this.relation.satisfiedBy(this.expectedType, parameterTypes[position]);
      }

      private boolean satisfiedExactlyBy(Class<?>[] parameterTypes) {
         if (this.index == null) {
            for (Class<?> parameterType : parameterTypes) {
               if (TypeRelation.box(this.expectedType) == TypeRelation.box(parameterType)) {
                  return true;
               }
            }
            return false;
         }
         int position = this.index.intValue();
         return position >= 0 && position < parameterTypes.length
               && TypeRelation.box(this.expectedType) == TypeRelation.box(parameterTypes[position]);
      }
   }

   public static final class Builder {
      private final List<ParameterRule> parameterRules = new ArrayList<ParameterRule>();
      private Integer parameterCount;
      private TypeRelation returnRelation = TypeRelation.ANY;
      private Class<?> expectedReturn;
      private Boolean requireStatic;
      private Boolean requireFinal;
      private Visibility minimumVisibility = Visibility.PRIVATE;
      private Class<?> declaringExact;
      private Class<?> declaringBase;
      private final List<String> requiredNames = new ArrayList<String>();
      private final List<String> preferredNames = new ArrayList<String>();

      private Builder() {
      }

      /** Requires a parameter of exactly this type, at any position. */
      public Builder parameterExactType(Class<?> type) {
         return this.parameter(TypeRelation.EXACT, type, null);
      }

      /** Requires a parameter of exactly this type at the given position. */
      public Builder parameterExactType(Class<?> type, int index) {
         return this.parameter(TypeRelation.EXACT, type, index);
      }

      /** Requires a parameter that is this type or a subtype of it, at any position. */
      public Builder parameterSubtypeOf(Class<?> type) {
         return this.parameter(TypeRelation.SUBTYPE_OF, type, null);
      }

      /** Requires a parameter that is this type or a subtype of it, at the given position. */
      public Builder parameterSubtypeOf(Class<?> type, int index) {
         return this.parameter(TypeRelation.SUBTYPE_OF, type, index);
      }

      /** Requires a parameter that is this type or a supertype of it, at any position. */
      public Builder parameterSupertypeOf(Class<?> type) {
         return this.parameter(TypeRelation.SUPERTYPE_OF, type, null);
      }

      /** Requires a parameter that is this type or a supertype of it, at the given position. */
      public Builder parameterSupertypeOf(Class<?> type, int index) {
         return this.parameter(TypeRelation.SUPERTYPE_OF, type, index);
      }

      /** Requires exactly these parameter types, in this order. */
      public Builder parameterExactArray(Class<?>... types) {
         this.parameterCount(Integer.valueOf(types.length));
         for (int index = 0; index < types.length; index++) {
            this.parameterRules.add(new ParameterRule(Objects.requireNonNull(types[index], "type"), TypeRelation.EXACT, Integer.valueOf(index)));
         }
         return this;
      }

      private Builder parameter(TypeRelation relation, Class<?> type, Integer index) {
         this.parameterRules.add(new ParameterRule(Objects.requireNonNull(type, "type"), relation, index));
         return this;
      }

      /** Requires the member to declare exactly this number of parameters. */
      public Builder parameterCount(int count) {
         this.parameterCount = Integer.valueOf(count);
         return this;
      }

      /** Method must return exactly this type (primitive/boxed normalized). */
      public Builder returnTypeExact(Class<?> type) {
         this.returnRelation = TypeRelation.EXACT;
         this.expectedReturn = Objects.requireNonNull(type, "type");
         return this;
      }

      /** Method must return this type or a subtype of it. */
      public Builder returnTypeSubtypeOf(Class<?> type) {
         this.returnRelation = TypeRelation.SUBTYPE_OF;
         this.expectedReturn = Objects.requireNonNull(type, "type");
         return this;
      }

      /** Method may return anything. */
      public Builder returnTypeAny() {
         this.returnRelation = TypeRelation.ANY;
         this.expectedReturn = null;
         return this;
      }

      /** Member must be static. */
      public Builder requireStatic() {
         this.requireStatic = Boolean.TRUE;
         return this;
      }

      /** Member must be an instance member. */
      public Builder requireInstance() {
         this.requireStatic = Boolean.FALSE;
         return this;
      }

      /** Member must be final (only meaningful for methods). */
      public Builder requireFinal() {
         this.requireFinal = Boolean.TRUE;
         return this;
      }

      /** Member must not be final. */
      public Builder forbidFinal() {
         this.requireFinal = Boolean.FALSE;
         return this;
      }

      /** Member visibility must be at least the given level. */
      public Builder requireVisibilityAtLeast(Visibility visibility) {
         this.minimumVisibility = Objects.requireNonNull(visibility, "visibility");
         return this;
      }

      /** Member must be declared by exactly this class. */
      public Builder declaringClassIs(Class<?> declaring) {
         this.declaringExact = Objects.requireNonNull(declaring, "declaring");
         return this;
      }

      /** Member must be declared by this class or one of its subclasses. */
      public Builder declaringClassExtends(Class<?> declaring) {
         this.declaringBase = Objects.requireNonNull(declaring, "declaring");
         return this;
      }

      /**
       * Requires the member name to be one of the given names. Unlike {@link #preferNames(String...)},
       * this is a hard constraint used for lookups where the name is known and trusted.
       */
      public Builder requireName(String... names) {
         this.requiredNames.addAll(Arrays.asList(names));
         return this;
      }

      /**
       * Adds preferred names. They never filter candidates; they only break ties between
       * otherwise equally specific matches. Constructors all share the class name, so name
       * preferences are only meaningful for methods.
       */
      public Builder preferNames(String... names) {
         this.preferredNames.addAll(Arrays.asList(names));
         return this;
      }

      public MethodMatcher build() {
         return new MethodMatcher(this);
      }
   }
}
