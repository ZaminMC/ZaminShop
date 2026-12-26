package net.zaminmc.zaminshop.config.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MenuSettingsValidatorTest {
   @TempDir
   Path tempDir;

   @Test
   void listYamlFilesReturnsNestedYamlPathsAndClosesWalkStream() throws Exception {
      Path root = this.tempDir.resolve("menus");
      Files.createDirectories(root.resolve("nested"));
      Files.write(root.resolve("nested/test.yml"), "menu_title: test\n".getBytes(StandardCharsets.UTF_8));
      Files.write(root.resolve("nested/test.txt"), "ignore".getBytes(StandardCharsets.UTF_8));

      List<Path> files = MenuSettingsValidator.listYamlFiles(root.toFile());

      assertEquals(1, files.size());
      assertEquals(root.resolve("nested/test.yml"), files.get(0));
      Files.delete(files.get(0));
      Files.delete(root.resolve("nested/test.txt"));
      Files.delete(root.resolve("nested"));
   }

   @Test
   void bundledEngineMenuMaterialsValidateWithoutErrors() {
      // The exact palette of the bundled engine menus (shops/menus/*): all of
      // these must validate cleanly — on a modern runtime they resolve
      // natively, on a legacy runtime the documented legacy fallback accepts
      // the flattened names with a warning instead of an error.
      String[] bundledMaterials = new String[]{
         "CHEST", "GRAY_STAINED_GLASS_PANE", "RED_STAINED_GLASS_PANE",
         "LIME_STAINED_GLASS_PANE", "GREEN_STAINED_GLASS", "RED_STAINED_GLASS",
         "OAK_SIGN", "WRITABLE_BOOK", "REDSTONE_BLOCK", "BARRIER", "ARROW",
         "HOPPER", "GOLD_INGOT", "PAPER", "GOLD_NUGGET", "EMERALD",
         "COMPASS", "BREAD", "BLAZE_ROD"};

      MenuValidationReport report = new MenuValidationReport();
      for (String material : bundledMaterials) {
         MenuSettingsValidator.validateMaterial(
            report, "shops/menus/test.yml", "items.test.material", material);
      }

      assertFalse(report.hasErrors(), () -> "unexpected errors: " + report.getDiagnostics());
   }

   @Test
   void unknownMaterialNamesStillFailLoud() {
      MenuValidationReport report = new MenuValidationReport();
      MenuSettingsValidator.validateMaterial(
         report, "shops/menus/test.yml", "items.bad.material", "DEFINITELY_NOT_A_MATERIAL");
      // A name unknown to the runtime registry with no legacy equivalent must
      // keep failing loudly rather than being silently substituted.
      MenuSettingsValidator.validateMaterial(
         report, "shops/menus/test.yml", "items.bad2.material", "MOB_SPAWNER");

      assertTrue(report.hasErrors());
      assertEquals(2, report.getErrorCount());
      assertTrue(report.getDiagnostics().get(0).getMessage().contains("is not a valid material name"));
   }

   @Test
   void hookPrefixAndPlaceholderMaterialsAreSkipped() {
      MenuValidationReport report = new MenuValidationReport();
      for (String material : new String[]{
         "%player_head%", "placeholder-some_placeholder", "head-somevalue",
         "nexo-custom_item", "oraxen-custom_item", "base64-somevalue",
         "texture-somevalue", "hdb-somevalue", "itemstack-somevalue"}) {
         MenuSettingsValidator.validateMaterial(
            report, "shops/menus/test.yml", "items.hook.material", material);
      }

      assertFalse(report.hasErrors());
      assertFalse(report.hasWarnings());
   }

   @Test
   void dashSuffixedMaterialsValidateByTheirBaseName() {
      MenuValidationReport report = new MenuValidationReport();
      MenuSettingsValidator.validateMaterial(
         report, "shops/menus/test.yml", "items.data.material", "GRAY_STAINED_GLASS_PANE-1");

      assertFalse(report.hasErrors());
   }
}
