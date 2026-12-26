package net.Indyuce.mmoitems;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.inventory.ItemStack;

/**
 * Test fixture: the MMOItems plugin object (the value of the static {@code plugin} field)
 * plus the type registry and Type class the reflective hook resolves dynamically.
 */
public class MMOItemsPlugin {

   public MMOItemsTypes getTypes() {
      return new MMOItemsTypes();
   }

   public ItemStack getItem(Type type, String id) {
      return new MMOItems().getItem(type, id);
   }

   public static final class MMOItemsTypes {
      public Type get(String typeName) {
         return MMOItemsPlugin.knownTypes().contains(typeName) ? new Type(typeName) : null;
      }
   }

   public static final class Type {
      private final String name;

      public Type(String name) {
         this.name = name;
      }

      public String getName() {
         return this.name;
      }
   }

   private static Set<String> knownTypes() {
      Set<String> types = ConcurrentHashMap.newKeySet();
      types.add("sword");
      types.add("bow");
      return types;
   }
}
