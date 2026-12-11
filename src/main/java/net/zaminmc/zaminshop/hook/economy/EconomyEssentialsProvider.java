package net.zaminmc.zaminshop.hook.economy;

import net.zaminmc.zaminshop.service.economy.EconomyProviderIds;
import net.zaminmc.zaminshop.util.Constants;
import net.zaminmc.zaminshop.util.HookReflection;
import java.math.BigDecimal;
import java.util.UUID;
import org.bukkit.entity.Player;

public final class EconomyEssentialsProvider extends EconomyProvider {
   private static final String ECONOMY_CLASS = "com.earth2me.essentials.api.Economy";
   private static final Class<?>[] UUID_BIG_DECIMAL = new Class[]{UUID.class, BigDecimal.class};
   private static final Class<?>[] STRING_BIG_DECIMAL = new Class[]{String.class, BigDecimal.class};
   private static final Class<?>[] UUID_ONLY = new Class[]{UUID.class};
   private static final Class<?>[] STRING_ONLY = new Class[]{String.class};
   private final AccessMode accessMode;
   private final String statusReason;

   public EconomyEssentialsProvider() {
      if (!HookReflection.isClassAvailable(ECONOMY_CLASS)) {
         throw new IllegalStateException("Essentials economy API is not available");
      }

      AccessMode resolvedMode = AccessMode.resolve();
      if (resolvedMode == null) {
         throw new IllegalStateException("Essentials economy API is installed but no safe UUID/String method set is available");
      }

      this.accessMode = resolvedMode;
      this.statusReason = "";
      this.currencyPrefix = "$";
   }

   @Override
   public String getName() {
      return Constants.PLUGIN_ESSENTIALS;
   }

   @Override
   public String getId() {
      return EconomyProviderIds.ESSENTIALS;
   }

   @Override
   public boolean supportsCurrency(String currencyId) {
      String normalized = EconomyProviderIds.normalize(currencyId);
      return normalized.isEmpty() || EconomyProviderIds.ESSENTIALS.equals(normalized);
   }

   @Override
   public boolean isReady() {
      return this.accessMode != null;
   }

   @Override
   public String explainStatus() {
      return this.statusReason;
   }

   @Override
   public double getBalance(Player player) {
      BigDecimal balance = this.accessMode.readBalance(player);
      return balance == null ? 0.0D : balance.doubleValue();
   }

   @Override
   protected void depositInternal(Player player, double amount) {
      if (!this.accessMode.deposit(player, BigDecimal.valueOf(amount))) {
         throw new IllegalStateException("Essentials rejected the deposit");
      }
   }

   @Override
   protected void withdrawInternal(Player player, double amount) {
      BigDecimal value = BigDecimal.valueOf(amount);
      if (!this.accessMode.hasEnough(player, value)) {
         throw new IllegalStateException("Essentials balance is insufficient");
      }
      if (!this.accessMode.withdraw(player, value)) {
         throw new IllegalStateException("Essentials rejected the withdrawal");
      }
   }

   private enum AccessMode {
      UUID_BIG {
         @Override
         BigDecimal readBalance(Player player) {
            return asBigDecimal(HookReflection.invokeStatic(ECONOMY_CLASS, "getMoneyExact", UUID_ONLY, player.getUniqueId()));
         }

         @Override
         boolean hasEnough(Player player, BigDecimal amount) {
            Object result = HookReflection.invokeStatic(ECONOMY_CLASS, "hasEnough", UUID_BIG_DECIMAL, player.getUniqueId(), amount);
            return Boolean.TRUE.equals(result);
         }

         @Override
         boolean deposit(Player player, BigDecimal amount) {
            Object result = HookReflection.invokeStatic(ECONOMY_CLASS, "add", UUID_BIG_DECIMAL, player.getUniqueId(), amount);
            return result == null || Boolean.TRUE.equals(result);
         }

         @Override
         boolean withdraw(Player player, BigDecimal amount) {
            Object result = HookReflection.invokeStatic(ECONOMY_CLASS, "subtract", UUID_BIG_DECIMAL, player.getUniqueId(), amount);
            return result == null || Boolean.TRUE.equals(result);
         }
      },
      STRING_BIG {
         @Override
         BigDecimal readBalance(Player player) {
            return asBigDecimal(HookReflection.invokeStatic(ECONOMY_CLASS, "getMoneyExact", STRING_ONLY, player.getName()));
         }

         @Override
         boolean hasEnough(Player player, BigDecimal amount) {
            Object result = HookReflection.invokeStatic(ECONOMY_CLASS, "hasEnough", STRING_BIG_DECIMAL, player.getName(), amount);
            return Boolean.TRUE.equals(result);
         }

         @Override
         boolean deposit(Player player, BigDecimal amount) {
            Object result = HookReflection.invokeStatic(ECONOMY_CLASS, "add", STRING_BIG_DECIMAL, player.getName(), amount);
            return result == null || Boolean.TRUE.equals(result);
         }

         @Override
         boolean withdraw(Player player, BigDecimal amount) {
            Object result = HookReflection.invokeStatic(ECONOMY_CLASS, "subtract", STRING_BIG_DECIMAL, player.getName(), amount);
            return result == null || Boolean.TRUE.equals(result);
         }
      };

      abstract BigDecimal readBalance(Player player);

      abstract boolean hasEnough(Player player, BigDecimal amount);

      abstract boolean deposit(Player player, BigDecimal amount);

      abstract boolean withdraw(Player player, BigDecimal amount);

      static AccessMode resolve() {
         if (hasMethod("getMoneyExact", UUID_ONLY) && hasMethod("add", UUID_BIG_DECIMAL) && hasMethod("subtract", UUID_BIG_DECIMAL) && hasMethod("hasEnough", UUID_BIG_DECIMAL)) {
            return UUID_BIG;
         }
         if (hasMethod("getMoneyExact", STRING_ONLY) && hasMethod("add", STRING_BIG_DECIMAL) && hasMethod("subtract", STRING_BIG_DECIMAL) && hasMethod("hasEnough", STRING_BIG_DECIMAL)) {
            return STRING_BIG;
         }
         return null;
      }

      private static boolean hasMethod(String name, Class<?>[] parameterTypes) {
         try {
            Class.forName(ECONOMY_CLASS).getMethod(name, parameterTypes);
            return true;
         } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            return false;
         }
      }

      private static BigDecimal asBigDecimal(Object value) {
         if (value instanceof BigDecimal) {
            return (BigDecimal)value;
         }
         if (value instanceof Number) {
            return BigDecimal.valueOf(((Number)value).doubleValue());
         }
         return null;
      }
   }
}
