package net.zaminmc.zaminshop.config.menu;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.canonical.CanonicalItemSpec;
import net.zaminmc.zaminshop.exception.item.ItemLoadException;
import net.zaminmc.zaminshop.gui.element.button.GuiButton;
import net.zaminmc.zaminshop.gui.element.button.GuiButtonValueType;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition;
import net.zaminmc.zaminshop.util.ItemUtils;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;

public class MenuSettings {
   private final String menuId;
   private String name;
   private int rows;
   private boolean replaceButtonsType;
   private ItemStack fillItem;
   private List<GuiButton> buttons = new ArrayList<>();
   private final Map<Integer, ItemStack> customItemsBySlot = new LinkedHashMap<>();
   private final Map<Integer, Map<String, List<String>>> customClickActionsBySlot = new LinkedHashMap<>();
   private final Map<Integer, Integer> customItemPrioritiesBySlot = new LinkedHashMap<>();
   private final Map<Integer, ZMenuItemDefinition> customDefinitionsBySlot = new LinkedHashMap<>();
   private final Map<Integer, List<ConfiguredAmountControl>> amountControlsBySlot = new LinkedHashMap<>();
   private ZMenuItemDefinition selectedItemDefinition;
   private List<String> openActions = Collections.emptyList();
   private List<String> closeActions = Collections.emptyList();

   public MenuSettings(String menuId) {
      this.menuId = menuId == null ? "" : menuId;
      this.load(null, menuId);
   }

