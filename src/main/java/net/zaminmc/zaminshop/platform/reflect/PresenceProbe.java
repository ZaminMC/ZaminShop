package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.bukkit.Material;

/**
 * Runtime capability probing helpers: independent presence checks used by capability code —
 * does a class exist, does a method with an expected signature exist, does an enum constant
 * exist, is a material registered. Each capability is probed on its own against the live
 * runtime; version information is supporting metadata at best and never the primary truth, so
 * this class deliberately carries no version parameters.
 * <p>
 * Probes never throw for expected absence: they return {@link ResolutionResult} with
 * {@code NOT_FOUND} (absent), {@code LINKAGE_FAILURE} (present but broken) or
 * {@code UNSUPPORTED} (the probe cannot be performed, for example a non-enum type).
 * <p>
 * The class is deliberately open for overriding so higher layers (and tests) can simulate
 * runtimes by delegating or returning fixed outcomes; the probe itself stays stateless.
 */
public class PresenceProbe {
   private final ClassLocator locator;
   private final ReflectionCache cache;

   /** Probe against the caller's own class loader, uncached. */
   public PresenceProbe() {
      this(ClassLocator.own());
   }

   /** Probe against an explicit locator, uncached. */
   public PresenceProbe(ClassLocator locator) {
      this(locator, null);
   }

   /** Probe against an explicit locator with an optional {@link ReflectionCache} for lookups. */
   public PresenceProbe(ClassLocator locator, ReflectionCache cache) {
      this.locator = Objects.requireNonNull(locator, "locator");
      this.cache = cache;
   }

   /**
    * Checks whether a class can be located.
    *
    * @param binaryName binary name of the class
    * @return {@code RESOLVED} with the class, {@code NOT_FOUND}, or {@code LINKAGE_FAILURE}
    */
   public ResolutionResult<Class<?>> classPresence(String binaryName) {
      Objects.requireNonNull(binaryName, "binaryName");
      if (this.cache != null) {
         return this.cache.locateClass(binaryName, this.locator);
      }
      try {
         Class<?> located = this.locator.locate(binaryName);
         return located == null ? ResolutionResult.<Class<?>>notFound("class " + binaryName + " not found")
               : ResolutionResult.<Class<?>>resolved(located);
      } catch (LinkageError broken) {
         return ResolutionResult.<Class<?>>linkageFailure("class " + binaryName + " failed to load", broken);
      }
   }

   /** Boolean convenience for {@link #classPresence(String)}. */
   public boolean classPresent(String binaryName) {
      return this.classPresence(binaryName).isResolved();
   }

   /**
    * Returns the first of the given class names that is present.
    *
    * @param binaryNames candidates in priority order
    * @return {@code RESOLVED} with the first present class, {@code LINKAGE_FAILURE} when a
    *         candidate exists but fails to load, otherwise {@code NOT_FOUND} listing every probe
    */
   public ResolutionResult<Class<?>> firstPresentClass(String... binaryNames) {
      Objects.requireNonNull(binaryNames, "binaryNames");
      List<String> probed = new ArrayList<String>();
      boolean linkageProblem = false;
      for (String binaryName : binaryNames) {
         ResolutionResult<Class<?>> result = this.classPresence(binaryName);
         if (result.isResolved()) {
            return result;
         }
         probed.add(binaryName);
         linkageProblem |= result.getStatus() == ResolutionStatus.LINKAGE_FAILURE;
      }
      if (linkageProblem) {
         return ResolutionResult.linkageFailure("candidate classes failed to load: " + probed, null);
      }
      return ResolutionResult.notFound("none of the candidate classes is present: " + probed, probed);
   }

   /**
    * Checks whether {@code owner} declares or inherits a method with the given name and exact
    * parameter types, regardless of visibility (presence is not access).
    *
    * @param owner        class to inspect, never {@code null}
    * @param methodName   exact method name
    * @param parameterTypes exact parameter types
    * @return {@code RESOLVED} with the method, {@code NOT_FOUND} with a scan summary, or
    *         {@code AMBIGUOUS} when several equally specific overloads match
    */
   public ResolutionResult<Method> methodPresence(Class<?> owner, String methodName, Class<?>... parameterTypes) {
      Objects.requireNonNull(owner, "owner");
      Objects.requireNonNull(methodName, "methodName");
      MethodMatcher matcher = MethodMatcher.newBuilder()
            .requireName(methodName)
            .parameterExactArray(parameterTypes)
            .build();
      return MemberFinder.findMethod(owner, matcher, AccessPolicy.FORCE_ACCESS);
   }

   /** Boolean convenience for {@link #methodPresence(Class, String, Class...)}. */
   public boolean methodPresent(Class<?> owner, String methodName, Class<?>... parameterTypes) {
      return this.methodPresence(owner, methodName, parameterTypes).isResolved();
   }

   /**
    * Checks whether an enum declares the given constant and returns the constant instance.
    *
    * @param enumType     the enum class, never {@code null}
    * @param constantName exact constant name
    * @return {@code RESOLVED} with the constant, {@code NOT_FOUND} when absent,
    *         {@code UNSUPPORTED} when the type is not an enum
    */
   public ResolutionResult<Object> enumConstantPresence(Class<?> enumType, String constantName) {
      Objects.requireNonNull(enumType, "enumType");
      Objects.requireNonNull(constantName, "constantName");
      if (!enumType.isEnum()) {
         return ResolutionResult.unsupported(enumType.getName() + " is not an enum type");
      }
      try {
         Object constant = Enum.valueOf(enumType.asSubclass(Enum.class), constantName);
         return ResolutionResult.resolved(constant);
      } catch (IllegalArgumentException absent) {
         return ResolutionResult.notFound("enum " + enumType.getName() + " has no constant " + constantName);
      }
   }

   /** Boolean convenience for {@link #enumConstantPresence(Class, String)}. */
   public boolean enumConstantPresent(Class<?> enumType, String constantName) {
      return this.enumConstantPresence(enumType, constantName).isResolved();
   }

   /**
    * Checks whether a material is registered under its exact enum name.
    *
    * @param materialName exact {@link Material} enum name, never {@code null}
    * @return {@code true} when registered
    */
   public boolean materialRegistered(String materialName) {
      Objects.requireNonNull(materialName, "materialName");
      return Material.getMaterial(materialName) != null;
   }
}
