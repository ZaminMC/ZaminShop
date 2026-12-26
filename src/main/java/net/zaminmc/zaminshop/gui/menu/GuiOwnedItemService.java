package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import de.tr7zw.changeme.nbtapi.NBTItem;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class GuiOwnedItemService {
   private static final String TAG_PREFIX = "zs$";
   private static final String TAG_RUNTIME = TAG_PREFIX + "rt";
   private static final String TAG_TYPE = TAG_PREFIX + "tp";
   private static final String TAG_MENU = TAG_PREFIX + "mn";
   private static final String TAG_ROLE = TAG_PREFIX + "rl";
   private static final String TAG_SLOT = TAG_PREFIX + "sl";
   private static final String TAG_SIGNATURE = TAG_PREFIX + "sg";
   private static final String TYPE_VALUE = "gui";
   private final ZaminShopPlugin plugin;
   private final String runtimeNonce;
   private final String runtimeSalt;
   private final Method itemMetaGetter;
   private final Method itemMetaSetter;
   private final Method persistentDataContainerGetter;
   private final Method persistentDataSet;
   private final Method persistentDataHas;
   private final Method persistentDataGet;
   private final Object persistentDataTypeString;
   private final Object runtimeKey;
   private final Object typeKey;
   private final Object menuKey;
   private final Object roleKey;
   private final Object slotKey;
   private final Object signatureKey;
   private final boolean persistentDataAvailable;
   private boolean markerFailureLogged;

   public GuiOwnedItemService(ZaminShopPlugin plugin) {
      this.plugin = plugin;
      this.runtimeNonce = randomToken();
      this.runtimeSalt = randomToken();
      Method resolvedItemMetaGetter = null;
      Method resolvedItemMetaSetter = null;
      Method resolvedContainerGetter = null;
      Method resolvedSet = null;
      Method resolvedHas = null;
      Method resolvedGet = null;
      Object resolvedTypeString = null;
      Object resolvedRuntimeKey = null;
      Object resolvedTypeKey = null;
      Object resolvedMenuKey = null;
      Object resolvedRoleKey = null;
      Object resolvedSlotKey = null;
      Object resolvedSignatureKey = null;

      try {
         resolvedItemMetaGetter = ItemStack.class.getMethod("getItemMeta");
         resolvedItemMetaSetter = ItemStack.class.getMethod("setItemMeta", Class.forName("org.bukkit.inventory.meta.ItemMeta"));
         Class<?> namespacedKeyClass = Class.forName("org.bukkit.NamespacedKey");
         Class<?> persistentDataTypeClass = Class.forName("org.bukkit.persistence.PersistentDataType");
         Constructor<?> namespacedKeyConstructor = namespacedKeyClass.getConstructor(org.bukkit.plugin.Plugin.class, String.class);
         Class<?> itemMetaClass = Class.forName("org.bukkit.inventory.meta.ItemMeta");
         Method getPersistentDataContainer = itemMetaClass.getMethod("getPersistentDataContainer");
         Class<?> persistentDataContainerClass = Class.forName("org.bukkit.persistence.PersistentDataContainer");
         Method set = persistentDataContainerClass.getMethod("set", namespacedKeyClass, persistentDataTypeClass, Object.class);
         Method has = persistentDataContainerClass.getMethod("has", namespacedKeyClass, persistentDataTypeClass);
         Method get = persistentDataContainerClass.getMethod("get", namespacedKeyClass, persistentDataTypeClass);
         Object stringType = persistentDataTypeClass.getField("STRING").get(null);
         if (plugin != null) {
            resolvedRuntimeKey = namespacedKeyConstructor.newInstance(plugin, "rt");
            resolvedTypeKey = namespacedKeyConstructor.newInstance(plugin, "tp");
            resolvedMenuKey = namespacedKeyConstructor.newInstance(plugin, "mn");
            resolvedRoleKey = namespacedKeyConstructor.newInstance(plugin, "rl");
            resolvedSlotKey = namespacedKeyConstructor.newInstance(plugin, "sl");
            resolvedSignatureKey = namespacedKeyConstructor.newInstance(plugin, "sg");
         }

         resolvedTypeString = stringType;
         resolvedContainerGetter = getPersistentDataContainer;
         resolvedSet = set;
         resolvedHas = has;
         resolvedGet = get;
      } catch (Throwable ignored) {
      }

      this.itemMetaGetter = resolvedItemMetaGetter;
      this.itemMetaSetter = resolvedItemMetaSetter;
      this.persistentDataContainerGetter = resolvedContainerGetter;
      this.persistentDataSet = resolvedSet;
      this.persistentDataHas = resolvedHas;
      this.persistentDataGet = resolvedGet;
      this.persistentDataTypeString = resolvedTypeString;
      this.runtimeKey = resolvedRuntimeKey;
      this.typeKey = resolvedTypeKey;
      this.menuKey = resolvedMenuKey;
      this.roleKey = resolvedRoleKey;
      this.slotKey = resolvedSlotKey;
      this.signatureKey = resolvedSignatureKey;
      this.persistentDataAvailable = resolvedRuntimeKey != null
         && resolvedTypeKey != null
         && resolvedMenuKey != null
         && resolvedRoleKey != null
         && resolvedSlotKey != null
         && resolvedSignatureKey != null
         && resolvedContainerGetter != null
         && resolvedSet != null
         && resolvedHas != null
         && resolvedGet != null;
   }

   public ItemStack mark(ItemStack stack) {
      return this.mark(stack, GuiItemContext.generic());
   }

   public ItemStack mark(ItemStack stack, GuiItemContext context) {
      if (stack == null || stack.getType() == Material.AIR) {
         return stack;
      }

      GuiItemContext safeContext = context == null ? GuiItemContext.generic() : context;
      ItemStack clone = stack.clone();
      boolean marked = this.markWithPersistentData(clone, safeContext);
      if (!marked) {
         ItemStack legacyMarked = this.markWithLegacyNbt(clone, safeContext);
         if (legacyMarked != null) {
            clone = legacyMarked;
            marked = true;
         }
      }

      if (!marked) {
         this.logMarkerFailure();
         return new ItemStack(Material.AIR, 1);
      }

      return clone;
   }

   public boolean hasAnyInternalGuiTag(ItemStack stack) {
      if (stack == null || stack.getType() == Material.AIR) {
         return false;
      }

      return this.persistentDataAvailable
         ? this.hasAnyPersistentDataTag(stack)
         : this.hasAnyLegacyNbtTag(stack);
   }

   public boolean isMarked(ItemStack stack) {
      return this.isCurrentRuntimeGuiItem(stack);
   }

   public boolean isCurrentRuntimeGuiItem(ItemStack stack) {
      if (stack == null || stack.getType() == Material.AIR) {
         return false;
      }

      GuiItemRecord record = this.readRecord(stack);
      return record != null && record.isCurrentRuntime && record.signatureValid;
   }

   public boolean shouldRemoveAsLeakedGuiItem(ItemStack stack) {
      if (!this.hasAnyInternalGuiTag(stack)) {
         return false;
      }

      GuiItemRecord record = this.readRecord(stack);
      return record == null || !record.isCurrentRuntime || !record.signatureValid || TYPE_VALUE.equalsIgnoreCase(record.type);
   }

   public void markInventory(Inventory inventory) {
      if (inventory == null) {
         return;
      }

      String menuId = this.deriveInventoryMenuId(inventory);
      for(int slot = 0; slot < inventory.getSize(); ++slot) {
         ItemStack item = inventory.getItem(slot);
         if (item != null && item.getType() != Material.AIR) {
            inventory.setItem(slot, this.mark(item, GuiItemContext.of(menuId, "inventory", slot)));
         }
      }
   }

   public int sanitizeInventoryCount(Inventory inventory) {
      if (inventory == null) {
         return 0;
      }

      int removed = 0;
      for(int slot = 0; slot < inventory.getSize(); ++slot) {
         ItemStack item = inventory.getItem(slot);
         if (this.shouldRemoveAsLeakedGuiItem(item)) {
            inventory.clear(slot);
            ++removed;
         }
      }

      return removed;
   }

   public boolean sanitizeInventory(Inventory inventory) {
      return this.sanitizeInventoryCount(inventory) > 0;
   }

   public int sanitizeInventoryExceptCount(Inventory inventory, Iterable<Integer> excludedSlots) {
      if (inventory == null) {
         return 0;
      }

      java.util.Set<Integer> excluded = new java.util.HashSet<>();
      if (excludedSlots != null) {
         for(Integer slot : excludedSlots) {
            if (slot != null) {
               excluded.add(slot);
            }
         }
      }

      int removed = 0;
      for(int slot = 0; slot < inventory.getSize(); ++slot) {
         if (excluded.contains(slot)) {
            continue;
         }

         ItemStack item = inventory.getItem(slot);
         if (this.shouldRemoveAsLeakedGuiItem(item)) {
            inventory.clear(slot);
            ++removed;
         }
      }

      return removed;
   }

   public boolean sanitizeInventoryExcept(Inventory inventory, Iterable<Integer> excludedSlots) {
      return this.sanitizeInventoryExceptCount(inventory, excludedSlots) > 0;
   }

   public int sanitizePlayerInventoryCount(Player player) {
      if (player == null) {
         return 0;
      }

      int removed = this.sanitizeInventoryCount(player.getInventory());
      if (this.sanitizeCursor(player)) {
         ++removed;
      }

      if (removed > 0) {
         player.updateInventory();
      }

      return removed;
   }

   public boolean sanitizePlayerInventory(Player player) {
      return this.sanitizePlayerInventoryCount(player) > 0;
   }

   public boolean sanitizeCursor(Player player) {
      if (player == null) {
         return false;
      }

      ItemStack cursor = player.getItemOnCursor();
      if (!this.shouldRemoveAsLeakedGuiItem(cursor)) {
         return false;
      }

      player.setItemOnCursor(new ItemStack(Material.AIR, 1));
      return true;
   }

   public boolean sanitizeDrop(PlayerDropItemEvent event) {
      if (event == null || event.getItemDrop() == null) {
         return false;
      }

      ItemStack stack = event.getItemDrop().getItemStack();
      if (!this.shouldRemoveAsLeakedGuiItem(stack)) {
         return false;
      }

      event.setCancelled(true);
      event.getItemDrop().remove();
      return true;
   }

   private boolean markWithPersistentData(ItemStack stack, GuiItemContext context) {
      if (this.runtimeKey == null || this.typeKey == null || this.menuKey == null || this.roleKey == null || this.slotKey == null || this.signatureKey == null || this.persistentDataTypeString == null || this.persistentDataContainerGetter == null || this.persistentDataSet == null || this.itemMetaGetter == null || this.itemMetaSetter == null) {
         return false;
      }

      try {
         Object itemMeta = this.itemMetaGetter.invoke(stack);
         if (itemMeta == null) {
            return false;
         }

         Object container = this.persistentDataContainerGetter.invoke(itemMeta);
         this.persistentDataSet.invoke(container, this.runtimeKey, this.persistentDataTypeString, this.runtimeNonce);
         this.persistentDataSet.invoke(container, this.typeKey, this.persistentDataTypeString, TYPE_VALUE);
         this.persistentDataSet.invoke(container, this.menuKey, this.persistentDataTypeString, context.getMenuId());
         this.persistentDataSet.invoke(container, this.roleKey, this.persistentDataTypeString, context.getRole());
         this.persistentDataSet.invoke(container, this.slotKey, this.persistentDataTypeString, String.valueOf(context.getSlot()));
         this.persistentDataSet.invoke(container, this.signatureKey, this.persistentDataTypeString, this.signature(context));
         this.itemMetaSetter.invoke(stack, itemMeta);
         return true;
      } catch (Throwable ignored) {
         return false;
      }
   }

   private boolean hasAnyPersistentDataTag(ItemStack stack) {
      return this.hasPersistentString(stack, this.runtimeKey) || this.hasPersistentString(stack, this.typeKey) || this.hasPersistentString(stack, this.menuKey) || this.hasPersistentString(stack, this.roleKey) || this.hasPersistentString(stack, this.slotKey) || this.hasPersistentString(stack, this.signatureKey);
   }

   private boolean hasPersistentString(ItemStack stack, Object key) {
      if (key == null || this.persistentDataTypeString == null || this.persistentDataContainerGetter == null || this.persistentDataHas == null || this.itemMetaGetter == null) {
         return false;
      }

      try {
         Object itemMeta = this.itemMetaGetter.invoke(stack);
         if (itemMeta == null) {
            return false;
         }

         Object container = this.persistentDataContainerGetter.invoke(itemMeta);
         Object result = this.persistentDataHas.invoke(container, key, this.persistentDataTypeString);
         return result instanceof Boolean && (Boolean)result;
      } catch (Throwable ignored) {
         return false;
      }
   }

   private String getPersistentString(ItemStack stack, Object key) {
      if (key == null || this.persistentDataTypeString == null || this.persistentDataContainerGetter == null || this.persistentDataGet == null || this.itemMetaGetter == null) {
         return null;
      }

      try {
         Object itemMeta = this.itemMetaGetter.invoke(stack);
         if (itemMeta == null) {
            return null;
         }

         Object container = this.persistentDataContainerGetter.invoke(itemMeta);
         Object value = this.persistentDataGet.invoke(container, key, this.persistentDataTypeString);
         return value == null ? null : String.valueOf(value);
      } catch (Throwable ignored) {
         return null;
      }
   }

   private ItemStack markWithLegacyNbt(ItemStack stack, GuiItemContext context) {
      if (Bukkit.getServer() == null) {
         return null;
      }

      try {
         NBTItem nbtItem = new NBTItem(stack);
         nbtItem.setString(TAG_RUNTIME, this.runtimeNonce);
         nbtItem.setString(TAG_TYPE, TYPE_VALUE);
         nbtItem.setString(TAG_MENU, context.getMenuId());
         nbtItem.setString(TAG_ROLE, context.getRole());
         nbtItem.setString(TAG_SLOT, String.valueOf(context.getSlot()));
         nbtItem.setString(TAG_SIGNATURE, this.signature(context));
         return nbtItem.getItem();
      } catch (Throwable ignored) {
         return null;
      }
   }

   private boolean hasAnyLegacyNbtTag(ItemStack stack) {
      if (Bukkit.getServer() == null) {
         return false;
      }

      try {
         NBTItem nbtItem = new NBTItem(stack);
         return nbtItem.hasTag(TAG_RUNTIME) || nbtItem.hasTag(TAG_TYPE) || nbtItem.hasTag(TAG_MENU) || nbtItem.hasTag(TAG_ROLE) || nbtItem.hasTag(TAG_SLOT) || nbtItem.hasTag(TAG_SIGNATURE);
      } catch (Throwable ignored) {
         return false;
      }
   }

   private String getLegacyNbtString(ItemStack stack, String key) {
      if (Bukkit.getServer() == null) {
         return null;
      }

      try {
         NBTItem nbtItem = new NBTItem(stack);
         return nbtItem.hasTag(key) ? nbtItem.getString(key) : null;
      } catch (Throwable ignored) {
         return null;
      }
   }

   private GuiItemRecord readRecord(ItemStack stack) {
      if (stack == null || stack.getType() == Material.AIR) {
         return null;
      }

      String runtime = this.readMarkerValue(stack, this.runtimeKey, TAG_RUNTIME);
      String type = this.readMarkerValue(stack, this.typeKey, TAG_TYPE);
      String menu = this.readMarkerValue(stack, this.menuKey, TAG_MENU);
      String role = this.readMarkerValue(stack, this.roleKey, TAG_ROLE);
      String slotValue = this.readMarkerValue(stack, this.slotKey, TAG_SLOT);
      String signature = this.readMarkerValue(stack, this.signatureKey, TAG_SIGNATURE);
      if (runtime == null && type == null && menu == null && role == null && slotValue == null && signature == null) {
         return null;
      }

      int slot = parseSlot(slotValue);
      GuiItemContext context = GuiItemContext.of(menu, role, slot);
      String expected = this.signature(context);
      boolean currentRuntime = this.runtimeNonce.equals(runtime);
      boolean signatureValid = expected.equals(signature);
      return new GuiItemRecord(runtime, type, context, currentRuntime, signatureValid);
   }

   private String readMarkerValue(ItemStack stack, Object persistentKey, String legacyKey) {
      return this.persistentDataAvailable
         ? this.getPersistentString(stack, persistentKey)
         : this.getLegacyNbtString(stack, legacyKey);
   }

   private String signature(GuiItemContext context) {
      try {
         MessageDigest digest = MessageDigest.getInstance("SHA-256");
         String payload = "zaminshop|" + this.runtimeSalt + "|" + this.runtimeNonce + "|" + context.getMenuId() + "|" + context.getRole() + "|" + context.getSlot();
         byte[] encoded = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
         return Base64.getUrlEncoder().withoutPadding().encodeToString(encoded);
      } catch (Exception exception) {
         return "";
      }
   }

   private String deriveInventoryMenuId(Inventory inventory) {
      if (inventory == null || inventory.getHolder() == null) {
         return "unknown";
      }

      return inventory.getHolder().getClass().getSimpleName().toLowerCase(Locale.ROOT);
   }

   private static int parseSlot(String value) {
      try {
         return Integer.parseInt(value);
      } catch (Exception ignored) {
         return -1;
      }
   }

   private static String randomToken() {
      byte[] bytes = new byte[24];
      (new SecureRandom()).nextBytes(bytes);
      return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
   }

   private void logMarkerFailure() {
      if (this.markerFailureLogged) {
         return;
      }

      this.markerFailureLogged = true;
      if (this.plugin != null) {
         this.plugin.warning("Warning: GUI item runtime marker could not be applied. Unsafe display items were replaced with air.");
      }
   }

   public static final class GuiItemContext {
      private final String menuId;
      private final String role;
      private final int slot;

      private GuiItemContext(String menuId, String role, int slot) {
         this.menuId = menuId == null || menuId.trim().isEmpty() ? "unknown" : menuId;
         this.role = role == null || role.trim().isEmpty() ? "generic" : role;
         this.slot = slot;
      }

      public static GuiItemContext of(String menuId, String role, int slot) {
         return new GuiItemContext(menuId, role, slot);
      }

      public static GuiItemContext generic() {
         return new GuiItemContext("unknown", "generic", -1);
      }

      public String getMenuId() {
         return this.menuId;
      }

      public String getRole() {
         return this.role;
      }

      public int getSlot() {
         return this.slot;
      }
   }

   private static final class GuiItemRecord {
      private final String runtime;
      private final String type;
      private final GuiItemContext context;
      private final boolean isCurrentRuntime;
      private final boolean signatureValid;

      private GuiItemRecord(String runtime, String type, GuiItemContext context, boolean isCurrentRuntime, boolean signatureValid) {
         this.runtime = runtime;
         this.type = type;
         this.context = context;
         this.isCurrentRuntime = isCurrentRuntime;
         this.signatureValid = signatureValid;
      }
   }
}
