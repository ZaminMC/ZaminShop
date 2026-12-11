package net.zaminmc.zaminshop.service.economy;

import java.util.Locale;

public enum EconomyType {
   CUSTOM,
   ESSENTIALS,
   EXP,
   EXP_LEVELS,
   EXCELLENT_ECONOMY,
   GEMS_ECONOMY,
   INTERNAL,
   ITEM,
   MYSQL_TOKENS,
   PLAYER_POINTS,
   TOKEN_ENCHANT,
   TOKEN_MANAGER,
   VAULT,
   VOTING_PLUGIN;

   public static EconomyType parse(String rawType) {
      if (rawType == null) {
         return null;
      }

      try {
         return valueOf(rawType.trim().toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException exception) {
         return null;
      }
   }
}
