package net.zaminmc.zaminshop.platform.item;

import org.bukkit.Material;

public class ResolvedMaterial {
   private final Material material;
   private final short durability;
   private final String normalizedName;
   private final boolean aliasApplied;

   public ResolvedMaterial(Material material, short durability, String normalizedName, boolean aliasApplied) {
      this.material = material;
      this.durability = durability;
      this.normalizedName = normalizedName;
      this.aliasApplied = aliasApplied;
   }

   public Material getMaterial() {
      return this.material;
   }

   public short getDurability() {
      return this.durability;
   }

   public String getNormalizedName() {
      return this.normalizedName;
   }

   public boolean isAliasApplied() {
      return this.aliasApplied;
   }
}
