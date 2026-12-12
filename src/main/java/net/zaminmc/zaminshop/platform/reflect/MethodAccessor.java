package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Method;

/**
 * Typed, invocation-safe view over one method. Implementations are immutable and thread-safe, so
 * a resolved accessor is created once per member (typically via {@link AccessorFactory} or
 * {@link ReflectionCache}) and reused for every operation; never per player interaction.
 * <p>
 * Invocation failures surface as {@link ReflectionAccessException} with the original cause
 * attached (for the reflective implementation the {@link java.lang.reflect.InvocationTargetException}
 * wrapper is unwrapped so callers see the real exception).
 */
public interface MethodAccessor {
   /**
    * Invokes the method.
    *
    * @param target the receiver instance, or {@code null} for a static method
    * @param args   the arguments; boxed for primitive parameters
    * @return the return value, boxed for primitive returns, or {@code null} for void methods
    * @throws ReflectionAccessException when the JVM refuses access, the arguments do not fit, or
    *         the invoked method itself threw
    */
   Object invoke(Object target, Object... args);

   /** The reflected method this accessor was built from. */
   Method getMethod();
}
