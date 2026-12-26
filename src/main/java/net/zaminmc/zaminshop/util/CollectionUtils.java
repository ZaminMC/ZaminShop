package net.zaminmc.zaminshop.util;

import java.util.Collection;

public final class CollectionUtils {

   private CollectionUtils() {
   }

   public static boolean isEmpty(Collection<?> collection) {
      return sizeOf(collection) == 0;
   }

   public static boolean isNotEmpty(Collection<?> collection) {
      return sizeOf(collection) > 0;
   }

   private static int sizeOf(Collection<?> collection) {
      if (collection == null) {
         return 0;
      }
      return collection.size();
   }
}


