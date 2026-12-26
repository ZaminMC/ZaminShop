package net.zaminmc.zaminshop.platform.item;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.exception.item.InvalidMaterialException;
import net.zaminmc.zaminshop.platform.reflect.AccessorFactory;
import net.zaminmc.zaminshop.platform.reflect.MethodAccessor;
import net.zaminmc.zaminshop.platform.reflect.PresenceProbe;
import net.zaminmc.zaminshop.platform.reflect.ReflectionCache;
import net.zaminmc.zaminshop.platform.reflect.ResolutionResult;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.Material;

public final class MaterialNameResolver {
   private static final MaterialAliasRegistry ALIAS_REGISTRY = MaterialAliasRegistry.createDefault();
   private static final Set<String> WARNED_NUMERIC_INPUTS = Collections.synchronizedSet(new HashSet<>());
   /** Structural probe used for the legacy numeric-id lookup; accessors are cached by the shared reflection cache. */
   private static final PresenceProbe PROBE = new PresenceProbe();

   private MaterialNameResolver() {
   }

   public static ResolvedMaterial resolve(String materialName, String damageValue) {
      return resolve(materialName, parseDamageValue(damageValue));
   }

   public static ResolvedMaterial resolve(String materialName, short damage) {
      if (StringUtils.isBlank(materialName)) {
         throw new InvalidMaterialException("Missing material name.");
      }

      ParsedMaterialInput parsedInput = parseMaterialInput(materialName, damage);
      ResolvedMaterial resolved = resolveInternal(parsedInput.token, parsedInput.damage, materialName, isLegacyRuntime() ? new LegacyRuntimeMaterialResolver() : new ModernRuntimeMaterialResolver());
      if (resolved != null) {
         return resolved;
      }

      String minimumVersionHint = ALIAS_REGISTRY.getMinimumVersionHint(parsedInput.token);
      if (minimumVersionHint != null && isLegacyRuntime()) {
         throw new InvalidMaterialException("Material '" + materialName + "' is unavailable on this server version. It requires Minecraft " + minimumVersionHint + ".");
      }

      String suggestion = suggestMaterial(parsedInput.token);
      String message = "Unknown material '" + materialName + "'";
      if (suggestion != null) {
         message = message + ". Did you mean '" + suggestion + "'?";
      }

      throw new InvalidMaterialException(message + ".");
   }

   static ResolvedMaterial resolveLegacyRuntime(String materialName, short damage) {
      ParsedMaterialInput parsedInput = parseMaterialInput(materialName, damage);
      ResolvedMaterial resolved = resolveInternal(parsedInput.token, parsedInput.damage, materialName, new LegacyRuntimeMaterialResolver());
      if (resolved != null) {
         return resolved;
      }

      throw new InvalidMaterialException("Unknown material '" + materialName + "'.");
   }

   public static String describeLegacyAlias(String materialName) {
      ParsedMaterialInput parsedInput = parseMaterialInput(materialName, (short)0);
      return ALIAS_REGISTRY.describeLegacyAlias(parsedInput.token);
   }

   public static String describeModernMaterial(String materialName, short damage) {
      if (StringUtils.isBlank(materialName)) {
         return null;
      }

      ParsedMaterialInput parsedInput = parseMaterialInput(materialName, damage);
      return ALIAS_REGISTRY.toModernDisplayName(parsedInput.token, parsedInput.damage);
   }

   public static String describeModernMaterial(Material material, short damage) {
      return material == null ? null : describeModernMaterial(material.name(), damage);
   }

   static short parseDamageValue(String value) {
      if (StringUtils.isBlank(value)) {
         return 0;
      }

      try {
         return Short.parseShort(value.trim());
      } catch (NumberFormatException exception) {
         return 0;
      }
   }

   private static ParsedMaterialInput parseMaterialInput(String materialName, short damage) {
      String normalizedName = normalizeMaterialName(materialName);
      String[] split = normalizedName.split(":");
      if (split.length == 1) {
         return new ParsedMaterialInput(split[0], damage);
      }

      if (split.length == 2 && isNumeric(split[1])) {
         return new ParsedMaterialInput(split[0], parseDamageValue(split[1]));
      }

      if (split.length >= 2 && isNumeric(split[split.length - 1])) {
         return new ParsedMaterialInput(split[split.length - 2], parseDamageValue(split[split.length - 1]));
      }

      return new ParsedMaterialInput(split[split.length - 1], damage);
   }

