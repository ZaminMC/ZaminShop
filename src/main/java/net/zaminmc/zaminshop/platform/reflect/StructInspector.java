package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Structural view over the instance fields of a class, the ZaminShop equivalent of a packet
 * structure modifier. A view is created once per target class: it enumerates the instance fields
 * of the whole superclass chain (derived class first, stopping before {@code Object} or the
 * configured stop class, static fields excluded), resolves one immutable accessor per field, and
 * can then be bound to any number of instances. Derived views narrow the field list by type
 * without re-resolving anything.
 * <p>
 * Create views through {@link ReflectionCache#structInspector} so metadata is resolved exactly
 * once per runtime class and never per player interaction.
 */
public final class StructInspector {
   private final Class<?> targetType;
   private final List<StructField> fields;

   private StructInspector(Class<?> targetType, List<StructField> fields) {
      this.targetType = targetType;
      this.fields = Collections.unmodifiableList(new ArrayList<StructField>(fields));
   }

   /** Inspects the instance fields of the whole superclass chain of {@code type}. */
   public static StructInspector of(Class<?> type) {
      return of(type, null, AccessorFactory.defaultFactory());
   }

   /**
    * Inspects the instance fields of {@code type}, stopping the hierarchy walk before
    * {@code stopBefore} (fields of that class and its ancestors are excluded).
    */
   public static StructInspector of(Class<?> type, Class<?> stopBefore) {
      return of(type, stopBefore, AccessorFactory.defaultFactory());
   }

   /** Inspects with an explicit {@link AccessorFactory}. */
   public static StructInspector of(Class<?> type, Class<?> stopBefore, AccessorFactory factory) {
      Objects.requireNonNull(type, "type");
      Objects.requireNonNull(factory, "factory");
      AccessorFactory accessorFactory = factory;
      List<StructField> fields = new ArrayList<StructField>();
      for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
         if (stopBefore != null && current == stopBefore) {
            break;
         }
         for (Field field : current.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) {
               continue;
            }
            fields.add(new StructField(field, accessorFactory.fieldAccessor(field)));
         }
      }
      return new StructInspector(type, fields);
   }

   /** The class this view was created for. */
   public Class<?> getTargetType() {
      return this.targetType;
   }

   /** Number of enumerated instance fields. */
   public int size() {
      return this.fields.size();
   }

   /** Immutable field metadata in enumeration order (derived class first). */
   public List<StructField> getFields() {
      return this.fields;
   }

   /** Metadata of the field at the given index. */
   public StructField fieldAt(int index) {
      return this.fields.get(index);
   }

   /** Index of the given reflected field, or {@code -1} when the view does not cover it. */
   public int indexOf(Field field) {
      for (int index = 0; index < this.fields.size(); index++) {
         if (this.fields.get(index).getField().equals(field)) {
            return index;
         }
      }
      return -1;
   }

   /**
    * Finds the unique field of this view satisfying the contract, using the same ranking and
    * ambiguity rules as {@link MemberFinder}.
    *
    * @param matcher structural contract
    * @return {@code RESOLVED} with the index, {@code NOT_FOUND}, or {@code AMBIGUOUS} with the
    *         equally specific candidates named
    */
   public ResolutionResult<Integer> indexOf(FieldMatcher matcher) {
      List<Field> candidates = new ArrayList<Field>();
      for (StructField field : this.fields) {
         if (matcher.matches(field.getField())) {
            candidates.add(field.getField());
         }
      }
      ResolutionResult<Field> ranked = MemberFinder.rankFields(candidates, matcher);
      if (!ranked.isResolved()) {
         return new ResolutionResult<Integer>(ranked.getStatus(), null, ranked.getDiagnostic(), ranked.getCandidates());
      }
      return ResolutionResult.resolved(Integer.valueOf(this.indexOf(ranked.getValue())));
   }

   /**
    * Derives a narrowed view over the fields whose type is the given type or a subtype of it
    * (primitive types are compared through their wrapper, matching the rest of this subsystem).
    * Metadata (including resolved accessors) is shared, so derivation never re-resolves.
    *
    * @param commonType the common type of the wanted fields
    * @return a narrowed immutable view
    */
   public StructInspector select(Class<?> commonType) {
      Objects.requireNonNull(commonType, "commonType");
      List<StructField> narrowed = new ArrayList<StructField>();
      for (StructField field : this.fields) {
         if (TypeRelation.SUBTYPE_OF.satisfiedBy(commonType, field.getType())) {
            narrowed.add(field);
         }
      }
      return new StructInspector(this.targetType, narrowed);
   }

   /**
    * Binds this view to an instance.
    *
    * @param target the instance to read and write, never {@code null}
    * @return a bound view over the instance
    * @throws IllegalArgumentException when the target is null or not an instance of the target type
    */
   public StructInstance bind(Object target) {
      return StructInstance.bind(this, target);
   }

   /** Readable summary listing every covered field, useful for diagnosing version drift. */
   public String describe() {
      StringBuilder description = new StringBuilder("StructInspector[").append(this.targetType.getName()).append(": ");
      for (StructField field : this.fields) {
         description.append(field.describe()).append("; ");
      }
      return description.append(']').toString();
   }
}
