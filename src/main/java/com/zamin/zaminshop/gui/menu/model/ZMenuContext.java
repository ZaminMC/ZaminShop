package com.zamin.zaminshop.gui.menu.model;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.gui.menu.MenuSession;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.entity.Player;

public class ZMenuContext {
   private final ZaminShopPlugin plugin;
   private final Player player;
   private final MenuSession session;
   private final Shop shop;
   private final ShopItem shopItem;
   private final Map<String, String> placeholders;

   public ZMenuContext(ZaminShopPlugin plugin, Player player, MenuSession session, Shop shop, ShopItem shopItem, Map<String, String> placeholders) {
      this.plugin = plugin;
      this.player = player;
      this.session = session;
      this.shop = shop;
      this.shopItem = shopItem;
      this.placeholders = placeholders == null ? Collections.emptyMap() : Collections.unmodifiableMap(new LinkedHashMap<>(placeholders));
   }

   public ZaminShopPlugin getPlugin() {
      return this.plugin;
   }

   public Player getPlayer() {
      return this.player;
   }

   public MenuSession getSession() {
      return this.session;
   }

   public Shop getShop() {
      return this.shop;
   }

   public ShopItem getShopItem() {
      return this.shopItem;
   }

   public Map<String, String> getPlaceholders() {
      return this.placeholders;
   }
}