   public MenuSettings(FileConfiguration config, String menuId) {
      this.menuId = menuId == null ? "" : menuId;
      this.load(config, menuId);
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public int getRows() {
      return this.rows;
   }

   public void setRows(int rows) {
      this.rows = rows;
   }

   public boolean isReplaceButtonsType() {
      return this.replaceButtonsType;
   }

   public void setReplaceButtonsType(boolean replaceButtonsType) {
      this.replaceButtonsType = replaceButtonsType;
   }

   public ItemStack getFillItem() {
      return this.fillItem;
   }

   public void setFillItem(ItemStack fillItem) {
      this.fillItem = fillItem;
   }

   public List<GuiButton> getButtons() {
      return this.buttons;
   }

   public void setButtons(List<GuiButton> buttons) {
      this.buttons = buttons;
   }

   public Map<Integer, ItemStack> getCustomItemsBySlot() {
      return this.customItemsBySlot;
   }

   public Map<String, List<String>> getCustomClickActions(int slot) {
      return this.customClickActionsBySlot.get(slot);
   }

   public Integer getCustomItemPriority(int slot) {
      return this.customItemPrioritiesBySlot.get(slot);
   }

   public ZMenuItemDefinition getCustomDefinition(int slot) {
      return this.customDefinitionsBySlot.get(slot);
   }

   public boolean hasCustomItemAt(int slot) {
      return this.customItemsBySlot.containsKey(slot);
   }

   public Map<Integer, List<ConfiguredAmountControl>> getAmountControlsBySlot() {
      return this.amountControlsBySlot;
   }

   public List<ConfiguredAmountControl> getAmountControls(int slot) {
      List<ConfiguredAmountControl> controls = this.amountControlsBySlot.get(slot);
      return controls == null ? Collections.<ConfiguredAmountControl>emptyList() : Collections.unmodifiableList(controls);
   }

   public ZMenuItemDefinition getSelectedItemDefinition() {
      return this.selectedItemDefinition;
   }

   public List<String> getOpenActions() {
      return this.openActions;
   }

   public List<String> getCloseActions() {
      return this.closeActions;
   }

   private void load(FileConfiguration config, String menuId) {
      this.buttons.clear();
      this.customItemsBySlot.clear();
      this.customClickActionsBySlot.clear();
      this.customItemPrioritiesBySlot.clear();
      this.customDefinitionsBySlot.clear();
      this.amountControlsBySlot.clear();
      this.selectedItemDefinition = null;
      this.openActions = Collections.emptyList();
      this.closeActions = Collections.emptyList();
      ZMenuDefinition definition = this.resolveMenuDefinition(menuId);
      if (definition == null) {
         this.name = "";
         this.rows = 6;
         this.replaceButtonsType = false;
         this.fillItem = new ItemStack(Material.AIR, 1);
         return;
      }

      this.name = definition.getTitle();
      this.rows = Math.max(1, definition.getSize() / 9);
      this.replaceButtonsType = false;
      this.openActions = definition.getOpenActions();
      this.closeActions = definition.getCloseActions();
      this.fillItem = new ItemStack(Material.AIR, 1);
      ZMenuItemDefinition selectedItem = definition.getItems().get("selected-item");
      if (selectedItem != null && !selectedItem.getSlots().isEmpty()) {
         this.selectedItemDefinition = selectedItem;
      }

      ZMenuItemDefinition filler = definition.getItems().get("filler");
      if (filler != null && filler.getItemSpec() != null) {
         try {
            if (filler.getSlots().isEmpty()) {
               this.fillItem = this.compileItem(filler.getItemSpec());
            } else {
               this.loadCustomItem(filler);
            }
         } catch (RuntimeException exception) {
            ZaminShopPlugin.getInstance().warning("Error occurred when loading filler item " + menuId + " > filler, filler item skipped: " + exception.getMessage());
            this.fillItem = new ItemStack(Material.AIR, 1);
         }
      }

      for(ZMenuItemDefinition item : definition.getItems().values()) {
         if (item.getItemSpec() == null || "filler".equalsIgnoreCase(item.getId()) || "selected-item".equalsIgnoreCase(item.getId())) {
            continue;
         }

         try {
            if (this.isExplicitAmountControl(item)) {
               this.loadAmountControl(item);
               continue;
            }
            if (this.isAmountControlItem(item)) {
               this.loadGuiButton(item);
            } else {
               this.loadCustomItem(item);
            }
         } catch (RuntimeException exception) {
            ZaminShopPlugin.getInstance().warning("Error occurred when loading button " + menuId + " > " + item.getId() + ", button not loaded: " + exception.getMessage());
         }
      }
   }

   private boolean loadGuiButton(ZMenuItemDefinition definition) {
      List<Integer> slots = definition.getSlots().isEmpty() ? Collections.singletonList(-1) : new ArrayList<>(definition.getSlots());
      int value = 1;
      Object rawValue = definition.getMetadata().get("value");
      if (rawValue instanceof Number) {
         value = ((Number)rawValue).intValue();
      } else if (rawValue != null) {
         try {
            value = Integer.parseInt(String.valueOf(rawValue));
         } catch (NumberFormatException ignored) {
         }
      }

      GuiButton button = new GuiButton(slots, definition.getId(), this.compileItem(definition.getItemSpec()), value);
      button.setFillItem(this.fillItem);
      button.setPriority(definition.getPriority());
      return this.buttons.add(button);
   }

   private void loadCustomItem(ZMenuItemDefinition definition) {
      ItemStack stack = this.compileItem(definition.getItemSpec());
      for(int slot : definition.getSlots()) {
         if (slot < 0) {
            continue;
         }

         int priority = definition.getPriority();
         Integer existingPriority = this.customItemPrioritiesBySlot.get(slot);
         if (existingPriority != null && existingPriority <= priority) {
            continue;
         }

         this.customItemsBySlot.put(slot, stack.clone());
         this.customItemPrioritiesBySlot.put(slot, priority);
         this.customDefinitionsBySlot.put(slot, definition);
         Map<String, List<String>> clickActions = this.resolveCustomClickActions(definition);
         if (!clickActions.isEmpty()) {
            this.customClickActionsBySlot.put(slot, clickActions);
         } else {
            this.customClickActionsBySlot.remove(slot);
         }
      }
   }

   private void loadAmountControl(ZMenuItemDefinition definition) {
      ItemStack stack = this.compileItem(definition.getItemSpec());
      for (int slot : definition.getSlots()) {
         if (slot < 0) {
            continue;
         }

         this.amountControlsBySlot
            .computeIfAbsent(slot, ignored -> new ArrayList<ConfiguredAmountControl>())
            .add(new ConfiguredAmountControl(definition, stack.clone()));
      }
   }

   private Map<String, List<String>> resolveCustomClickActions(ZMenuItemDefinition definition) {
      if (definition == null) {
         return Collections.emptyMap();
      }

      if (!definition.getClickActions().isEmpty()) {
         return new LinkedHashMap<>(definition.getClickActions());
      }

      String type = definition.getType();
      if (type == null || type.trim().isEmpty()) {
         return Collections.emptyMap();
      }

      String normalized = type.trim().toUpperCase(java.util.Locale.ROOT);
      Map<String, List<String>> actions = new LinkedHashMap<>();
      if ("SEARCH".equals(normalized)) {
         String configuredMode = definition.getStringMetadata("input-mode");
         actions.put("left", Collections.singletonList("[search] " + (configuredMode == null ? "" : configuredMode.trim().toUpperCase(java.util.Locale.ROOT))));
         return actions;
      }

      return Collections.emptyMap();
   }

   private boolean isAmountControlItem(ZMenuItemDefinition definition) {
      return false;
   }

   private boolean isExplicitAmountControl(ZMenuItemDefinition definition) {
      // Amount controls are plain menu items with an [amount] set/add/remove
      // click action. Item types and amount-action metadata no longer trigger
      // amount behavior; the validator reports those old styles with a fix.
      return net.zaminmc.zaminshop.gui.menu.model.AmountActionDirective.fromDefinition(definition) != null;
   }

   private boolean isAmountControlMenu() {
      return "amount-selector".equalsIgnoreCase(this.menuId)
         || this.menuId.endsWith(":amount-selector")
         || "bulk-buy".equalsIgnoreCase(this.menuId)
         || this.menuId.endsWith(":bulk-buy")
         || "bulk-sell".equalsIgnoreCase(this.menuId)
         || this.menuId.endsWith(":bulk-sell");
   }

   protected ZMenuDefinition resolveMenuDefinition(String menuId) {
      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (plugin == null || plugin.getMenuRegistry() == null) {
         return null;
      }

      return plugin.getMenuRegistry().get(menuId);
   }

   private ItemStack compileItem(CanonicalItemSpec spec) {
      if (spec == null) {
         return new ItemStack(Material.AIR, 1);
      }

      if (this.usesRuntimePlaceholderMaterial(spec)) {
         return new ItemStack(Material.STONE, Math.max(1, spec.getQuantity()));
      }

      YamlConfiguration yaml = new YamlConfiguration();
      ConfigurationSection section = yaml.createSection("item");
      configureMaterial(section, spec.getMaterial());
      section.set("damage", spec.getDamage());
      section.set("quantity", spec.getQuantity());
      section.set("name", spec.getName());
      section.set("lore", spec.getLore());
      section.set("glow", spec.isGlow());
      section.set("flags", spec.getFlags());
      if (spec.getCustomModelData() != null) {
         section.set("model", spec.getCustomModelData());
      }

      return ItemUtils.loadItemStackFromConfig(yaml, "item");
   }

   private boolean usesRuntimePlaceholderMaterial(CanonicalItemSpec spec) {
      return spec != null && spec.getMaterial() != null && spec.getMaterial().indexOf('%') >= 0;
   }

   private static void configureMaterial(ConfigurationSection item, String material) {
      net.zaminmc.zaminshop.platform.item.MaterialDirectiveParser.apply(item, material);
   }

   public GuiButton getButton(String id) {
      for(GuiButton button : this.buttons) {
         if (button.getId().equals(id)) {
            return button;
         }
      }

      return null;
   }

   public GuiButton getButton(int slot, Collection<GuiButton> buttons) {
      for(GuiButton button : buttons) {
         if (button.getSlot() == slot) {
            return button;
         }
      }

      return null;
   }

   public List<GuiButton> getButtons(String... prefixes) {
      List<String> prefixList = java.util.Arrays.asList(prefixes);
      List<GuiButton> matchingButtons = new ArrayList<>();

      for(GuiButton button : this.buttons) {
         for(String prefix : prefixList) {
            if (button.getId().startsWith(prefix)) {
               matchingButtons.add(button);
               break;
            }
         }
      }

      return matchingButtons;
   }

   public GuiButton getButton(int slot, String... prefixes) {
      return this.getButton(slot, this.getButtons(prefixes));
   }

   public static final class ConfiguredAmountControl {
      private final ZMenuItemDefinition definition;
      private final ItemStack itemStack;

      ConfiguredAmountControl(ZMenuItemDefinition definition, ItemStack itemStack) {
         this.definition = definition;
         this.itemStack = itemStack;
      }

      public ZMenuItemDefinition getDefinition() {
         return this.definition;
      }

      public ItemStack getItemStack() {
         return this.itemStack;
      }
   }
}
