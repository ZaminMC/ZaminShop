package net.zaminmc.zaminshop.model.enchantment;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class EnchantmentName {
   private final String legacyName;
   private final String modernName;
   private final List<String> aliases;

   public EnchantmentName(String legacyName, String modernName, String... aliases) {
      this.legacyName = legacyName;
      this.modernName = modernName;
      this.aliases = aliases == null ? Collections.emptyList() : Collections.unmodifiableList(Arrays.asList(aliases));
   }

   public String getNameBefore1_20_5() {
      return this.legacyName;
   }

   public String getNameSince1_20_5() {
      return this.modernName;
   }

   public List<String> getAliases() {
      return this.aliases;
   }

   public String getBukkitName(boolean useModernName) {
      return useModernName ? modernName : legacyName;
   }

   public boolean matches(String requestedName) {
      String normalizedRequest = normalize(requestedName);
      if (matchesName(normalizedRequest, legacyName) || matchesName(normalizedRequest, modernName)) {
         return true;
      }

      for (String alias : aliases) {
         if (normalize(alias).equals(normalizedRequest)) {
            return true;
         }
      }
      return false;
   }

   private static boolean matchesName(String normalizedRequest, String configuredName) {
      return configuredName != null && normalize(configuredName).equals(normalizedRequest);
   }

   static String normalize(String name) {
      return name == null ? "" : name.replace("_", "").replace("-", "").replace(" ", "").toLowerCase();
   }
}


