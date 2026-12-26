package net.zaminmc.zaminshop.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.enchantments.Enchantment;

public final class ChatUtils {
   private static final Pattern HEX_COLOR_CODE_PATTERN = Pattern.compile("#[a-fA-F0-9]{6}");

   private ChatUtils() {
   }

   public static String fixColors(String text) {
      if (text == null) {
         return "";
      }

      // MiniMessage-style tags are translated into legacy codes first so owners
      // can use either format everywhere; legacy & codes then resolve as before.
      String resolvedText = MiniMessageTags.containsTags(text) ? MiniMessageTags.translate(text) : text;
      resolvedText = NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_16) ? applyHexColors(resolvedText) : resolvedText;
      return org.bukkit.ChatColor.translateAlternateColorCodes('&', resolvedText).replace("\\n", "\n");
   }

   private static String applyHexColors(String text) {
      Matcher matcher = HEX_COLOR_CODE_PATTERN.matcher(text);
      StringBuffer buffer = new StringBuffer();
      while (matcher.find()) {
         matcher.appendReplacement(buffer, Matcher.quoteReplacement(ChatColor.of(matcher.group()).toString()));
      }
      matcher.appendTail(buffer);
      return buffer.toString();
   }

   public static List<String> fixColors(List<String> lines) {
      lines.replaceAll(ChatUtils::fixColors);
      return lines;
   }

   public static String formatCurrencyString(double amount) {
      return formatDoubleString(amount);
   }

   public static String formatCurrencyString(Shop shop, double amount) {
      return formatCurrencyString(shop.getEconomyProvider(), amount);
   }

   public static String formatCurrencyString(EconomyProvider economyProvider, double amount) {
      if (economyProvider == null) {
         return formatDoubleString(amount);
      }
      return economyProvider.getCurrencyPrefix() + formatDoubleString(amount) + economyProvider.getCurrencySuffix();
   }

   public static String generateSuffix(int exponent) {
      switch (exponent) {
         case 3:
            return Lang.MSG_NUMBERFORMAT_SHORTSCALE_THOUSAND.toString();
         case 6:
            return Lang.MSG_NUMBERFORMAT_SHORTSCALE_MILLION.toString();
         case 9:
            return Lang.MSG_NUMBERFORMAT_SHORTSCALE_BILLION.toString();
         case 12:
            return Lang.MSG_NUMBERFORMAT_SHORTSCALE_TRILLION.toString();
         case 15:
            return Lang.MSG_NUMBERFORMAT_SHORTSCALE_QUADRILLION.toString();
         case 18:
            return Lang.MSG_NUMBERFORMAT_SHORTSCALE_QUINTILLION.toString();
         case 21:
            return Lang.MSG_NUMBERFORMAT_SHORTSCALE_SEXTILLION.toString();
         case 24:
            return Lang.MSG_NUMBERFORMAT_SHORTSCALE_SEPTILLION.toString();
         case 27:
            return Lang.MSG_NUMBERFORMAT_SHORTSCALE_OCTILLION.toString();
         case 30:
            return Lang.MSG_NUMBERFORMAT_SHORTSCALE_NONILLION.toString();
         case 33:
            return Lang.MSG_NUMBERFORMAT_SHORTSCALE_DECILLION.toString();
         default:
            return "";
      }
   }

   public static String formatDoubleString(double amount) {
      double normalizedAmount = Settings.parsePrice(amount);
      if (Settings.numberFormatEnableShortScale && normalizedAmount >= Settings.numberFormatShortScaleLimit) {
         int selectedExponent = 0;

         for(int exponent = 33; exponent >= 3; exponent -= 3) {
            double scaledAmount = normalizedAmount / Math.pow(10.0D, exponent);
            if (scaledAmount >= 1.0D) {
               selectedExponent = exponent;
               break;
            }
         }

         NumberFormat shortScaleFormat = NumberFormat.getInstance();
         shortScaleFormat.setMaximumFractionDigits(Settings.numberFormatShortHandDecimalLimit);
         shortScaleFormat.setMaximumIntegerDigits(Settings.numberFormatShortHandNumberLimit);
         return shortScaleFormat.format(normalizedAmount / Math.pow(10.0D, selectedExponent)) + generateSuffix(selectedExponent);
      }

      DecimalFormat decimalFormat = createDecimalFormat();
      String formattedValue = decimalFormat.format(normalizedAmount);
      if (Settings.numberFormatHideFraction && normalizedAmount % (int)normalizedAmount == 0.0D) {
         formattedValue = formattedValue.split(Pattern.quote(Settings.numberFormatDecimalSeparator))[0];
      }

      return formattedValue;
   }

   // DecimalFormat construction is expensive and this formatter runs per lore
   // line on menu renders. Caches per thread because DecimalFormat is not
   // thread-safe (Folia region threads + async callers); rebuilt when the
   // number-format settings change on reload.
   private static volatile long formatSettingsStamp;
   private static final ThreadLocal<DecimalFormat> DECIMAL_FORMATS = new ThreadLocal<>();

   private static DecimalFormat createDecimalFormat() {
      long stamp = formatSettingsStamp;
      DecimalFormat decimalFormat = DECIMAL_FORMATS.get();
      if (decimalFormat == null || stamp != Settings.getNumberFormatStamp()) {
         decimalFormat = buildDecimalFormat();
         DECIMAL_FORMATS.set(decimalFormat);
      }

      return decimalFormat;
   }

   private static DecimalFormat buildDecimalFormat() {
      DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
      symbols.setDecimalSeparator(Settings.numberFormatDecimalSeparator.charAt(0));
      symbols.setGroupingSeparator(Settings.numberFormatGroupingSeparator.charAt(0));
      DecimalFormat decimalFormat = new DecimalFormat("###,###,##0.##", symbols);
      decimalFormat.setMinimumIntegerDigits(Settings.numberFormatMinimumIntegerDigits);
      decimalFormat.setMaximumIntegerDigits(Settings.numberFormatMaximumIntegerDigits);
      decimalFormat.setMinimumFractionDigits(Settings.numberFormatMinimumFractionDigits);
      decimalFormat.setMaximumFractionDigits(Settings.numberFormatMaximumFractionDigits);
      return decimalFormat;
   }

   public static String formatEnchantmentName(Enchantment enchantment) {
      return enchantment.getName().toLowerCase(Locale.ROOT).replace("_", " ");
   }

   public static String getValuesList(Class<? extends Enum> enumType) {
      Enum[] values = enumType.getEnumConstants();
      StringBuilder joinedValues = new StringBuilder();

      for(int index = 0; index < values.length; ++index) {
         joinedValues.append(values[index]);
         if (index < values.length - 1) {
            joinedValues.append(", ");
         }
      }

      return joinedValues.toString();
   }

   public static String getValuesList(List<String> values) {
      if (values.isEmpty()) {
         return "";
      }

      if (values.size() == 1) {
         return values.get(0);
      }

      return String.join(", ", values.subList(0, values.size() - 1)) + " and " + values.get(values.size() - 1);
   }
}

