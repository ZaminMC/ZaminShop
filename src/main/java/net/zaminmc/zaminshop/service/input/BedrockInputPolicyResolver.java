package net.zaminmc.zaminshop.service.input;

final class BedrockInputPolicyResolver {
   InputMode resolveRequestedMode(InputMode requestedMode, InputMode fallbackMode, BedrockInputPolicy policy, boolean bedrockPlayer) {
      if (!bedrockPlayer || requestedMode != InputMode.SIGN) {
         return requestedMode;
      }

      if (policy == BedrockInputPolicy.ALLOW) {
         return requestedMode;
      }
      if (policy == BedrockInputPolicy.CHAT) {
         return InputMode.CHAT;
      }
      if (fallbackMode == null || fallbackMode == InputMode.SIGN) {
         return InputMode.CHAT;
      }
      return fallbackMode;
   }
}
