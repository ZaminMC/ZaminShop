package net.zaminmc.zaminshop.command.shop;

import net.zaminmc.zaminshop.bootstrap.lifecycle.ReloadResult;
import net.zaminmc.zaminshop.bootstrap.lifecycle.ReloadScope;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.webhook.ShopWebhookEvent;
import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import net.zaminmc.zaminshop.util.ChatUtils;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.command.CommandSender;

public class ReloadSubcommand extends ZaminSubCommand {
   public ReloadSubcommand() {
      this.aliases.add("reload");
      this.correctUsage = "/zaminshop reload [shop <shop>|category <shop> <category>]";
      this.permission = "zaminshop.admin.reload";
      this.senderMustBePlayer = false;
   }

   public void execute() {
      int activeTransactions = this.main.getTransactionService().getLockService().getActiveLockCount();
      if (activeTransactions > 0) {
         this.msgConfig("messages.reload.denied-active-transactions", "%count%", String.valueOf(activeTransactions));
         return;
      }

      String scope = this.args.length == 0 ? "all" : this.args[0].toLowerCase(java.util.Locale.ROOT);
      ReloadResult result;
      if ("shop".equals(scope)) {
         if (this.args.length < 2) {
            this.msgConfig("messages.reload.usage-shop");
            return;
         }
         result = this.main.getLifecycle().reloadScoped(ReloadScope.shopPack(this.args[1]));
      } else if ("category".equals(scope)) {
         if (this.args.length < 3) {
            this.msgConfig("messages.reload.usage-category");
            return;
         }
         result = this.main.getLifecycle().reloadScoped(ReloadScope.category(this.args[1], this.args[2]));
      } else if ("all".equals(scope)) {
         result = this.main.getLifecycle().reloadFull(false);
      } else {
         this.sendCorrectUsage();
         return;
      }

      if (result == null) {
         result = ReloadResult.failure(ReloadScope.full(), Lang.MSG_RELOADFAILED.toString(), null, null);
      }

      if (result.isSuccess()) {
         this.main.getShopManager().closeAllGuis();
      }

      CommandSender sender = this.sender;
      String prefix = this.main.getLanguageManager().getPrefix();
      String key = result.isSuccess() ? "MSG.RELOADED" : "MSG.RELOADFAILED";
      for(String line : this.main.getLanguageManager().getFlexibleLines(key)) {
         sender.sendMessage(ChatUtils.fixColors(line));
      }

      String detail = this.buildDetail(result);
      if (!detail.isEmpty()) {
         sender.sendMessage(ChatUtils.fixColors(prefix + detail));
      }

      ShopLoadReport report = result.getShopLoadReport();
      if (report != null) {
         report.logToConsole(this.main);
      }
      this.publishReloadWebhook(sender, result);
   }

   private String buildDetail(ReloadResult result) {
      if (result == null || result.getScope() == null) {
         return "";
      }

      String scopeLabel = result.getScope().describe();
      if (result.isSuccess()) {
         return "&7Reload scope: &f" + scopeLabel;
      }

      String failure = result.getFailureMessage();
      if (failure == null || failure.trim().isEmpty() || Lang.MSG_RELOADFAILED.toString().equals(failure)) {
         return "&7Reload scope: &f" + scopeLabel;
      }

      return "&7Reload scope: &f" + scopeLabel + " &8| &c" + failure;
   }

   private void publishReloadWebhook(CommandSender sender, ReloadResult result) {
      if (this.main.getShopWebhookService() == null) {
         return;
      }
      Map<String, String> values = new LinkedHashMap<String, String>();
      values.put("player", sender == null ? "Console" : sender.getName());
      values.put("result", result != null && result.isSuccess() ? "success" : "failed");
      values.put("scope", result == null || result.getScope() == null ? "all" : result.getScope().describe());
      this.main.getShopWebhookService().publish(new ShopWebhookEvent("shop", "reload", values));
   }
}

