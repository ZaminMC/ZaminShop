package net.zaminmc.zaminshop.config.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.zaminmc.zaminshop.config.canonical.CanonicalItemSpec;
import net.zaminmc.zaminshop.gui.menu.model.PageVisibility;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition;
import net.zaminmc.zaminshop.gui.menu.model.ZRequirement;
import net.zaminmc.zaminshop.gui.pagination.PaginationLayout;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

class MenuSettingsTest {
   @Test
   void amountSelectorMenusDoNotTreatImplicitLegacyButtonsAsControls() throws Exception {
      MenuSettings settings = new MenuSettings("amount-selector");

      assertFalse(this.isAmountControlItem(settings, this.item("set1", "AMOUNT_CONTROL")));
      assertFalse(this.isAmountControlItem(settings, this.item("confirm", null)));
      assertFalse(this.isAmountControlItem(settings, this.item("buy4", null)));
   }

   @Test
   void amountSelectorKeepsClickActionControlsAsConfiguredItems() throws Exception {
      MenuSettings settings = new MenuSettings("amount-selector");

      assertFalse(this.isAmountControlItem(settings, this.item("confirm-buy-action", null)));
      assertFalse(this.isAmountControlItem(settings, this.item("back-action", null)));
      assertFalse(this.isAmountControlItem(settings, this.item("open-bulk-buy-action", null)));
      assertFalse(this.isAmountControlItem(settings, this.item("inventory-sell-all-action", null)));
   }

   @Test
   void genericMenusKeepNormalConfirmAndBuyItemsAsConfiguredItems() throws Exception {
      MenuSettings settings = new MenuSettings("favorites_menu");

      assertFalse(this.isAmountControlItem(settings, this.item("confirm", null)));
      assertFalse(this.isAmountControlItem(settings, this.item("buy4", null)));
      assertFalse(this.isAmountControlItem(settings, this.item("set1", "AMOUNT_CONTROL")));
   }

   @Test
   void amountSelectorKeepsAllTypedControlsOnTheSameSlot() throws Exception {
      MenuSettings settings = new MenuSettings("amount-selector");
      this.addAmountControl(settings, 17, this.amountControl("set16", 17, "[amount] set 16"));
      this.addAmountControl(settings, 17, this.amountControl("set64", 17, "[amount] set 64"));

      assertEquals(2, settings.getAmountControls(17).size());
      assertEquals("set16", settings.getAmountControls(17).get(0).getDefinition().getId());
      assertEquals("set64", settings.getAmountControls(17).get(1).getDefinition().getId());
   }

   @Test
   void amountSelectorKeepsSelectedItemDefinitionForRuntimeRendering() {
      ZMenuItemDefinition selectedItem = this.item("selected-item", "SHOP_ITEM");
      ZMenuDefinition definition = new ZMenuDefinition(
         "amount-selector",
         "Amount",
         36,
         0,
         Collections.emptyList(),
         Collections.emptyList(),
         Collections.emptyList(),
         null,
         Collections.singletonMap("selected-item", selectedItem),
         PaginationLayout.empty()
      );
      MenuWithItemSettings settings = new TestMenuWithItemSettings("amount-selector", definition);

      assertEquals(selectedItem, settings.getSelectedItemDefinition());
      assertEquals(0, settings.getItemSlot());
   }

   @Test
   void amountControlsAreClassifiedByAmountClickActions() throws Exception {
      MenuSettings settings = new MenuSettings("amount-selector");

      assertTrue(this.isExplicitAmountControl(settings, this.amountControl("set16", 17, "[amount] set 16")));
      assertTrue(this.isExplicitAmountControl(settings, this.amountControl("add10", 9, "[amount] add 10")));
      assertFalse(this.isExplicitAmountControl(settings, this.item("plain-item", null, 9)));
      assertFalse(this.isExplicitAmountControl(settings, this.amountControl("notAmount", 12, "[back]")));
   }

