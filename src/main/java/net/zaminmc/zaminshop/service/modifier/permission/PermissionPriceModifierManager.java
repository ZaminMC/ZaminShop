package net.zaminmc.zaminshop.service.modifier.permission;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.exception.modifier.ModifierFindAlternativeInvalidTypeException;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.security.permission.PermissionManager;
import net.zaminmc.zaminshop.service.modifier.PriceModifierActionType;
import net.zaminmc.zaminshop.service.modifier.PriceModifierScope;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class PermissionPriceModifierManager {
   private final ZaminShopPlugin main;
   private final List<PermissionPriceModifier> permissionPriceModifiers = new ArrayList<PermissionPriceModifier>();

   public PermissionPriceModifierManager(ZaminShopPlugin plugin) {
      this.main = plugin;
   }

   public List<PermissionPriceModifier> getPermissionPriceModifiers() {
      return this.permissionPriceModifiers;
   }

   public void loadPermissionPriceModifiers() {
      this.permissionPriceModifiers.clear();
      ConfigurationSection modifiersSection = this.main.getConfigPriceModifiers().getConfig().getConfigurationSection("priceModifiers");
      if (modifiersSection == null) {
         return;
      }

      for(String modifierId : modifiersSection.getKeys(false)) {
         PermissionPriceModifier modifier = this.loadModifier(modifiersSection, modifierId);
         if (modifier != null) {
            this.permissionPriceModifiers.add(modifier);
         }
      }
   }

   private PermissionPriceModifier loadModifier(ConfigurationSection modifiersSection, String modifierId) {
      try {
         PriceModifierScope scope = PriceModifierScope.valueOf(modifiersSection.getString(modifierId + ".scope").toUpperCase());
         PriceModifierActionType actionType = PriceModifierActionType.valueOf(modifiersSection.getString(modifierId + ".type").toUpperCase());
         double value = modifiersSection.getDouble(modifierId + ".value");
         PermissionPriceModifier modifier = new PermissionPriceModifier(modifierId, scope, actionType, value);
         if (!this.applyScopeTarget(modifier, modifiersSection, modifierId, scope)) {
            return null;
         }
         return modifier;
      } catch (NullPointerException | IllegalArgumentException exception) {
         this.main.warning("Error occurred when loading price modifier '" + modifierId + "', price modifier not loaded");
         return null;
      }
   }

   private boolean applyScopeTarget(PermissionPriceModifier modifier, ConfigurationSection modifiersSection, String modifierId, PriceModifierScope scope) {
      if (scope == PriceModifierScope.GLOBAL) {
         return true;
      }

      String shopId = modifiersSection.getString(modifierId + ".shop");
      Shop shop = shopId == null ? null : this.main.getShopManager().getShopById(shopId);
      if (shop == null) {
         this.main.warning("Missing or invalid shop specified for price modifier '" + modifierId + "', price modifier not loaded");
         return false;
      }

      modifier.setShopId(shopId);
      if (scope == PriceModifierScope.ITEM) {
         String shopItemId = modifiersSection.getString(modifierId + ".shopItem");
         if (shopItemId == null || shop.getShopItem(shopItemId) == null) {
            this.main.warning("Missing or invalid shop item specified for price modifier '" + modifierId + "', price modifier not loaded");
            return false;
         }
         modifier.setShopItemId(shopItemId);
      }
      return true;
   }

   public List<PermissionPriceModifier> getPlayerPermissionPriceModifiers(Player player) {
      List<PermissionPriceModifier> playerModifiers = new ArrayList<PermissionPriceModifier>();
      for(PermissionPriceModifier modifier : this.permissionPriceModifiers) {
         if (this.hasModifierPermission(player, modifier)) {
            playerModifiers.add(modifier);
         }
      }
      return playerModifiers;
   }

   public PermissionPriceModifier getPlayersPermissionPriceModifier(Player player, ShopItem shopItem, PriceModifierActionType actionType) {
      Shop shop = shopItem.getShop();
      PermissionPriceModifier bestModifier = null;
      for(PermissionPriceModifier modifier : this.getPermissionPriceModifiers(PriceModifierScope.ITEM)) {
         boolean sameItem = modifier.getShopItemId().equalsIgnoreCase(shopItem.getId()) && modifier.getShopId().equalsIgnoreCase(shop.getId());
         boolean appliesToAction = modifier.getType() == actionType || modifier.getType() == PriceModifierActionType.BOTH;
         if (sameItem && appliesToAction && this.hasModifierPermission(player, modifier) && this.isAlternativeBetterForPlayer(bestModifier, modifier, actionType)) {
            bestModifier = modifier;
         }
      }

      PermissionPriceModifier shopModifier = this.getShopPriceModifier(player, shop, actionType);
      if (this.isAlternativeBetterForPlayer(bestModifier, shopModifier, actionType)) {
         bestModifier = shopModifier;
      }
      return bestModifier;
   }

   public PermissionPriceModifier getShopPriceModifier(Player player, Shop shop, PriceModifierActionType actionType) {
      PermissionPriceModifier bestModifier = null;
      for(PermissionPriceModifier modifier : this.getPermissionPriceModifiers(PriceModifierScope.SHOP)) {
         boolean sameShop = modifier.getShopId().equalsIgnoreCase(shop.getId());
         boolean appliesToAction = modifier.getType() == actionType || modifier.getType() == PriceModifierActionType.BOTH;
         if (sameShop && appliesToAction && this.hasModifierPermission(player, modifier) && this.isAlternativeBetterForPlayer(bestModifier, modifier, actionType)) {
            bestModifier = modifier;
         }
      }

      PermissionPriceModifier globalModifier = this.getGlobalPriceModifier(player, actionType);
      if (this.isAlternativeBetterForPlayer(bestModifier, globalModifier, actionType)) {
         bestModifier = globalModifier;
      }
      return bestModifier;
   }

   public PermissionPriceModifier getGlobalPriceModifier(Player player, PriceModifierActionType actionType) {
      PermissionPriceModifier bestModifier = null;
      for(PermissionPriceModifier modifier : this.getPermissionPriceModifiers(PriceModifierScope.GLOBAL)) {
         boolean appliesToAction = modifier.getType() == actionType || modifier.getType() == PriceModifierActionType.BOTH;
         if (appliesToAction && this.hasModifierPermission(player, modifier) && this.isAlternativeBetterForPlayer(bestModifier, modifier, actionType)) {
            bestModifier = modifier;
         }
      }
      return bestModifier;
   }

   private boolean hasModifierPermission(Player player, PermissionPriceModifier modifier) {
      return PermissionManager.hasPermission(player, "zaminshop.player.price-modifiers." + modifier.getId());
   }

   private List<PermissionPriceModifier> getPermissionPriceModifiers(PriceModifierScope... scopes) {
      List<PermissionPriceModifier> filteredModifiers = new ArrayList<PermissionPriceModifier>();
      List<PriceModifierScope> acceptedScopes = Arrays.asList(scopes);
      for(PermissionPriceModifier modifier : this.permissionPriceModifiers) {
         if (acceptedScopes.contains(modifier.getScope())) {
            filteredModifiers.add(modifier);
         }
      }
      return filteredModifiers;
   }

   private boolean isAlternativeBetterForPlayer(PermissionPriceModifier currentModifier, PermissionPriceModifier candidateModifier, PriceModifierActionType actionType) {
      if (actionType != PriceModifierActionType.BUY && actionType != PriceModifierActionType.SELL) {
         throw new ModifierFindAlternativeInvalidTypeException();
      }
      if (currentModifier == null) {
         return true;
      }
      if (candidateModifier == null) {
         return false;
      }
      if (actionType == PriceModifierActionType.BUY) {
         return candidateModifier.getValue() < currentModifier.getValue();
      }
      return candidateModifier.getValue() > currentModifier.getValue();
   }
}
