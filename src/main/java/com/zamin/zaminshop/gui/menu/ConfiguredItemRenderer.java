package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.config.canonical.CanonicalItemSpec;
import com.zamin.zaminshop.util.ItemUtils;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class ConfiguredItemRenderer {
   private static final ConcurrentMap<StaticRenderKey, ItemStack> STATIC_RENDER_CACHE = new ConcurrentHashMap<>();

   private ConfiguredItemRenderer() {
   }

   public static ItemStack render(Player player, ConfigurationSection sourceSection, CanonicalItemSpec itemSpec, Map<String, String> placeholders) {
      if (isStaticRenderable(sourceSection)) {
         ItemStack cached = STATIC_RENDER_CACHE.computeIfAbsent(StaticRenderKey.forItemSpec(sourceSection, itemSpec), (key) -> ConfiguredItemCompiler.compile(null, sourceSection, itemSpec, java.util.Collections.emptyMap()));
         return cached == null ? null : cached.clone();
      }

      ItemStack compiled = ConfiguredItemCompiler.compile(player, sourceSection, itemSpec, placeholders);
      return compiled == null ? null : ItemUtils.applyViewerPlaceholders(player, compiled, placeholders);
   }

   public static ItemStack render(Player player, ConfigurationSection sourceSection, String resolvedMaterial, Map<String, String> placeholders) {
      if (isStaticRenderable(sourceSection)) {
         ItemStack cached = STATIC_RENDER_CACHE.computeIfAbsent(StaticRenderKey.forMaterial(sourceSection, resolvedMaterial), (key) -> ConfiguredItemCompiler.compile(null, sourceSection, resolvedMaterial, java.util.Collections.emptyMap()));
         return cached == null ? null : cached.clone();
      }

      ItemStack compiled = ConfiguredItemCompiler.compile(player, sourceSection, resolvedMaterial, placeholders);
      return compiled == null ? null : ItemUtils.applyViewerPlaceholders(player, compiled, placeholders);
   }

   public static void clearStaticCache() {
      STATIC_RENDER_CACHE.clear();
   }

   private static boolean isStaticRenderable(ConfigurationSection section) {
      if (section == null) {
         return false;
      }

      for(String key : section.getKeys(false)) {
         Object value = section.get(key);
         if (value instanceof ConfigurationSection) {
            if (!isStaticRenderable((ConfigurationSection)value)) {
               return false;
            }
            continue;
         }

         String normalizedKey = key == null ? "" : key.trim().toLowerCase();
         if ("dynamic_amount".equals(normalizedKey) || "dynamic-amount".equals(normalizedKey)) {
            return false;
         }

         if (containsPlaceholders(value)) {
            return false;
         }
      }

      return true;
   }

   private static boolean containsPlaceholders(Object value) {
      if (value instanceof String) {
         return ((String)value).contains("%");
      }

      if (!(value instanceof List<?> listValue)) {
         return false;
      }

      for(Object entry : listValue) {
         if (entry instanceof String && ((String)entry).contains("%")) {
            return true;
         }
      }

      return false;
   }

   private static final class StaticRenderKey {
      private final int rootIdentity;
      private final String path;
      private final String mode;
      private final String material;
      private final String damage;
      private final int quantity;
      private final String name;
      private final String model;

      private StaticRenderKey(int rootIdentity, String path, String mode, String material, String damage, int quantity, String name, String model) {
         this.rootIdentity = rootIdentity;
         this.path = path;
         this.mode = mode;
         this.material = material;
         this.damage = damage;
         this.quantity = quantity;
         this.name = name;
         this.model = model;
      }

      static StaticRenderKey forItemSpec(ConfigurationSection section, CanonicalItemSpec spec) {
         return new StaticRenderKey(System.identityHashCode(section.getRoot()), safePath(section), "spec", spec == null ? "" : spec.getMaterial(), spec == null ? "" : spec.getDamage(), spec == null ? 1 : spec.getQuantity(), spec == null ? "" : spec.getName(), spec == null ? "" : spec.getCustomModelData());
      }

      static StaticRenderKey forMaterial(ConfigurationSection section, String material) {
         return new StaticRenderKey(System.identityHashCode(section.getRoot()), safePath(section), "material", material, section.getString("damage", section.getString("data", "0")), section.getInt("amount", section.getInt("quantity", 1)), section.getString("name", section.getString("display-name", section.getString("display_name"))), section.getString("custom-model-data", section.getString("custom_model_data", section.getString("model"))));
      }

      private static String safePath(ConfigurationSection section) {
         String path = section == null ? null : section.getCurrentPath();
         return path == null ? "" : path;
      }

      @Override
      public boolean equals(Object other) {
         if (this == other) {
            return true;
         }
         if (!(other instanceof StaticRenderKey)) {
            return false;
         }
         StaticRenderKey that = (StaticRenderKey)other;
         return this.rootIdentity == that.rootIdentity && this.quantity == that.quantity && Objects.equals(this.path, that.path) && Objects.equals(this.mode, that.mode) && Objects.equals(this.material, that.material) && Objects.equals(this.damage, that.damage) && Objects.equals(this.name, that.name) && Objects.equals(this.model, that.model);
      }

      @Override
      public int hashCode() {
         return Objects.hash(this.rootIdentity, this.path, this.mode, this.material, this.damage, this.quantity, this.name, this.model);
      }
   }
}
