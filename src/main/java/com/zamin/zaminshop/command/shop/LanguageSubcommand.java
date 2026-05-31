package com.zamin.zaminshop.command.shop;

import com.zamin.zaminshop.common.support.BSubCommand;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.service.language.Language;
import com.zamin.zaminshop.util.ChatUtils;
import java.util.Locale;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.entity.Player;

public class LanguageSubcommand extends BSubCommand {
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
      this.msg(ChatUtils.fixColors("&a--------------------"));
      this.msg(ChatUtils.fixColors("&a&lZaminShop &fLanguages"));
      this.msg(ChatUtils.fixColors("&a--------------------"));
      for(Language language : this.main.getLanguageManager().getLanguages()) {
         this.sendLanguageLine(language);
      }
      this.msg(ChatUtils.fixColors("&a--------------------"));
   }

   private void sendLanguageLine(Language language) {
      String current = Settings.language != null && Settings.language.equalsIgnoreCase(language.getCode()) ? " &a(Current)" : "";
      String line = ChatUtils.fixColors("&a" + language.getName() + " &8(" + language.getCode() + ")" + current);
      if (!(this.sender instanceof Player)) {
         this.msg(line + " - /zaminshop language " + language.getCode());
         return;
      }

      TextComponent component = new TextComponent(line);
      component.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/zaminshop language " + language.getCode().toLowerCase(Locale.ROOT)));
      ((Player)this.sender).spigot().sendMessage(component);
   }
}