   private static ResolvedMaterial tryResolveNumericId(String token, short damage, String originalInput) {
      if (!isNumeric(token)) {
         return null;
      }

      Material material = resolveMaterialByNumericId(Integer.parseInt(token));
      if (material == null) {
         return null;
      }

      RuntimeMaterialResolver resolver = isLegacyRuntime() ? new LegacyRuntimeMaterialResolver() : new ModernRuntimeMaterialResolver();
      ResolvedMaterial resolved = resolver.resolveDirect(material.name(), damage);
      if (resolved != null) {
         warnNumericMaterialUse(originalInput, resolved);
      }

      return resolved;
   }

   private static Material resolveMaterialByNumericId(int materialId) {
      ResolutionResult<Method> lookup = PROBE.methodPresence(Material.class, "getMaterial", Integer.TYPE);
      if (!lookup.isResolved()) {
         return null;
      }

      ResolutionResult<MethodAccessor> accessor = ReflectionCache.shared()
         .methodAccessor(lookup.getValue(), AccessorFactory.defaultFactory());
      if (!accessor.isResolved()) {
         return null;
      }

      try {
         Object resolvedMaterial = accessor.getValue().invoke(null, materialId);
         return resolvedMaterial instanceof Material ? (Material) resolvedMaterial : null;
      } catch (RuntimeException | LinkageError failure) {
         return null;
      }
   }

   private static void warnNumericMaterialUse(String originalInput, ResolvedMaterial resolvedMaterial) {
      if (WARNED_NUMERIC_INPUTS.add(originalInput)) {
         ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
         if (plugin != null) {
            plugin.warning("Config warning: numeric material id '" + originalInput + "' is deprecated. Use 'minecraft:" + resolvedMaterial.getNormalizedName().toLowerCase(Locale.ROOT) + "' instead.");
         }
      }
   }

   private static boolean isLegacyRuntime() {
      try {
         return !ItemRuntimeSupport.current().supportsFlattening();
      } catch (RuntimeException exception) {
         return true;
      }
   }

   private static String normalizeMaterialName(String materialName) {
      return materialName.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
   }

   private static String suggestMaterial(String token) {
      String bestMatch = null;
      int bestDistance = Integer.MAX_VALUE;

      for(Material material : Material.values()) {
         String candidate = material.name();
         int distance = StringUtils.getLevenshteinDistance(token, candidate);
         if (distance < bestDistance) {
            bestDistance = distance;
            bestMatch = candidate;
         }
      }

      for(String alias : ALIAS_REGISTRY.getModernToLegacyAliases().keySet()) {
         int distance = StringUtils.getLevenshteinDistance(token, alias);
         if (distance < bestDistance) {
            bestDistance = distance;
            bestMatch = alias;
         }
      }

      return bestDistance <= 5 ? bestMatch : null;
   }

   private static boolean isNumeric(String value) {
      if (StringUtils.isBlank(value)) {
         return false;
      }

      for(int index = 0; index < value.length(); ++index) {
         if (!Character.isDigit(value.charAt(index))) {
            return false;
         }
      }

      return true;
   }

   private static String legacyLookupKey(String materialName, short damage) {
      return normalizeMaterialName(materialName) + ":" + damage;
   }

   private static Material resolveAliasMaterial(String materialName) {
      Material material = Material.getMaterial(materialName);
      if (material != null) {
         return material;
      }

      return Material.getMaterial("LEGACY_" + materialName);
   }

   private static ResolvedMaterial resolveInternal(String token, short damage, String originalInput, RuntimeMaterialResolver resolver) {
      ResolvedMaterial resolved = tryResolveNumericId(token, damage, originalInput);
      if (resolved != null) {
         return resolved;
      }

      if (resolver.prefersDirectLookup()) {
         resolved = resolver.resolveDirect(token, damage);
         if (resolved != null) {
            return resolved;
         }

         return resolver.resolveAlias(token, damage);
      }

      resolved = resolver.resolveAlias(token, damage);
      if (resolved != null) {
         return resolved;
      }

      return resolver.resolveDirect(token, damage);
   }

   private interface RuntimeMaterialResolver {
      boolean prefersDirectLookup();

      ResolvedMaterial resolveDirect(String token, short damage);

