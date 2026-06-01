package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.gui.menu.model.ZMenuContext;
import com.zamin.zaminshop.gui.menu.model.ZRequirement;
import com.zamin.zaminshop.gui.menu.model.ZRequirementResult;
import com.zamin.zaminshop.gui.menu.model.ZRequirementRule;
import com.zamin.zaminshop.config.Settings;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.when;

class ZMenuRequirementEvaluatorTest {
   @Test
   void optionalRequirementsRespectMinimumRequirementsAndStopAtSuccess() {
      ZMenuRequirementEvaluator evaluator = new ZMenuRequirementEvaluator(null);
      Map<String, Object> firstRuleOptions = new LinkedHashMap<>();
      firstRuleOptions.put("type", "string equals");
      firstRuleOptions.put("input", "yes");
      firstRuleOptions.put("output", "yes");
      Map<String, Object> secondRuleOptions = new LinkedHashMap<>();
      secondRuleOptions.put("type", "string equals");
      secondRuleOptions.put("input", "no");
      secondRuleOptions.put("output", "yes");

      Map<String, ZRequirementRule> rules = new LinkedHashMap<>();
      rules.put("first", new ZRequirementRule("first", "string equals", firstRuleOptions, true, Collections.singletonList("[message] first-success"), Collections.singletonList("[message] first-deny")));
      rules.put("second", new ZRequirementRule("second", "string equals", secondRuleOptions, true, Collections.singletonList("[message] second-success"), Collections.singletonList("[message] second-deny")));

      ZRequirement requirement = new ZRequirement(rules, 1, true, Collections.singletonList("[message] requirement-success"), Collections.singletonList("[message] requirement-deny"));
      ZRequirementResult result = evaluator.evaluate(null, requirement, new ZMenuContext(null, null, null, null, null, Collections.emptyMap()));

      assertTrue(result.passed());
      assertEquals(Arrays.asList("[message] first-success", "[message] requirement-success"), result.getSuccessActions());
      assertTrue(result.getDenyActions().isEmpty());
   }

   @Test
   void failedRequirementsCollectRuleAndGlobalDenyActions() {
      ZMenuRequirementEvaluator evaluator = new ZMenuRequirementEvaluator(null);
      Map<String, Object> ruleOptions = new LinkedHashMap<>();
      ruleOptions.put("input", "no");
      ruleOptions.put("output", "yes");

      Map<String, ZRequirementRule> rules = new LinkedHashMap<>();
      rules.put("only", new ZRequirementRule("only", "string equals", ruleOptions, false, Collections.emptyList(), Collections.singletonList("[message] rule-deny")));

      ZRequirement requirement = new ZRequirement(rules, 0, false, Collections.emptyList(), Collections.singletonList("[message] requirement-deny"));
      ZRequirementResult result = evaluator.evaluate(null, requirement, new ZMenuContext(null, null, null, null, null, Collections.emptyMap()));

      assertFalse(result.passed());
      assertEquals(Arrays.asList("[message] rule-deny", "[message] requirement-deny"), result.getDenyActions());
   }

