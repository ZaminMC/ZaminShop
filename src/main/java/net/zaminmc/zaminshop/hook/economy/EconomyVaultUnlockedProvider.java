package net.zaminmc.zaminshop.hook.economy;

import net.zaminmc.zaminshop.service.economy.EconomyProviderIds;
import net.zaminmc.zaminshop.util.Constants;
import net.zaminmc.zaminshop.util.HookReflection;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.UUID;
import org.bukkit.entity.Player;

public final class EconomyVaultUnlockedProvider extends EconomyProvider {
   private static final String ECONOMY_CLASS = "net.milkbowl.vault2.economy.Economy";
   private static final String RESPONSE_CLASS = "net.milkbowl.vault2.economy.EconomyResponse";
   private static final Class<?>[] UUID_ONLY = new Class[]{UUID.class};
   private static final Class<?>[] UUID_BIG_DECIMAL = new Class[]{UUID.class, BigDecimal.class};
   private final Object economy;

   public EconomyVaultUnlockedProvider(Object economy) {
      if (economy == null) {
         throw new IllegalArgumentException("economy cannot be null");
      }
      this.economy = economy;
      this.currencyPrefix = "$";
   }

   @Override
   public String getName() {
      return Constants.PLUGIN_VAULT_UNLOCKED;
   }

   @Override
   public String getId() {
      return EconomyProviderIds.VAULT;
   }

   @Override
   public double getBalance(Player player) {
      if (player == null) {
         return 0.0D;
      }

      Object value = HookReflection.invoke(this.economy, "getBalance", UUID_ONLY, player.getUniqueId());
      if (value instanceof BigDecimal) {
         return ((BigDecimal)value).doubleValue();
      }
      if (value instanceof Number) {
         return ((Number)value).doubleValue();
      }
      return 0.0D;
   }

   @Override
   public EconomyTransactionResult deposit(Player player, double amount) {
      return this.execute(player, amount, "depositPlayer");
   }

   @Override
   public EconomyTransactionResult withdraw(Player player, double amount) {
      return this.execute(player, amount, "withdrawPlayer");
   }

   @Override
   protected void depositInternal(Player player, double amount) {
   }

   @Override
   protected void withdrawInternal(Player player, double amount) {
   }

   private EconomyTransactionResult execute(Player player, double amount, String methodName) {
      if (player == null) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, "player is null");
      }
      if (!Double.isFinite(amount) || amount < 0.0D) {
         double balance = this.getBalance(player);
         return EconomyTransactionResult.failure(balance, balance, amount, methodName + " amount is invalid");
      }

      double balanceBefore = this.getBalance(player);
      Object response;
      try {
         response = HookReflection.invoke(this.economy, methodName, UUID_BIG_DECIMAL, player.getUniqueId(), BigDecimal.valueOf(amount));
      } catch (RuntimeException | LinkageError exception) {
         return EconomyTransactionResult.failure(balanceBefore, this.getBalance(player), amount, methodName + " threw an exception", exception);
      }

      if (this.transactionSucceeded(response)) {
         return EconomyTransactionResult.success(balanceBefore, this.getBalance(player), amount);
      }

      return EconomyTransactionResult.failure(balanceBefore, this.getBalance(player), amount, this.responseError(response, methodName + " failed"));
   }

   private boolean transactionSucceeded(Object response) {
      Object success = HookReflection.invoke(response, "transactionSuccess", new Class[0]);
      return Boolean.TRUE.equals(success);
   }

   private String responseError(Object response, String fallback) {
      if (response == null) {
         return fallback;
      }

      Object error = HookReflection.invoke(response, "getErrorMessage", new Class[0]);
      if (error != null) {
         return String.valueOf(error);
      }

      try {
         Field field = this.findField(response.getClass(), "errorMessage");
         if (field != null) {
            field.setAccessible(true);
            Object value = field.get(response);
            if (value != null) {
               return String.valueOf(value);
            }
         }
      } catch (IllegalAccessException | RuntimeException ignored) {
      }

      return fallback;
   }

   private Field findField(Class<?> type, String name) {
      if (type == null || !HookReflection.isClassAvailable(RESPONSE_CLASS)) {
         return null;
      }

      try {
         return type.getField(name);
      } catch (NoSuchFieldException ignored) {
      }

      try {
         return type.getDeclaredField(name);
      } catch (NoSuchFieldException ignored) {
      }

      return null;
   }
}
