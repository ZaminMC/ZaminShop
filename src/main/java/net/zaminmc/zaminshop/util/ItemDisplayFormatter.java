package net.zaminmc.zaminshop.util;

import com.google.gson.JsonSyntaxException;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.platform.item.MaterialNameResolver;
import java.util.Collections;
import java.util.Map;
import java.util.function.Function;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.chat.ComponentSerializer;
import org.apache.commons.lang.WordUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import de.tr7zw.changeme.nbtapi.NBT;
import de.tr7zw.changeme.nbtapi.NBTItem;
import de.tr7zw.changeme.nbtapi.NBTType;
import de.tr7zw.changeme.nbtapi.iface.ReadableNBT;

public final class ItemDisplayFormatter {
   private ItemDisplayFormatter() {
   }

   public static ItemStack applyViewerPlaceholders(Player player, ItemStack itemStack) {
      return applyViewerPlaceholders(player, itemStack, Collections.emptyMap());
   }

   public static ItemStack applyViewerPlaceholders(Player player, ItemStack itemStack, Map<String, String> placeholders) {
      if (itemStack == null) {
         return null;
      }

      ItemStack renderedItem = itemStack.clone();
      if (renderedItem.getType() == Material.AIR) {
         return renderedItem;
      }

      ItemMeta itemMeta = renderedItem.getItemMeta();
      if (itemMeta != null) {
         if (itemMeta.hasDisplayName()) {
            itemMeta.setDisplayName(ChatUtils.fixColors(PlaceholderUtils.apply(player, itemMeta.getDisplayName(), placeholders)));
         }
         if (itemMeta.hasLore()) {
            itemMeta.setLore(ChatUtils.fixColors(PlaceholderUtils.apply(player, itemMeta.getLore(), placeholders)));
         }
         renderedItem.setItemMeta(itemMeta);
      }

      return applyDynamicSkullOwner(player, renderedItem, placeholders);
   }

   public static String formatItemName(ItemStack itemStack, Player player) {
      if (itemStack == null || itemStack.getType() == null || itemStack.getType() == Material.AIR) {
         return "Unknown item";
      }
      // One meta read instead of three: this runs per shop item on every render.
      org.bukkit.inventory.meta.ItemMeta meta = itemStack.getItemMeta();
      if (meta != null && meta.hasDisplayName()) {
         return meta.getDisplayName();
      }

      String componentName = readComponentItemName(itemStack);
      if (componentName != null) {
         return componentName;
      }

      String normalizedMaterialName = MaterialNameResolver.describeModernMaterial(itemStack.getType(), itemStack.getDurability());
      if (normalizedMaterialName != null) {
         String friendlyName = normalizedMaterialName.toLowerCase().replace("_", " ");
         return Settings.capitalizeItemNames ? WordUtils.capitalize(friendlyName) : friendlyName;
      }

      String itemName = ZaminShopPlugin.getInstance().enableLanguage()
            ? ZaminShopPlugin.getInstance().getLanguageProvider().getItemName(itemStack, player)
            : itemStack.getType().toString().toLowerCase().replace("_", " ");
      return Settings.capitalizeItemNames ? WordUtils.capitalize(itemName) : itemName;
   }

   private static String readComponentItemName(ItemStack itemStack) {
      if (!NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_21)
            && (!NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_20) || !NmsUtils.isNmsReleaseVersionAtLeast(4))) {
         return null;
      }

      ItemStack singleItem = itemStack.clone();
      singleItem.setAmount(1);
      return NBT.getComponents(singleItem, (Function<ReadableNBT, String>) readableNbt -> {
         BaseComponent[] components = null;
         if (readableNbt.hasTag("minecraft:item_name", NBTType.NBTTagCompound)) {
            components = ComponentSerializer.parse(readableNbt.getCompound("minecraft:item_name").toString());
         } else if (readableNbt.hasTag("minecraft:item_name", NBTType.NBTTagString)) {
            try {
               components = ComponentSerializer.parse(readableNbt.getString("minecraft:item_name"));
            } catch (JsonSyntaxException exception) {
               return readableNbt.getString("minecraft:item_name");
            }
         }

         return components != null && components.length > 0 ? components[0].toLegacyText() : null;
      });
   }

   private static ItemStack applyDynamicSkullOwner(Player player, ItemStack itemStack, Map<String, String> placeholders) {
      if (!ItemMetadataService.isPlayerHead(itemStack)) {
         return itemStack;
      }

      String skullOwnerTemplate = getDynamicSkullOwnerTemplate(itemStack);
      if (org.apache.commons.lang.StringUtils.isEmpty(skullOwnerTemplate)) {
         return itemStack;
      }

      String resolvedSkullOwner = PlaceholderUtils.apply(player, skullOwnerTemplate, placeholders);
      if (org.apache.commons.lang.StringUtils.isEmpty(resolvedSkullOwner) || resolvedSkullOwner.contains("%")) {
         return itemStack;
      }

      try {
         SkullMeta skullMeta = (SkullMeta) itemStack.getItemMeta();
         if (skullMeta == null) {
            return itemStack;
         }
         skullMeta.setOwner(resolvedSkullOwner);
         itemStack.setItemMeta(skullMeta);
         return itemStack;
      } catch (Exception ignored) {
         return itemStack;
      }
   }

   private static String getDynamicSkullOwnerTemplate(ItemStack itemStack) {
      try {
         NBTItem nbtItem = new NBTItem(itemStack);
         return nbtItem.hasKey(Constants.NBT_KEY_DYNAMIC_SKULL_OWNER)
               ? nbtItem.getString(Constants.NBT_KEY_DYNAMIC_SKULL_OWNER)
               : null;
      } catch (Exception ignored) {
         return null;
      }
   }
}
