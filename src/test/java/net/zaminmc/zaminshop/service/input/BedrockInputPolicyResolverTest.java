package net.zaminmc.zaminshop.service.input;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BedrockInputPolicyResolverTest {
   private final BedrockInputPolicyResolver resolver = new BedrockInputPolicyResolver();

   @Test
   void leavesRequestedModeAloneForJavaPlayers() {
      assertEquals(
         InputMode.SIGN,
         this.resolver.resolveRequestedMode(InputMode.SIGN, InputMode.CHAT, BedrockInputPolicy.FALLBACK, false)
      );
   }

   @Test
   void allowsSignWhenBedrockPolicyAllowsIt() {
      assertEquals(
         InputMode.SIGN,
         this.resolver.resolveRequestedMode(InputMode.SIGN, InputMode.CHAT, BedrockInputPolicy.ALLOW, true)
      );
   }

   @Test
   void routesBedrockSignRequestsToConfiguredFallback() {
      assertEquals(
         InputMode.CHAT,
         this.resolver.resolveRequestedMode(InputMode.SIGN, InputMode.CHAT, BedrockInputPolicy.FALLBACK, true)
      );
   }

   @Test
   void routesBedrockSignRequestsToChatWhenConfigured() {
      assertEquals(
         InputMode.CHAT,
         this.resolver.resolveRequestedMode(InputMode.SIGN, InputMode.CHAT, BedrockInputPolicy.CHAT, true)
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
