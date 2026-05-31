package com.zamin.zaminshop.command.shop;

import com.zamin.zaminshop.common.support.BSubCommand;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.service.risk.RiskFinding;
import com.zamin.zaminshop.util.ChatUtils;

public class RiskSubcommand extends BSubCommand {
   public RiskSubcommand() {
      this.aliases.add("risk");
      this.correctUsage = "/zaminshop risk <list|confirm|reset> [riskId]";
      this.permission = "zaminshop.admin.risk";
      this.senderMustBePlayer = false;
   }

   public void execute() {
      if (this.args.length == 0 || "list".equalsIgnoreCase(this.args[0])) {
         if (this.main.getRiskGuardService().getFindings().isEmpty()) {
            this.msg(Lang.MSG_RISK_LIST_EMPTY.toMsg());
            return;
         }

         for(RiskFinding finding : this.main.getRiskGuardService().getFindings()) {
            this.msg(ChatUtils.fixColors(String.valueOf(Lang.PREFIX) + Lang.MSG_RISK_LIST_ENTRY.toString().replace("%level%", finding.getLevel().name()).replace("%riskId%", finding.getRiskId()).replace("%shop%", finding.getShopId()).replace("%item%", finding.getItemId()).replace("%material%", finding.getMaterial()).replace("%buy%", String.valueOf(finding.getBuyPrice())).replace("%sell%", String.valueOf(finding.getSellPrice())).replace("%reason%", finding.getReason())));
         }

         return;
      }

      if ("confirm".equalsIgnoreCase(this.args[0])) {
         if (this.args.length < 2) {
            this.sendCorrectUsage();
            return;
         }

         if (this.main.getRiskGuardService().confirm(this.args[1])) {
            this.msg(Lang.MSG_RISK_CONFIRM_OK.toMsg().replace("%riskId%", this.args[1].toUpperCase()));
         } else {
            this.msg(Lang.MSG_RISK_CONFIRM_UNKNOWN.toMsg().replace("%riskId%", this.args[1].toUpperCase()));
         }

         return;
      }

      if ("reset".equalsIgnoreCase(this.args[0])) {
         this.main.getRiskGuardService().reset();
         this.main.getRiskGuardService().analyze(this.main.getShopManager());
         this.msg(Lang.MSG_RISK_RESET_OK.toMsg());
         return;
      }

      this.sendCorrectUsage();
   }
}
