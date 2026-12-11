package net.zaminmc.zaminshop.config.settings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class CommandSettings {
   private final List<String> disabledHardcodedCommands;
   private final boolean worthCommandEnabled;
   private final List<String> worthCommandLabels;
   private final boolean sellCommandEnabled;
   private final List<String> sellCommandLabels;
   private final List<String> sellAllCommandAliases;
   private final List<String> sellHandCommandAliases;
   private final List<String> sellHandAllCommandAliases;

   public CommandSettings(
      List<String> disabledHardcodedCommands,
      boolean worthCommandEnabled,
      List<String> worthCommandLabels,
      boolean sellCommandEnabled,
      List<String> sellCommandLabels,
      List<String> sellAllCommandAliases,
      List<String> sellHandCommandAliases,
      List<String> sellHandAllCommandAliases
   ) {
      this.disabledHardcodedCommands = immutableList(disabledHardcodedCommands);
      this.worthCommandEnabled = worthCommandEnabled;
      this.worthCommandLabels = immutableList(worthCommandLabels);
      this.sellCommandEnabled = sellCommandEnabled;
      this.sellCommandLabels = immutableList(sellCommandLabels);
      this.sellAllCommandAliases = immutableList(sellAllCommandAliases);
      this.sellHandCommandAliases = immutableList(sellHandCommandAliases);
      this.sellHandAllCommandAliases = immutableList(sellHandAllCommandAliases);
   }

   public List<String> getDisabledHardcodedCommands() {
      return this.disabledHardcodedCommands;
   }

   public boolean isWorthCommandEnabled() {
      return this.worthCommandEnabled;
   }

   public List<String> getWorthCommandLabels() {
      return this.worthCommandLabels;
   }

   public boolean isSellCommandEnabled() {
      return this.sellCommandEnabled;
   }

   public List<String> getSellCommandLabels() {
      return this.sellCommandLabels;
   }

   public List<String> getSellAllCommandAliases() {
      return this.sellAllCommandAliases;
   }

   public List<String> getSellHandCommandAliases() {
      return this.sellHandCommandAliases;
   }

   public List<String> getSellHandAllCommandAliases() {
      return this.sellHandAllCommandAliases;
   }

   private static List<String> immutableList(List<String> input) {
      return Collections.unmodifiableList(input == null ? Collections.<String>emptyList() : new ArrayList<String>(input));
   }
}
