package net.zaminmc.zaminshop.platform.item;

import com.google.common.collect.ImmutableMultimap;
import net.zaminmc.zaminshop.config.canonical.CanonicalItemSpec;
import net.zaminmc.zaminshop.config.canonical.CompatibilityWarning;
import net.zaminmc.zaminshop.exception.item.InvalidItemFlagException;
import net.zaminmc.zaminshop.exception.item.InvalidMaterialException;
import net.zaminmc.zaminshop.exception.item.InvalidModelException;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import net.zaminmc.zaminshop.platform.text.ColorResolver;
import net.zaminmc.zaminshop.util.ChatUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class ItemStackCompiler {
   private final ServerCapabilities capabilities;
   private final ItemRuntimeSupport runtimeSupport;

   public ItemStackCompiler(ServerCapabilities capabilities) {
      this.capabilities = capabilities;
      this.runtimeSupport = new ItemRuntimeSupport(capabilities);
   }

   public CompiledItemStack compile(CanonicalItemSpec spec, String path) {
      List<CompatibilityWarning> warnings = new ArrayList<>();
      ColorResolver colorResolver = new ColorResolver(this.capabilities);
      ResolvedMaterial resolvedMaterial = MaterialNameResolver.resolve(spec.getMaterial(), spec.getDamage());
      ItemStack itemStack = new ItemStack(resolvedMaterial.getMaterial(), spec.getQuantity(), resolvedMaterial.getDurability());
      ItemMeta itemMeta = itemStack.getItemMeta();
      if (itemMeta != null) {
         if (StringUtils.isNotEmpty(spec.getName())) {
            itemMeta.setDisplayName(ChatUtils.fixColors(colorResolver.resolve(spec.getName())));
         }

         if (!spec.getLore().isEmpty()) {
            List<String> lore = new ArrayList<>();
            for(String line : spec.getLore()) {
               lore.add(colorResolver.resolve(line));
            }

            itemMeta.setLore(ChatUtils.fixColors(lore));
         }

         this.applyFlags(itemMeta, spec, path);
         this.applyCustomModelData(itemMeta, spec, path, warnings);
         itemStack.setItemMeta(itemMeta);
      }

      if (spec.isGlow() && itemStack.getEnchantments().isEmpty()) {
         Enchantment enchantment = itemStack.getType().name().contains("ROD") ? Enchantment.SILK_TOUCH : Enchantment.LURE;
         itemStack.addUnsafeEnchantment(enchantment, 1);
         ItemMeta glowMeta = itemStack.getItemMeta();
         if (glowMeta != null) {
            glowMeta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            itemStack.setItemMeta(glowMeta);
         }
      }

      return new CompiledItemStack(itemStack, warnings);
   }

   private void applyFlags(ItemMeta itemMeta, CanonicalItemSpec spec, String path) {
      if (spec.getFlags().isEmpty()) {
         return;
      }

      List<ItemFlag> itemFlags = new ArrayList<>();
      for(String flag : spec.getFlags()) {
         try {
            itemFlags.add(ItemFlag.valueOf(flag.toUpperCase(Locale.ROOT)));
         } catch (IllegalArgumentException exception) {
            throw new InvalidItemFlagException();
         }
      }

      itemMeta.addItemFlags(itemFlags.toArray(new ItemFlag[0]));
      // Clearing attribute modifiers keeps the item visually honest once HIDE_ATTRIBUTES is requested.
      if (itemFlags.contains(ItemFlag.HIDE_ATTRIBUTES) && this.runtimeSupport.supportsAttributeModifierReset()) {
         itemMeta.setAttributeModifiers(ImmutableMultimap.of());
      }
   }

   private void applyCustomModelData(ItemMeta itemMeta, CanonicalItemSpec spec, String path, List<CompatibilityWarning> warnings) {
      if (spec.getCustomModelData() == null) {
         return;
      }

      if (!this.capabilities.supportsCustomModelData()) {
         warnings.add(new CompatibilityWarning(path + ".model", "ignored custom model data on this server version"));
         return;
      }

      try {
         itemMeta.setCustomModelData(Integer.parseInt(spec.getCustomModelData()));
      } catch (NumberFormatException exception) {
         throw new InvalidModelException();
      }
   }
}
