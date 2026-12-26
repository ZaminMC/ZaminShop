package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Resolves server implementation classes from runtime anchors instead of per-version hardcoded
 * names. Discovery works in both supported layouts without any build-time assumption:
 * <ul>
 *   <li><b>Anchor:</b> the class of the server implementation instance (on a live Bukkit server
 *       supplied by {@link #bukkitServerImplementationAnchor()}; in tests any supplier). Its
 *       package is the CraftBukkit root, for {@code org.bukkit.craftbukkit.v1_20_R1} as well as
 *       for the modern unversioned {@code org.bukkit.craftbukkit}.</li>
 *   <li><b>Versioned layout:</b> a version token (for example {@code v1_20_R1}) is parsed from the
 *       CraftBukkit root; NMS classes are probed under {@code net.minecraft.server.<token>} and,
 *       as a fallback, the flat {@code net.minecraft.server}.</li>
 *   <li><b>Unversioned layout:</b> NMS classes are probed under {@code net.minecraft} (Mojang and
 *       Spigot mappings both use subpackages here) and {@code net.minecraft.server}.</li>
 * </ul>
 * <p>
 * Additional structural anchors derive unknown classes from known ones: the return type of a
 * matching method, the type of a matching field, and nearest supertype matching a
 * {@link ClassMatcher}. Nothing scans the full classpath; lookups are by name against the
 * probed roots and lazily cached (including negative results).
 * <p>
 * Aliases are a deliberately small escape hatch for classes whose binary name cannot be derived
 * structurally (for example classes that moved packages entirely with no anchoring member);
 * pass them via {@link #ClassResolver(ClassLocator, Supplier, Map)}. The default alias list is
 * empty — every known server layout so far resolves structurally.
 * <p>
 * Results are cached per resolver instance. Cache server classes only: classes of optional
 * provider plugins must go through {@link ReflectionCache} so their class loaders can be
 * released on reload.
 */
public final class ClassResolver {
   /** Token of a legacy versioned CraftBukkit package, for example {@code v1_20_R1}. */
   private static final Pattern VERSION_TOKEN = Pattern.compile("\\.(v\\d+_\\d+_R\\d+)$");

   private final ClassLocator locator;
   private final Supplier<Class<?>> serverImplementation;
   private final Map<String, String> aliases;
   private final ConcurrentHashMap<String, ResolutionResult<Class<?>>> resolvedClasses = new ConcurrentHashMap<String, ResolutionResult<Class<?>>>();
   private volatile ResolutionResult<ServerLayout> layout;

   /** Resolver using the caller's own class loader and the live Bukkit server as anchor. */
   public ClassResolver() {
      this(ClassLocator.own(), bukkitServerImplementationAnchor(), Collections.<String, String>emptyMap());
   }

   public ClassResolver(ClassLocator locator) {
      this(locator, bukkitServerImplementationAnchor(), Collections.<String, String>emptyMap());
   }

   public ClassResolver(ClassLocator locator, Supplier<Class<?>> serverImplementation) {
      this(locator, serverImplementation, Collections.<String, String>emptyMap());
   }

   /**
    * @param locator              class lookup used for every resolution
    * @param serverImplementation  supplier of the server implementation class (anchor); may
    *                             return {@code null}, which makes layout resolution
    *                             {@link ResolutionStatus#UNSUPPORTED}
    * @param aliases              logical name to binary name aliases probed before the NMS roots
    */
   public ClassResolver(ClassLocator locator, Supplier<Class<?>> serverImplementation, Map<String, String> aliases) {
      this.locator = Objects.requireNonNull(locator, "locator");
      this.serverImplementation = Objects.requireNonNull(serverImplementation, "serverImplementation");
      this.aliases = Collections.unmodifiableMap(new java.util.LinkedHashMap<String, String>(aliases));
   }

   /**
    * Anchor supplier for live servers: the implementation class behind
    * {@code Bukkit.getServer()} (the {@code Server#getServer} wrapper to implementation
    * relationship). Returns {@code null} when no server is running.
    */
   public static Supplier<Class<?>> bukkitServerImplementationAnchor() {
      return () -> {
         try {
            org.bukkit.Server server = org.bukkit.Bukkit.getServer();
            return server == null ? null : server.getClass();
         } catch (RuntimeException | LinkageError unavailable) {
            return null;
         }
      };
   }

   /**
    * Discovered layout, probed once and cached (including the {@code UNSUPPORTED} outcome).
    *
    * @return {@code RESOLVED} with the layout, or {@code UNSUPPORTED} when no server
    *         implementation anchor is available
    */
   public ResolutionResult<ServerLayout> layout() {
      ResolutionResult<ServerLayout> current = this.layout;
      if (current == null) {
         current = this.probeLayout();
         this.layout = current;
      }
      return current;
   }

   private ResolutionResult<ServerLayout> probeLayout() {
      Class<?> implementation = this.serverImplementation.get();
      if (implementation == null) {
         return ResolutionResult.unsupported("no server implementation anchor: not running on a CraftBukkit-derived server, "
               + "or no anchor supplier was provided (required for class layout discovery)");
      }
      Package implementationPackage = implementation.getPackage();
      if (implementationPackage == null) {
         return ResolutionResult.unsupported("server implementation " + implementation.getName()
               + " has no package; it cannot be a CraftBukkit implementation");
      }
      String craftbukkitRoot = implementationPackage.getName();
      java.util.regex.Matcher token = VERSION_TOKEN.matcher(craftbukkitRoot);
      String versionToken = token.find() ? token.group(1) : null;
      List<String> nmsRoots = new ArrayList<String>();
      if (versionToken != null) {
         nmsRoots.add("net.minecraft.server." + versionToken);
         nmsRoots.add("net.minecraft.server");
      } else {
         nmsRoots.add("net.minecraft");
         nmsRoots.add("net.minecraft.server");
      }
      return ResolutionResult.resolved(new ServerLayout(craftbukkitRoot, versionToken, nmsRoots));
   }

   /**
    * Resolves a CraftBukkit implementation class relative to the discovered package root, for
    * example {@code entity.CraftPlayer} or {@code util.CraftMagicNumbers}.
    *
    * @param relativeName path relative to the CraftBukkit root package
    * @return {@code RESOLVED} with the class, {@code UNSUPPORTED} without an anchor,
    *         {@code NOT_FOUND} when no such class exists, or {@code LINKAGE_FAILURE} when loading
    *         the class fails
    */
   public ResolutionResult<Class<?>> craftbukkitClass(String relativeName) {
      ResolutionResult<ServerLayout> layout = this.layout();
      if (!layout.isResolved()) {
         return new ResolutionResult<Class<?>>(layout.getStatus(), null, layout.getDiagnostic(), layout.getCandidates());
      }
      String binaryName = layout.getValue().getCraftbukkitPackage() + "." + relativeName;
      return this.loadCached(binaryName, "craftbukkit class " + binaryName);
   }

   /**
    * Resolves a server (NMS) class. The name is probed against the discovered NMS roots in
    * order; on legacy layouts plain simple names (for example {@code EntityPlayer}) work, on
    * modern layouts the subpackage path must be included (for example
    * {@code server.level.ServerPlayer}). Aliases are consulted first.
    *
    * @param name relative or aliased name of the server class
    * @return {@code RESOLVED} with the class, {@code UNSUPPORTED} without an anchor,
    *         {@code NOT_FOUND} with every probed candidate name, or {@code LINKAGE_FAILURE} when
    *         an existing candidate fails to load (deliberately not retried against other roots)
    */
   public ResolutionResult<Class<?>> nmsClass(String name) {
      ResolutionResult<ServerLayout> layout = this.layout();
      if (!layout.isResolved()) {
         return new ResolutionResult<Class<?>>(layout.getStatus(), null, layout.getDiagnostic(), layout.getCandidates());
      }
      String alias = this.aliases.get(name);
      if (alias != null) {
         return this.loadCached(alias, "aliased server class " + name + " (" + alias + ")");
      }

      List<String> probed = new ArrayList<String>();
      List<String> linkageFailures = new ArrayList<String>();
      for (String root : layout.getValue().getNmsRoots()) {
         String binaryName = root + "." + name;
         probed.add(binaryName);
         ResolutionResult<Class<?>> attempt = this.loadCached(binaryName, "server class " + binaryName);
         if (attempt.isResolved()) {
            return ResolutionResult.resolved(attempt.getValue());
         }
         if (attempt.getStatus() == ResolutionStatus.LINKAGE_FAILURE) {
            linkageFailures.add(binaryName);
         }
      }
      if (!linkageFailures.isEmpty()) {
         return ResolutionResult.linkageFailure("server class " + name + " exists but failed to load; candidates: "
               + linkageFailures, null);
      }
      return ResolutionResult.notFound("server class " + name + " not found; probed candidates: " + probed, probed);
   }

   /**
    * Derives the return type of the unique method of {@code anchor} satisfying the contract —
    * a structural anchor for classes with no stable name.
    *
    * @param anchor  class whose method is inspected
    * @param matcher contract for the method
    * @return {@code RESOLVED} with the return type, or the failed outcome of the method search
    */
   public ResolutionResult<Class<?>> classFromMethodReturnType(Class<?> anchor, MethodMatcher matcher) {
      ResolutionResult<Method> method = MemberFinder.findMethod(anchor, matcher, AccessPolicy.FORCE_ACCESS);
      if (!method.isResolved()) {
         return new ResolutionResult<Class<?>>(method.getStatus(), null, method.getDiagnostic(), method.getCandidates());
      }
      return ResolutionResult.resolved(method.getValue().getReturnType());
   }

   /**
    * Derives the type of the unique field of {@code anchor} satisfying the contract — a
    * structural anchor for classes with no stable name.
    *
    * @param anchor  class whose field is inspected
    * @param matcher contract for the field
    * @return {@code RESOLVED} with the field type, or the failed outcome of the field search
    */
   public ResolutionResult<Class<?>> classFromFieldType(Class<?> anchor, FieldMatcher matcher) {
      ResolutionResult<Field> field = MemberFinder.findField(anchor, matcher, AccessPolicy.FORCE_ACCESS);
      if (!field.isResolved()) {
         return new ResolutionResult<Class<?>>(field.getStatus(), null, field.getDiagnostic(), field.getCandidates());
      }
      return ResolutionResult.resolved(field.getValue().getType());
   }

   /**
    * Breadth-first search over the supertype and interface graph of {@code start} for classes
    * satisfying the contract. All matches on the closest level are considered; more than one is
    * reported as {@code AMBIGUOUS} rather than reduced to a first-match winner.
    *
    * @param start    class to search from (itself included at depth zero)
    * @param contract structural contract the wanted supertype must satisfy
    * @param maxDepth maximum graph depth to visit, at least zero
    * @return {@code RESOLVED} with the unique closest match, {@code AMBIGUOUS} with the closest
    *         candidates, or {@code NOT_FOUND} listing how far the search reached
    */
   public ResolutionResult<Class<?>> nearestMatchingSupertype(Class<?> start, ClassMatcher contract, int maxDepth) {
      Objects.requireNonNull(start, "start");
      Objects.requireNonNull(contract, "contract");
      if (maxDepth < 0) {
         return ResolutionResult.unsupported("maxDepth must not be negative");
      }
      Set<Class<?>> visited = Collections.newSetFromMap(new IdentityHashMap<Class<?>, Boolean>());
      List<Class<?>> level = new ArrayList<Class<?>>();
      level.add(start);
      visited.add(start);
      for (int depth = 0; depth <= maxDepth && !level.isEmpty(); depth++) {
         List<Class<?>> matches = new ArrayList<Class<?>>();
         for (Class<?> candidate : level) {
            if (contract.matches(candidate, AccessPolicy.FORCE_ACCESS)) {
               matches.add(candidate);
            }
         }
         if (!matches.isEmpty()) {
            if (matches.size() == 1) {
               return ResolutionResult.resolved(matches.get(0));
            }
            List<String> candidateNames = new ArrayList<String>();
            for (Class<?> match : matches) {
               candidateNames.add(match.getName());
            }
            return ResolutionResult.ambiguous("several supertypes at depth " + depth + " satisfy " + contract.describe()
                  + " from " + start.getName() + "; tighten the contract", candidateNames);
         }
         Set<Class<?>> nextLevel = new LinkedHashSet<Class<?>>();
         for (Class<?> candidate : level) {
            Class<?> superclass = candidate.getSuperclass();
            if (superclass != null && visited.add(superclass)) {
               nextLevel.add(superclass);
            }
            for (Class<?> parent : candidate.getInterfaces()) {
               if (visited.add(parent)) {
                  nextLevel.add(parent);
               }
            }
         }
         level = new ArrayList<Class<?>>(nextLevel);
      }
      return ResolutionResult.notFound("no supertype of " + start.getName() + " satisfies " + contract.describe()
            + " within depth " + maxDepth);
   }

   private ResolutionResult<Class<?>> loadCached(String binaryName, String request) {
      return this.resolvedClasses.computeIfAbsent(binaryName, key -> {
         try {
            Class<?> located = this.locator.locate(key);
            return located == null
                  ? ResolutionResult.<Class<?>>notFound(request + " not found")
                  : ResolutionResult.<Class<?>>resolved(located);
         } catch (LinkageError broken) {
            return ResolutionResult.<Class<?>>linkageFailure(request + " failed to load", broken);
         }
      });
   }
}