   @Test
   void supportsPermissionSetsAndExperienceChecks() {
      boolean previousPermissionCacheState = Settings.disablePermissionCache;
      Settings.disablePermissionCache = true;

      Player player = mock(Player.class);
      World world = mock(World.class);
      when(world.getName()).thenReturn("world");
      when(player.getName()).thenReturn("Zamin");
      when(player.getDisplayName()).thenReturn("Zamin");
      when(player.getUniqueId()).thenReturn(UUID.randomUUID());
      when(player.getWorld()).thenReturn(world);
      when(player.hasPermission("zaminshop.alpha")).thenReturn(true);
      when(player.hasPermission("zaminshop.beta")).thenReturn(false);
      when(player.hasPermission("zaminshop.*")).thenReturn(false);
      when(player.getLevel()).thenReturn(12);
      when(player.getTotalExperience()).thenReturn(250);

      ZMenuRequirementEvaluator evaluator = new ZMenuRequirementEvaluator(null);

      Map<String, Object> permissionOptions = new LinkedHashMap<>();
      permissionOptions.put("permissions", Arrays.asList("zaminshop.alpha", "zaminshop.beta"));
      permissionOptions.put("minimum", "1");
      Map<String, Object> experienceOptions = new LinkedHashMap<>();
      experienceOptions.put("amount", "10");
      experienceOptions.put("level", "true");

      Map<String, ZRequirementRule> rules = new LinkedHashMap<>();
      rules.put("permissions", new ZRequirementRule("permissions", "has permissions", permissionOptions, false, Collections.emptyList(), Collections.emptyList()));
      rules.put("experience", new ZRequirementRule("experience", "has exp", experienceOptions, false, Collections.emptyList(), Collections.emptyList()));

      ZRequirement requirement = new ZRequirement(rules, 0, false, Collections.emptyList(), Collections.emptyList());
      try {
         assertTrue(evaluator.evaluate(player, requirement, new ZMenuContext(null, player, null, null, null, Collections.emptyMap())).passed());
      } finally {
         Settings.disablePermissionCache = previousPermissionCacheState;
      }
   }

   @Test
   void supportsStringLengthAndObjectChecks() {
      ZMenuRequirementEvaluator evaluator = new ZMenuRequirementEvaluator(null);

      Map<String, Object> nameLengthOptions = new LinkedHashMap<>();
      nameLengthOptions.put("input", "builder");
      nameLengthOptions.put("min", "3");
      nameLengthOptions.put("max", "12");
      Map<String, Object> integerObjectOptions = new LinkedHashMap<>();
      integerObjectOptions.put("input", "42");
      integerObjectOptions.put("object", "int");

      Map<String, ZRequirementRule> rules = new LinkedHashMap<>();
      rules.put("length", new ZRequirementRule("length", "string length", nameLengthOptions, false, Collections.emptyList(), Collections.emptyList()));
      rules.put("object", new ZRequirementRule("object", "is object", integerObjectOptions, false, Collections.emptyList(), Collections.emptyList()));

      ZRequirement requirement = new ZRequirement(rules, 0, false, Collections.emptyList(), Collections.emptyList());
      assertTrue(evaluator.evaluate(null, requirement, new ZMenuContext(null, null, null, null, null, Collections.emptyMap())).passed());
   }

   @Test
   void supportsItemRequirementAndNotEqualsComparator() {
      Player player = mock(Player.class);
      PlayerInventory inventory = mock(PlayerInventory.class);
      World world = mock(World.class);
      ItemStack melon = mock(ItemStack.class);
      when(world.getName()).thenReturn("world");
      when(player.getName()).thenReturn("Zamin");
      when(player.getDisplayName()).thenReturn("Zamin");
      when(player.getUniqueId()).thenReturn(UUID.randomUUID());
      when(player.getWorld()).thenReturn(world);
      when(melon.getType()).thenReturn(Material.STONE);
      when(melon.getAmount()).thenReturn(16);
      when(player.getInventory()).thenReturn(inventory);
      when(inventory.getContents()).thenReturn(new ItemStack[] { melon });
      when(inventory.getArmorContents()).thenReturn(new ItemStack[4]);

      ZMenuRequirementEvaluator evaluator = new ZMenuRequirementEvaluator(null);
      Map<String, ZRequirementRule> rules = new LinkedHashMap<>();

      Map<String, Object> itemOptions = new LinkedHashMap<>();
      itemOptions.put("material", "STONE");
      itemOptions.put("amount", "4");
      rules.put("item", new ZRequirementRule("item", "has item", itemOptions, false, Collections.emptyList(), Collections.emptyList()));

      Map<String, Object> comparatorOptions = new LinkedHashMap<>();
      comparatorOptions.put("input", "5");
      comparatorOptions.put("output", "6");
      rules.put("compare", new ZRequirementRule("compare", "!=", comparatorOptions, false, Collections.emptyList(), Collections.emptyList()));

      ZRequirement requirement = new ZRequirement(rules, 0, false, Collections.emptyList(), Collections.emptyList());
      assertTrue(evaluator.evaluate(player, requirement, new ZMenuContext(null, player, null, null, null, Collections.emptyMap())).passed());
   }

