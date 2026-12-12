package net.zaminmc.zaminshop.platform.reflect;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Objects;

/**
 * Builds typed accessors from reflected members and reports access problems as explicit
 * {@link ResolutionResult} outcomes instead of exceptions.
 * <p>
 * Creation ladder for every member (Java 8 compatible, no module-API usage):
 * <ol>
 *   <li>{@link MethodHandles.Lookup#unreflect} on the member directly (works for public members
 *       and members of this package);</li>
 *   <li>on failure, {@code setAccessible(true)} followed by another unreflect attempt —
 *       {@code privateLookupIn} is deliberately not used because the plugin compiles against the
 *       Java 8 API;</li>
 *   <li>on failure, the plain reflective implementation, which still needs {@code setAccessible}
 *       to have succeeded;</li>
 *   <li>if even {@code setAccessible} is refused, the result is
 *       {@link ResolutionStatus#ACCESS_DENIED} with a diagnostic naming the member.</li>
 * </ol>
 * Field accessors additionally report their writability: a {@code static final} field yields a
 * read-only accessor whose {@link FieldAccessor#set} throws
 * {@link ReflectionAccessException#accessDenied}; an instance {@code final} field falls back to
 * the reflective implementation when the handle layer refuses a setter, because reflective
 * writes to instance finals are permitted on the JVM generations this plugin targets.
 * <p>
 * Instances are stateless and immutable; use {@link #defaultFactory()} or create an explicit
 * {@link AccessMode} variant. Resolution results are meant to be cached per member — see
 * {@link ReflectionCache}.
 */
public final class AccessorFactory {
   /** Which implementation builds the accessors. */
   public enum AccessMode {
      /** MethodHandles preferred, plain reflection as fallback (the default). */
      METHOD_HANDLE,
      /** Plain reflection always; useful for debugging or restrictive environments. */
      REFLECTIVE
   }

   private static final AccessorFactory DEFAULT = new AccessorFactory(AccessMode.METHOD_HANDLE);

   private final AccessMode mode;

   private AccessorFactory(AccessMode mode) {
      this.mode = Objects.requireNonNull(mode, "mode");
   }

   /** The shared default factory: MethodHandles preferred, reflective fallback. */
   public static AccessorFactory defaultFactory() {
      return DEFAULT;
   }

   /** A factory that always uses plain reflection. */
   public static AccessorFactory reflectiveOnly() {
      return new AccessorFactory(AccessMode.REFLECTIVE);
   }

   public AccessMode getMode() {
      return this.mode;
   }

   /**
    * Builds a field accessor.
    *
    * @param field the field, never {@code null}
    * @return {@code RESOLVED} with the accessor (possibly read-only), or {@code ACCESS_DENIED}
    *         when the JVM refuses all access to the field
    */
   public ResolutionResult<FieldAccessor> fieldAccessor(Field field) {
      Objects.requireNonNull(field, "field");
      if (this.mode == AccessMode.REFLECTIVE) {
         return this.reflectiveFieldAccessor(field);
      }
      MethodHandle getter = this.unreflectGetterQuietly(field);
      if (getter == null && ensureAccessible(field)) {
         getter = this.unreflectGetterQuietly(field);
      }
      if (getter == null) {
         return this.reflectiveFieldAccessor(field);
      }

      MethodHandle setter = this.unreflectSetterQuietly(field);
      if (setter == null && !Modifier.isFinal(field.getModifiers()) && ensureAccessible(field)) {
         setter = this.unreflectSetterQuietly(field);
      }
      if (setter == null && !Modifier.isStatic(field.getModifiers())) {
         // Instance field the handle layer cannot write (instance final on Java 8, exotic
         // refusals): the reflective implementation preserves the write semantics of the JVM.
         return this.reflectiveFieldAccessor(field);
      }
      return ResolutionResult.resolved(new HandleFieldAccessor(field, Modifier.isStatic(field.getModifiers()), getter, setter));
   }

