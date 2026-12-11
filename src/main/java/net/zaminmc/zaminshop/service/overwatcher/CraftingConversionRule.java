package net.zaminmc.zaminshop.service.overwatcher;

import org.bukkit.Material;

final class CraftingConversionRule {
   private final Material sourceMaterial;
   private final int sourceAmount;
   private final Material resultMaterial;
   private final int resultAmount;

   CraftingConversionRule(Material sourceMaterial, int sourceAmount, Material resultMaterial, int resultAmount) {
      this.sourceMaterial = sourceMaterial;
      this.sourceAmount = sourceAmount;
      this.resultMaterial = resultMaterial;
      this.resultAmount = resultAmount;
   }

   Material getSourceMaterial() {
      return this.sourceMaterial;
   }

   int getSourceAmount() {
      return this.sourceAmount;
   }

   Material getResultMaterial() {
      return this.resultMaterial;
   }

   int getResultAmount() {
      return this.resultAmount;
   }
}