   private boolean isExplicitAmountControl(MenuSettings settings, ZMenuItemDefinition definition) throws Exception {
      java.lang.reflect.Method method = MenuSettings.class.getDeclaredMethod("isExplicitAmountControl", ZMenuItemDefinition.class);
      method.setAccessible(true);
      return (Boolean)method.invoke(settings, definition);
   }

   private boolean isAmountControlItem(MenuSettings settings, ZMenuItemDefinition definition) throws Exception {
      Method method = MenuSettings.class.getDeclaredMethod("isAmountControlItem", ZMenuItemDefinition.class);
      method.setAccessible(true);
      return (Boolean)method.invoke(settings, definition);
   }

   private ZMenuItemDefinition item(String id, String type) {
      return this.item(id, type, 0);
   }

   private ZMenuItemDefinition item(String id, String type, int slot) {
      return new ZMenuItemDefinition(
         id,
         type,
         null,
         Collections.singletonList(Integer.valueOf(slot)),
         0,
         PageVisibility.allPages(),
         false,
         false,
         new ZRequirement(null, 0, false, null, null),
         Collections.emptyMap(),
         Collections.emptyMap(),
         Collections.emptyMap(),
         null
      );
   }

   private static final class TestMenuWithItemSettings extends MenuWithItemSettings {
      private final ZMenuDefinition definition;

      private TestMenuWithItemSettings(String menuId, ZMenuDefinition definition) {
         super(menuId);
         this.definition = definition;
         this.loadForTest(menuId);
      }

      @Override
      protected ZMenuDefinition resolveMenuDefinition(String menuId) {
         return this.definition;
      }

      private void loadForTest(String menuId) {
         try {
            Method method = MenuWithItemSettings.class.getDeclaredMethod("load", org.bukkit.configuration.file.FileConfiguration.class, String.class);
            method.setAccessible(true);
            method.invoke(this, null, menuId);
         } catch (Exception exception) {
            throw new RuntimeException(exception);
         }
      }
   }

   private ZMenuItemDefinition amountControl(String id, int slot, String clickAction) {
      Map<String, List<String>> clickActions = new LinkedHashMap<String, List<String>>();
      clickActions.put("left", Collections.singletonList(clickAction));
      return new ZMenuItemDefinition(
         id,
         null,
         new CanonicalItemSpec("STONE", "0", 1, id, Collections.emptyList(), false, Collections.emptyList(), null),
         Arrays.asList(Integer.valueOf(slot)),
         1,
         PageVisibility.allPages(),
         false,
         false,
         new ZRequirement(null, 0, false, null, null),
         clickActions,
         Collections.emptyMap(),
         Collections.emptyMap(),
         null
      );
   }

   @SuppressWarnings("unchecked")
   private void addAmountControl(MenuSettings settings, int slot, ZMenuItemDefinition definition) throws Exception {
      java.lang.reflect.Field field = MenuSettings.class.getDeclaredField("amountControlsBySlot");
      field.setAccessible(true);
      Map<Integer, List<Object>> controlsBySlot = (Map<Integer, List<Object>>)field.get(settings);
      Constructor<?> constructor = Class.forName("net.zaminmc.zaminshop.config.menu.MenuSettings$ConfiguredAmountControl")
         .getDeclaredConstructor(ZMenuItemDefinition.class, ItemStack.class);
      constructor.setAccessible(true);
      controlsBySlot.computeIfAbsent(slot, ignored -> new java.util.ArrayList<Object>())
         .add(constructor.newInstance(definition, new ItemStack(Material.STONE, 1)));
   }

   @SuppressWarnings("unchecked")
   private void addConditionalItem(MenuSettings settings, int slot, ZMenuItemDefinition definition) throws Exception {
      java.lang.reflect.Field field = MenuSettings.class.getDeclaredField("conditionalDefinitionsBySlot");
      field.setAccessible(true);
      Map<Integer, List<ZMenuItemDefinition>> definitionsBySlot = (Map<Integer, List<ZMenuItemDefinition>>)field.get(settings);
      definitionsBySlot.computeIfAbsent(slot, ignored -> new java.util.ArrayList<ZMenuItemDefinition>()).add(definition);
   }
}
