package net.zaminmc.zaminshop.command.shop;

import net.zaminmc.zaminshop.bootstrap.lifecycle.ReloadResult;
import net.zaminmc.zaminshop.bootstrap.lifecycle.ReloadScope;
import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.service.migration.MigrationReport;
import net.zaminmc.zaminshop.service.migration.ShopMigrationService;
import java.io.IOException;
import java.util.Arrays;
import java.util.Locale;

/**
 * One-command migration from ShopGUIPlus or EconomyShopGUI. Reads the source
 * plugin's data folder, writes a ZaminShop pack, registers it, and reloads.
 */
public class MigrateSubcommand extends ZaminSubCommand {
   public MigrateSubcommand() {
      this.aliases.add("migratefrom");
      this.aliases.add("migrate");
      this.correctUsage = "/zaminshop migratefrom <shopguiplus|economyshopgui>";
      this.permission = "zaminshop.admin.migrate";
      this.senderMustBePlayer = false;
   }

   @Override
   public void execute() {
      ShopMigrationService.Source source = ShopMigrationService.Source.fromToken(this.args.length > 0 ? this.args[0] : null);
      if (source == null) {
         this.msg("&cUsage: " + this.correctUsage);
         this.msg("&7Supported sources: " + Arrays.toString(
            Arrays.stream(ShopMigrationService.Source.values()).map(ShopMigrationService.Source::getCommandToken).toArray()));
         return;
      }

      String requestedPackId = this.args.length > 1 ? this.args[1] : null;
      this.msg("&7Migrating from &f" + source.getFolderName() + "&7...");

      MigrationReport report;
      try {
         report = new ShopMigrationService(this.main).migrate(source, requestedPackId);
      } catch (IOException exception) {
         this.msg("&cMigration failed: " + exception.getMessage());
         this.msg("&7Nothing was written or changed.");
         return;
      }

      for (String warning : report.getWarnings()) {
         this.msg("&eMigration warning: " + warning);
      }

      for (String note : report.getNotes()) {
         this.msg("&8- &7" + note);
      }

      this.msg("&a" + report.buildSummary());

      ReloadResult result = this.main.getLifecycle().reloadFull(false);
      if (result != null && result.isSuccess()) {
         this.main.getShopManager().closeAllGuis();
         this.msg("&aMigration complete and shops reloaded. The categories are now live in /shop.");
         this.msg("&7Next steps: check the main menu layout, then adjust prices as needed.");
      } else {
         this.msg("&eMigration files were written, but the reload reported problems. Run /zaminshop check for details.");
      }
   }
}
