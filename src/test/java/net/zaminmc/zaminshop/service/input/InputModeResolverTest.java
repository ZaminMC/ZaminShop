package net.zaminmc.zaminshop.service.input;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class InputModeResolverTest {
   @Test
   void alwaysEndsFallbackChainWithChat() {
      InputModeResolver resolver = new InputModeResolver();

      assertEquals(
         Arrays.asList(InputMode.SIGN, InputMode.CHAT),
         resolver.resolve(InputMode.SIGN, InputMode.CHAT).getChain()
      );
      assertEquals(
         Arrays.asList(InputMode.CHAT),
         resolver.resolve(InputMode.CHAT, InputMode.SIGN).getChain()
      );
   }

   @Test
   void skipsDuplicateFallbackModes() {
      InputModeResolver resolver = new InputModeResolver();

      assertEquals(
         Arrays.asList(InputMode.SIGN, InputMode.CHAT),
         resolver.resolve(InputMode.SIGN, InputMode.SIGN).getChain()
      );
   }
}
