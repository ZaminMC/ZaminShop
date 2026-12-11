package net.zaminmc.zaminshop.service.placeholder;

/**
 * Declares which placeholder sources a string surface is allowed to use.
 *
 * <p>Internal ZaminShop placeholders (kebab-case, optionally prefixed with
 * {@code zaminshop-}) resolve on every surface. Language-file placeholders and
 * PlaceholderAPI are restricted to player-facing text surfaces so structural
 * fields like materials and requirement values stay deterministic.</p>
 */
public enum PlaceholderSurface {
   /** Menu titles, item names, lore, and other displayed text. */
   MENU_TEXT(true, true),
   /** Item material and damage fields: internal placeholders only. */
   MATERIAL_FIELD(false, false),
   /** Click action and command arguments: internal placeholders only. */
   ACTION_ARGUMENT(false, false),
   /** Requirement input/output values: internal placeholders only. */
   REQUIREMENT_VALUE(false, false),
   /** Language-file strings after loading: internal plus PlaceholderAPI. */
   LANGUAGE_TEXT(true, true),
   /** Webhook templates keep their own event-map semantics. */
   WEBHOOK_TEMPLATE(false, false);

   private final boolean languageAllowed;
   private final boolean placeholderApiAllowed;

   PlaceholderSurface(boolean languageAllowed, boolean placeholderApiAllowed) {
      this.languageAllowed = languageAllowed;
      this.placeholderApiAllowed = placeholderApiAllowed;
   }

   public boolean isLanguageAllowed() {
      return this.languageAllowed;
   }

   public boolean isPlaceholderApiAllowed() {
      return this.placeholderApiAllowed;
   }
}
