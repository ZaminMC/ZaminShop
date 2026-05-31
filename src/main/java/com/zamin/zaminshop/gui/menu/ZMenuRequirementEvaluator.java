package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.gui.menu.model.ZMenuContext;
import com.zamin.zaminshop.gui.menu.model.ZRequirement;
import com.zamin.zaminshop.gui.menu.model.ZRequirementRule;
import com.zamin.zaminshop.security.permission.PermissionManager;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.PlaceholderUtils;
import java.util.Map;
import java.util.regex.Pattern;
import org.apache.commons.lang.StringUtils;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class ZMenuRequirementEvaluator {
   private final ZaminShopPlugin plugin;

   public ZMenuRequirementEvaluator(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   public boolean test(Player player, ZRequirement requirement, ZMenuContext context) {
      if (requirement == null || requirement.isEmpty()) {
         return true;
      }

      for(ZRequirementRule rule : requirement.getRules().values()) {
         if (!this.testRule(player, rule, context)) {
            return false;
         }
      }

      return true;
   }

   private boolean testRule(Player player, ZRequirementRule rule, ZMenuContext context) {
      String type = normalizeType(rule.getType());
      if ("has permission".equals(type)) {
         return PermissionManager.hasPermission(player, this.resolve(rule.getOption("permission"), player, context));
      }

      if ("!has permission".equals(type)) {
         return !PermissionManager.hasPermission(player, this.resolve(rule.getOption("permission"), player, context));
      }

      if ("has money".equals(type)) {
         try {
            return this.plugin.getEconomyManager().getDefaultEconomyProvider().has(player, Double.parseDouble(this.resolve(rule.getOption("amount"), player, context)));
         } catch (NumberFormatException ignored) {
            return false;
         }
      }

      if ("has item".equals(type)) {
         ItemStack item = this.loadRequirementItem(rule, player, context);
         if (item == null) {
            return false;
         }

         int requiredAmount = item.getAmount();
         int found = 0;
         for(ItemStack content : player.getInventory().getContents()) {
            if (content != null && ItemUtils.compareItemStacks(content, item, true, true, true, false, true, true)) {
               found += content.getAmount();
               if (found >= requiredAmount) {
                  return true;
               }
            }
         }

         return false;
      }

      if ("string contains".equals(type)) {
         return this.resolve(rule.getOption("input"), player, context).contains(this.resolve(rule.getOption("output"), player, context));
      }

      if ("string equals".equals(type)) {
         return this.resolve(rule.getOption("input"), player, context).equals(this.resolve(rule.getOption("output"), player, context));
      }

      if ("string equals ignorecase".equals(type)) {
         return this.resolve(rule.getOption("input"), player, context).equalsIgnoreCase(this.resolve(rule.getOption("output"), player, context));
      }

      if ("regex matches".equals(type)) {
         return Pattern.compile(this.resolve(rule.getOption("regex"), player, context)).matcher(this.resolve(rule.getOption("input"), player, context)).matches();
      }

      if (">".equals(type) || ">=".equals(type) || "==".equals(type) || "<=".equals(type) || "<".equals(type)) {
         return this.compareNumeric(type, rule, player, context);
      }

      return false;
   }

   private boolean compareNumeric(String type, ZRequirementRule rule, Player player, ZMenuContext context) {
      try {
         double input = Double.parseDouble(this.resolve(rule.getOption("input"), player, context));
         double output = Double.parseDouble(this.resolve(rule.getOption("output"), player, context));
         switch (type) {
            case ">":
               return input > output;
            case ">=":
               return input >= output;
            case "==":
               return input == output;
            case "<=":
               return input <= output;
            case "<":
               return input < output;
            default:
               return false;
         }
      } catch (NumberFormatException ignored) {
         return false;
      }
   }

   private ItemStack loadRequirementItem(ZRequirementRule rule, Player player, ZMenuContext context) {
      YamlConfiguration config = new YamlConfiguration();
      config.set("item.material", this.resolve(rule.getOption("material"), player, context));
      config.set("item.quantity", parseAmount(this.resolve(rule.getOption("amount"), player, context)));
      if (StringUtils.isNotBlank(rule.getOption("name"))) {
         config.set("item.name", this.resolve(rule.getOption("name"), player, context));
      }
      if (StringUtils.isNotBlank(rule.getOption("data"))) {
         config.set("item.damage", this.resolve(rule.getOption("data"), player, context));
      }

      if (StringUtils.isNotBlank(rule.getOption("lore"))) {
         config.set("item.lore", java.util.Collections.singletonList(this.resolve(rule.getOption("lore"), player, context)));
      }

      try {
         return ItemUtils.loadItemStackFromConfig(config, "item");
      } catch (RuntimeException ignored) {
         return null;
      }
   }

   private String resolve(String value, Player player, ZMenuContext context) {
      Map<String, String> placeholders = context == null ? java.util.Collections.emptyMap() : context.getPlaceholders();
      return PlaceholderUtils.apply(player, value == null ? "" : value, placeholders);
   }

   private int parseAmount(String value) {
      try {
         return Math.max(1, Integer.parseInt(value));
      } catch (NumberFormatException ignored) {
         return 1;
      }
   }

   private static String normalizeType(String type) {
      return type == null ? "" : type.trim().toLowerCase(java.util.Locale.ROOT);
   }
}
