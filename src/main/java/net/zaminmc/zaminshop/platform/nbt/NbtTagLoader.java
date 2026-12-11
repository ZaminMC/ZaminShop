package net.zaminmc.zaminshop.platform.nbt;

import net.zaminmc.zaminshop.exception.item.nbt.InvalidNbtTagTypeException;
import net.zaminmc.zaminshop.exception.item.nbt.InvalidNbtTagValueException;
import net.zaminmc.zaminshop.exception.item.nbt.MissingNbtTagKeyException;
import net.zaminmc.zaminshop.exception.item.nbt.MissingNbtTagValueException;
import net.zaminmc.zaminshop.exception.item.nbt.NbtTagSetException;
import net.zaminmc.zaminshop.util.NumberUtils;
import de.tr7zw.changeme.nbtapi.NBT;
import de.tr7zw.changeme.nbtapi.NBTCompound;
import de.tr7zw.changeme.nbtapi.NbtApiException;
import de.tr7zw.changeme.nbtapi.iface.ReadWriteNBT;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class NbtTagLoader {
   private static final String MINECRAFT_PREFIX = "minecraft:";

   public static void loadNbt(NBTCompound rootCompound, String compoundKey, ConfigurationSection tagsSection) {
      for(String tagId : tagsSection.getKeys(false)) {
         loadNbtTag(rootCompound, compoundKey, tagsSection, tagId);
      }
   }

   private static void loadNbtTag(NBTCompound rootCompound, String compoundKey, ConfigurationSection tagsSection, String tagId) {
      NBTCompound targetCompound = compoundKey == null ? rootCompound : rootCompound.getCompound(compoundKey);
      ConfigurationSection tagSection = tagsSection.getConfigurationSection(tagId);
      NbtTagType tagType = readTagType(tagSection);
      String key = readTagKey(tagSection);
      String valuePath = tagType.getValuePath();
      ensureValuePresent(tagSection, valuePath);
      String rawValue = tagSection.getString(valuePath);

      try {
         switch (tagType) {
            case BYTE:
               targetCompound.setByte(key, Byte.valueOf(rawValue));
               break;
            case SHORT:
               targetCompound.setShort(key, Short.valueOf(rawValue));
               break;
            case INT:
               targetCompound.setInteger(key, Integer.valueOf(rawValue));
               break;
            case LONG:
               targetCompound.setLong(key, Long.valueOf(rawValue));
               break;
            case FLOAT:
               targetCompound.setFloat(key, Float.valueOf(rawValue));
               break;
            case DOUBLE:
               targetCompound.setDouble(key, Double.valueOf(rawValue));
               break;
            case BYTE_ARRAY:
               targetCompound.setByteArray(key, rawValue.getBytes());
               break;
            case STRING:
               targetCompound.setString(key, rawValue);
               break;
            case STRING_ARRAY:
               targetCompound.addCompound(key);
               targetCompound.getStringList(key).addAll(tagSection.getStringList(valuePath));
               break;
            case COMPOUND:
               targetCompound.addCompound(key);
               ConfigurationSection nestedSection = tagSection.getConfigurationSection(valuePath);
               if (nestedSection != null) {
                  loadNbt(targetCompound, key, nestedSection);
               }
               break;
            case INT_ARRAY:
               targetCompound.setIntArray(key, NumberUtils.toIntArray(rawValue));
               break;
            default:
               break;
         }
      } catch (NullPointerException | IllegalArgumentException exception) {
         throw new InvalidNbtTagValueException();
      } catch (NbtApiException exception) {
         throw new NbtTagSetException();
      }
   }

   public static void loadNbtSincev1_20_5(ItemStack itemStack, ConfigurationSection tagsSection) {
      if (itemStack == null || tagsSection == null) {
         return;
      }

      NBT.modifyComponents(itemStack, (Consumer<ReadWriteNBT>)components -> {
         for(String tagId : tagsSection.getKeys(false)) {
            try {
               loadComponentTag(components, tagsSection, tagId);
            } catch (RuntimeException exception) {
               Bukkit.getLogger().log(Level.WARNING, "[ZaminShop] Failed to apply item component NBT tag '" + tagId + "'.", exception);
            }
         }
      });
   }

   private static void loadComponentTag(ReadWriteNBT components, ConfigurationSection tagsSection, String tagId) {
      ConfigurationSection tagSection = tagsSection.getConfigurationSection(tagId);
      if (tagSection == null) {
         return;
      }

      NbtTagType tagType = readTagType(tagSection);
      String key = MINECRAFT_PREFIX + readTagKey(tagSection);
      String valuePath = tagType.getValuePath();
      ensureValuePresent(tagSection, valuePath);

      try {
         switch (tagType) {
            case BYTE:
               components.setByte(key, Byte.valueOf(tagSection.getString(valuePath)));
               break;
            case SHORT:
               components.setShort(key, Short.valueOf(tagSection.getString(valuePath)));
               break;
            case INT:
               components.setInteger(key, Integer.valueOf(tagSection.getString(valuePath)));
               break;
            case LONG:
               components.setLong(key, Long.valueOf(tagSection.getString(valuePath)));
               break;
            case FLOAT:
               components.setFloat(key, Float.valueOf(tagSection.getString(valuePath)));
               break;
            case DOUBLE:
               components.setDouble(key, Double.valueOf(tagSection.getString(valuePath)));
               break;
            case STRING:
               components.setString(key, tagSection.getString(valuePath));
               break;
            case STRING_ARRAY:
               List<String> values = tagSection.getStringList(valuePath);
               components.getStringList(key).addAll(values);
               break;
            case COMPOUND:
               loadNestedComponentTags(components, tagSection.getConfigurationSection(valuePath));
               break;
            case INT_ARRAY:
               components.setIntArray(key, NumberUtils.toIntArray(tagSection.getString(valuePath)));
               break;
            case BYTE_ARRAY:
            default:
               break;
         }
      } catch (NullPointerException | IllegalArgumentException exception) {
         throw new InvalidNbtTagValueException();
      }
   }

   private static void loadNestedComponentTags(ReadWriteNBT components, ConfigurationSection nestedSection) {
      if (nestedSection == null) {
         return;
      }

      for(String nestedTagId : nestedSection.getKeys(false)) {
         try {
            loadComponentTag(components, nestedSection, nestedTagId);
         } catch (RuntimeException exception) {
            Bukkit.getLogger().log(Level.WARNING, "[ZaminShop] Failed to apply nested item component NBT tag '" + nestedTagId + "'.", exception);
         }
      }
   }

   private static NbtTagType readTagType(ConfigurationSection tagSection) {
      String rawType = tagSection == null ? null : tagSection.getString("type");
      if (rawType == null) {
         throw new InvalidNbtTagTypeException();
      }

      try {
         return NbtTagType.valueOf(rawType.toUpperCase());
      } catch (IllegalArgumentException exception) {
         throw new InvalidNbtTagTypeException();
      }
   }

   private static String readTagKey(ConfigurationSection tagSection) {
      String key = tagSection == null ? null : tagSection.getString("key");
      if (key == null) {
         throw new MissingNbtTagKeyException();
      }
      return key;
   }

   private static void ensureValuePresent(ConfigurationSection tagSection, String valuePath) {
      if (tagSection == null || tagSection.get(valuePath) == null) {
         throw new MissingNbtTagValueException();
      }
   }
}
