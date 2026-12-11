package net.zaminmc.zaminshop.service.input;

import java.util.ArrayList;
import java.util.List;

final class InputModeResolver {
   InputResolution resolve(InputMode requestedMode, InputMode configuredFallback) {
      List<InputMode> chain = new ArrayList<InputMode>(3);
      InputMode resolvedRequested = requestedMode == null ? InputMode.CHAT : requestedMode;
      chain.add(resolvedRequested);
      if (resolvedRequested == InputMode.CHAT) {
         return new InputResolution(chain);
      }
      if (configuredFallback != null && configuredFallback != chain.get(0)) {
         chain.add(configuredFallback);
      }
      if (!chain.contains(InputMode.CHAT)) {
         chain.add(InputMode.CHAT);
      }
      return new InputResolution(chain);
   }

   static final class InputResolution {
      private final List<InputMode> chain;

      private InputResolution(List<InputMode> chain) {
         this.chain = chain;
      }

      List<InputMode> getChain() {
         return this.chain;
      }
   }
}
