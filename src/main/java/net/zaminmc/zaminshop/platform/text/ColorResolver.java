package net.zaminmc.zaminshop.platform.text;

import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import java.util.regex.Pattern;

public class ColorResolver {
   private static final Pattern HEX_COLOR_PATTERN = Pattern.compile("#[a-fA-F0-9]{6}");
   private final ServerCapabilities capabilities;

   public ColorResolver(ServerCapabilities capabilities) {
      this.capabilities = capabilities;
   }

   public String resolve(String text) {
      if (text == null || this.capabilities.supportsHexColors()) {
         return text;
      }

      return HEX_COLOR_PATTERN.matcher(text).replaceAll("");
   }
}
