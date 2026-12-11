package net.zaminmc.zaminshop.service.migration;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;

/**
 * Entry point for one-command migrations from ShopGUIPlus and EconomyShopGUI.
 * Reads the source plugin's data folder next to ZaminShop's, converts every
 * shop into a ZaminShop pack, registers the pack, and reports what happened.
 */
public class ShopMigrationService {
   private final ZaminShopPlugin plugin;

   public ShopMigrationService(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   public enum Source {
      SHOPGUIPLUS("ShopGUIPlus", "migrated_shopguiplus", "shopguiplus"),
      ECONOMYSHOPGUI("EconomyShopGUI", "migrated_economyshopgui", "economyshopgui");

      private final String folderName;
      private final String defaultPackId;
      private final String commandToken;

      Source(String folderName, String defaultPackId, String commandToken) {
         this.folderName = folderName;
         this.defaultPackId = defaultPackId;
         this.commandToken = commandToken;
      }

      public String getFolderName() {
         return this.folderName;
      }

      public String getDefaultPackId() {
         return this.defaultPackId;
      }

      public String getCommandToken() {
         return this.commandToken;
      }

      public static Source fromToken(String token) {
         if (token == null) {
            return null;
         }

         String normalized = token.trim().toLowerCase(java.util.Locale.ROOT).replace('-', '_').replace(' ', '_');
         for (Source source : values()) {
            if (source.commandToken.equals(normalized) || source.name().toLowerCase(java.util.Locale.ROOT).equals(normalized)) {
               return source;
            }
         }

         return null;
      }
   }

   public MigrationReport migrate(Source source, String requestedPackId) throws IOException {
      // requestedPackId is accepted for command compatibility; the single-shop
      // layout derives file names from the migration source instead.
      MigrationReport report = new MigrationReport();
      File pluginsFolder = this.plugin.getDataFolder().getParentFile();
      File sourceFolder = new File(pluginsFolder, source.getFolderName());
      if (!sourceFolder.isDirectory()) {
         throw new IOException(source.getFolderName() + " was not found at " + sourceFolder + ". Install its config folder next to ZaminShop.");
      }

      List<ShopPackWriter.MigratedCategory> categories;
      if (source == Source.SHOPGUIPLUS) {
         categories = ShopGuiPlusMigrator.migrate(new File(sourceFolder, "shops"), report);
      } else {
         categories = EconomyShopGuiMigrator.migrate(new File(sourceFolder, "shops"), new File(sourceFolder, "sections"), report);
      }

      if (categories.isEmpty()) {
         throw new IOException("no migratable shops were found in " + sourceFolder + ". Nothing was written.");
      }

      String sourcePrefix = source.getDefaultPackId().replace("migrated_", "");
      String mainMenuTitle = source == Source.SHOPGUIPLUS
         ? readShopGuiPlusMenuTitle(sourceFolder)
         : readEconomyShopGuiMenuTitle(sourceFolder);

      File categoriesFolder = ShopPackWriter.write(this.plugin.getDataFolder(), sourcePrefix, mainMenuTitle, categories);
      report.note("Categories written to " + categoriesFolder.getPath() + "; they appear in the engine main menu grid automatically.");
      report.note("The migrated items use the vault currency; section-specific economies from the source are not carried over.");
      return report;
   }

   private static String readShopGuiPlusMenuTitle(File sourceFolder) {
      Map<String, Object> config = ShopGuiPlusMigrator.loadOrdered(new File(sourceFolder, "config.yml"));
      String title = config == null ? null : ShopGuiPlusMigrator.text(config.get("shopMenuName"), null);
      return title == null || title.trim().isEmpty() ? "&3&lShop" : title;
   }

   private static String readEconomyShopGuiMenuTitle(File sourceFolder) {
      Map<String, Object> config = ShopGuiPlusMigrator.loadOrdered(new File(sourceFolder, "config.yml"));
      String title = config == null ? null : ShopGuiPlusMigrator.text(config.get("shop-title"), null);
      return title == null || title.trim().isEmpty() ? "&d&lShop" : title;
   }
}
