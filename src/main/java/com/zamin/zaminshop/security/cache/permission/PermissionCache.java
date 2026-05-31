package com.zamin.zaminshop.security.cache.permission;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class PermissionCache {
   private static final long MAX_CACHE_ENTRIES = 500L;
   private static final long CACHE_TTL_SECONDS = 10L;

   private static final LoadingCache<PermissionCacheKey, Boolean> permissionCache = CacheBuilder.newBuilder()
         .maximumSize(MAX_CACHE_ENTRIES)
         .expireAfterWrite(CACHE_TTL_SECONDS, TimeUnit.SECONDS)
         .build(new CacheLoader<PermissionCacheKey, Boolean>() {
            @Override
            public Boolean load(PermissionCacheKey cacheKey) {
               Player player = Bukkit.getPlayer(cacheKey.getUuid());
               return player != null && player.hasPermission(cacheKey.getPermission());
            }
         });

   public static boolean hasPermission(Player player, String permission) {
      try {
         PermissionCacheKey cacheKey = new PermissionCacheKey(player.getUniqueId(), permission);
         return permissionCache.get(cacheKey);
      } catch (ExecutionException exception) {
         return false;
      }
   }
}


