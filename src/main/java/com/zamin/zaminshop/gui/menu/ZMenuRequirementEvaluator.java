package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.gui.menu.model.ZMenuContext;
import com.zamin.zaminshop.gui.menu.model.ZRequirement;
import com.zamin.zaminshop.gui.menu.model.ZRequirementResult;
import com.zamin.zaminshop.gui.menu.model.ZRequirementRule;
import com.zamin.zaminshop.security.permission.PermissionManager;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.NumberUtils;
import com.zamin.zaminshop.util.PlaceholderUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.apache.commons.lang.StringUtils;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class ZMenuRequirementEvaluator {
   private final ZaminShopPlugin plugin;

   public ZMenuRequirementEvaluator(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   public boolean test(Player player, ZRequirement requirement, ZMenuContext context) {
      return this.evaluate(player, requirement, context).passed();
   }

   public ZRequirementResult evaluate(Player player, ZRequirement requirement, ZMenuContext context) {
      if (requirement == null || requirement.isEmpty()) {
         return new ZRequirementResult(true, requirement == null ? java.util.Collections.emptyList() : requirement.getSuccessActions(), java.util.Collections.emptyList());
      }

      List<String> successActions = new ArrayList<>();
      List<String> denyActions = new ArrayList<>();
      List<ZRequirementRule> optionalRules = new ArrayList<>();

      for(ZRequirementRule rule : requirement.getRules().values()) {
         if (rule.isOptional()) {
            optionalRules.add(rule);
            continue;
         }

         boolean passed = this.testRule(player, rule, context);
         this.collectRuleActions(rule, passed, successActions, denyActions);
         if (!passed) {
            denyActions.addAll(requirement.getDenyActions());
            return new ZRequirementResult(false, successActions, denyActions);
         }
      }

      int requiredOptionalMatches = optionalRules.isEmpty() ? 0 : this.resolveOptionalRequirementCount(requirement, optionalRules.size());
      int matchedOptionalRules = 0;
      for(ZRequirementRule rule : optionalRules) {
         boolean passed = this.testRule(player, rule, context);
         this.collectRuleActions(rule, passed, successActions, denyActions);
         if (passed) {
            ++matchedOptionalRules;
            if (requirement.isStopAtSuccess() && matchedOptionalRules >= requiredOptionalMatches) {
               break;
            }
         }
      }

      boolean passed = matchedOptionalRules >= requiredOptionalMatches;
      if (passed) {
         successActions.addAll(requirement.getSuccessActions());
      } else {
         denyActions.addAll(requirement.getDenyActions());
      }

      return new ZRequirementResult(passed, successActions, denyActions);
   }

   private boolean testRule(Player player, ZRequirementRule rule, ZMenuContext context) {
      String type = normalizeType(rule.getType());
      boolean inverted = type.startsWith("!");
      String baseType = inverted ? normalizeType(type.substring(1)) : type;
      boolean matched = this.testRuleInternal(player, rule, context, baseType);
      return inverted ? !matched : matched;
   }

   private boolean testRuleInternal(Player player, ZRequirementRule rule, ZMenuContext context, String type) {
      if ("has permission".equals(type)) {
         return player != null && PermissionManager.hasPermission(player, this.resolve(rule.getOption("permission"), player, context));
      }

      if ("has permissions".equals(type)) {
         return this.hasPermissions(player, rule, context);
      }

      if ("has money".equals(type)) {
         try {
            String rawAmount = firstNonBlank(rule.getOption("amount"), rule.getOption("placeholder"));
            return this.plugin != null && this.plugin.getEconomyManager() != null && this.plugin.getEconomyManager().getDefaultEconomyProvider() != null && player != null && this.plugin.getEconomyManager().getDefaultEconomyProvider().has(player, Double.parseDouble(this.resolve(rawAmount, player, context)));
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

      if ("string length".equals(type)) {
         return this.checkStringLength(rule, player, context);
      }

      if ("is object".equals(type)) {
         return this.isObject(rule, player, context);
      }

      if ("has exp".equals(type)) {
         return this.hasExperience(player, rule, context);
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

   private boolean hasPermissions(Player player, ZRequirementRule rule, ZMenuContext context) {
      if (player == null) {
         return false;
      }

      List<String> permissions = rule.getStringListOption("permissions");
      if (permissions.isEmpty()) {
         return false;
      }

      int matchedPermissions = 0;
      for(String permission : permissions) {
         if (PermissionManager.hasPermission(player, this.resolve(permission, player, context))) {
            ++matchedPermissions;
         }
      }

      int minimumPermissions = parseAmount(this.resolve(rule.getOption("minimum"), player, context));
      if (rule.getOption("minimum") == null) {
         minimumPermissions = permissions.size();
      }

      return matchedPermissions >= Math.min(minimumPermissions, permissions.size());
   }

   private boolean hasExperience(Player player, ZRequirementRule rule, ZMenuContext context) {
      if (player == null) {
         return false;
      }

      String resolvedAmount = this.resolve(rule.getOption("amount"), player, context);
      int requiredAmount;
      try {
         requiredAmount = Integer.parseInt(resolvedAmount);
      } catch (NumberFormatException ignored) {
         return false;
      }

      boolean levelCheck = Boolean.parseBoolean(this.resolve(rule.getOption("level"), player, context));
      return levelCheck ? player.getLevel() >= requiredAmount : player.getTotalExperience() >= requiredAmount;
   }

   private boolean checkStringLength(ZRequirementRule rule, Player player, ZMenuContext context) {
      String input = this.resolve(rule.getOption("input"), player, context);
      Integer minimumLength = parseInteger(this.resolve(rule.getOption("min"), player, context));
      Integer maximumLength = parseInteger(this.resolve(rule.getOption("max"), player, context));
      if (minimumLength != null && input.length() < minimumLength) {
         return false;
      }

      return maximumLength == null || input.length() <= maximumLength;
   }

   private boolean isObject(ZRequirementRule rule, Player player, ZMenuContext context) {
      String input = this.resolve(rule.getOption("input"), player, context);
      String objectType = normalizeType(rule.getOption("object"));
      switch (objectType) {
         case "int":
         case "integer":
            return NumberUtils.isPositiveInteger(input) || parseInteger(input) != null;
         case "double":
            return isDouble(input);
         case "uuid":
            try {
               UUID.fromString(input);
               return true;
            } catch (IllegalArgumentException ignored) {
               return false;
            }
         case "player":
            return Bukkit.getPlayerExact(input) != null || isPlayerUuid(input);
         default:
            return false;
      }
   }

   private void collectRuleActions(ZRequirementRule rule, boolean passed, List<String> successActions, List<String> denyActions) {
      if (passed) {
         successActions.addAll(rule.getSuccessActions());
      } else {
         denyActions.addAll(rule.getDenyActions());
      }
   }

   private int resolveOptionalRequirementCount(ZRequirement requirement, int optionalRuleCount) {
      if (optionalRuleCount <= 0) {
         return 0;
      }

      if (requirement.getMinimumRequirements() <= 0) {
         return optionalRuleCount;
      }

      return Math.min(requirement.getMinimumRequirements(), optionalRuleCount);
   }

   private static Integer parseInteger(String value) {
      if (value == null) {
         return null;
      }

      try {
         return Integer.parseInt(value.trim());
      } catch (NumberFormatException ignored) {
         return null;
      }
   }

   private static boolean isDouble(String value) {
      if (value == null) {
         return false;
      }

      try {
         Double.parseDouble(value.trim());
         return true;
      } catch (NumberFormatException ignored) {
         return false;
      }
   }

   private static boolean isPlayerUuid(String value) {
      try {
         UUID uuid = UUID.fromString(value);
         return Bukkit.getPlayer(uuid) != null;
      } catch (IllegalArgumentException ignored) {
         return false;
      }
   }

   private static String firstNonBlank(String... values) {
      for(String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            return value;
         }
      }

      return null;
   }
}
