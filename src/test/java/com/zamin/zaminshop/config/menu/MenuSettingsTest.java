package com.zamin.zaminshop.config.menu;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.zamin.zaminshop.gui.menu.model.PageVisibility;
import com.zamin.zaminshop.gui.menu.model.ZMenuItemDefinition;
import com.zamin.zaminshop.gui.menu.model.ZRequirement;
import java.lang.reflect.Method;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class MenuSettingsTest {
   @Test
   void amountSelectorMenusTreatAmountControlsAsButtons() throws Exception {
      MenuSettings settings = new MenuSettings("amount-selector");

      assertTrue(this.isAmountControlItem(settings, this.item("set1", "AMOUNT_CONTROL")));
      assertTrue(this.isAmountControlItem(settings, this.item("confirm", "CUSTOM")));
      assertTrue(this.isAmountControlItem(settings, this.item("buy4", "CUSTOM")));
   }

   @Test
   void genericMenusKeepNormalConfirmAndBuyItemsAsConfiguredItems() throws Exception {
      MenuSettings settings = new MenuSettings("favorites_menu");

      assertFalse(this.isAmountControlItem(settings, this.item("confirm", "CUSTOM")));
      assertFalse(this.isAmountControlItem(settings, this.item("buy4", "CUSTOM")));
      assertFalse(this.isAmountControlItem(settings, this.item("set1", "AMOUNT_CONTROL")));
   }

   private boolean isAmountControlItem(MenuSettings settings, ZMenuItemDefinition definition) throws Exception {
      Method method = MenuSettings.class.getDeclaredMethod("isAmountControlItem", ZMenuItemDefinition.class);
      method.setAccessible(true);
      return (Boolean)method.invoke(settings, definition);
   }

   private ZMenuItemDefinition item(String id, String type) {
      return new ZMenuItemDefinition(
         id,
         type,
         null,
         Collections.singletonList(Integer.valueOf(0)),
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
}
