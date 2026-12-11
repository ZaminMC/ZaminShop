package net.zaminmc.zaminshop.config.canonical;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.common.support.ZaminConfig;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import java.io.StringReader;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ConfigCompatibilityValidatorTest {
   @Test
   void acceptsStructuredHeadsAndPriorityOverlays() {
      ConfigCompatibilityReport report = this.validate(
         "config-version: 2\n"
            + "size: 18\n"
            + "items:\n"
            + "  profile:\n"
            + "    material: head-%player_name%\n"
            + "    slot: 0\n"
            + "  filler:\n"
            + "    material: DIRT\n"
            + "    slots: [9]\n"
            + "    priority: 999\n"
            + "  action:\n"
            + "    material: STONE\n"
            + "    slot: 9\n"
            + "    priority: 1\n"
      );

      assertTrue(report.getErrors().isEmpty());
      assertTrue(report.getWarnings().isEmpty());
   }

   @Test
   void reportsAmbiguousSamePrioritySlots() {
      ConfigCompatibilityReport report = this.validate(
         "config-version: 2\n"
            + "size: 9\n"
            + "items:\n"
            + "  first:\n"
            + "    material: DIRT\n"
            + "    slot: 0\n"
            + "    priority: 1\n"
            + "  second:\n"
            + "    material: STONE\n"
            + "    slot: 0\n"
            + "    priority: 1\n"
      );

      assertEquals(1, report.getWarnings().size());
      assertTrue(report.getWarnings().get(0).getMessage().contains("conflicts"));
   }

   @Test
   void acceptsMutuallyExclusiveAmountSelectorControls() {
      ConfigCompatibilityReport report = this.validate(
         "shops/menus/amount-selector.yml",
         "config-version: 2\n"
            + "size: 54\n"
            + "items:\n"
            + "  control-set-16:\n"
            + "    material: STONE\n"
            + "    slot: 17\n"
            + "    priority: 1\n"
            + "  control-set-64:\n"
            + "    material: STONE\n"
            + "    slot: 17\n"
            + "    priority: 0\n"
            + "  open-bulk-buy-action:\n"
            + "    material: CHEST\n"
            + "    slot: 31\n"
            + "  open-bulk-sell-action:\n"
            + "    material: CHEST\n"
            + "    slot: 31\n"
      );

      assertTrue(report.getWarnings().isEmpty());
   }

   @Test
   void acceptsAmountSelectorFillOverlaysWithPriority() {
      ConfigCompatibilityReport report = this.validate(
         "shops/shared_menus/amount-selectors/default.yml",
         "config-version: 2\n"
            + "rows: 4\n"
            + "items:\n"
            + "  fill-empty-remove:\n"
            + "    material: STONE\n"
            + "    slots: [9-11]\n"
            + "    priority: 50\n"
            + "  control-set-1:\n"
            + "    type: AMOUNT_CONTROL\n"
            + "    amount-action: SET\n"
            + "    amount-value: 1\n"
            + "    material: DIRT\n"
            + "    slot: 9\n"
            + "    priority: 1\n"
            + "  confirm-buy-action:\n"
            + "    material: EMERALD\n"
            + "    slot: 33\n"
            + "    priority: 0\n"
            + "  confirm-sell-action:\n"
            + "    material: REDSTONE\n"
            + "    slot: 33\n"
            + "    priority: 1\n"
      );

      assertTrue(report.getWarnings().isEmpty());
   }

   @Test
   void reportsUnsafeItemCurrencyDefinition() {
      ConfigCompatibilityReport report = this.validate(
         "providers:\n"
            + "  item:\n"
            + "    type: ITEM\n"
            + "    enabled: true\n"
            + "    decimal-places: 0\n"
            + "    denominations:\n"
            + "      block:\n"
            + "        value: 9\n"
            + "        item:\n"
            + "          material: EMERALD_BLOCK\n"
      );

      assertEquals(1, report.getErrors().size());
      assertTrue(report.getErrors().get(0).getMessage().contains("atomic unit"));
   }

   @Test
   void acceptsEngineCategoryPageActions() {
      ConfigCompatibilityReport report = this.validate(
         "shops/menus/category.yml",
         "config-version: 2\n"
            + "size: 54\n"
            + "items:\n"
            + "  previous-page:\n"
            + "    material: ARROW\n"
            + "    slot: 48\n"
            + "    click_commands:\n"
            + "      - \"[zshop_category_page] prev\"\n"
            + "  next-page:\n"
            + "    material: ARROW\n"
            + "    slot: 50\n"
            + "    click_commands:\n"
            + "      - \"[zshop_category_page] next\"\n"
      );

      assertTrue(report.getWarnings().isEmpty());
   }

   @Test
   void acceptsBulkBuyAndBulkSellGuiActions() {
      ConfigCompatibilityReport report = this.validate(
         "shops/menus/bulk-buy.yml",
         "config-version: 2\n"
            + "size: 9\n"
            + "items:\n"
            + "  buy:\n"
            + "    material: CHEST\n"
            + "    slot: 0\n"
            + "    click_commands:\n"
            + "      - \"[zshop_bulk_buy] 1\"\n"
            + "  sell:\n"
            + "    material: CHEST\n"
            + "    slot: 1\n"
            + "    click_commands:\n"
            + "      - \"[zshop_bulk_sell] 1\"\n"
      );

      assertTrue(report.getWarnings().isEmpty());
   }

   @Test
   void ignoresDisabledNullSoundTokens() {
      ConfigCompatibilityReport report = this.validate(
         "config-version: 2\n"
            + "sounds:\n"
            + "  main-menu-open: \"null\"\n"
            + "  shop-open: \"\"\n"
            + "  buy-item: disabled\n"
      );

      assertTrue(report.getWarnings().isEmpty());
   }

   @Test
   void acceptsRuntimePlaceholderMaterials() {
      ConfigCompatibilityReport report = this.validate(
         "shops/shared_menus/amount-selectors/default.yml",
         "config-version: 2\n"
            + "items:\n"
            + "  selected-item:\n"
            + "    material: \"%selected-item%\"\n"
            + "    slot: 13\n"
      );

      assertTrue(report.getErrors().isEmpty());
   }

   private ConfigCompatibilityReport validate(String yaml) {
      return this.validate("config.yml", yaml);
   }

   private ConfigCompatibilityReport validate(String name, String yaml) {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      ZaminConfig config = mock(ZaminConfig.class);
      when(config.getName()).thenReturn(name);
      when(config.getConfig()).thenReturn(YamlConfiguration.loadConfiguration(new StringReader(yaml)));
      when(plugin.getConfigMain()).thenReturn(config);

      ServerCapabilities capabilities = new ServerCapabilities(
         "test",
         false,
         true,
         false,
         true,
         true,
         true,
         true,
         true,
         true
      );
      return new ConfigCompatibilityValidator(plugin, capabilities).validate();
   }
}
