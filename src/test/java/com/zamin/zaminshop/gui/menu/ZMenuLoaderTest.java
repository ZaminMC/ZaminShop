package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.gui.menu.model.ZMenuDefinition;
import com.zamin.zaminshop.gui.menu.model.ZMenuItemDefinition;
import com.zamin.zaminshop.gui.menu.model.ZRequirement;
import java.io.StringReader;
import java.util.Arrays;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZMenuLoaderTest {
   private final ZMenuLoader loader = new ZMenuLoader();

   @Test
   void ignoresUnsupportedNestedAmountSelectorFormat() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "amountSelectionGUI:\n" +
            "  rows: 6\n" +
            "  itemSlot: 22\n" +
            "  fillItem:\n" +
            "    material: BLACK_STAINED_GLASS_PANE\n" +
            "    quantity: 1\n" +
            "  buttons:\n" +
            "    confirm:\n" +
            "      item:\n" +
            "        material: GREEN_STAINED_GLASS\n" +
            "        quantity: 1\n" +
            "        name: '&aConfirm'\n" +
            "      slot: 39\n"));

      ZMenuDefinition definition = this.loader.load("amount-selector", yaml);

      assertEquals(54, definition.getSize());
      assertTrue(definition.getItems().isEmpty());
   }

   @Test
   void loadsModernDeluxeStyleItemsAndActions() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
            "menu_title: '&8Tools Shop'\n" +
            "rows: 6\n" +
            "update_interval: 20\n" +
            "items:\n" +
            "  filler:\n" +
            "    material: BLACK_STAINED_GLASS_PANE\n" +
            "    slot: 0-8\n" +
            "    display-name: ' '\n" +
            "  back:\n" +
            "    material: ARROW\n" +
            "    slot: 49\n" +
            "    display-name: '&cBack'\n" +
            "    left_click_actions:\n" +
            "      - '[back]'\n"));

      ZMenuDefinition definition = this.loader.load("shop-directory", yaml);
      ZMenuItemDefinition back = definition.getItems().get("back");

      assertEquals("&8Tools Shop", definition.getTitle());
      assertEquals(20, definition.getUpdateInterval());
      assertEquals(Arrays.asList(49), back.getSlots());
      assertEquals("&cBack", back.getItemSpec().getName());
      assertEquals(Arrays.asList("[back]"), back.getClickActions("left"));
      assertEquals(Arrays.asList(0, 1, 2, 3, 4, 5, 6, 7, 8), definition.getItems().get("filler").getSlots());
   }

   @Test
   void parsesRequirementsAndViewPriorityData() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Req Test'\n" +
            "size: 9\n" +
            "items:\n" +
            "  gated:\n" +
            "    material: DIAMOND\n" +
            "    slot: 0\n" +
            "    priority: 1\n" +
            "    view_requirement:\n" +
            "      requirements:\n" +
            "        perm:\n" +
            "          type: has permission\n" +
            "          permission: zaminshop.test\n"));

      ZMenuDefinition definition = this.loader.load("test", yaml);
      ZMenuItemDefinition gated = definition.getItems().get("gated");

      assertEquals(1, gated.getPriority());
      assertFalse(gated.getViewRequirement().isEmpty());
      assertEquals("has permission", gated.getViewRequirement().getRules().get("perm").getType());
   }

   @Test
   void parsesClickRequirementsWithMinimumRequirementsAndActions() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Req Test'\n" +
            "size: 9\n" +
            "items:\n" +
            "  gated:\n" +
            "    material: DIAMOND\n" +
            "    slot: 0\n" +
            "    click_actions:\n" +
            "      - '[message] clicked'\n" +
            "    click_requirement:\n" +
            "      minimum_requirements: 1\n" +
            "      stop_at_success: true\n" +
            "      success_actions:\n" +
            "        - '[message] allowed'\n" +
            "      deny_actions:\n" +
            "        - '[message] denied'\n" +
            "      requirements:\n" +
            "        perm_a:\n" +
            "          type: has permission\n" +
            "          permission: zaminshop.a\n" +
            "          optional: true\n" +
            "        perm_b:\n" +
            "          type: has permission\n" +
            "          permission: zaminshop.b\n" +
            "          optional: true\n"));

      ZMenuDefinition definition = this.loader.load("test", yaml);
      ZMenuItemDefinition gated = definition.getItems().get("gated");
      ZRequirement requirement = gated.getClickRequirement("left");

      assertEquals(1, requirement.getMinimumRequirements());
      assertTrue(requirement.isStopAtSuccess());
      assertEquals(Arrays.asList("[message] allowed"), requirement.getSuccessActions());
      assertEquals(Arrays.asList("[message] denied"), requirement.getDenyActions());
      assertTrue(requirement.getRules().get("perm_a").isOptional());
   }

   @Test
   void parsesOptionalDisplayPageForConfiguredItems() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Paged'\n" +
            "size: 54\n" +
            "items:\n" +
            "  page-two:\n" +
            "    material: LIME_STAINED_GLASS_PANE\n" +
            "    slot: 10\n" +
            "    display-page: 2\n" +
            "    priority: 5\n"));

      ZMenuDefinition definition = this.loader.load("paged-menu", yaml);
      ZMenuItemDefinition item = definition.getItems().get("page-two");

      assertEquals(2, item.getDisplayPage());
      assertFalse(item.isVisibleOnPage(1));
      assertTrue(item.isVisibleOnPage(2));
   }

   @Test
   void parsesPageVisibilityRangesAndLists() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Paged'\n" +
            "size: 54\n" +
            "items:\n" +
            "  ranged:\n" +
            "    material: LIME_STAINED_GLASS_PANE\n" +
            "    slot: 10\n" +
            "    only-show-on-page: 1-3\n" +
            "  sparse:\n" +
            "    material: RED_STAINED_GLASS_PANE\n" +
            "    slot: 11\n" +
            "    only-show-on-page:\n" +
            "      - 1\n" +
            "      - 3\n" +
            "      - 5-5\n"));

      ZMenuDefinition definition = this.loader.load("paged-menu", yaml);
      ZMenuItemDefinition ranged = definition.getItems().get("ranged");
      ZMenuItemDefinition sparse = definition.getItems().get("sparse");

      assertTrue(ranged.isVisibleOnPage(1));
      assertTrue(ranged.isVisibleOnPage(2));
      assertTrue(ranged.isVisibleOnPage(3));
      assertFalse(ranged.isVisibleOnPage(4));
      assertTrue(sparse.isVisibleOnPage(1));
      assertFalse(sparse.isVisibleOnPage(2));
      assertTrue(sparse.isVisibleOnPage(3));
      assertFalse(sparse.isVisibleOnPage(4));
      assertTrue(sparse.isVisibleOnPage(5));
   }

   @Test
   void parsesOptionalRegisterCommandFlag() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Root'\n" +
            "size: 9\n" +
            "register_command: true\n" +
            "open_command:\n" +
            "  - blocks\n"));

      ZMenuDefinition definition = this.loader.load("root-menu", yaml);

      assertTrue(definition.isRegisterCommand());
      assertEquals(Arrays.asList("blocks"), definition.getOpenCommands());
   }

   @Test
   void parsesDynamicMenuSizeFlag() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Search'\n" +
            "size: dynamic\n" +
            "items:\n" +
            "  result:\n" +
            "    type: SEARCH_ITEM\n" +
            "    display-name: '&eResult'\n"));

      ZMenuDefinition definition = this.loader.load("search", yaml);

      assertTrue(definition.isDynamicSize());
      assertEquals(54, definition.getSize());
   }

   @Test
   void preservesShiftClickJumpMetadataForPaginationButtons() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Paged'\n" +
            "size: 54\n" +
            "items:\n" +
            "  next-page:\n" +
            "    type: NEXT_PAGE\n" +
            "    material: ARROW\n" +
            "    slot: 50\n" +
            "    shift-click-jump: true\n"));

      ZMenuDefinition definition = this.loader.load("paged-menu", yaml);
      ZMenuItemDefinition item = definition.getItems().get("next-page");

      assertEquals("true", item.getStringMetadata("shift-click-jump"));
   }

   @Test
   void preservesModernItemOptionMetadataKeys() {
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
            "    rgb: '10, 20, 30'\n" +
            "    trim_material: iron\n" +
            "    trim_pattern: sentry\n" +
            "    potion_effects:\n" +
            "      - 'SPEED;200;1'\n"));

      ZMenuDefinition definition = this.loader.load("modern-menu", yaml);
      ConfigurationSection source = definition.getItems().get("icon").getSourceSection();

      assertEquals("%amount%", source.getString("dynamic_amount"));
      assertEquals(12, source.getInt("custom_model_data"));
      assertEquals("WHITE", source.getString("base_color"));
      assertEquals("10, 20, 30", source.getString("rgb"));
      assertEquals("iron", source.getString("trim_material"));
      assertEquals("sentry", source.getString("trim_pattern"));
      assertEquals(Arrays.asList("SPEED;200;1"), source.getStringList("potion_effects"));
   }

   @Test
   void preservesExplicitAmountSelectorMetadata() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Amount'\n" +
            "size: 27\n" +
            "items:\n" +
            "  add-ten:\n" +
            "    type: AMOUNT_CONTROL\n" +
            "    amount-action: ADD\n" +
            "    amount-value: 10\n" +
            "    material: LIME_STAINED_GLASS_PANE\n" +
            "    slot: 10\n" +
            "  custom:\n" +
            "    type: AMOUNT_INPUT\n" +
            "    input-mode: SIGN\n" +
            "    material: OAK_SIGN\n" +
            "    slot: 13\n"));

      ZMenuDefinition definition = this.loader.load("amount-selector", yaml);
      ZMenuItemDefinition addTen = definition.getItems().get("add-ten");
      ZMenuItemDefinition custom = definition.getItems().get("custom");

      assertEquals("ADD", addTen.getStringMetadata("amount-action"));
      assertEquals("10", addTen.getStringMetadata("amount-value"));
      assertEquals("SIGN", custom.getStringMetadata("input-mode"));
   }

   @Test
   void normalizesLegacyAmountInputTypeAlias() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Amount'\n" +
            "size: 27\n" +
            "items:\n" +
            "  custom:\n" +
            "    type: AMOUNT\n" +
            "    material: OAK_SIGN\n" +
            "    slot: 13\n"));

      ZMenuDefinition definition = this.loader.load("amount-selector", yaml);
      ZMenuItemDefinition custom = definition.getItems().get("custom");

      assertEquals("AMOUNT_INPUT", custom.getType());
   }
}
