package com.zamin.zaminshop.service.input;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BedrockInputPolicyResolverTest {
   private final BedrockInputPolicyResolver resolver = new BedrockInputPolicyResolver();

   @Test
   void keepsRequestedModeWhenPlayerIsNotBedrock() {
      assertEquals(
         InputMode.SIGN,
         this.resolver.resolveRequestedMode(InputMode.SIGN, InputMode.ANVIL, BedrockInputPolicy.FALLBACK, false)
      );
   }

   @Test
   void keepsSignWhenBedrockPolicyAllowsIt() {
      assertEquals(
         InputMode.SIGN,
         this.resolver.resolveRequestedMode(InputMode.SIGN, InputMode.ANVIL, BedrockInputPolicy.ALLOW, true)
      );
   }

   @Test
   void routesBedrockSignRequestsToConfiguredFallback() {
      assertEquals(
         InputMode.ANVIL,
         this.resolver.resolveRequestedMode(InputMode.SIGN, InputMode.ANVIL, BedrockInputPolicy.FALLBACK, true)
      );
   }

   @Test
   void routesBedrockSignRequestsToChatWhenConfigured() {
      assertEquals(
         InputMode.CHAT,
         this.resolver.resolveRequestedMode(InputMode.SIGN, InputMode.ANVIL, BedrockInputPolicy.CHAT, true)
      );
   }

   @Test
   void avoidsLoopWhenFallbackIsAlsoSign() {
      assertEquals(
         InputMode.CHAT,
         this.resolver.resolveRequestedMode(InputMode.SIGN, InputMode.SIGN, BedrockInputPolicy.FALLBACK, true)
      );
   }
}
