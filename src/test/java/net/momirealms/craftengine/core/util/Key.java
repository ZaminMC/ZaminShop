package net.momirealms.craftengine.core.util;

/** Test fixture standing in for the CraftEngine Key type (used by the byId(Key) ladder). */
public class Key {
   private final String namespace;
   private final String value;

   private Key(String namespace, String value) {
      this.namespace = namespace;
      this.value = value;
   }

   public static Key of(String namespace, String value) {
      return new Key(namespace, value);
   }

   public String asString() {
      return this.namespace + ":" + this.value;
   }
}
