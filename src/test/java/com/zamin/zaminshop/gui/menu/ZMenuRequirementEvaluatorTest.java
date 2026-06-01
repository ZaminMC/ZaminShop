package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.gui.menu.model.ZMenuContext;
import com.zamin.zaminshop.gui.menu.model.ZRequirement;
import com.zamin.zaminshop.gui.menu.model.ZRequirementResult;
import com.zamin.zaminshop.gui.menu.model.ZRequirementRule;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
}
