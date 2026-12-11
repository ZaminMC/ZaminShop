package net.zaminmc.zaminshop.config.menu;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.StringReader;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class MenuSchemaValidatorTest {
   private final MenuSchemaValidator validator = new MenuSchemaValidator();

   @Test
   void detectsUnknownKeysAndInvalidSlots() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Broken'\n" +
            "size: 54\n" +
            "items:\n" +
            "  broken:\n" +
            "    material: STONE\n" +
            "    slto: 70\n"));

      MenuValidationReport report = this.validator.validate("guis/test.yml", yaml);

      assertTrue(report.hasWarnings());
      assertFalse(report.hasErrors());
   }

   @Test
   void acceptsValidPageControlKeys() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Okay'\n" +
            "size: 54\n" +
            "items:\n" +
            "  previous:\n" +
            "    type: PREVIOUS_PAGE\n" +
            "    material: PAPER\n" +
            "    slot: 45\n" +
            "    show-when-unavailable: false\n" +
            "    shift-click-jump: true\n" +
            "    left_click_actions:\n" +
            "      - '[previous_page]'\n"));

      MenuValidationReport report = this.validator.validate("guis/test.yml", yaml);

      assertFalse(report.hasErrors());
   }

   @Test
   void rejectsMultipleDynamicListProviderFamiliesInOneMenu() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Mixed'\n" +
            "size: 54\n" +
            "pagination:\n" +
            "  favorite-item-slots:\n" +
            "    - '9-17'\n" +
            "  recent-item-slots:\n" +
            "    - '18-26'\n" +
            "items:\n" +
            "  favorites:\n" +
            "    type: FAVORITE_ITEM\n" +
            "  recent:\n" +
            "    type: RECENT_ITEM\n"));

      MenuValidationReport report = this.validator.validate("guis/example.yml", yaml);

      assertTrue(report.hasErrors());
      assertEquals("Menu guis/example.yml defines multiple dynamic list providers: FAVORITE_ITEM and RECENT_ITEM. Only one dynamic provider family is currently supported per menu.", report.getDiagnostics().get(report.getDiagnostics().size() - 1).getMessage());
   }

   @Test
   void invalidSingleItemConfigurationIsRecoverableWarning() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Okay'\n" +
            "size: 54\n" +
            "items:\n" +
            "  good:\n" +
            "    material: STONE\n" +
            "    slot: 10\n" +
            "  bad:\n" +
            "    material: NOT_A_REAL_BLOCK\n" +
            "    slot: 99\n"));

      MenuValidationReport report = this.validator.validate("guis/test.yml", yaml);

      assertFalse(report.hasErrors());
      assertTrue(report.hasWarnings());
   }

   @Test
   void malformedPlaceholdersAreReportedAsWarnings() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Bad %query'\n" +
            "size: 54\n" +
            "items:\n" +
            "  custom:\n" +
            "    material: STONE\n" +
            "    slot: 10\n" +
            "    display_name: '&aBroken {player'\n"));

      MenuValidationReport report = this.validator.validate("guis/test.yml", yaml);

      assertFalse(report.hasErrors());
      assertTrue(report.hasWarnings());
   }

   @Test
   void invalidPaginationSlotsAreFatal() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Bad Pages'\n" +
            "size: 27\n" +
            "pagination:\n" +
            "  search-item-slots:\n" +
            "    first-page:\n" +
            "      - '10-12'\n" +
            "      - 12\n" +
            "    last-page:\n" +
            "      - 99\n" +
            "items:\n" +
            "  item:\n" +
            "    type: SEARCH_ITEM\n"));

      MenuValidationReport report = this.validator.validate("guis/test.yml", yaml);

      assertTrue(report.hasErrors());
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("duplicate slot 12")));
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("outside menu size")));
   }

   @Test
   void shopItemsCanUsePaginationSlotsWithoutExplicitSlotKeys() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Blocks'\n" +
            "size: 54\n" +
            "pagination:\n" +
            "  shop-item-slots:\n" +
            "    single-page:\n" +
            "      - '10-16'\n" +
            "      - '19-25'\n" +
            "items:\n" +
            "  stone:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: STONE\n" +
            "    amount: 1\n" +
            "    buy-price: 10\n" +
            "    sell-price: 2\n"));

      MenuValidationReport report = this.validator.validate("shops/blocks.yml", yaml);

      assertFalse(report.hasErrors());
      assertFalse(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getLocation() != null && diagnostic.getLocation().endsWith(".slot")));
   }

   @Test
   void invalidDisplayPageIsRecoverableWarning() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Paged'\n" +
            "size: 54\n" +
            "items:\n" +
            "  page-two:\n" +
            "    material: STONE\n" +
            "    slot: 10\n" +
            "    display-page: 0\n"));

      MenuValidationReport report = this.validator.validate("guis/test.yml", yaml);

      assertFalse(report.hasErrors());
      assertTrue(report.hasWarnings());
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getLocation() != null && diagnostic.getLocation().endsWith(".display-page")));
   }

   @Test
   void invalidPageVisibilityTokensAreRecoverableWarnings() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Paged'\n" +
            "size: 54\n" +
            "items:\n" +
            "  range:\n" +
            "    material: STONE\n" +
            "    slot: 10\n" +
            "    only-show-on-page:\n" +
            "      - 0\n" +
            "      - 'a-b'\n"));

      MenuValidationReport report = this.validator.validate("guis/test.yml", yaml);

      assertFalse(report.hasErrors());
      assertTrue(report.hasWarnings());
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getLocation() != null && diagnostic.getLocation().endsWith(".only-show-on-page")));
   }

   @Test
   void acceptsConfiguredClickRequirementKeys() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Req'\n" +
            "size: 9\n" +
            "items:\n" +
            "  gated:\n" +
            "    material: STONE\n" +
            "    slot: 0\n" +
            "    click_actions:\n" +
            "      - '[message] ok'\n" +
            "    click_requirement:\n" +
            "      requirements:\n" +
            "        perm:\n" +
            "          type: has permission\n" +
            "          permission: zaminshop.test\n"));

      MenuValidationReport report = this.validator.validate("guis/test.yml", yaml);

      assertFalse(report.hasErrors());
      assertFalse(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("unknown key 'click_requirement'")));
   }

   @Test
   void acceptsRegisterCommandRootKey() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Root'\n" +
            "size: 9\n" +
            "register_command: true\n" +
            "open_command:\n" +
            "  - blocks\n" +
            "items:\n" +
            "  icon:\n" +
            "    material: STONE\n" +
            "    slot: 0\n"));

      MenuValidationReport report = this.validator.validate("guis/test.yml", yaml);

      assertFalse(report.hasErrors());
      assertFalse(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("unknown key 'register_command'")));
   }

   @Test
   void acceptsModernConfiguredItemOptionKeys() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
            "menu_title: '&8Modern'\n" +
            "size: 9\n" +
            "items:\n" +
            "  icon:\n" +
            "    material: SHIELD\n" +
            "    slot: 0\n" +
            "    dynamic_amount: '%amount%'\n" +
            "    custom_model_data: 12\n" +
            "    base_color: WHITE\n" +
            "    banner_meta:\n" +
            "      - 'BLACK;BASE'\n" +
            "    rgb: '10, 20, 30'\n" +
            "    trim_material: iron\n" +
            "    trim_pattern: sentry\n" +
            "    potion_effects:\n" +
            "      - 'SPEED;200;1'\n"));

      MenuValidationReport report = this.validator.validate("guis/test.yml", yaml);

      assertFalse(report.hasErrors());
      assertFalse(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("unknown key")));
   }

   @Test
   void allowsRuntimeSelectedItemMaterialPlaceholder() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Amount'\n" +
            "size: 27\n" +
            "items:\n" +
            "  selected-item:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: '%selected_item%'\n" +
            "    slot: 13\n"));

      MenuValidationReport report = this.validator.validate("shops/shared_menus/amount-selectors/default.yml", yaml);

      assertFalse(report.hasErrors());
      assertFalse(report.getDiagnostics().stream().anyMatch(diagnostic -> {
         String location = diagnostic.getLocation();
         return location != null
            && location.endsWith("selected-item.material")
            && diagnostic.getMessage().contains("Unknown material");
      }));
   }

   @Test
   void allowsQuotedMaterialPlaceholdersForConfiguredMenuItems() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Amount'\n" +
            "size: 27\n" +
            "items:\n" +
            "  fill_empty_add:\n" +
            "    material: '%selected_item%'\n" +
            "    slot: 15\n"));

      MenuValidationReport report = this.validator.validate("shops/shared_menus/amount-selectors/default.yml", yaml);

      assertFalse(report.hasErrors());
      assertFalse(report.getDiagnostics().stream().anyMatch(diagnostic -> {
         String location = diagnostic.getLocation();
         return location != null
            && location.endsWith("fill_empty_add.material")
            && diagnostic.getMessage().contains("Unknown material");
      }));
   }

   @Test
   void acceptsStructuredMaterialDirectives() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
            "menu_title: '&8Directives'\n" +
            "size: 9\n" +
            "items:\n" +
            "  oraxen:\n" +
            "    material: oraxen-my_sword\n" +
            "    slot: 0\n" +
            "  spawner:\n" +
            "    material: SPAWNER-ZOMBIE\n" +
            "    slot: 1\n" +
            "  head:\n" +
            "    material: basehead-abc123\n" +
            "    slot: 2\n" +
            "  itemsa:\n" +
            "    material: itemsadder-zamin:gem\n" +
            "    slot: 3\n" +
            "  mmo:\n" +
            "    material: mmoitems-SWORD:starter\n" +
            "    slot: 4\n"));

      MenuValidationReport report = this.validator.validate("guis/test.yml", yaml);

      assertFalse(report.hasErrors());
      assertFalse(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getLocation() != null && diagnostic.getLocation().endsWith(".material")));
   }

   @Test
   void warnsOnBrokenStructuredMaterialSyntax() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
            "menu_title: '&8Broken'\n" +
            "size: 9\n" +
            "items:\n" +
            "  mmo:\n" +
            "    material: mmoitems-broken\n" +
            "    slot: 0\n"));

      MenuValidationReport report = this.validator.validate("guis/test.yml", yaml);

      assertFalse(report.hasErrors());
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("mmoitems-type:id")));
   }

   @Test
   void rejectsMalformedAndUnboundedPaginationTokensWithoutExpandingThem() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Broken Slots'\n" +
            "size: 54\n" +
            "pagination:\n" +
            "  search-item-slots:\n" +
            "    - 'abc'\n" +
            "    - '0-999999999999999999999'\n" +
            "items:\n" +
            "  results:\n" +
            "    type: SEARCH_ITEM\n"));

      MenuValidationReport report = this.validator.validate("guis/search.yml", yaml);

      assertTrue(report.hasErrors());
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("invalid slot token 'abc'")));
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("invalid slot range")));
   }

   @Test
   void warnsForUnsafeConfiguredPrices() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Prices'\n" +
            "size: 9\n" +
            "items:\n" +
            "  invalid:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: STONE\n" +
            "    slot: 0\n" +
            "    buy-price: nope\n" +
            "    sell-price: -2\n"));

      MenuValidationReport report = this.validator.validate("shops/prices.yml", yaml);

      assertFalse(report.hasErrors());
      assertEquals(2L, report.getDiagnostics().stream()
         .filter(diagnostic -> diagnostic.getMessage().contains("non-negative finite number"))
         .count());
   }

   @Test
   void acceptsProviderSpecificPricesAndCurrencyOverride() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Prices'\n" +
            "size: 9\n" +
            "items:\n" +
            "  stone:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: STONE\n" +
            "    slot: 0\n" +
            "    currency-provider: vault\n" +
            "    vault-buy-price: 25\n" +
            "    playerpoints-sell-price: 5\n"));

      MenuValidationReport report = this.validator.validate("shops/prices.yml", yaml);

      assertFalse(report.hasErrors());
      assertFalse(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("unknown key")));
   }
}
