package net.zaminmc.zaminshop.util;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import org.bukkit.Color;

public final class ColorUtils {
   private static final Map<String, Color> COLOR_NAMES = new HashMap<String, Color>();

   private ColorUtils() {
   }

   @Nullable
   public static Color getColor(String input) {
      if (org.apache.commons.lang3.StringUtils.isEmpty(input)) {
         return null;
      }

      Color namedColor = parseColorName(input);
      return namedColor != null ? namedColor : parseRgb(input);
   }

   @Nullable
   private static Color parseColorName(String input) {
      return COLOR_NAMES.get(input.trim().toUpperCase(Locale.ROOT));
   }

   @Nullable
   private static Color parseRgb(String input) {
      String[] components = input.split(",");
      if (components.length != 3) {
         return null;
      }

      try {
         int red = Integer.parseInt(components[0].trim());
         int green = Integer.parseInt(components[1].trim());
         int blue = Integer.parseInt(components[2].trim());
         return Color.fromRGB(red, green, blue);
      } catch (IllegalArgumentException exception) {
         return null;
      }
   }

   private static void register(String name, Color color) {
      COLOR_NAMES.put(name, color);
   }

   static {
      register("WHITE", Color.WHITE);
      register("SILVER", Color.SILVER);
      register("GRAY", Color.GRAY);
      register("BLACK", Color.BLACK);
      register("RED", Color.RED);
      register("MAROON", Color.MAROON);
      register("YELLOW", Color.YELLOW);
      register("OLIVE", Color.OLIVE);
      register("LIME", Color.LIME);
      register("GREEN", Color.GREEN);
      register("AQUA", Color.AQUA);
      register("TEAL", Color.TEAL);
      register("BLUE", Color.BLUE);
      register("NAVY", Color.NAVY);
      register("FUCHSIA", Color.FUCHSIA);
      register("PURPLE", Color.PURPLE);
      register("ORANGE", Color.ORANGE);
   }
}


