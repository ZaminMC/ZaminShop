package net.zaminmc.zaminshop.config.settings;

public final class ItemMatchingSettings {
   private final boolean defaultCompareMeta;
   private final boolean defaultStripItemMeta;
   private final boolean defaultCompareModel;
   private final boolean defaultCompareDamage;
   private final boolean defaultCompareNbt;
   private final boolean defaultCompareRepairCost;
   private final boolean enforceDefaultStackSize;
   private final boolean disableUnsafeEnchantmentCheck;
   private final boolean limitEnchantmentLevelDiff;
   private final boolean allowEnchantmentLevelIncrease;
   private final int maxEnchantments;

   public ItemMatchingSettings(
      boolean defaultCompareMeta,
      boolean defaultStripItemMeta,
      boolean defaultCompareModel,
      boolean defaultCompareDamage,
      boolean defaultCompareNbt,
      boolean defaultCompareRepairCost,
      boolean enforceDefaultStackSize,
      boolean disableUnsafeEnchantmentCheck,
      boolean limitEnchantmentLevelDiff,
      boolean allowEnchantmentLevelIncrease,
      int maxEnchantments
   ) {
      this.defaultCompareMeta = defaultCompareMeta;
      this.defaultStripItemMeta = defaultStripItemMeta;
      this.defaultCompareModel = defaultCompareModel;
      this.defaultCompareDamage = defaultCompareDamage;
      this.defaultCompareNbt = defaultCompareNbt;
      this.defaultCompareRepairCost = defaultCompareRepairCost;
      this.enforceDefaultStackSize = enforceDefaultStackSize;
      this.disableUnsafeEnchantmentCheck = disableUnsafeEnchantmentCheck;
      this.limitEnchantmentLevelDiff = limitEnchantmentLevelDiff;
      this.allowEnchantmentLevelIncrease = allowEnchantmentLevelIncrease;
      this.maxEnchantments = maxEnchantments;
   }

   public boolean isDefaultCompareMeta() {
      return this.defaultCompareMeta;
   }

   public boolean isDefaultStripItemMeta() {
      return this.defaultStripItemMeta;
   }

   public boolean isDefaultCompareModel() {
      return this.defaultCompareModel;
   }

   public boolean isDefaultCompareDamage() {
      return this.defaultCompareDamage;
   }

   public boolean isDefaultCompareNbt() {
      return this.defaultCompareNbt;
   }

   public boolean isDefaultCompareRepairCost() {
      return this.defaultCompareRepairCost;
   }

   public boolean isEnforceDefaultStackSize() {
      return this.enforceDefaultStackSize;
   }

   public boolean isDisableUnsafeEnchantmentCheck() {
      return this.disableUnsafeEnchantmentCheck;
   }

   public boolean isLimitEnchantmentLevelDiff() {
      return this.limitEnchantmentLevelDiff;
   }

   public boolean isAllowEnchantmentLevelIncrease() {
      return this.allowEnchantmentLevelIncrease;
   }

   public int getMaxEnchantments() {
      return this.maxEnchantments;
   }
}
