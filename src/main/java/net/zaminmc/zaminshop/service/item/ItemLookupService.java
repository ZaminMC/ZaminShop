package net.zaminmc.zaminshop.service.item;

import net.zaminmc.zaminshop.platform.item.MaterialNameResolver;
import net.zaminmc.zaminshop.platform.item.MaterialDirectiveParser;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

public final class ItemLookupService {
   private final ItemManager itemManager;

   public ItemLookupService(ItemManager itemManager) {
      this.itemManager = itemManager;
   }

   public List<String> format(ItemStack itemStack) {
      if (itemStack == null) {
         return Collections.emptyList();
      }

      List<String> lines = new ArrayList<String>();
      String material = this.resolveMaterial(itemStack);
      lines.add("material: " + material);
      Integer customModelData = this.readCustomModelData(itemStack.getItemMeta());
      if (customModelData != null && !MaterialDirectiveParser.encodesCustomModelData(material)) {
         lines.add("custom-model-data: " + customModelData);
      }

      return lines;
   }

   private String resolveMaterial(ItemStack itemStack) {
      String customMaterial = this.itemManager == null ? null : this.itemManager.describeMaterial(itemStack);
      if (customMaterial != null && !customMaterial.trim().isEmpty()) {
         return customMaterial;
      }

      String headMaterial = this.describeHeadOwner(itemStack);
      if (headMaterial != null) {
         return headMaterial;
      }

      Material material = itemStack.getType();
      if (material == null) {
         return "AIR";
      }

      String described = MaterialNameResolver.describeModernMaterial(material, itemStack.getDurability());
      return described == null || described.trim().isEmpty() ? material.name() : described;
   }

   private String describeHeadOwner(ItemStack itemStack) {
      if (itemStack == null || !(itemStack.getItemMeta() instanceof SkullMeta)) {
         return null;
      }

      SkullMeta skullMeta = (SkullMeta)itemStack.getItemMeta();
      String owner = this.readHeadOwner(skullMeta);
      return owner == null || owner.trim().isEmpty() ? null : "head-" + owner;
   }

   private String readHeadOwner(SkullMeta skullMeta) {
      if (skullMeta == null) {
         return null;
      }

      try {
         Method hasOwner = skullMeta.getClass().getMethod("hasOwner");
         Object owned = hasOwner.invoke(skullMeta);
         if (owned instanceof Boolean && !((Boolean)owned).booleanValue()) {
            return null;
         }
      } catch (ReflectiveOperationException ignored) {
      }

      try {
         Method getOwningPlayer = skullMeta.getClass().getMethod("getOwningPlayer");
         Object owningPlayer = getOwningPlayer.invoke(skullMeta);
         if (owningPlayer != null) {
            Method getName = owningPlayer.getClass().getMethod("getName");
            Object name = getName.invoke(owningPlayer);
            if (name instanceof String && !((String)name).trim().isEmpty()) {
               return (String)name;
            }
         }
      } catch (ReflectiveOperationException ignored) {
      }

      try {
         Method getOwner = skullMeta.getClass().getMethod("getOwner");
         Object owner = getOwner.invoke(skullMeta);
         return owner instanceof String && !((String)owner).trim().isEmpty() ? (String)owner : null;
      } catch (ReflectiveOperationException ignored) {
         return null;
      }
   }

   private Integer readCustomModelData(ItemMeta itemMeta) {
      if (itemMeta == null) {
         return null;
      }

      try {
         Method hasMethod = ItemMeta.class.getMethod("hasCustomModelData");
         if (!(Boolean)hasMethod.invoke(itemMeta)) {
            return null;
         }

         Method getMethod = ItemMeta.class.getMethod("getCustomModelData");
         Object modelData = getMethod.invoke(itemMeta);
         return modelData instanceof Integer ? (Integer)modelData : null;
      } catch (ReflectiveOperationException ignored) {
         return null;
      }
   }
}
