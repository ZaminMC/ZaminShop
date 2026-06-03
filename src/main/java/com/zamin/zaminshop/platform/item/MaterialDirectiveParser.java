package com.zamin.zaminshop.platform.item;

import java.util.Locale;
import org.apache.commons.lang.StringUtils;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Normalizes structured material directives into the canonical item keys the rest of the
 * item pipeline already understands.
 */
public final class MaterialDirectiveParser {
   private MaterialDirectiveParser() {
   }

   public static void apply(ConfigurationSection section, String material) {
      if (section == null) {
         return;
      }

      String normalizedMaterial = StringUtils.defaultIfBlank(material, "STONE").trim();
      ParsedMaterialDirective directive = parse(normalizedMaterial);
      switch (directive.kind) {
         case PLAYER_HEAD_OWNER:
            section.set("material", "PLAYER_HEAD");
            section.set("owner", directive.value);
            return;
         case PLAYER_HEAD_TEXTURE:
            section.set("material", "PLAYER_HEAD");
            section.set("skin", directive.value);
            return;
         case HEAD_DATABASE:
            section.set("headDatabase", directive.value);
            section.set("material", normalizedMaterial);
            return;
         case ORAXEN:
            section.set("oraxen", directive.value);
            section.set("material", normalizedMaterial);
            return;
         case NEXO:
            section.set("nexo", directive.value);
            section.set("material", normalizedMaterial);
            return;
         case ITEMS_ADDER:
            section.set("itemsAdder", directive.value);
            section.set("material", normalizedMaterial);
            return;
         case MMOITEMS:
            ConfigurationSection mmoItems = section.getConfigurationSection("mmoItems");
            if (mmoItems == null) {
               mmoItems = section.createSection("mmoItems");
            }

            int separator = directive.value.indexOf(':');
            mmoItems.set("type", separator < 0 ? directive.value : directive.value.substring(0, separator));
            mmoItems.set("id", separator < 0 ? null : directive.value.substring(separator + 1));
            section.set("material", normalizedMaterial);
            return;
         case SPAWNER:
            section.set("material", "SPAWNER");
            section.set("mob", directive.value);
            return;
         case PLACEHOLDER:
            section.set("material", directive.value);
            return;
         default:
            section.set("material", normalizedMaterial);
      }
   }

   public static boolean isStructuredMaterial(String material) {
      return parse(material).kind != MaterialDirectiveKind.PLAIN;
   }

   public static boolean isSupportedStructuredMaterial(String material) {
      ParsedMaterialDirective directive = parse(material);
      return directive.kind != MaterialDirectiveKind.PLAIN && directive.valid;
   }

   public static String validationMessage(String material) {
      ParsedMaterialDirective directive = parse(material);
      if (!directive.valid) {
         switch (directive.kind) {
            case HEAD_DATABASE:
               return "HeadDatabase materials must use hdb-<id>.";
            case ORAXEN:
               return "Oraxen materials must use oraxen-<item-id>.";
            case NEXO:
               return "Nexo materials must use nexo-<item-id>.";
            case ITEMS_ADDER:
               return "ItemsAdder materials must use itemsadder-namespace:item.";
            case MMOITEMS:
               return "MMOItems materials must use mmoitems-type:id.";
            case SPAWNER:
               return "Spawner materials must use SPAWNER-<entity>.";
            case PLACEHOLDER:
               return "Placeholder materials must use placeholder-<material>.";
            case PLAYER_HEAD_OWNER:
               return "Player head materials must use head-<owner>.";
            case PLAYER_HEAD_TEXTURE:
               return "Texture/basehead materials must include a value after the prefix.";
            default:
               return "Unknown material directive.";
         }
      }

      return null;
   }

