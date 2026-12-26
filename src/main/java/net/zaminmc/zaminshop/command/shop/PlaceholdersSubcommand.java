package net.zaminmc.zaminshop.command.shop;

import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import net.zaminmc.zaminshop.service.placeholder.ShopPlaceholderRegistry;
import net.zaminmc.zaminshop.util.ChatUtils;

/**
 * Lists every documented shop placeholder with the calling player's live value,
 * so owners can copy working placeholders instead of guessing key names.
 */
public final class PlaceholdersSubcommand extends ZaminSubCommand {
   public PlaceholdersSubcommand() {
      this.aliases.add("placeholders");
      this.aliases.add("ph");
      this.correctUsage = "/zaminshop placeholders";
      this.permission = "zaminshop.player.placeholders";
      this.senderMustBePlayer = true;
   }

   @Override
   public void execute() {
      ShopPlaceholderRegistry registry = this.main.getShopPlaceholderRegistry();
      if (registry == null) {
         this.msg("&cPlaceholder registry is not available yet. Try again in a moment.");
         return;
      }

      for(String line : this.main.getLanguageManager().getStringList("placeholders.header")) {
         this.msg(ChatUtils.fixColors(line));
      }

      for(ShopPlaceholderRegistry.Entry entry : registry.getEntries()) {
         String value = registry.resolveForDisplay(this.player, entry);
         String line = this.main.getLanguageManager().get(
            "placeholders.entry",
            "%placeholder%", entry.toPlaceholderSyntax(),
            "%description%", entry.getDescription(),
            "%value%", value
         );
         this.msg(ChatUtils.fixColors(line));
      }

      for(String line : this.main.getLanguageManager().getStringList("placeholders.footer")) {
         this.msg(ChatUtils.fixColors(line));
      }
   }
}
