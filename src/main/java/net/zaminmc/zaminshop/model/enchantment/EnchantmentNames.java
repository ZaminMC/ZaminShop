package net.zaminmc.zaminshop.model.enchantment;

import net.zaminmc.zaminshop.util.NmsUtils;
import net.zaminmc.zaminshop.util.NmsVersion;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.bukkit.enchantments.Enchantment;

public final class EnchantmentNames {
   private static final boolean USE_MODERN_ENCHANTMENT_NAMES =
         NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_21)
               || (NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_20) && NmsUtils.isNmsReleaseVersionAtLeast(4));

   private static final List<EnchantmentName> KNOWN_NAMES = Collections.unmodifiableList(Arrays.asList(
         name("arrow_damage", "power"),
         name("arrow_fire", "flame", "firearrow"),
         name("arrow_infinite", "infinity", "infinitearrow"),
         name("arrow_knockback", "punch", "knockbackarrow"),
         name("binding_curse", "binding_curse", "binding", "curseofbinding"),
         name(null, "breach"),
         name("channeling", "channeling"),
         name("damage_all", "sharpness", "alldamage", "dmg"),
         name("damage_arthropods", "bane_of_arthropods", "arthropodsdamage"),
         name("damage_undead", "smite", "undeaddamage"),
         name(null, "density"),
         name("depth_strider", "depth_strider", "striderdepth", "dstrider"),
         name("dig_speed", "efficiency"),
         name("durability", "unbreaking"),
         name("fire_aspect", "fire_aspect", "fire"),
         name("frost_walker", "frost_walker", "frost"),
         name("impaling", "impaling"),
         name("knockback", "knockback", "knock"),
         name("loyalty", "loyalty"),
         name("loot_bonus_blocks", "fortune", "lootbonusblock", "blockslootbonus"),
         name("loot_bonus_mobs", "looting", "lootbonusmob", "mobslootbonus"),
         name("luck", "luck_of_the_sea", "luckofsea"),
         name("lure", "lure", "luring"),
         name(null, "lunge"),
         name("mending", "mending", "mend"),
         name("multishot", "multishot"),
         name("oxygen", "respiration", "waterbreathing", "breathing"),
         name("piercing", "piercing"),
         name("protection_environmental", "protection", "protect", "prot"),
         name("protection_explosions", "blast_protection", "explosionsprotection", "expprotect", "expprot"),
         name("protection_fall", "feather_falling", "fallprotection", "fallprotect", "fallprot"),
         name("protection_fire", "fire_protection", "fireprotect", "fireprot"),
         name("protection_projectile", "projectile_protection", "projectileprotect", "projectileprot"),
         name("quick_charge", "quick_charge"),
         name("riptide", "riptide"),
         name("silk_touch", "silk_touch", "silk"),
         name("soul_speed", "soul_speed"),
         name("sweeping_edge", "sweeping_edge", "sweeping"),
         name("swift_sneak", "swift_sneak", "sneak"),
         name("thorns", "thorns", "thorn"),
         name("vanishing_curse", "vanishing_curse", "vanishing", "curseofvanishing"),
         name("water_worker", "aqua_affinity"),
         name(null, "wind_burst")
   ));

   private EnchantmentNames() {
   }

   public static Enchantment getEnchantment(String requestedName) {
      for (EnchantmentName knownName : KNOWN_NAMES) {
         if (!knownName.matches(requestedName)) {
            continue;
         }

         String bukkitName = knownName.getBukkitName(USE_MODERN_ENCHANTMENT_NAMES);
         if (bukkitName == null) {
            continue;
         }

         Enchantment enchantment = Enchantment.getByName(bukkitName.toUpperCase());
         if (enchantment != null) {
            return enchantment;
         }
      }

      throw new IllegalArgumentException("Invalid enchantment name \"" + requestedName + "\"");
   }

   private static EnchantmentName name(String legacyName, String modernName, String... aliases) {
      return new EnchantmentName(legacyName, modernName, aliases);
   }
}