      ResolvedMaterial resolveAlias(String token, short damage);
   }

   private static final class LegacyRuntimeMaterialResolver implements RuntimeMaterialResolver {
      @Override
      public boolean prefersDirectLookup() {
         return false;
      }

      @Override
      public ResolvedMaterial resolveDirect(String token, short damage) {
         Material directMaterial = Material.getMaterial(token);
         return directMaterial == null ? null : new ResolvedMaterial(directMaterial, damage, token, false);
      }

      @Override
      public ResolvedMaterial resolveAlias(String token, short damage) {
         MaterialAliasRegistry.LegacyMaterialReference alias = ALIAS_REGISTRY.parseLegacyAlias(token);
         if (alias != null) {
            Material material = resolveAliasMaterial(alias.getMaterialName());
            if (material != null) {
               short resolvedDamage = alias.hasOwnDamage() ? alias.getDamage() : damage;
               return new ResolvedMaterial(material, resolvedDamage, token, true);
            }
         }

         alias = ALIAS_REGISTRY.findColoredFamilyAlias(token);
         if (alias != null) {
            Material material = resolveAliasMaterial(alias.getMaterialName());
            if (material != null) {
               return new ResolvedMaterial(material, alias.getDamage(), alias.getMaterialName(), true);
            }
         }

         alias = ALIAS_REGISTRY.findModernDyeAlias(token);
         if (alias != null) {
            Material material = resolveAliasMaterial(alias.getMaterialName());
            if (material != null) {
               return new ResolvedMaterial(material, alias.getDamage(), token, true);
            }
         }

         return null;
      }
   }

   private static final class ModernRuntimeMaterialResolver implements RuntimeMaterialResolver {
      @Override
      public boolean prefersDirectLookup() {
         return true;
      }

      @Override
      public ResolvedMaterial resolveDirect(String token, short damage) {
         Material directMaterial = Material.getMaterial(token);
         if (directMaterial == null) {
            return null;
         }

         ResolvedMaterial translatedMaterial = this.translateLegacyDataToModern(directMaterial, damage);
         return translatedMaterial != null ? translatedMaterial : new ResolvedMaterial(directMaterial, damage, directMaterial.name(), false);
      }

      @Override
      public ResolvedMaterial resolveAlias(String token, short damage) {
         String translatedModernName = ALIAS_REGISTRY.toModernMaterialName(token, damage);
         if (translatedModernName != null) {
            Material translatedMaterial = Material.getMaterial(translatedModernName);
            if (translatedMaterial != null) {
               return new ResolvedMaterial(translatedMaterial, (short)0, translatedMaterial.name(), true);
            }
         }

         ResolvedMaterial parsedAliasResolution = this.resolveParsedAlias(ALIAS_REGISTRY.parseLegacyAlias(token), damage);
         if (parsedAliasResolution != null) {
            return parsedAliasResolution;
         }

         parsedAliasResolution = this.resolveParsedAlias(ALIAS_REGISTRY.findColoredFamilyAlias(token), damage);
         if (parsedAliasResolution != null) {
            return parsedAliasResolution;
         }

         parsedAliasResolution = this.resolveParsedAlias(ALIAS_REGISTRY.findModernDyeAlias(token), damage);
         if (parsedAliasResolution != null) {
            return parsedAliasResolution;
         }

         String directModernAlias = ALIAS_REGISTRY.getLegacyDirectModernAlias(token, damage);
         if (directModernAlias != null) {
            Material material = Material.getMaterial(directModernAlias);
            if (material != null) {
               return new ResolvedMaterial(material, (short)0, material.name(), true);
            }
         }

         MaterialAliasRegistry.LegacyMaterialReference reference = new MaterialAliasRegistry.LegacyMaterialReference(token, damage, false);
         String lookupKey = legacyLookupKey(reference.getMaterialName(), reference.getDamage());
         MaterialAliasRegistry.LegacyMaterialReference remappedReference = ALIAS_REGISTRY.getLegacyToModernAliases().get(lookupKey);
         if (remappedReference != null) {
            Material material = Material.getMaterial(remappedReference.getMaterialName());
            if (material != null) {
               return new ResolvedMaterial(material, (short)0, material.name(), true);
            }
         }

         MaterialAliasRegistry.LegacyColorFamily family = ALIAS_REGISTRY.getLegacyColorFamilies().get(token);
         if (family != null) {
            Material material = family.toModernMaterial(damage);
            if (material != null) {
               return new ResolvedMaterial(material, (short)0, material.name(), true);
            }
         }

         if ("INK_SACK".equals(token)) {
            String modernDyeName = ALIAS_REGISTRY.toModernDyeName(damage);
            if (modernDyeName != null) {
               Material material = Material.getMaterial(modernDyeName);
               if (material != null) {
                  return new ResolvedMaterial(material, (short)0, material.name(), true);
               }

               Material legacyInkSack = Material.getMaterial("INK_SACK");
               if (legacyInkSack != null) {
                  return new ResolvedMaterial(legacyInkSack, damage, modernDyeName, true);
               }
            }
         }

         return null;
      }

