package com.zamin.zaminshop.service.input;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class InputModeResolverTest {
   @Test
   void keepsChatAsFinalFallback() {
      InputModeResolver resolver = new InputModeResolver();

      assertEquals(
         Arrays.asList(InputMode.SIGN, InputMode.ANVIL, InputMode.CHAT),
         resolver.resolve(InputMode.SIGN, InputMode.ANVIL).getChain()
      );
      assertEquals(
         Arrays.asList(InputMode.ANVIL, InputMode.CHAT),
         resolver.resolve(InputMode.ANVIL, InputMode.ANVIL).getChain()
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
      assertEquals(
         Arrays.asList(InputMode.ANVIL, InputMode.CHAT),
         resolver.resolve(InputMode.ANVIL, InputMode.ANVIL).getChain()
      );
   }
}
