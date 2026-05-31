package com.zamin.zaminshop.security.cache.permission;

import java.util.Objects;
import java.util.UUID;

public class PermissionCacheKey {
   private final UUID uuid;
   private final String permission;

   public PermissionCacheKey(UUID uuid, String permission) {
      this.uuid = uuid;
      this.permission = permission;
   }

   public UUID getUuid() {
      return this.uuid;
   }

   public String getPermission() {
      return this.permission;
   }

   @Override
   public boolean equals(Object other) {
      if (this == other) {
         return true;
      }
      if (other == null || this.getClass() != other.getClass()) {
         return false;
      }

      PermissionCacheKey otherKey = (PermissionCacheKey)other;
      return this.uuid.equals(otherKey.uuid) && this.permission.equals(otherKey.permission);
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.uuid, this.permission);
   }
}


