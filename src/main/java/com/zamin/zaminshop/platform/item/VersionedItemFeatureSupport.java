package com.zamin.zaminshop.platform.item;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.canonical.CompatibilityWarning;
import com.zamin.zaminshop.platform.capability.ServerCapabilities;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.configuration.ConfigurationSection;

public final class VersionedItemFeatureSupport {
   private static final Set<String> WARNED_FEATURES = ConcurrentHashMap.newKeySet();
   private final ServerCapabilities capabilities;
   private final ItemRuntimeSupport runtimeSupport;

   public VersionedItemFeatureSupport(ServerCapabilities capabilities) {
      this.capabilities = capabilities;
      this.runtimeSupport = new ItemRuntimeSupport(capabilities);
   }

   public List<CompatibilityWarning> inspect(ConfigurationSection section, String path) {
      if (section == null) {
         return Collections.emptyList();
      }

      String safePath = path == null || path.trim().isEmpty() ? section.getCurrentPath() : path;
      if (safePath == null || safePath.trim().isEmpty()) {
         safePath = "item";
      }

      List<CompatibilityWarning> warnings = new ArrayList<>();
      this.warnIfSet(warnings, safePath, section, "custom-model-data", !this.capabilities.supportsCustomModelData(), "custom model data will be ignored on this server version");
      this.warnIfSet(warnings, safePath, section, "custom_model_data", !this.capabilities.supportsCustomModelData(), "custom model data will be ignored on this server version");
      this.warnIfSet(warnings, safePath, section, "model", !this.capabilities.supportsCustomModelData(), "model value will be ignored on this server version");
      this.warnIfSet(warnings, safePath, section, "musicInstrument", !this.runtimeSupport.supportsGoatHorns(), "music instruments are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "trim_material", !this.runtimeSupport.supportsArmorTrim(), "armor trims are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "trim_pattern", !this.runtimeSupport.supportsArmorTrim(), "armor trims are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "armorTrim", !this.runtimeSupport.supportsArmorTrim(), "armor trims are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "model_data_component", !this.runtimeSupport.supportsItemComponents(), "item components are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "item_model", !this.runtimeSupport.supportsItemComponents(), "item model components are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "tooltip_style", !this.runtimeSupport.supportsItemComponents(), "tooltip styles are unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "hide_tooltip", !this.runtimeSupport.supportsItemComponents(), "hide_tooltip is unsupported on this server version");
      this.warnIfSet(warnings, safePath, section, "enchantment_glint_override", !this.runtimeSupport.supportsItemComponents(), "enchantment glint overrides are unsupported on this server version");
      if (!this.runtimeSupport.supportsPotionMeta() && (section.isConfigurationSection("potion") || section.isList("potion_effects"))) {
         warnings.add(new CompatibilityWarning(safePath + ".potion", "potion metadata is unsupported on this server version"));
      }

      if (!this.runtimeSupport.supportsShieldMeta() && this.referencesMaterial(section, "SHIELD")) {
         warnings.add(new CompatibilityWarning(safePath + ".material", "shield items are unsupported on this server version"));
      }

      return warnings;
   }

   public void warnRuntimeUnsupportedFeatures(ZaminShopPlugin plugin, ConfigurationSection section, String path) {
      if (plugin == null) {
         return;
      }

      for(CompatibilityWarning warning : this.inspect(section, path)) {
         String warningKey = warning.getPath() + ":" + warning.getMessage();
         if (WARNED_FEATURES.add(warningKey)) {
            plugin.warning("Config compatibility warning: " + warning.format());
         }
      }
   }

   private void warnIfSet(List<CompatibilityWarning> warnings, String path, ConfigurationSection section, String key, boolean unsupported, String message) {
      if (unsupported && section.isSet(key)) {
         warnings.add(new CompatibilityWarning(path + "." + key, message));
      }
   }

   private boolean referencesMaterial(ConfigurationSection section, String expectedMaterial) {
      String materialName = section.getString("material", "");
      if (materialName == null || materialName.trim().isEmpty()) {
         return false;
      }

      String normalizedMaterial = materialName.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
      if (expectedMaterial.equals(normalizedMaterial)) {
         return true;
      }

      try {
         return expectedMaterial.equals(MaterialNameResolver.resolve(materialName, section.getString("damage", section.getString("data", "0"))).getNormalizedName());
      } catch (RuntimeException ignored) {
         return false;
      }
   }
}
