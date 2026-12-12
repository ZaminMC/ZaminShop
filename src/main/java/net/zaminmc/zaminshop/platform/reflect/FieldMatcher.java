package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Structural contract for a field. A field satisfies the contract when every constraint holds at
 * once: type relation, static or instance placement, finality, minimum visibility and, when
 * configured, the declaring class. Preferred names never filter candidates; they only influence
 * tie-breaking during disambiguation (see {@link MemberFinder}), keeping member names a secondary
 * evidence rather than a requirement.
 * <p>
 * Instances are immutable and thread-safe; build them with {@link #newBuilder()}.
 */
public final class FieldMatcher {
   private final TypeRelation typeRelation;
   private final Class<?> expectedType;
   private final Boolean requireStatic;
   private final Boolean requireFinal;
   private final Visibility minimumVisibility;
   private final Class<?> declaringExact;
   private final Class<?> declaringBase;
   private final List<String> requiredNames;
   private final List<String> preferredNames;

   private FieldMatcher(Builder builder) {
      this.typeRelation = builder.typeRelation;
      this.expectedType = builder.expectedType;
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

   /** {@code true} when the field satisfies every constraint of this contract. */
   public boolean matches(Field field) {
      int modifiers = field.getModifiers();
      if (!this.requiredNames.isEmpty() && !this.requiredNames.contains(field.getName())) {
         return false;
      }
      if (this.expectedType != null && !this.typeRelation.satisfiedBy(this.expectedType, field.getType())) {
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
      if (this.declaringExact != null && field.getDeclaringClass() != this.declaringExact) {
         return false;
      }
      return this.declaringBase == null || this.declaringBase.isAssignableFrom(field.getDeclaringClass());
   }

   /**
    * Number of type constraints this field satisfies by exact equality rather than through
    * assignability. Used by {@link MemberFinder} to prefer exact structural matches over
    * assignable ones; zero or more, higher wins.
    */
   int exactnessScore(Field field) {
      if (this.expectedType == null || this.typeRelation == TypeRelation.ANY) {
         return 0;
      }
      return TypeRelation.box(this.expectedType) == TypeRelation.box(field.getType()) ? 1 : 0;
   }

   /** {@code true} when the field's declared name is one of the preferred names (secondary evidence only). */
   boolean hasPreferredName(String name) {
      return this.preferredNames.contains(name);
   }

   boolean prefersNames() {
      return !this.preferredNames.isEmpty();
   }

   /** Readable summary of the constraints, used in diagnostics of failed resolutions. */
   public String describe() {
      StringBuilder description = new StringBuilder("field[");
      if (this.expectedType != null) {
         description.append("type ").append(this.typeRelation).append(' ').append(this.expectedType.getName()).append("; ");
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

   public static final class Builder {
      private TypeRelation typeRelation = TypeRelation.ANY;
      private Class<?> expectedType;
      private Boolean requireStatic;
      private Boolean requireFinal;
      private Visibility minimumVisibility = Visibility.PRIVATE;
      private Class<?> declaringExact;
      private Class<?> declaringBase;
      private final List<String> requiredNames = new ArrayList<String>();
      private final List<String> preferredNames = new ArrayList<String>();

      private Builder() {
      }

      /** Field must be of exactly this type (primitive/boxed normalized). */
      public Builder typeExact(Class<?> type) {
         return this.type(TypeRelation.EXACT, type);
      }

      /** Field type must be this type or a subtype of it. */
      public Builder typeSubtypeOf(Class<?> type) {
         return this.type(TypeRelation.SUBTYPE_OF, type);
      }

      /** Field type must be this type or a supertype of it. */
      public Builder typeSupertypeOf(Class<?> type) {
         return this.type(TypeRelation.SUPERTYPE_OF, type);
      }

      /** Any field type is accepted. */
      public Builder typeAny() {
         this.typeRelation = TypeRelation.ANY;
         this.expectedType = null;
         return this;
      }

      private Builder type(TypeRelation relation, Class<?> type) {
         this.typeRelation = Objects.requireNonNull(relation, "relation");
         this.expectedType = Objects.requireNonNull(type, "type");
         return this;
      }

      /** Field must be static. */
      public Builder requireStatic() {
         this.requireStatic = Boolean.TRUE;
         return this;
      }

      /** Field must be an instance field. */
      public Builder requireInstance() {
         this.requireStatic = Boolean.FALSE;
         return this;
      }

      /** Field must be final. */
      public Builder requireFinal() {
         this.requireFinal = Boolean.TRUE;
         return this;
      }

      /** Field must not be final. */
      public Builder forbidFinal() {
         this.requireFinal = Boolean.FALSE;
         return this;
      }

      /** Field visibility must be at least the given level. */
      public Builder requireVisibilityAtLeast(Visibility visibility) {
         this.minimumVisibility = Objects.requireNonNull(visibility, "visibility");
         return this;
      }

      /** Field must be declared by exactly this class. */
      public Builder declaringClassIs(Class<?> declaring) {
         this.declaringExact = Objects.requireNonNull(declaring, "declaring");
         return this;
      }

      /** Field must be declared by this class or one of its subclasses. */
      public Builder declaringClassExtends(Class<?> declaring) {
         this.declaringBase = Objects.requireNonNull(declaring, "declaring");
         return this;
      }

      /**
       * Requires the field name to be one of the given names. Unlike {@link #preferNames(String...)},
       * this is a hard constraint used for lookups where the name is known and trusted.
       */
      public Builder requireName(String... names) {
         this.requiredNames.addAll(Arrays.asList(names));
         return this;
      }

      /**
       * Adds preferred names. They never filter candidates; they only break ties between
       * otherwise equally specific matches.
       */
      public Builder preferNames(String... names) {
         this.preferredNames.addAll(Arrays.asList(names));
         return this;
      }

      public FieldMatcher build() {
         return new FieldMatcher(this);
      }
   }
}
