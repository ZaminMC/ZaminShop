package net.zaminmc.zaminshop.service.economy;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class EconomyProviderIds {
   public static final String VAULT = "vault";
   public static final String ESSENTIALS = "essentials";
   public static final String ZAMIN_BALANCE = "zaminbalance";
   public static final String PLAYER_POINTS = "playerpoints";
   public static final String EXCELLENT_ECONOMY = "excellenteconomy";
   public static final String GEMS_ECONOMY = "gemseconomy";
   public static final String TOKEN_MANAGER = "tokenmanager";
   public static final String VOTING_PLUGIN = "votingplugin";
   public static final String MYSQL_TOKENS = "mysql-tokens";
   public static final String TOKEN_ENCHANT = "tokenenchant";
   public static final String ITEM = "item";
   public static final String EXP = "exp";
   public static final String EXP_LEVELS = "exp_levels";
   public static final List<String> DEFAULT_PRIORITY = Collections.unmodifiableList(
      Arrays.asList(
         VAULT,
         ESSENTIALS,
         PLAYER_POINTS,
         EXCELLENT_ECONOMY,
         GEMS_ECONOMY,
         TOKEN_MANAGER,
         VOTING_PLUGIN,
         MYSQL_TOKENS,
         TOKEN_ENCHANT,
         ITEM,
         EXP,
         EXP_LEVELS
      )
   );
   private static final Map<String, EconomyType> KNOWN_PROVIDER_TYPES;

   static {
      Map<String, EconomyType> knownProviderTypes = new LinkedHashMap<String, EconomyType>();
      knownProviderTypes.put(VAULT, EconomyType.VAULT);
      knownProviderTypes.put(ESSENTIALS, EconomyType.ESSENTIALS);
      knownProviderTypes.put(ZAMIN_BALANCE, EconomyType.INTERNAL);
      knownProviderTypes.put(PLAYER_POINTS, EconomyType.PLAYER_POINTS);
      knownProviderTypes.put(EXCELLENT_ECONOMY, EconomyType.EXCELLENT_ECONOMY);
      knownProviderTypes.put(GEMS_ECONOMY, EconomyType.GEMS_ECONOMY);
      knownProviderTypes.put(TOKEN_MANAGER, EconomyType.TOKEN_MANAGER);
      knownProviderTypes.put(VOTING_PLUGIN, EconomyType.VOTING_PLUGIN);
      knownProviderTypes.put(MYSQL_TOKENS, EconomyType.MYSQL_TOKENS);
      knownProviderTypes.put(TOKEN_ENCHANT, EconomyType.TOKEN_ENCHANT);
      knownProviderTypes.put(ITEM, EconomyType.ITEM);
      knownProviderTypes.put(EXP, EconomyType.EXP);
      knownProviderTypes.put(EXP_LEVELS, EconomyType.EXP_LEVELS);
      KNOWN_PROVIDER_TYPES = Collections.unmodifiableMap(knownProviderTypes);
   }

   private EconomyProviderIds() {
   }

   public static String normalize(String providerId) {
      if (providerId == null) {
         return "";
      }

      String normalized = providerId.trim().toLowerCase(Locale.ROOT);
      if (normalized.isEmpty()) {
         return "";
      }
      if ("internal".equals(normalized) || "zamin_balance".equals(normalized) || "zamin-balance".equals(normalized)) {
         return ZAMIN_BALANCE;
      }
      if ("essentialsx".equals(normalized) || "essentials".equals(normalized)) {
         return ESSENTIALS;
      }
      if ("exp-levels".equals(normalized) || "exp_levels".equals(normalized) || "exp-level".equals(normalized)) {
         return EXP_LEVELS;
      }
      return normalized.replace(' ', '-');
   }

   public static boolean isKnown(String providerId) {
      return KNOWN_PROVIDER_TYPES.containsKey(normalize(providerId));
   }

   public static EconomyType typeFor(String providerId) {
      return KNOWN_PROVIDER_TYPES.get(normalize(providerId));
   }
}