   /**
    * Builds a method accessor.
    *
    * @param method the method, never {@code null}
    * @return {@code RESOLVED} with the accessor, or {@code ACCESS_DENIED} when the JVM refuses
    *         all access to the method
    */
   public ResolutionResult<MethodAccessor> methodAccessor(Method method) {
      Objects.requireNonNull(method, "method");
      if (this.mode == AccessMode.REFLECTIVE) {
         return this.reflectiveMethodAccessor(method);
      }
      MethodHandle handle = this.unreflectQuietly(method);
      if (handle == null && ensureAccessible(method)) {
         handle = this.unreflectQuietly(method);
      }
      if (handle == null) {
         return this.reflectiveMethodAccessor(method);
      }
      return ResolutionResult.resolved(new HandleMethodAccessor(method, handle, Modifier.isStatic(method.getModifiers())));
   }

   /**
    * Builds a constructor accessor.
    *
    * @param constructor the constructor, never {@code null}
    * @return {@code RESOLVED} with the accessor, or {@code ACCESS_DENIED} when the JVM refuses
    *         all access to the constructor
    */
   public ResolutionResult<ConstructorAccessor> constructorAccessor(Constructor<?> constructor) {
      Objects.requireNonNull(constructor, "constructor");
      if (this.mode == AccessMode.REFLECTIVE) {
         return this.reflectiveConstructorAccessor(constructor);
      }
      MethodHandle handle = this.unreflectConstructorQuietly(constructor);
      if (handle == null && ensureAccessible(constructor)) {
         handle = this.unreflectConstructorQuietly(constructor);
      }
      if (handle == null) {
         return this.reflectiveConstructorAccessor(constructor);
      }
      return ResolutionResult.resolved(new HandleConstructorAccessor(constructor, handle));
   }

   private ResolutionResult<FieldAccessor> reflectiveFieldAccessor(Field field) {
      if (!ensureAccessible(field)) {
         return ResolutionResult.accessDenied("field " + Describe.member(field)
               + " exists but setAccessible was refused by the JVM (module or security policy)");
      }
      boolean staticFinal = Modifier.isStatic(field.getModifiers()) && Modifier.isFinal(field.getModifiers());
      return ResolutionResult.resolved(new ReflectiveFieldAccessor(field, !staticFinal));
   }

   private ResolutionResult<MethodAccessor> reflectiveMethodAccessor(Method method) {
      if (!ensureAccessible(method)) {
         return ResolutionResult.accessDenied("method " + Describe.member(method)
               + " exists but setAccessible was refused by the JVM (module or security policy)");
      }
      return ResolutionResult.resolved(new ReflectiveMethodAccessor(method));
   }

   private ResolutionResult<ConstructorAccessor> reflectiveConstructorAccessor(Constructor<?> constructor) {
      if (!ensureAccessible(constructor)) {
         return ResolutionResult.accessDenied("constructor " + Describe.member(constructor)
               + " exists but setAccessible was refused by the JVM (module or security policy)");
      }
      return ResolutionResult.resolved(new ReflectiveConstructorAccessor(constructor));
   }

   private MethodHandle unreflectGetterQuietly(Field field) {
      try {
         return MethodHandles.lookup().unreflectGetter(field);
      } catch (IllegalAccessException | RuntimeException | LinkageError refused) {
         return null;
      }
   }

   private MethodHandle unreflectSetterQuietly(Field field) {
      try {
         return MethodHandles.lookup().unreflectSetter(field);
      } catch (IllegalAccessException | RuntimeException | LinkageError refused) {
         // final fields and access refusals both land here; the caller distinguishes them
         return null;
      }
   }

   private MethodHandle unreflectQuietly(Method method) {
      try {
         return MethodHandles.lookup().unreflect(method);
      } catch (IllegalAccessException | RuntimeException | LinkageError refused) {
         return null;
      }
   }

   private MethodHandle unreflectConstructorQuietly(Constructor<?> constructor) {
      try {
         return MethodHandles.lookup().unreflectConstructor(constructor);
      } catch (IllegalAccessException | RuntimeException | LinkageError refused) {
         return null;
      }
   }

   private static boolean ensureAccessible(AccessibleObject member) {
      try {
         member.setAccessible(true);
         return true;
      } catch (RuntimeException | LinkageError refused) {
         // SecurityException and, on module-enabled JVMs, InaccessibleObjectException
         return false;
      }
   }
}
