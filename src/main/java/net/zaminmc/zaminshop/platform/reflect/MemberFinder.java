package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Searches a class hierarchy for members satisfying a structural contract and turns matches into
 * explicit {@link ResolutionResult} outcomes.
 * <p>
 * Search rules, applied consistently by every {@code find} method:
 * <ul>
 *   <li>Declared members are collected from the owner class upward through the superclass chain,
 *       stopping before {@code Object}. Interface members are not scanned.</li>
 *   <li>The {@link AccessPolicy} decides whether non-public members are considered at all;
 *       whether they can actually be accessed is a separate, later concern.</li>
 *   <li>When more than one candidate satisfies the contract, ranking separates them:
 *       <em>exact</em> type matches beat <em>assignable</em> ones; for methods the most specific
 *       (most derived) declaration then wins, mirroring virtual dispatch, while for fields the
 *       most derived declaration wins first because shadowed fields are distinct members;
 *       preferred names, when the contract carries any, are applied last as secondary evidence.</li>
 *   <li>Candidates that still tie on all ranking keys are reported as
 *       {@link ResolutionStatus#AMBIGUOUS} with every candidate named in the diagnostics. There is
 *       deliberately no first-match fallback and no declaration-order tie-break.</li>
 * </ul>
 */
public final class MemberFinder {
   private MemberFinder() {
   }

   /**
    * Finds the unique field of the class hierarchy satisfying the contract.
    *
    * @param owner   class whose hierarchy is searched
    * @param matcher structural contract
    * @param policy  which members may be considered
    * @return {@code RESOLVED} with the field, {@code NOT_FOUND} with a scan summary, or
    *         {@code AMBIGUOUS} listing every equally specific candidate
    */
   public static ResolutionResult<Field> findField(Class<?> owner, FieldMatcher matcher, AccessPolicy policy) {
      List<Field> declared = declaredFieldsOfHierarchy(owner, policy);
      List<Field> candidates = new ArrayList<Field>();
      for (Field field : declared) {
         if (matcher.matches(field)) {
            candidates.add(field);
         }
      }
      if (candidates.isEmpty()) {
         List<String> empty = new ArrayList<String>();
         return ResolutionResult.notFound("no field matching " + matcher.describe() + " " + scanSummary(owner, declared.size()), empty);
      }
      return rankFields(candidates, matcher);
   }

   /**
    * Finds the unique method of the class hierarchy satisfying the contract.
    *
    * @param owner   class whose hierarchy is searched
    * @param matcher structural contract
    * @param policy  which members may be considered
    * @return {@code RESOLVED} with the method, {@code NOT_FOUND} with a scan summary, or
    *         {@code AMBIGUOUS} listing every equally specific candidate
    */
   public static ResolutionResult<Method> findMethod(Class<?> owner, MethodMatcher matcher, AccessPolicy policy) {
      List<Method> declared = declaredMethodsOfHierarchy(owner, policy);
      List<Method> candidates = new ArrayList<Method>();
      for (Method method : declared) {
         if (matcher.matches(method)) {
            candidates.add(method);
         }
      }
      if (candidates.isEmpty()) {
         List<String> empty = new ArrayList<String>();
         return ResolutionResult.notFound("no method matching " + matcher.describe() + " " + scanSummary(owner, declared.size()), empty);
      }

      Method best = null;
      List<Method> tied = new ArrayList<Method>();
      for (Method candidate : candidates) {
         if (best == null) {
            best = candidate;
            tied.add(candidate);
            continue;
         }
         int comparison = compareMethods(candidate, best, matcher);
         if (comparison > 0) {
            best = candidate;
            tied.clear();
            tied.add(candidate);
         } else if (comparison == 0) {
            tied.add(candidate);
         }
      }
      if (tied.size() > 1) {
         return ResolutionResult.ambiguous(
               "several methods equally satisfy " + matcher.describe() + " in " + owner.getName()
                     + "; tighten the contract (add parameter positions, a return type or modifiers)",
               describeMethods(tied));
      }
      return ResolutionResult.resolved(best);
   }

   /**
    * Finds the unique constructor of the owner class satisfying the contract.
    *
    * @param owner   class whose declared constructors are searched
    * @param matcher structural contract (return-type constraints are ignored for constructors)
    * @param policy  which constructors may be considered
    * @return {@code RESOLVED} with the constructor, {@code NOT_FOUND} with a scan summary, or
    *         {@code AMBIGUOUS} listing every equally specific candidate
    */
   public static ResolutionResult<Constructor<?>> findConstructor(Class<?> owner, MethodMatcher matcher, AccessPolicy policy) {
      Constructor<?>[] declared = owner.getDeclaredConstructors();
      List<Constructor<?>> candidates = new ArrayList<Constructor<?>>();
      for (Constructor<?> constructor : declared) {
         if (constructor.isSynthetic()) {
            continue;
         }
         if (policy.accepts(constructor.getModifiers()) && matcher.matchesConstructor(constructor)) {
            candidates.add(constructor);
         }
      }
      if (candidates.isEmpty()) {
         List<String> empty = new ArrayList<String>();
         return ResolutionResult.notFound("no constructor matching " + matcher.describe() + " in " + owner.getName()
               + " (" + declared.length + " constructors scanned)", empty);
      }

      Constructor<?> best = null;
      List<Constructor<?>> tied = new ArrayList<Constructor<?>>();
      for (Constructor<?> candidate : candidates) {
         if (best == null) {
            best = candidate;
            tied.add(candidate);
            continue;
         }
         int comparison = compareConstructors(candidate, best, matcher);
         if (comparison > 0) {
            best = candidate;
            tied.clear();
            tied.add(candidate);
         } else if (comparison == 0) {
            tied.add(candidate);
         }
      }
      if (tied.size() > 1) {
         return ResolutionResult.ambiguous(
               "several constructors equally satisfy " + matcher.describe() + " in " + owner.getName()
                     + "; tighten the contract (add parameter positions or exact types)",
               describeConstructors(tied));
      }
      return ResolutionResult.resolved(best);
   }

   /** Ranks field candidates: most derived first, then exact type match, then preferred name. */
   static ResolutionResult<Field> rankFields(List<Field> candidates, FieldMatcher matcher) {
      if (candidates.isEmpty()) {
         List<String> empty = new ArrayList<String>();
         return ResolutionResult.notFound("no field matching " + matcher.describe(), empty);
      }
      Field best = null;
      List<Field> tied = new ArrayList<Field>();
      for (Field candidate : candidates) {
         if (best == null) {
            best = candidate;
            tied.add(candidate);
            continue;
         }
         int comparison = compareFields(candidate, best, matcher);
         if (comparison > 0) {
            best = candidate;
            tied.clear();
            tied.add(candidate);
         } else if (comparison == 0) {
            tied.add(candidate);
         }
      }
      if (tied.size() > 1) {
         return ResolutionResult.ambiguous(
               "several fields equally satisfy " + matcher.describe()
                     + "; tighten the contract (add a type relation, static/instance or declaring class)",
               describeFields(tied));
      }
      return ResolutionResult.resolved(best);
   }

   static List<Field> declaredFieldsOfHierarchy(Class<?> owner, AccessPolicy policy) {
      List<Field> fields = new ArrayList<Field>();
      for (Class<?> current = Objects.requireNonNull(owner, "owner"); current != null && current != Object.class; current = current.getSuperclass()) {
         for (Field field : current.getDeclaredFields()) {
            if (field.isSynthetic()) {
               continue;
            }
            if (policy.accepts(field.getModifiers())) {
               fields.add(field);
            }
         }
      }
      return fields;
   }

   static List<Method> declaredMethodsOfHierarchy(Class<?> owner, AccessPolicy policy) {
      List<Method> methods = new ArrayList<Method>();
      for (Class<?> current = Objects.requireNonNull(owner, "owner"); current != null && current != Object.class; current = current.getSuperclass()) {
         for (Method method : current.getDeclaredMethods()) {
            // compiler artifacts (bridges for covariant overrides, lambda accessors) are not structure
            if (method.isSynthetic() || method.isBridge()) {
               continue;
            }
            if (policy.accepts(method.getModifiers())) {
               methods.add(method);
            }
         }
      }
      return methods;
   }

   /**
    * Field ranking keys, most derived first because a shadowed field is a distinct member, then
    * exact type match, then preferred name.
    */
   private static int compareFields(Field candidate, Field incumbent, FieldMatcher matcher) {
      int candidateDepth = declarationDepth(candidate.getDeclaringClass(), incumbent.getDeclaringClass());
      int incumbentDepth = declarationDepth(incumbent.getDeclaringClass(), candidate.getDeclaringClass());
      if (candidateDepth != incumbentDepth) {
         return candidateDepth < incumbentDepth ? 1 : -1;
      }
      int exactness = matcher.exactnessScore(candidate) - matcher.exactnessScore(incumbent);
      if (exactness != 0) {
         return exactness > 0 ? 1 : -1;
      }
      if (matcher.prefersNames()) {
         boolean candidatePreferred = matcher.hasPreferredName(candidate.getName());
         boolean incumbentPreferred = matcher.hasPreferredName(incumbent.getName());
         if (candidatePreferred != incumbentPreferred) {
            return candidatePreferred ? 1 : -1;
         }
      }
      return 0;
   }

   /**
    * Method ranking keys: exact type match first (a contract satisfied exactly beats one
    * satisfied through assignability), then the most derived declaration mirroring virtual
    * dispatch, then preferred name.
    */
   private static int compareMethods(Method candidate, Method incumbent, MethodMatcher matcher) {
      int exactness = matcher.exactnessScore(candidate) - matcher.exactnessScore(incumbent);
      if (exactness != 0) {
         return exactness > 0 ? 1 : -1;
      }
      int candidateDepth = declarationDepth(candidate.getDeclaringClass(), incumbent.getDeclaringClass());
      int incumbentDepth = declarationDepth(incumbent.getDeclaringClass(), candidate.getDeclaringClass());
      if (candidateDepth != incumbentDepth) {
         return candidateDepth < incumbentDepth ? 1 : -1;
      }
      if (matcher.prefersNames()) {
         boolean candidatePreferred = matcher.hasPreferredName(candidate.getName());
         boolean incumbentPreferred = matcher.hasPreferredName(incumbent.getName());
         if (candidatePreferred != incumbentPreferred) {
            return candidatePreferred ? 1 : -1;
         }
      }
      return 0;
   }

   private static int compareConstructors(Constructor<?> candidate, Constructor<?> incumbent, MethodMatcher matcher) {
      int exactness = matcher.exactnessScoreForConstructor(candidate) - matcher.exactnessScoreForConstructor(incumbent);
      if (exactness != 0) {
         return exactness > 0 ? 1 : -1;
      }
      return 0;
   }

   private static int declarationDepth(Class<?> candidateClass, Class<?> referenceClass) {
      int depth = 0;
      for (Class<?> current = candidateClass; current != null; current = current.getSuperclass()) {
         if (current == referenceClass) {
            return depth;
         }
         depth++;
      }
      return Integer.MAX_VALUE - depth;
   }

   private static String scanSummary(Class<?> owner, int scannedCount) {
      return "in hierarchy of " + owner.getName() + " (" + scannedCount + " members scanned)";
   }

   private static String describeField(Field field) {
      return Modifier.toString(field.getModifiers()) + " " + field.getType().getName() + " " + field.getName()
            + " - declared in " + field.getDeclaringClass().getName();
   }

   private static List<String> describeFields(List<Field> fields) {
      List<String> names = new ArrayList<String>();
      for (Field field : fields) {
         names.add(describeField(field));
      }
      return names;
   }

   private static List<String> describeMethods(List<Method> methods) {
      List<String> names = new ArrayList<String>();
      for (Method method : methods) {
         names.add(describeMethod(method));
      }
      return names;
   }

   private static String describeMethod(Method method) {
      StringBuilder signature = new StringBuilder(Modifier.toString(method.getModifiers()))
            .append(' ').append(method.getReturnType().getName()).append(' ').append(method.getName()).append('(');
      appendTypes(signature, method.getParameterTypes());
      signature.append(") - declared in ").append(method.getDeclaringClass().getName());
      return signature.toString();
   }

   private static List<String> describeConstructors(List<Constructor<?>> constructors) {
      List<String> names = new ArrayList<String>();
      for (Constructor<?> constructor : constructors) {
         names.add(describeConstructor(constructor));
      }
      return names;
   }

   private static String describeConstructor(Constructor<?> constructor) {
      StringBuilder signature = new StringBuilder(Modifier.toString(constructor.getModifiers()))
            .append(' ').append(constructor.getName()).append('(');
      appendTypes(signature, constructor.getParameterTypes());
      signature.append(") - declared in ").append(constructor.getDeclaringClass().getName());
      return signature.toString();
   }

   private static void appendTypes(StringBuilder target, Class<?>[] types) {
      for (int index = 0; index < types.length; index++) {
         if (index > 0) {
            target.append(", ");
         }
         target.append(types[index].getName());
      }
   }
}
