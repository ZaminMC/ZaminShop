package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.config.ConfigurationKeys;
import net.zaminmc.zaminshop.config.canonical.CanonicalItemSpec;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition;
import net.zaminmc.zaminshop.util.ItemUtils;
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
      return render(player, sourceSection, placeholders, StaticRenderKey.forItemSpec(sourceSection, itemSpec), () -> ConfiguredItemCompiler.compile(null, sourceSection, itemSpec, java.util.Collections.emptyMap()), () -> ConfiguredItemCompiler.compile(player, sourceSection, itemSpec, placeholders));
   }

   public static ItemStack render(Player player, ConfigurationSection sourceSection, String resolvedMaterial, Map<String, String> placeholders) {
      return render(player, sourceSection, placeholders, StaticRenderKey.forMaterial(sourceSection, resolvedMaterial), () -> ConfiguredItemCompiler.compile(null, sourceSection, resolvedMaterial, java.util.Collections.emptyMap()), () -> ConfiguredItemCompiler.compile(player, sourceSection, resolvedMaterial, placeholders));
   }

   public static void clearStaticCache() {
      STATIC_RENDER_CACHE.clear();
   }

    public static void prime(ZMenuDefinition definition) {
      if (definition == null) {
         return;
      }

      for(ZMenuItemDefinition item : definition.getItems().values()) {
         if (item.getSourceSection() == null || item.getItemSpec() == null) {
            continue;
         }

         ConfiguredItemRenderProfile renderProfile = ConfiguredItemRenderProfile.inspect(item.getSourceSection());
         if (!renderProfile.isCacheable()) {
            continue;
         }

         StaticRenderKey cacheKey = StaticRenderKey.forItemSpec(item.getSourceSection(), item.getItemSpec());
         STATIC_RENDER_CACHE.computeIfAbsent(cacheKey, ignored -> ConfiguredItemCompiler.compile(null, item.getSourceSection(), item.getItemSpec(), java.util.Collections.emptyMap()));
      }
   }

   private static ItemStack render(Player player, ConfigurationSection sourceSection, Map<String, String> placeholders, StaticRenderKey cacheKey, java.util.function.Supplier<ItemStack> staticCompiler, java.util.function.Supplier<ItemStack> dynamicCompiler) {
      ConfiguredItemRenderProfile renderProfile = ConfiguredItemRenderProfile.inspect(sourceSection);
      if (renderProfile.isCacheable()) {
         ItemStack cached = STATIC_RENDER_CACHE.computeIfAbsent(cacheKey, ignored -> staticCompiler.get());
         return cached == null ? null : ItemUtils.applyViewerPlaceholders(player, cached.clone(), placeholders);
      }

      ItemStack compiled = dynamicCompiler.get();
      return compiled == null ? null : ItemUtils.applyViewerPlaceholders(player, compiled, placeholders);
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
         return new StaticRenderKey(System.identityHashCode(section.getRoot()), safePath(section), "material", material, section.getString("damage", "0"), section.getInt("amount", section.getInt("quantity", 1)), section.getString("name", ConfigurationKeys.getString(section, "display-name")), ConfigurationKeys.getString(section, "custom-model-data", section.getString("model")));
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
