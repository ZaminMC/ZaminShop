package com.zamin.zaminshop.gui.click;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.inventory.ClickType;

public class GuiClickActions {
   private final Map<ClickType, GuiClickAction> clickActions = new HashMap<>();

   public void clear() {
      this.clickActions.clear();
   }

   public boolean hasClickType(ClickType clickType) {
      return this.clickActions.containsKey(clickType);
   }

   public void load(ConfigurationSection section, boolean loadDefaults) {
      this.clear();
      this.loadDefaultActions(loadDefaults);
      if (section == null) {
         return;
      }

      for(String rawClickType : section.getKeys(false)) {
         this.registerConfiguredAction(rawClickType, section.getString(rawClickType));
      }
   }

   public GuiClickAction getGuiClickAction(ClickType clickType) {
      return this.clickActions.get(clickType);
   }

   private void loadDefaultActions(boolean loadDefaults) {
      if (!loadDefaults) {
         return;
      }

      this.clickActions.put(ClickType.LEFT, GuiClickAction.BUY);
      this.clickActions.put(ClickType.RIGHT, GuiClickAction.SELL);
   }

   private void registerConfiguredAction(String clickTypeName, String actionName) {
      ClickType clickType = parseClickType(clickTypeName);
      GuiClickAction action = parseAction(actionName);
      if (clickType != null && action != null) {
         this.clickActions.put(clickType, action);
      }
   }

   private static ClickType parseClickType(String clickTypeName) {
      if (clickTypeName == null) {
         return null;
      }

      try {
         return ClickType.valueOf(clickTypeName.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_'));
      } catch (RuntimeException exception) {
         return null;
      }
   }

   private static GuiClickAction parseAction(String actionName) {
      if (actionName == null) {
         return null;
      }

      try {
         return GuiClickAction.valueOf(actionName.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_'));
      } catch (RuntimeException exception) {
         return null;
      }
   }
}
