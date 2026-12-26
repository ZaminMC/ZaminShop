package net.zaminmc.zaminshop.service.migration;

import java.util.Locale;

/**
 * Converts ShopGUIPlus / EconomyShopGUI material and enchantment strings into
 * ZaminShop's material directives. Both plugins use {@code provider:id} colons
 * where ZaminShop uses {@code provider-id} prefixes, and legacy configs carry
 * {@code MATERIAL:data} durability values that ZaminShop expects as damage.
 */
public final class MigrationMaterials {
   private MigrationMaterials() {
   }

   /** Result of mapping one source material string. */
   public static final class MappedMaterial {
      private final String material;
      private final Integer damage;

      MappedMaterial(String material, Integer damage) {
         this.material = material;
         this.damage = damage;
      }

      public String getMaterial() {
         return this.material;
      }

      public Integer getDamage() {
         return this.damage;
      }
   }

   /**
    * Maps a source material into a ZaminShop material directive.
    *
    * @param rawMaterial source string, e.g. {@code MELON}, {@code WOOD:1},
    *                    {@code itemsadder:gems:ruby}, {@code SPAWNER}
    * @param spawnerType entity type from EconomyShopGUI's {@code spawnertype},
    *                    or null when not a spawner entry
    */
   public static MappedMaterial map(String rawMaterial, String spawnerType) {
      String material = rawMaterial == null ? "" : rawMaterial.trim();
      if (material.isEmpty()) {
         return new MappedMaterial("STONE", null);
      }

      if (spawnerType != null && !spawnerType.trim().isEmpty()) {
         return new MappedMaterial("SPAWNER-" + spawnerType.trim().toUpperCase(Locale.ROOT).replace(' ', '_'), null);
      }

      int colon = material.indexOf(':');
      if (colon > 0) {
         String prefix = material.substring(0, colon).toLowerCase(Locale.ROOT);
         String value = material.substring(colon + 1).trim();
         String zaminPrefix = providerPrefix(prefix);
         if (zaminPrefix != null) {
            return new MappedMaterial(zaminPrefix + value, null);
         }

         // Legacy MATERIAL:data durability values become material + damage.
         if (isPositiveNumber(value)) {
            return new MappedMaterial(material.substring(0, colon).toUpperCase(Locale.ROOT), Integer.valueOf(value));
         }
      }

      return new MappedMaterial(material.toUpperCase(Locale.ROOT), null);
   }

   /**
    * Maps {@code SHARPNESS:10} / {@code MENDING} into ZaminShop's
    * {@code ENCHANT:level} list entries; the level defaults to 1.
    */
   public static String mapEnchantment(String rawEnchantment) {
      if (rawEnchantment == null || rawEnchantment.trim().isEmpty()) {
         return null;
      }

      String enchantment = rawEnchantment.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
      int colon = enchantment.indexOf(':');
      if (colon > 0 && isPositiveNumber(enchantment.substring(colon + 1))) {
         return enchantment;
      }

      return enchantment + ":1";
   }

   private static String providerPrefix(String sourcePrefix) {
      switch (sourcePrefix) {
         case "itemsadder":
         case "ia":
            return "itemsadder-";
         case "oraxen":
            return "oraxen-";
         case "nexo":
            return "nexo-";
         case "headdatabase":
         case "hdb":
            return "hdb-";
         case "mmoitems":
            return "mmoitems-";
         case "craftengine":
         case "ce":
            return "craftengine-";
         case "executableitems":
         case "ei":
            return "executableitems-";
         case "executableblocks":
         case "eb":
            return "executableblocks-";
         case "slimefun":
            return "slimefun-";
         default:
            return null;
      }
   }

   private static boolean isPositiveNumber(String value) {
      if (value == null || value.isEmpty()) {
         return false;
      }

      for (int index = 0; index < value.length(); index++) {
         if (!Character.isDigit(value.charAt(index))) {
            return false;
         }
      }

      return true;
   }
}
