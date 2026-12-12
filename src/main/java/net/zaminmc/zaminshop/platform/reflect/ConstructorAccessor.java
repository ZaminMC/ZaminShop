package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Constructor;

/**
 * Typed, invocation-safe view over one constructor. Implementations are immutable and
 * thread-safe, so a resolved accessor is created once per member (typically via
 * {@link AccessorFactory} or {@link ReflectionCache}) and reused for every operation.
 */
public interface ConstructorAccessor {
   /**
    * Creates a new instance through the constructor.
    *
    * @param args the constructor arguments, boxed for primitive parameters
    * @return the new instance
    * @throws ReflectionAccessException when the JVM refuses access, the arguments do not fit, or
    *         the constructor itself threw
    */
   Object newInstance(Object... args);

   /** The reflected constructor this accessor was built from. */
   Constructor<?> getConstructor();
}
