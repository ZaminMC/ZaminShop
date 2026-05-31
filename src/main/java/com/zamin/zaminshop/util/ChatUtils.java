package com.zamin.zaminshop.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.hook.economy.EconomyProvider;
import com.zamin.zaminshop.feature.shop.Shop;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.enchantments.Enchantment;

public final class ChatUtils {
   private static final Pattern HEX_COLOR_CODE_PATTERN = Pattern.compile("#[a-fA-F0-9]{6}");
   private static final Map<Integer, String> SHORT_SCALE_SUFFIXES = createShortScaleSuffixes();

   private ChatUtils() {
   }

   public static String fixColors(String text) {
      if (text == null) {
         return "";
      }

      String resolvedText = NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_16) ? applyHexColors(text) : text;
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
      return economyProvider.getCurrencyPrefix() + formatDoubleString(amount) + economyProvider.getCurrencySuffix();
   }

   public static String generateSuffix(int exponent) {
      return SHORT_SCALE_SUFFIXES.get(exponent);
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

   private static DecimalFormat createDecimalFormat() {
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

   private static Map<Integer, String> createShortScaleSuffixes() {
      Map<Integer, String> suffixes = new LinkedHashMap<Integer, String>();
      suffixes.put(3, Lang.MSG_NUMBERFORMAT_SHORTSCALE_THOUSAND.toString());
      suffixes.put(6, Lang.MSG_NUMBERFORMAT_SHORTSCALE_MILLION.toString());
      suffixes.put(9, Lang.MSG_NUMBERFORMAT_SHORTSCALE_BILLION.toString());
      suffixes.put(12, Lang.MSG_NUMBERFORMAT_SHORTSCALE_TRILLION.toString());
      suffixes.put(15, Lang.MSG_NUMBERFORMAT_SHORTSCALE_QUADRILLION.toString());
      suffixes.put(18, Lang.MSG_NUMBERFORMAT_SHORTSCALE_QUINTILLION.toString());
      suffixes.put(21, Lang.MSG_NUMBERFORMAT_SHORTSCALE_SEXTILLION.toString());
      suffixes.put(24, Lang.MSG_NUMBERFORMAT_SHORTSCALE_SEPTILLION.toString());
      suffixes.put(27, Lang.MSG_NUMBERFORMAT_SHORTSCALE_OCTILLION.toString());
      suffixes.put(30, Lang.MSG_NUMBERFORMAT_SHORTSCALE_NONILLION.toString());
      suffixes.put(33, Lang.MSG_NUMBERFORMAT_SHORTSCALE_DECILLION.toString());
      return Collections.unmodifiableMap(suffixes);
   }
}


