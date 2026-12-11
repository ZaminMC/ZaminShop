package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuContext;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition;
import net.zaminmc.zaminshop.inventory.ConfiguredMenuInventoryHolder;
import net.zaminmc.zaminshop.platform.item.MaterialDirectiveParser;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class ConfiguredStaticMenu {
   private final ZaminShopPlugin plugin;
   private final ZMenuDefinition definition;
   private final ZMenuRequirementEvaluator requirementEvaluator;
   private final MenuPlaceholderContextBuilder placeholderContextBuilder;
   private final MenuAccessPresentationService accessPresentationService;
   private final MenuDiagnostics diagnostics;
   private final ConfiguredStatefulMenuItemRenderer statefulItemRenderer;

   public ConfiguredStaticMenu(ZaminShopPlugin plugin, ZMenuDefinition definition) {
      this.plugin = plugin;
      this.definition = definition;
      this.requirementEvaluator = new ZMenuRequirementEvaluator(plugin);
      this.placeholderContextBuilder = new MenuPlaceholderContextBuilder(plugin);
      this.accessPresentationService = new MenuAccessPresentationService(plugin);
      this.diagnostics = new MenuDiagnostics(plugin);
      this.statefulItemRenderer = new ConfiguredStatefulMenuItemRenderer(plugin);
   }

   public Inventory render(Player player, MenuSession session) {
      Map<String, String> placeholders = this.placeholderContextBuilder.createBase(player);
      String title = ChatUtils.fixColors(PlaceholderUtils.apply(player, this.definition.getTitle(), placeholders));
      Inventory inventory = (new ConfiguredMenuInventoryHolder(this.definition.getSize(), title)).getInventory();
      session.resetActions();
      session.setMenuId(this.definition.getId());
      session.setCloseActions(this.definition.getCloseActions());
      MenuSlotBindingService slotBinder = new MenuSlotBindingService();

      for(ZMenuItemDefinition item : this.definition.getItems().values()) {
         if (item.getSlots().isEmpty()) {
            continue;
         }

         if (!item.isVisibleOnPage(1)) {
            continue;
         }

         if (!this.requirementEvaluator.test(player, item.getViewRequirement(), this.placeholderContextBuilder.createContext(player, null, null, null, placeholders))) {
            continue;
         }

         ItemStack rendered = this.compileMenuItem(player, session, item, placeholders);
         if (rendered == null) {
            continue;
         }

         Map<String, List<String>> actions = ConfiguredMenuActionResolver.resolve(this.plugin, player, this.definition.getId(), item, session, this.diagnostics);
         rendered = this.applyCategoryAccessLore(player, rendered, item, session, placeholders, actions);
         for(int slot : item.getSlots()) {
            if (slotBinder.place(inventory, slot, item.getPriority(), rendered)) {
               slotBinder.bindConfigured(session, slot, "configured:" + slot, actions, item.getClickRequirements(), item.getMetadata());
            }
         }
      }

      return inventory;
   }

   private ItemStack compileConfiguredItem(Player player, ZMenuItemDefinition item, Map<String, String> placeholders) {
      try {
         return ConfiguredItemRenderer.render(player, item.getSourceSection(), item.getItemSpec(), placeholders);
      } catch (RuntimeException exception) {
         String warningKey = this.definition.getId() + ":" + item.getId() + ":" + item.getItemSpec().getMaterial();
         this.diagnostics.warningOnce(warningKey, Lang.WARN_GUI_ITEM_SKIPPED.format("%menu%", this.definition.getId(), "%item%", item.getId(), "%material%", item.getItemSpec().getMaterial(), "%reason%", exception.getMessage()));
         return null;
      }
   }

   private ItemStack compileMenuItem(Player player, MenuSession session, ZMenuItemDefinition item, Map<String, String> placeholders) {
      ItemStack stateful = this.statefulItemRenderer.render(player, session, session == null ? null : session.getShop(), item, placeholders);
      if (stateful != null) {
         return stateful;
      }

      if (item.getItemSpec() == null) {
         return null;
      }

      return this.compileConfiguredItem(player, item, placeholders);
   }

   static void configureMaterial(org.bukkit.configuration.ConfigurationSection item, String material) {
      MaterialDirectiveParser.apply(item, material);
   }

   public static void copyConfiguredSection(org.bukkit.configuration.ConfigurationSection source, org.bukkit.configuration.ConfigurationSection target) {
      if (source == null || target == null) {
         return;
      }

      for(String key : source.getKeys(false)) {
         Object value = source.get(key);
         if (value instanceof org.bukkit.configuration.ConfigurationSection) {
            org.bukkit.configuration.ConfigurationSection child = target.createSection(key);
            copyConfiguredSection((org.bukkit.configuration.ConfigurationSection)value, child);
         } else {
            target.set(key, value);
         }
      }
   }

   private ItemStack applyCategoryAccessLore(Player player, ItemStack rendered, ZMenuItemDefinition item, MenuSession session, Map<String, String> placeholders, Map<String, List<String>> actions) {
      return this.accessPresentationService.applyCategoryAccessState(player, rendered, item, session == null ? null : session.getShopPackId(), placeholders, actions);
   }

   public boolean canOpen(Player player) {
      return this.requirementEvaluator.test(player, this.definition.getOpenRequirement(), this.placeholderContextBuilder.createContext(player, null, null, null, this.placeholderContextBuilder.createBase(player)));
   }

   public net.zaminmc.zaminshop.gui.menu.model.ZRequirementResult evaluateOpen(Player player) {
      return this.requirementEvaluator.evaluate(player, this.definition.getOpenRequirement(), this.placeholderContextBuilder.createContext(player, null, null, null, this.placeholderContextBuilder.createBase(player)));
   }
}
