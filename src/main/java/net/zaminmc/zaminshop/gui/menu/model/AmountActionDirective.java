package net.zaminmc.zaminshop.gui.menu.model;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * An {@code [amount] set/add/remove <value>} directive parsed from a menu item's
 * click actions. Amount controls are plain menu items whose behavior comes from
 * the action tag, not from item types or extra metadata.
 */
public final class AmountActionDirective {
   private static final String TOKEN = "[amount]";

   private final String verb;
   private final int value;

   private AmountActionDirective(String verb, int value) {
      this.verb = verb;
      this.value = value;
   }

   public static AmountActionDirective fromDefinition(ZMenuItemDefinition definition) {
      if (definition == null) {
         return null;
      }

      Map<String, List<String>> clickActions = definition.getClickActions();
      if (clickActions == null || clickActions.isEmpty()) {
         return null;
      }

      for (List<String> actions : clickActions.values()) {
         if (actions == null) {
            continue;
         }

         for (String action : actions) {
            AmountActionDirective directive = parse(action);
            if (directive != null) {
               return directive;
            }
         }
      }

      return null;
   }

   /**
    * Parses an action string such as {@code [amount] set 16} or {@code [amount] max}.
    *
    * @return a directive, or null when the action is not an amount directive
    */
   public static AmountActionDirective parse(String rawAction) {
      if (rawAction == null) {
         return null;
      }

      String trimmed = rawAction.trim();
      if (!trimmed.toLowerCase(Locale.ROOT).startsWith(TOKEN)) {
         return null;
      }

      String[] parts = trimmed.substring(TOKEN.length()).trim().split(" ");
      String verb = parts[0].trim().toUpperCase(Locale.ROOT);
      if ("MAX".equals(verb)) {
         // [amount] max fills the selector to the effective maximum for the
         // current action; the value is computed at click time.
         return new AmountActionDirective(verb, 0);
      }

      if (parts.length != 2) {
         return null;
      }

      if (!"SET".equals(verb) && !"ADD".equals(verb) && !"REMOVE".equals(verb)) {
         return null;
      }

      try {
         return new AmountActionDirective(verb, Integer.parseInt(parts[1].trim()));
      } catch (NumberFormatException ignored) {
         return null;
      }
   }

   public String getVerb() {
      return this.verb;
   }

   public int getValue() {
      return this.value;
   }
}
