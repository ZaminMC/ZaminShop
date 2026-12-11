package net.zaminmc.zaminshop.hook.item;

import net.zaminmc.zaminshop.util.HookReflection;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class MythicMobsItemsItemProvider extends ItemProvider {
   private static final String MYTHIC_BUKKIT_CLASS = "io.lumine.mythic.bukkit.MythicBukkit";

   public MythicMobsItemsItemProvider() {
      super("MythicMobs");
      if (!HookReflection.isClassAvailable(MYTHIC_BUKKIT_CLASS)) {
         throw new IllegalStateException("MythicMobs API is not available");
      }
   }

   public boolean isValidItem(ItemStack itemStack) {
      Object itemManager = this.getItemManager();
      return itemManager != null && Boolean.TRUE.equals(HookReflection.invoke(itemManager, "isMythicItem", new Class[]{ItemStack.class}, itemStack));
   }

   public ItemStack loadItem(ConfigurationSection section) {
      Object mythicBukkit = this.getMythicBukkit();
      if (mythicBukkit == null) {
         return null;
      }

      if (section.isString("mythicMobs")) {
         return this.getMythicItemStack(mythicBukkit, section.getString("mythicMobs"));
      }
      if (!section.isConfigurationSection("mythicMobs")) {
         return null;
      }

      ConfigurationSection mythicSection = section.getConfigurationSection("mythicMobs");
      if (mythicSection == null) {
         return null;
      }
      if (mythicSection.isString("item")) {
         return this.getMythicItemStack(mythicBukkit, mythicSection.getString("item"));
      }
      if (mythicSection.isString("egg")) {
         return this.getMythicEggItem(mythicBukkit, mythicSection.getString("egg"));
      }
      if (mythicSection.isString("spawner")) {
         return this.getMythicSpawnerItem(mythicBukkit, mythicSection.getString("spawner"));
      }
      return null;
   }

   public boolean compare(ItemStack leftItem, ItemStack rightItem) {
      if (!this.isValidItem(leftItem) || !this.isValidItem(rightItem)) {
         return true;
      }

      Object itemManager = this.getItemManager();
      Object leftType = HookReflection.invoke(itemManager, "getMythicTypeFromItem", new Class[]{ItemStack.class}, leftItem);
      Object rightType = HookReflection.invoke(itemManager, "getMythicTypeFromItem", new Class[]{ItemStack.class}, rightItem);
      return leftType != null && leftType.equals(rightType);
   }

   private Object getMythicBukkit() {
      return HookReflection.invokeStatic(MYTHIC_BUKKIT_CLASS, "inst", new Class[0]);
   }

   private Object getItemManager() {
      return HookReflection.invoke(this.getMythicBukkit(), "getItemManager");
   }

   private ItemStack getMythicItemStack(Object mythicBukkit, String itemId) {
      Object itemStack = HookReflection.invoke(HookReflection.invoke(mythicBukkit, "getItemManager"), "getItemStack", new Class[]{String.class}, itemId);
      return itemStack instanceof ItemStack ? (ItemStack)itemStack : null;
   }

   private ItemStack getMythicEggItem(Object mythicBukkit, String mobId) {
      Object mythicMob = this.getMythicMob(mythicBukkit, mobId);
      if (mythicMob == null) {
         return null;
      }

      Object eggManager = HookReflection.invoke(HookReflection.invoke(mythicBukkit, "getMobManager"), "getEggManager");
      Object mythicEgg = HookReflection.invoke(eggManager, "createMythicEgg", new Class[]{mythicMob.getClass()}, mythicMob);
      Object itemStack = HookReflection.invoke(mythicEgg, "getItemStack");
      return itemStack instanceof ItemStack ? (ItemStack)itemStack : null;
   }

   private ItemStack getMythicSpawnerItem(Object mythicBukkit, String mobId) {
      Object mythicMob = this.getMythicMob(mythicBukkit, mobId);
      if (mythicMob == null) {
         return null;
      }

      Object entityType = HookReflection.invoke(mythicMob, "getEntityType");
      Object spawnerItem = HookReflection.invoke(HookReflection.invoke(mythicBukkit, "getSpawnerManager"), "getSpawnerItem", new Class[]{String.class}, String.valueOf(entityType));
      Object itemStack = HookReflection.unwrapOptional(spawnerItem);
      return itemStack instanceof ItemStack ? (ItemStack)itemStack : null;
   }

   private Object getMythicMob(Object mythicBukkit, String mobId) {
      Object mythicMob = HookReflection.invoke(HookReflection.invoke(mythicBukkit, "getMobManager"), "getMythicMob", new Class[]{String.class}, mobId);
      return HookReflection.unwrapOptional(mythicMob);
   }
}
