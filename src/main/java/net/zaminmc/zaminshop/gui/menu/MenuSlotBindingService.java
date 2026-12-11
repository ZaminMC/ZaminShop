package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.gui.menu.model.ZRequirement;
import net.zaminmc.zaminshop.service.recent.RecentTransactionAction;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class MenuSlotBindingService {
   private final Map<Integer, Integer> priorities = new LinkedHashMap<>();

   public boolean place(Inventory inventory, int slot, int priority, ItemStack itemStack) {
      if (!this.canPlace(slot, priority) || inventory == null || itemStack == null || slot < 0 || slot >= inventory.getSize()) {
         return false;
      } else {
         inventory.setItem(slot, itemStack.clone());
         this.reserve(slot, priority);
         return true;
      }
   }

   public boolean canPlace(int slot, int priority) {
      if (slot < 0) {
         return false;
      } else {
         Integer existingPriority = this.priorities.get(slot);
         if (existingPriority != null && existingPriority <= priority) {
            return false;
         } else {
            return true;
         }
      }
   }

   public void reserve(int slot, int priority) {
      if (slot >= 0 && this.canPlace(slot, priority)) {
         this.priorities.put(slot, priority);
      }
   }

   public void bindConfigured(MenuSession session, int slot, String actionId, Map<String, List<String>> actions, Map<String, ZRequirement> requirements, Map<String, Object> metadata) {
      session.registerAction(slot, actionId);
      if (actions != null && !actions.isEmpty()) {
         session.registerConfiguredClickActions(slot, deepCopyActions(actions));
      }

      if (requirements != null && !requirements.isEmpty()) {
         session.registerConfiguredClickRequirements(slot, new LinkedHashMap<>(requirements));
      }

      if (metadata != null && !metadata.isEmpty()) {
         session.registerConfiguredSlotMetadata(slot, new LinkedHashMap<>(metadata));
      }
   }

   public void bindDynamic(MenuSession session, int slot, String actionId, ShopItem shopItem, String dynamicType, RecentTransactionAction recentAction, Map<String, List<String>> actions, Map<String, ZRequirement> requirements, Map<String, Object> metadata) {
      if (shopItem != null) {
         session.registerContextShopItem(slot, shopItem);
      }

      if (dynamicType != null && !dynamicType.trim().isEmpty()) {
         session.registerContextDynamicType(slot, dynamicType);
      }

      if (recentAction != null) {
         session.registerContextRecentAction(slot, recentAction);
      }

      this.bindConfigured(session, slot, actionId, actions, requirements, metadata);
   }

   private static Map<String, List<String>> deepCopyActions(Map<String, List<String>> input) {
      Map<String, List<String>> copy = new LinkedHashMap<>();

      for(Map.Entry<String, List<String>> entry : input.entrySet()) {
         copy.put(entry.getKey(), new ArrayList<>(entry.getValue()));
      }

      return copy;
   }
}
