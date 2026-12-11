package net.zaminmc.zaminshop.util;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.bukkit.entity.EntityType;

public final class EntityTypeNameResolver {
   private static final Map<String, String[]> ENTITY_ALIASES = new LinkedHashMap<>();

   static {
      register("ZOMBIFIED_PIGLIN", "ZOMBIFIED_PIGLIN", "PIG_ZOMBIE");
      register("PIG_ZOMBIE", "PIG_ZOMBIE", "ZOMBIFIED_PIGLIN");
      register("MOOSHROOM", "MOOSHROOM", "MUSHROOM_COW");
      register("MUSHROOM_COW", "MUSHROOM_COW", "MOOSHROOM");
      register("SNOW_GOLEM", "SNOW_GOLEM", "SNOWMAN");
      register("SNOWMAN", "SNOWMAN", "SNOW_GOLEM");
   }

   private EntityTypeNameResolver() {
   }

   public static EntityType resolve(String entityTypeName) {
      if (entityTypeName == null || entityTypeName.trim().isEmpty()) {
         return null;
      }

      String normalizedName = normalize(entityTypeName);
      EntityType directType = tryResolve(normalizedName);
      if (directType != null) {
         return directType;
      }

      String[] candidates = ENTITY_ALIASES.get(normalizedName);
      if (candidates == null) {
         return null;
      }

      for(String candidate : candidates) {
         EntityType resolvedType = tryResolve(candidate);
         if (resolvedType != null) {
            return resolvedType;
         }
      }

      return null;
   }

   private static void register(String key, String... candidates) {
      ENTITY_ALIASES.put(key, candidates);
   }

   private static EntityType tryResolve(String entityTypeName) {
      try {
         return EntityType.valueOf(entityTypeName);
      } catch (IllegalArgumentException ignored) {
         return null;
      }
   }

   private static String normalize(String entityTypeName) {
      return entityTypeName.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
   }
}
