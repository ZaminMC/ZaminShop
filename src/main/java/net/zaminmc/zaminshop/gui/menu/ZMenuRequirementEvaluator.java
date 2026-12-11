package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuContext;
import net.zaminmc.zaminshop.gui.menu.model.ZRequirement;
import net.zaminmc.zaminshop.gui.menu.model.ZRequirementResult;
import net.zaminmc.zaminshop.gui.menu.model.ZRequirementRule;
import net.zaminmc.zaminshop.security.permission.PermissionManager;
import net.zaminmc.zaminshop.platform.item.MaterialNameResolver;
import net.zaminmc.zaminshop.platform.item.ResolvedMaterial;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import net.zaminmc.zaminshop.util.NumberUtils;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.apache.commons.lang.StringUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class ZMenuRequirementEvaluator {
   private final ZaminShopPlugin plugin;
   private final MenuJavascriptExpressionEvaluator javascriptEvaluator = new MenuJavascriptExpressionEvaluator();

   public ZMenuRequirementEvaluator(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   public boolean test(Player player, ZRequirement requirement, ZMenuContext context) {
      return this.evaluate(player, requirement, context).passed();
   }

   public ZRequirementResult evaluate(Player player, ZRequirement requirement, ZMenuContext context) {
      if (requirement == null || requirement.isEmpty()) {
         return new ZRequirementResult(true, requirement == null ? Collections.emptyList() : requirement.getSuccessActions(), Collections.emptyList());
      }

      List<String> successActions = new ArrayList<>();
      List<String> denyActions = new ArrayList<>();
      List<ZRequirementRule> optionalRules = new ArrayList<>();

      for (ZRequirementRule rule : requirement.getRules().values()) {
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
      for (ZRequirementRule rule : optionalRules) {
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
      switch (type) {
         case "has permission":
            return player != null && PermissionManager.hasPermission(player, this.resolve(rule.getOption("permission"), player, context));
         case "has permissions":
            return this.hasPermissions(player, rule, context);
         case "has money":
            return this.hasMoney(player, rule, context);
         case "has item":
            return this.hasItem(player, rule, context);
         case "has meta":
            return this.hasMeta(player, rule, context);
         case "has exp":
            return this.hasExperience(player, rule, context);
         case "is near":
            return this.isNear(player, rule, context);
         case "javascript":
            return this.evaluateJavascript(player, rule, context);
         case "string contains":
            return this.resolve(rule.getOption("input"), player, context).contains(this.resolve(rule.getOption("output"), player, context));
         case "string equals":
            return this.resolve(rule.getOption("input"), player, context).equals(this.resolve(rule.getOption("output"), player, context));
         case "string equals ignorecase":
            return this.resolve(rule.getOption("input"), player, context).equalsIgnoreCase(this.resolve(rule.getOption("output"), player, context));
         case "regex matches":
            return Pattern.compile(this.resolve(rule.getOption("regex"), player, context)).matcher(this.resolve(rule.getOption("input"), player, context)).matches();
         case "string length":
            return this.checkStringLength(rule, player, context);
         case "is object":
            return this.isObject(rule, player, context);
         case ">":
         case ">=":
         case "==":
         case "!=":
         case "<=":
         case "<":
            return this.compareNumeric(type, rule, player, context);
         default:
            return false;
      }
   }

   private boolean hasMoney(Player player, ZRequirementRule rule, ZMenuContext context) {
      try {
         String rawAmount = firstNonBlank(rule.getOption("amount"), rule.getOption("placeholder"));
         return this.plugin != null
            && this.plugin.getEconomyManager() != null
            && this.plugin.getEconomyManager().getDefaultEconomyProvider() != null
            && player != null
            && this.plugin.getEconomyManager().getDefaultEconomyProvider().has(player, Double.parseDouble(this.resolve(rawAmount, player, context)));
      } catch (NumberFormatException ignored) {
         return false;
      }
   }

   private boolean hasItem(Player player, ZRequirementRule rule, ZMenuContext context) {
      if (player == null) {
         return false;
      }

      ItemStack requiredItem = this.loadRequirementItem(rule, player, context);
      if (requiredItem == null) {
         return false;
      }

      if (requiredItem.getType() == Material.AIR) {
         return player.getInventory().firstEmpty() == -1;
      }

      int requiredAmount = Math.max(1, requiredItem.getAmount());
      int matchedAmount = 0;
      for (ItemStack inventoryItem : this.collectInventoryContents(player, readBoolean(rule, "offhand"), readBoolean(rule, "armor"))) {
         if (this.matchesRequiredItem(inventoryItem, requiredItem, rule, player, context)) {
            matchedAmount += inventoryItem.getAmount();
            if (matchedAmount >= requiredAmount) {
               return true;
            }
         }
      }

      return false;
   }

   private boolean matchesRequiredItem(ItemStack candidate, ItemStack requiredItem, ZRequirementRule rule, Player player, ZMenuContext context) {
      if (candidate == null || candidate.getType() == Material.AIR) {
         return false;
      }

      if (candidate.getType() != requiredItem.getType()) {
         return false;
      }

      if (rule.getOption("damage") != null) {
         if (candidate.getDurability() != requiredItem.getDurability()) {
            return false;
         }
      }

      ItemMeta candidateMeta = candidate.getItemMeta();
      if (readBoolean(rule, "strict")) {
         return this.isStrictMatch(candidateMeta);
      }

      String modelDataValue = rule.getOption("custom-model-data");
      if (modelDataValue != null && !this.matchesCustomModelData(candidateMeta, modelDataValue, player, context)) {
         return false;
      }

      if (!this.matchesDisplayName(candidateMeta, rule, player, context)) {
         return false;
      }

      return this.matchesLore(candidateMeta, rule, player, context);
   }

   private boolean isStrictMatch(ItemMeta candidateMeta) {
      if (candidateMeta == null) {
         return true;
      }

      if (candidateMeta.hasDisplayName() || candidateMeta.hasLore()) {
         return false;
      }

      return !this.hasCustomModelData(candidateMeta);
   }

   private boolean matchesCustomModelData(ItemMeta candidateMeta, String configuredModelData, Player player, ZMenuContext context) {
      Integer actualModelData = this.getCustomModelData(candidateMeta);
      if (actualModelData == null) {
         return false;
      }

      Integer requiredModelData = parseInteger(this.resolve(configuredModelData, player, context));
      return requiredModelData != null && actualModelData.intValue() == requiredModelData.intValue();
   }

   private boolean matchesDisplayName(ItemMeta candidateMeta, ZRequirementRule rule, Player player, ZMenuContext context) {
      String requiredName = rule.getOption("name");
      if (requiredName == null) {
         return true;
      }

      if (candidateMeta == null || !candidateMeta.hasDisplayName()) {
         return false;
      }

      String expectedName = ChatUtils.fixColors(this.resolve(requiredName, player, context));
      String actualName = ChatUtils.fixColors(candidateMeta.getDisplayName());
      boolean contains = readBoolean(rule, "name_contains");
      boolean ignoreCase = readBoolean(rule, "name_ignorecase");
      return this.matchesText(actualName, expectedName, contains, ignoreCase);
   }

   private boolean matchesLore(ItemMeta candidateMeta, ZRequirementRule rule, Player player, ZMenuContext context) {
      List<String> requiredLore = this.resolveRuleLore(rule, player, context);
      if (requiredLore.isEmpty()) {
         return true;
      }

      if (candidateMeta == null || !candidateMeta.hasLore() || candidateMeta.getLore() == null) {
         return false;
      }

      String expectedLore = String.join("&&", ChatUtils.fixColors(requiredLore));
      String actualLore = String.join("&&", ChatUtils.fixColors(candidateMeta.getLore()));
      boolean contains = readBoolean(rule, "lore_contains");
      boolean ignoreCase = readBoolean(rule, "lore_ignorecase");
      return this.matchesText(actualLore, expectedLore, contains, ignoreCase);
   }

   private boolean matchesText(String actual, String expected, boolean contains, boolean ignoreCase) {
      if (ignoreCase) {
         if (contains) {
            return org.apache.commons.lang3.StringUtils.containsIgnoreCase(actual, expected);
         }

         return actual.equalsIgnoreCase(expected);
      }

      if (contains) {
         return actual.contains(expected);
      }

      return actual.equals(expected);
   }

   private boolean hasMeta(Player player, ZRequirementRule rule, ZMenuContext context) {
      if (player == null) {
         return false;
      }

      String keyText = this.resolve(rule.getOption("key"), player, context);
      String typeName = normalizeType(rule.getOption("meta_type"));
      String expectedValue = this.resolve(rule.getOption("value"), player, context);
      if (StringUtils.isBlank(keyText) || StringUtils.isBlank(typeName) || StringUtils.isBlank(expectedValue)) {
         return false;
      }

      try {
         Method containerMethod = player.getClass().getMethod("getPersistentDataContainer");
         Object container = containerMethod.invoke(player);
         if (container == null) {
            return false;
         }

         Class<?> namespacedKeyClass = Class.forName("org.bukkit.NamespacedKey");
         Class<?> persistentDataTypeClass = Class.forName("org.bukkit.persistence.PersistentDataType");
         Object key = this.resolveNamespacedKey(namespacedKeyClass, keyText);
         Object dataType = this.resolvePersistentDataType(persistentDataTypeClass, typeName);
         if (key == null || dataType == null) {
            return false;
         }

         Method hasMethod = container.getClass().getMethod("has", namespacedKeyClass, persistentDataTypeClass);
         if (!(Boolean) hasMethod.invoke(container, key, dataType)) {
            return false;
         }

         Method getMethod = container.getClass().getMethod("get", namespacedKeyClass, persistentDataTypeClass);
         Object actualValue = getMethod.invoke(container, key, dataType);
         return this.matchesMetaValue(actualValue, typeName, expectedValue);
      } catch (ReflectiveOperationException | RuntimeException ignored) {
         return false;
      }
   }

   private Object resolveNamespacedKey(Class<?> namespacedKeyClass, String rawKey) throws ReflectiveOperationException {
      if (rawKey.contains(":")) {
         try {
            Method fromString = namespacedKeyClass.getMethod("fromString", String.class);
            return fromString.invoke(null, rawKey);
         } catch (NoSuchMethodException ignored) {
            return null;
         }
      }

      if (this.plugin == null) {
         return null;
      }

      Constructor<?> constructor = namespacedKeyClass.getConstructor(org.bukkit.plugin.Plugin.class, String.class);
      return constructor.newInstance(this.plugin, rawKey);
   }

   private Object resolvePersistentDataType(Class<?> persistentDataTypeClass, String typeName) throws ReflectiveOperationException {
      String normalizedType = typeName.toUpperCase(java.util.Locale.ROOT);
      if ("BOOLEAN".equals(normalizedType)) {
         return persistentDataTypeClass.getField("BYTE").get(null);
      }

      String fieldName = normalizedType.equals("INT") ? "INTEGER" : normalizedType;
      try {
         Field field = persistentDataTypeClass.getField(fieldName);
         return field.get(null);
      } catch (NoSuchFieldException ignored) {
         return null;
      }
   }

   private boolean matchesMetaValue(Object actualValue, String typeName, String expectedValue) {
      if (actualValue == null) {
         return false;
      }

      String normalizedType = typeName.toUpperCase(java.util.Locale.ROOT);
      switch (normalizedType) {
         case "STRING":
            return expectedValue.equalsIgnoreCase(String.valueOf(actualValue));
         case "BOOLEAN":
            boolean actualBoolean = actualValue instanceof Number ? ((Number) actualValue).intValue() != 0 : Boolean.parseBoolean(String.valueOf(actualValue));
            return actualBoolean == Boolean.parseBoolean(expectedValue);
         case "DOUBLE":
            Double expectedDouble = parseDouble(expectedValue);
            return expectedDouble != null && Double.parseDouble(String.valueOf(actualValue)) >= expectedDouble;
         case "LONG":
         case "INTEGER":
         case "INT":
            Long expectedLong = parseLong(expectedValue);
            return expectedLong != null && Long.parseLong(String.valueOf(actualValue)) >= expectedLong;
         default:
            return false;
      }
   }

   private boolean hasExperience(Player player, ZRequirementRule rule, ZMenuContext context) {
      if (player == null) {
         return false;
      }

      Integer requiredAmount = parseInteger(this.resolve(rule.getOption("amount"), player, context));
      if (requiredAmount == null) {
         return false;
      }

      boolean levelCheck = readBoolean(rule, "level");
      return levelCheck ? player.getLevel() >= requiredAmount : player.getTotalExperience() >= requiredAmount;
   }

   private boolean isNear(Player player, ZRequirementRule rule, ZMenuContext context) {
      if (player == null) {
         return false;
      }

      String rawLocation = this.resolve(rule.getOption("location"), player, context);
      Double distance = parseDouble(this.resolve(rule.getOption("distance"), player, context));
      Location targetLocation = this.parseLocation(rawLocation, player);
      if (targetLocation == null || distance == null) {
         return false;
      }

      return player.getWorld().getName().equalsIgnoreCase(targetLocation.getWorld().getName()) && player.getLocation().distance(targetLocation) < distance;
   }

   private Location parseLocation(String rawLocation, Player player) {
      if (StringUtils.isBlank(rawLocation)) {
         return null;
      }

      String[] parts = rawLocation.split(",");
      if (parts.length < 4) {
         return null;
      }

      Double x = parseDouble(parts[1]);
      Double y = parseDouble(parts[2]);
      Double z = parseDouble(parts[3]);
      if (x == null || y == null || z == null) {
         return null;
      }

      org.bukkit.World world = Bukkit.getServer() == null ? null : Bukkit.getWorld(parts[0].trim());
      if (world == null && player != null && player.getWorld().getName().equalsIgnoreCase(parts[0].trim())) {
         world = player.getWorld();
      }

      return world == null ? null : new Location(world, x, y, z);
   }

   private boolean evaluateJavascript(Player player, ZRequirementRule rule, ZMenuContext context) {
      String expression = this.resolve(firstNonBlank(rule.getOption("expression"), rule.getOption("input")), player, context);
      return this.javascriptEvaluator.evaluate(expression);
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
            case "!=":
               return input != output;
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
      String damage = rule.getOption("damage");
      try {
         short durability = 0;
         if (StringUtils.isNotBlank(damage)) {
            durability = Short.parseShort(this.resolve(damage, player, context));
         }

         ResolvedMaterial material = MaterialNameResolver.resolve(this.resolve(rule.getOption("material"), player, context), durability);
         return new ItemStack(material.getMaterial(), parseAmount(this.resolve(rule.getOption("amount"), player, context)), material.getDurability());
      } catch (RuntimeException ignored) {
         return null;
      }
   }

   private List<String> resolveRuleLore(ZRequirementRule rule, Player player, ZMenuContext context) {
      List<String> lore = rule.getStringListOption("lore");
      if (lore.isEmpty()) {
         return Collections.emptyList();
      }

      List<String> resolvedLore = new ArrayList<>(lore.size());
      for (String line : lore) {
         resolvedLore.add(this.resolve(line, player, context));
      }

      return resolvedLore;
   }

   private List<ItemStack> collectInventoryContents(Player player, boolean includeOffhand, boolean includeArmor) {
      List<ItemStack> items = new ArrayList<>();
      Collections.addAll(items, player.getInventory().getContents());
      if (includeOffhand) {
         try {
            Method method = player.getInventory().getClass().getMethod("getExtraContents");
            Object extraContents = method.invoke(player.getInventory());
            if (extraContents instanceof ItemStack[]) {
               Collections.addAll(items, (ItemStack[]) extraContents);
            }
         } catch (ReflectiveOperationException ignored) {
         }
      }

      if (includeArmor) {
         Collections.addAll(items, player.getInventory().getArmorContents());
      }

      return items;
   }

   private String resolve(String value, Player player, ZMenuContext context) {
      Map<String, String> placeholders = context == null ? Collections.emptyMap() : context.getPlaceholders();
      // Requirement values are typed comparisons: internal placeholders only, so
      // a requirement can never silently depend on PlaceholderAPI being installed.
      net.zaminmc.zaminshop.service.placeholder.PlaceholderService placeholderService =
         net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance() == null ? null : net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getPlaceholderService();
      return placeholderService == null
         ? PlaceholderUtils.apply(player, value == null ? "" : value, placeholders)
         : placeholderService.applyTextSurface(player, value == null ? "" : value, placeholders, net.zaminmc.zaminshop.service.placeholder.PlaceholderSurface.REQUIREMENT_VALUE);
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
      for (String permission : permissions) {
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
            return parseDouble(input) != null;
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

   private static Long parseLong(String value) {
      if (value == null) {
         return null;
      }

      try {
         return Long.parseLong(value.trim());
      } catch (NumberFormatException ignored) {
         return null;
      }
   }

   private static Double parseDouble(String value) {
      if (value == null) {
         return null;
      }

      try {
         return Double.parseDouble(value.trim());
      } catch (NumberFormatException ignored) {
         return null;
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

   private static boolean readBoolean(ZRequirementRule rule, String key) {
      String value = rule.getOption(key);
      return value != null && Boolean.parseBoolean(value);
   }

   private static String firstNonBlank(String... values) {
      for (String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            return value;
         }
      }

      return null;
   }

   private boolean hasCustomModelData(ItemMeta itemMeta) {
      return this.getCustomModelData(itemMeta) != null;
   }

   private Integer getCustomModelData(ItemMeta itemMeta) {
      if (itemMeta == null) {
         return null;
      }

      try {
         Method hasMethod = itemMeta.getClass().getMethod("hasCustomModelData");
         if (!Boolean.TRUE.equals(hasMethod.invoke(itemMeta))) {
            return null;
         }

         Method getMethod = itemMeta.getClass().getMethod("getCustomModelData");
         Object value = getMethod.invoke(itemMeta);
         return value instanceof Number ? ((Number) value).intValue() : null;
      } catch (ReflectiveOperationException | RuntimeException ignored) {
         return null;
      }
   }
}
