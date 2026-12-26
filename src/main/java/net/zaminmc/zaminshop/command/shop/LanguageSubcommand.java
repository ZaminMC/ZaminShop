package net.zaminmc.zaminshop.command.shop;

import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.service.language.Language;
import java.util.Locale;

public class LanguageSubcommand extends ZaminSubCommand {
   public LanguageSubcommand() {
      this.aliases.add("language");
      this.aliases.add("lang");
      this.correctUsage = "/zaminshop language [reload|<locale>]";
      this.permission = "zaminshop.admin.language";
      this.senderMustBePlayer = false;
   }

   public void execute() {
      if (this.args.length == 0 || "list".equalsIgnoreCase(this.args[0])) {
         this.listLanguages();
      } else if ("reload".equalsIgnoreCase(this.args[0])) {
         this.main.getLanguageManager().reload(Settings.language);
         this.msg(Lang.MSG_LANGUAGE_RELOADED.toMsg());
      } else {
         String code = this.args[0];
         if (!this.main.getLanguageManager().hasLanguage(code)) {
            this.msg(Lang.MSG_LANGUAGE_UNKNOWN.toMsg().replace("%language%", code));
            return;
         }

         if (Settings.language != null && Settings.language.equalsIgnoreCase(code)) {
            this.msg(Lang.MSG_LANGUAGE_ALREADY_ACTIVE.toMsg().replace("%language%", code));
            return;
         }

         this.main.getConfigMain().getConfig().set("language", code);
         this.main.getConfigMain().save();
         Settings.language = code;
         this.main.getLanguageManager().reload(code);
         this.msg(Lang.MSG_LANGUAGE_CHANGED.toMsg().replace("%language%", code));
      }
   }

   private void listLanguages() {
      this.msgConfigLines("MSG.LANGUAGE.LIST.HEADER");
      for(Language language : this.main.getLanguageManager().getLanguages()) {
         this.sendLanguageLine(language);
      }
      this.msgConfigLines("MSG.LANGUAGE.LIST.FOOTER");
   }

   private void sendLanguageLine(Language language) {
      String current = Settings.language != null && Settings.language.equalsIgnoreCase(language.getCode()) ? this.main.getLanguageManager().get("MSG.LANGUAGE.LIST.CURRENT") : "";
      this.sendCommandButtonLine(
         this.main.getLanguageManager().get("MSG.LANGUAGE.LIST.ENTRY", "%name%", language.getName(), "%code%", language.getCode(), "%author%", language.getAuthor(), "%current%", current),
         this.main.getLanguageManager().get("MSG.LANGUAGE.LIST.BUTTON", "%code%", language.getCode().toLowerCase(Locale.ROOT)),
         this.main.getLanguageManager().get("MSG.LANGUAGE.LIST.HOVER", "%code%", language.getCode().toLowerCase(Locale.ROOT), "%name%", language.getName()),
         "/zaminshop language " + language.getCode().toLowerCase(Locale.ROOT)
      );
   }
}