   @Test
   void supportsIsNearRequirement() {
      Player player = mock(Player.class);
      World world = mock(World.class);
      when(world.getName()).thenReturn("world");
      when(player.getName()).thenReturn("Zamin");
      when(player.getDisplayName()).thenReturn("Zamin");
      when(player.getUniqueId()).thenReturn(UUID.randomUUID());
      when(player.getWorld()).thenReturn(world);
      when(player.getLocation()).thenReturn(new Location(world, 102, 64, 102));

      ZMenuRequirementEvaluator evaluator = new ZMenuRequirementEvaluator(null);
      Map<String, Object> locationOptions = new LinkedHashMap<>();
      locationOptions.put("location", "world,100,64,100");
      locationOptions.put("distance", "5");

      Map<String, ZRequirementRule> rules = new LinkedHashMap<>();
      rules.put("near", new ZRequirementRule("near", "is near", locationOptions, false, Collections.emptyList(), Collections.emptyList()));
      ZRequirement requirement = new ZRequirement(rules, 0, false, Collections.emptyList(), Collections.emptyList());
      assertTrue(evaluator.evaluate(player, requirement, new ZMenuContext(null, player, null, null, null, Collections.emptyMap())).passed());
   }

   @Test
   void supportsJavascriptExpressions() {
      MenuJavascriptExpressionEvaluator evaluator = new MenuJavascriptExpressionEvaluator();
      assertTrue(evaluator.evaluate("(5 >= 4) && ('abc' != 'xyz')"));
      assertFalse(evaluator.evaluate("(5 < 4) || false"));
   }

   @Test
   void supportsPersistentMetaRequirements() {
      com.zamin.zaminshop.bootstrap.ZaminShopPlugin plugin = mock(com.zamin.zaminshop.bootstrap.ZaminShopPlugin.class);
      when(plugin.getName()).thenReturn("ZaminShop");

      Player player = mock(Player.class);
      World world = mock(World.class);
      PersistentDataContainer container = mock(PersistentDataContainer.class);
      when(world.getName()).thenReturn("world");
      when(player.getName()).thenReturn("Zamin");
      when(player.getDisplayName()).thenReturn("Zamin");
      when(player.getUniqueId()).thenReturn(UUID.randomUUID());
      when(player.getWorld()).thenReturn(world);
      when(player.getPersistentDataContainer()).thenReturn(container);
      when(container.has(any(NamespacedKey.class), any(PersistentDataType.class))).thenReturn(true);
      when(container.get(any(NamespacedKey.class), any(PersistentDataType.class))).thenReturn(15);

      ZMenuRequirementEvaluator evaluator = new ZMenuRequirementEvaluator(plugin);
      Map<String, Object> metaOptions = new LinkedHashMap<>();
      metaOptions.put("key", "tokens");
      metaOptions.put("meta_type", "integer");
      metaOptions.put("value", "10");

      Map<String, ZRequirementRule> rules = new LinkedHashMap<>();
      rules.put("meta", new ZRequirementRule("meta", "has meta", metaOptions, false, Collections.emptyList(), Collections.emptyList()));
      ZRequirement requirement = new ZRequirement(rules, 0, false, Collections.emptyList(), Collections.emptyList());

      assertTrue(evaluator.evaluate(player, requirement, new ZMenuContext(plugin, player, null, null, null, Collections.emptyMap())).passed());
   }
}
