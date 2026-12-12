package net.zaminmc.zaminshop.platform.reflect;

/**
 * Pluggable class lookup, decoupling every resolver in this subsystem from
 * {@code Class.forName}. Implementations return {@code null} when a class is absent;
 * {@link LinkageError} is allowed to propagate so callers can report
 * {@link ResolutionStatus#LINKAGE_FAILURE} explicitly.
 */
@FunctionalInterface
public interface ClassLocator {
   /**
    * Locates a class by binary name.
    *
    * @param binaryName binary name such as {@code net.minecraft.server.level.ServerPlayer}
    * @return the class, or {@code null} when absent
    */
   Class<?> locate(String binaryName);

   /** Locator backed by a class loader. */
   static ClassLocator forClassLoader(final ClassLoader loader) {
      return binaryName -> {
         try {
            return Class.forName(binaryName, false, loader);
         } catch (ClassNotFoundException absent) {
            return null;
         }
      };
   }

   /** Locator for the loader that loaded the caller's own class. */
   static ClassLocator own() {
      return forClassLoader(ClassLocator.class.getClassLoader());
   }

   /** Locator backed by a fixed mapping; useful for tests and fully known environments. */
   static ClassLocator forMap(final java.util.Map<String, Class<?>> classes) {
      return classes::get;
   }
}