      private ResolvedMaterial resolveParsedAlias(MaterialAliasRegistry.LegacyMaterialReference alias, short fallbackDamage) {
         if (alias == null) {
            return null;
         }

         short resolvedDamage = alias.hasOwnDamage() ? alias.getDamage() : fallbackDamage;
         String translatedModernName = ALIAS_REGISTRY.toModernMaterialName(alias.getMaterialName(), resolvedDamage);
         if (translatedModernName != null) {
            Material translatedMaterial = Material.getMaterial(translatedModernName);
            if (translatedMaterial != null) {
               return new ResolvedMaterial(translatedMaterial, (short)0, translatedMaterial.name(), true);
            }
         }

         // Minecraft 1.13 flattened materials before several dye names were renamed
         // again in 1.14. Prefer the native transitional name when it is available.
         String transitionalName = ALIAS_REGISTRY.toModernDisplayName(alias.getMaterialName(), resolvedDamage);
         if (transitionalName != null) {
            Material transitionalMaterial = Material.getMaterial(transitionalName);
            if (transitionalMaterial != null) {
               return new ResolvedMaterial(transitionalMaterial, (short)0, transitionalMaterial.name(), true);
            }
         }

         Material legacyMaterial = Material.getMaterial(alias.getMaterialName());
         if (legacyMaterial == null) {
            return null;
         }

         ResolvedMaterial translatedMaterial = this.translateLegacyDataToModern(legacyMaterial, resolvedDamage);
         return translatedMaterial != null ? translatedMaterial : new ResolvedMaterial(legacyMaterial, resolvedDamage, alias.getMaterialName(), true);
      }

      private ResolvedMaterial translateLegacyDataToModern(Material material, short damage) {
         String directModernAlias = ALIAS_REGISTRY.getLegacyDirectModernAlias(material.name(), damage);
         if (directModernAlias != null) {
            Material directModernMaterial = Material.getMaterial(directModernAlias);
            if (directModernMaterial != null) {
               return new ResolvedMaterial(directModernMaterial, (short)0, directModernMaterial.name(), true);
            }
         }

         MaterialAliasRegistry.LegacyMaterialReference remappedReference = ALIAS_REGISTRY.getLegacyToModernAliases().get(legacyLookupKey(material.name(), damage));
         if (remappedReference != null) {
            Material remappedMaterial = Material.getMaterial(remappedReference.getMaterialName());
            if (remappedMaterial != null) {
               return new ResolvedMaterial(remappedMaterial, (short)0, remappedMaterial.name(), true);
            }
         }

         MaterialAliasRegistry.LegacyColorFamily family = ALIAS_REGISTRY.getLegacyColorFamilies().get(material.name());
         if (family != null) {
            Material remappedMaterial = family.toModernMaterial(damage);
            if (remappedMaterial != null) {
               return new ResolvedMaterial(remappedMaterial, (short)0, remappedMaterial.name(), true);
            }
         }

         if ("INK_SACK".equals(material.name())) {
            String modernDyeName = ALIAS_REGISTRY.toModernDyeName(damage);
            if (modernDyeName != null) {
               Material remappedMaterial = Material.getMaterial(modernDyeName);
               if (remappedMaterial != null) {
                  return new ResolvedMaterial(remappedMaterial, (short)0, remappedMaterial.name(), true);
               }

               return new ResolvedMaterial(material, damage, modernDyeName, true);
            }
         }

         return null;
      }
   }

   private static final class ParsedMaterialInput {
      private final String token;
      private final short damage;

      private ParsedMaterialInput(String token, short damage) {
         this.token = token;
         this.damage = damage;
      }
   }
}
