package net.zaminmc.zaminshop.platform.item;

import java.util.Locale;
import org.apache.commons.lang3.StringUtils;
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
         case QUALITY_ARMORY:
            section.set("qualityArmoryMaterial", directive.baseMaterial);
            section.set("qualityArmoryCustomModelData", directive.customModelData);
            section.set("material", normalizedMaterial);
            return;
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
         case CRAFTENGINE:
            section.set("craftEngine", directive.value);
            section.set("material", normalizedMaterial);
            return;
         case EXECUTABLEBLOCKS:
            section.set("executableBlocks", directive.value);
            section.set("material", normalizedMaterial);
            return;
         case EXECUTABLEITEMS:
            section.set("executableItems", directive.value);
            section.set("material", normalizedMaterial);
            return;
         case BREWERY:
            ConfigurationSection brewery = section.getConfigurationSection("brewery");
            if (brewery == null) {
               brewery = section.createSection("brewery");
            }

            brewery.set("recipe", directive.value);
            brewery.set("quality", directive.customModelData);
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
         case POTION_VARIANT:
            applyPotionVariant(section, directive);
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
            case QUALITY_ARMORY:
               return "QualityArmory materials must use qa-<material>:<custom-model-data>.";
            case HEAD_DATABASE:
               return "HeadDatabase materials must use hdb-<id>.";
            case ORAXEN:
               return "Oraxen materials must use oraxen-<item-id>.";
            case NEXO:
               return "Nexo materials must use nexo-<item-id>.";
            case ITEMS_ADDER:
               return "ItemsAdder materials must use itemsadder-namespace:item.";
            case CRAFTENGINE:
               return "CraftEngine materials must use craftengine-namespace:item.";
            case EXECUTABLEBLOCKS:
               return "ExecutableBlocks materials must use executableblocks-<id>.";
            case EXECUTABLEITEMS:
               return "ExecutableItems materials must use executableitems-<id>.";
            case BREWERY:
               return "Brewery materials must use brewery-<recipe>:<quality>.";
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
            case POTION_VARIANT:
               return "Potion materials must use potion_of-<effect>, splash_potion_of-<effect>, or lingering_potion_of-<effect>.";
            default:
               return "Unknown material directive.";
         }
      }

      return null;
   }

   /**
    * Returns the optional item provider required by a structured material.
    *
    * @param material configured material directive
    * @return provider name, or {@code null} for vanilla and built-in directives
    */
   public static String requiredProvider(String material) {
      switch (parse(material).kind) {
         case QUALITY_ARMORY:
            return "QualityArmory";
         case HEAD_DATABASE:
            return "HeadDatabase";
         case ORAXEN:
            return "Oraxen";
         case NEXO:
            return "Nexo";
         case ITEMS_ADDER:
            return "ItemsAdder";
         case CRAFTENGINE:
            return "CraftEngine";
         case EXECUTABLEBLOCKS:
            return "ExecutableBlocks";
         case EXECUTABLEITEMS:
            return "ExecutableItems";
         case BREWERY:
            return "BreweryX";
         case MMOITEMS:
            return "MMOItems";
         default:
            return null;
      }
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
      if (lowerCaseMaterial.startsWith("qa-")) {
         return parseQualityArmoryDirective(normalizedMaterial);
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
      if (lowerCaseMaterial.startsWith("craftengine-")) {
         String value = normalizedMaterial.substring(12);
         return new ParsedMaterialDirective(MaterialDirectiveKind.CRAFTENGINE, value, !value.trim().isEmpty() && value.contains(":"));
      }
      if (lowerCaseMaterial.startsWith("executableblocks-")) {
         String value = normalizedMaterial.substring(17);
         return new ParsedMaterialDirective(MaterialDirectiveKind.EXECUTABLEBLOCKS, value, !value.trim().isEmpty());
      }
      if (lowerCaseMaterial.startsWith("executableitems-")) {
         String value = normalizedMaterial.substring(16);
         return new ParsedMaterialDirective(MaterialDirectiveKind.EXECUTABLEITEMS, value, !value.trim().isEmpty());
      }
      if (lowerCaseMaterial.startsWith("brewery-")) {
         return parseBreweryDirective(normalizedMaterial);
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
      if (lowerCaseMaterial.startsWith("potion_of_")
            || lowerCaseMaterial.startsWith("splash_potion_of_")
            || lowerCaseMaterial.startsWith("lingering_potion_of_")) {
         return parsePotionVariant(normalizedMaterial);
      }

      return new ParsedMaterialDirective(MaterialDirectiveKind.PLAIN, normalizedMaterial, true);
   }

   public static boolean encodesCustomModelData(String material) {
      return parse(material).kind == MaterialDirectiveKind.QUALITY_ARMORY;
   }

   private static ParsedMaterialDirective parseQualityArmoryDirective(String material) {
      String value = StringUtils.defaultString(material).trim().substring(3);
      int separator = value.lastIndexOf(':');
      if (separator <= 0 || separator >= value.length() - 1) {
         return new ParsedMaterialDirective(MaterialDirectiveKind.QUALITY_ARMORY, value, false, null, false, 0, null, null);
      }

      String baseMaterial = normalizeMaterialToken(value.substring(0, separator));
      Integer customModelData = parseInteger(value.substring(separator + 1));
      boolean valid = StringUtils.isNotBlank(baseMaterial) && customModelData != null && customModelData.intValue() >= 0;
      return new ParsedMaterialDirective(MaterialDirectiveKind.QUALITY_ARMORY, value, valid, null, false, 0, baseMaterial, customModelData);
   }

   private static ParsedMaterialDirective parseBreweryDirective(String material) {
      String value = StringUtils.defaultString(material).trim().substring(8);
      int separator = value.lastIndexOf(':');
      if (separator <= 0 || separator >= value.length() - 1) {
         return new ParsedMaterialDirective(MaterialDirectiveKind.BREWERY, value, false, null, false, 0, null, null);
      }

      String recipe = value.substring(0, separator).trim();
      Integer quality = parseInteger(value.substring(separator + 1));
      boolean valid = StringUtils.isNotBlank(recipe) && quality != null;
      return new ParsedMaterialDirective(MaterialDirectiveKind.BREWERY, recipe, valid, null, false, 0, null, quality);
   }

   private static String normalizeMaterialToken(String value) {
      if (value == null) {
         return null;
      }

      String normalized = value.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
      normalized = normalized.replaceAll("[^A-Z0-9_]", "");
      return normalized.isEmpty() ? null : normalized;
   }

   private static Integer parseInteger(String value) {
      try {
         return value == null ? null : Integer.valueOf(value.trim());
      } catch (NumberFormatException ignored) {
         return null;
      }
   }

   private static void applyPotionVariant(ConfigurationSection section, ParsedMaterialDirective directive) {
      if (section == null || directive == null) {
         return;
      }

      section.set("material", directive.value);
      ConfigurationSection potion = section.getConfigurationSection("potion");
      if (potion == null) {
         potion = section.createSection("potion");
      }

      if (potion.get("type") == null && directive.potionType != null) {
         potion.set("type", directive.potionType);
      }

      if (directive.extended && !potion.isSet("extended")) {
         potion.set("extended", true);
      }

      if (directive.level > 0 && !potion.isSet("level")) {
         potion.set("level", directive.level);
      }
   }

   private static ParsedMaterialDirective parsePotionVariant(String material) {
      String normalizedMaterial = StringUtils.defaultString(material).trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
      String prefix;
      if (normalizedMaterial.startsWith("SPLASH_POTION_OF_")) {
         prefix = "SPLASH_POTION";
      } else if (normalizedMaterial.startsWith("LINGERING_POTION_OF_")) {
         prefix = "LINGERING_POTION";
      } else {
         prefix = "POTION";
      }

      String potionToken = normalizedMaterial.substring(prefix.length() + 4);
      boolean extended = false;
      int level = 0;
      if (potionToken.startsWith("LONG_")) {
         extended = true;
         potionToken = potionToken.substring(5);
      } else if (potionToken.startsWith("STRONG_")) {
         level = 2;
         potionToken = potionToken.substring(7);
      }

      String potionType = resolvePotionType(potionToken);
      boolean valid = StringUtils.isNotBlank(potionType);
      return new ParsedMaterialDirective(MaterialDirectiveKind.POTION_VARIANT, prefix, valid, potionType, extended, level);
   }

   private static String resolvePotionType(String potionToken) {
      if (potionToken == null || potionToken.trim().isEmpty()) {
         return null;
      }

      String token = potionToken.trim().toUpperCase(Locale.ROOT);
      if ("HEALING".equals(token)) {
         return "INSTANT_HEAL";
      }
      if ("HARMING".equals(token)) {
         return "INSTANT_DAMAGE";
      }
      if ("LEAPING".equals(token)) {
         return "JUMP";
      }
      if ("SWIFTNESS".equals(token)) {
         return "SPEED";
      }
      if ("SLOWNESS".equals(token)) {
         return "SLOW";
      }
      if ("REGENERATION".equals(token)) {
         return "REGEN";
      }
      if ("FIRE_RESISTANCE".equals(token)
            || "NIGHT_VISION".equals(token)
            || "INVISIBILITY".equals(token)
            || "WATER_BREATHING".equals(token)
            || "POISON".equals(token)
            || "WEAKNESS".equals(token)
            || "STRENGTH".equals(token)
            || "LUCK".equals(token)
            || "SLOW_FALLING".equals(token)
            || "TURTLE_MASTER".equals(token)
            || "AWKWARD".equals(token)
            || "THICK".equals(token)
            || "MUNDANE".equals(token)) {
         return token;
      }

      return null;
   }

   private enum MaterialDirectiveKind {
      PLAIN,
      QUALITY_ARMORY,
      PLAYER_HEAD_OWNER,
      PLAYER_HEAD_TEXTURE,
      HEAD_DATABASE,
      ORAXEN,
      NEXO,
      ITEMS_ADDER,
      CRAFTENGINE,
      EXECUTABLEBLOCKS,
      EXECUTABLEITEMS,
      BREWERY,
      MMOITEMS,
      SPAWNER,
      PLACEHOLDER,
      POTION_VARIANT
   }

   private static final class ParsedMaterialDirective {
      private final MaterialDirectiveKind kind;
      private final String value;
      private final boolean valid;
      private final String potionType;
      private final boolean extended;
      private final int level;
      private final String baseMaterial;
      private final Integer customModelData;

      private ParsedMaterialDirective(MaterialDirectiveKind kind, String value, boolean valid) {
         this(kind, value, valid, null, false, 0, null, null);
      }

      private ParsedMaterialDirective(MaterialDirectiveKind kind, String value, boolean valid, String potionType, boolean extended, int level) {
         this(kind, value, valid, potionType, extended, level, null, null);
      }

      private ParsedMaterialDirective(MaterialDirectiveKind kind, String value, boolean valid, String potionType, boolean extended, int level, String baseMaterial, Integer customModelData) {
         this.kind = kind;
         this.value = value;
         this.valid = valid;
         this.potionType = potionType;
         this.extended = extended;
         this.level = level;
         this.baseMaterial = baseMaterial;
         this.customModelData = customModelData;
      }
   }
}