   private static ParsedMaterialDirective parse(String material) {
      String normalizedMaterial = StringUtils.defaultString(material).trim();
      if (normalizedMaterial.isEmpty()) {
         return new ParsedMaterialDirective(MaterialDirectiveKind.PLAIN, "", true);
      }

      String lowerCaseMaterial = normalizedMaterial.toLowerCase(Locale.ROOT);
      if (lowerCaseMaterial.startsWith("head-")) {
         return new ParsedMaterialDirective(MaterialDirectiveKind.PLAYER_HEAD_OWNER, normalizedMaterial.substring(5), !normalizedMaterial.substring(5).trim().isEmpty());
      }
      if (lowerCaseMaterial.startsWith("texture-")) {
         return new ParsedMaterialDirective(MaterialDirectiveKind.PLAYER_HEAD_TEXTURE, normalizedMaterial.substring(8), !normalizedMaterial.substring(8).trim().isEmpty());
      }
      if (lowerCaseMaterial.startsWith("basehead-")) {
         return new ParsedMaterialDirective(MaterialDirectiveKind.PLAYER_HEAD_TEXTURE, normalizedMaterial.substring(9), !normalizedMaterial.substring(9).trim().isEmpty());
      }
      if (lowerCaseMaterial.startsWith("base64-")) {
         return new ParsedMaterialDirective(MaterialDirectiveKind.PLAYER_HEAD_TEXTURE, normalizedMaterial.substring(7), !normalizedMaterial.substring(7).trim().isEmpty());
      }
      if (lowerCaseMaterial.startsWith("hdb-")) {
         return new ParsedMaterialDirective(MaterialDirectiveKind.HEAD_DATABASE, normalizedMaterial.substring(4), !normalizedMaterial.substring(4).trim().isEmpty());
      }
      if (lowerCaseMaterial.startsWith("oraxen-")) {
         return new ParsedMaterialDirective(MaterialDirectiveKind.ORAXEN, normalizedMaterial.substring(7), !normalizedMaterial.substring(7).trim().isEmpty());
      }
      if (lowerCaseMaterial.startsWith("nexo-")) {
         return new ParsedMaterialDirective(MaterialDirectiveKind.NEXO, normalizedMaterial.substring(5), !normalizedMaterial.substring(5).trim().isEmpty());
      }
      if (lowerCaseMaterial.startsWith("itemsadder-")) {
         String value = normalizedMaterial.substring(11);
         return new ParsedMaterialDirective(MaterialDirectiveKind.ITEMS_ADDER, value, !value.trim().isEmpty() && value.contains(":"));
      }
      if (lowerCaseMaterial.startsWith("mmoitems-")) {
         String value = normalizedMaterial.substring(9);
         int separator = value.indexOf(':');
         boolean valid = separator > 0 && separator < value.length() - 1;
         return new ParsedMaterialDirective(MaterialDirectiveKind.MMOITEMS, value, valid);
      }
      if (lowerCaseMaterial.startsWith("spawner-")) {
         return new ParsedMaterialDirective(MaterialDirectiveKind.SPAWNER, normalizedMaterial.substring(8), !normalizedMaterial.substring(8).trim().isEmpty());
      }
      if (lowerCaseMaterial.startsWith("placeholder-")) {
         return new ParsedMaterialDirective(MaterialDirectiveKind.PLACEHOLDER, normalizedMaterial.substring(12), !normalizedMaterial.substring(12).trim().isEmpty());
      }

      return new ParsedMaterialDirective(MaterialDirectiveKind.PLAIN, normalizedMaterial, true);
   }

   private enum MaterialDirectiveKind {
      PLAIN,
      PLAYER_HEAD_OWNER,
      PLAYER_HEAD_TEXTURE,
      HEAD_DATABASE,
      ORAXEN,
      NEXO,
      ITEMS_ADDER,
      MMOITEMS,
      SPAWNER,
      PLACEHOLDER
   }

   private static final class ParsedMaterialDirective {
      private final MaterialDirectiveKind kind;
      private final String value;
      private final boolean valid;

      private ParsedMaterialDirective(MaterialDirectiveKind kind, String value, boolean valid) {
         this.kind = kind;
         this.value = value;
         this.valid = valid;
      }
   }
}
