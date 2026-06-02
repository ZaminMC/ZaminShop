package com.zamin.zaminshop.command.shop;

import com.zamin.zaminshop.common.support.BSubCommand;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.service.risk.RiskFinding;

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

         this.msgConfigLines("MSG.RISK.LIST.HEADER", "%count%", String.valueOf(this.main.getRiskGuardService().getFindings().size()));
         for(RiskFinding finding : this.main.getRiskGuardService().getFindings()) {
            this.sendCommandButtonLine(
               this.main.getLanguageManager().get("MSG.RISK.LIST.ENTRY",
                  "%level%", finding.getLevel().name(),
                  "%riskId%", finding.getRiskId(),
                  "%shop%", finding.getShopId(),
                  "%item%", finding.getItemId(),
                  "%material%", finding.getMaterial(),
                  "%buy%", String.valueOf(finding.getBuyPrice()),
                  "%sell%", String.valueOf(finding.getSellPrice()),
                  "%reason%", finding.getReason()
               ),
               this.main.getLanguageManager().get("MSG.RISK.LIST.CONFIRM.BUTTON", "%riskId%", finding.getRiskId()),
               this.main.getLanguageManager().get("MSG.RISK.LIST.CONFIRM.HOVER", "%riskId%", finding.getRiskId(), "%shop%", finding.getShopId(), "%item%", finding.getItemId()),
               "/zaminshop risk confirm " + finding.getRiskId()
            );
         }
         this.msgConfigLines("MSG.RISK.LIST.FOOTER");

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
