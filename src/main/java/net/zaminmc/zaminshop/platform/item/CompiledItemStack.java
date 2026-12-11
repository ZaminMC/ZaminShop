package net.zaminmc.zaminshop.platform.item;

import net.zaminmc.zaminshop.config.canonical.CompatibilityWarning;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.bukkit.inventory.ItemStack;

public class CompiledItemStack {
   private final ItemStack itemStack;
   private final List<CompatibilityWarning> warnings;

   public CompiledItemStack(ItemStack itemStack, List<CompatibilityWarning> warnings) {
      this.itemStack = itemStack;
      this.warnings = warnings == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(warnings));
   }

   public ItemStack getItemStack() {
      return this.itemStack;
   }

   public List<CompatibilityWarning> getWarnings() {
      return this.warnings;
   }
}
