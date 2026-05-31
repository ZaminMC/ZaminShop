package com.zamin.zaminshop.config.canonical;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.bukkit.configuration.ConfigurationSection;

public class CanonicalItemSpec {
   private final String material;
   private final String damage;
   private final int quantity;
   private final String name;
   private final List<String> lore;
   private final boolean glow;
   private final List<String> flags;
   private final String customModelData;

   public CanonicalItemSpec(String material, String damage, int quantity, String name, List<String> lore, boolean glow, List<String> flags, String customModelData) {
      this.material = material;
      this.damage = damage == null ? "0" : damage;
      this.quantity = Math.max(1, quantity);
      this.name = name;
      this.lore = lore == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(lore));
      this.glow = glow;
      this.flags = flags == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(flags));
      this.customModelData = customModelData;
   }

   public static CanonicalItemSpec fromConfig(ConfigurationSection section) {
      List<String> flags = section.isList("flags") ? section.getStringList("flags") : section.isList("item-flags") ? section.getStringList("item-flags") : section.getStringList("item_flags");
      String model = section.isSet("model") ? section.getString("model") : section.isSet("custom-model-data") ? section.getString("custom-model-data") : section.getString("custom_model_data");
      String damage = section.isSet("damage") ? section.getString("damage", "0") : section.getString("data", "0");
      String name = section.isSet("name") ? section.getString("name") : section.isSet("display-name") ? section.getString("display-name") : section.getString("display_name");
      return new CanonicalItemSpec(section.getString("material"), damage, section.getInt("quantity", section.getInt("amount", 1)), name, section.getStringList("lore"), section.getBoolean("glow", false), flags, model);
   }

   public String getMaterial() {
      return this.material;
   }

   public String getDamage() {
      return this.damage;
   }

   public int getQuantity() {
      return this.quantity;
   }

   public String getName() {
      return this.name;
   }

   public List<String> getLore() {
      return this.lore;
   }

   public boolean isGlow() {
      return this.glow;
   }

   public List<String> getFlags() {
      return this.flags;
   }

   public String getCustomModelData() {
      return this.customModelData;
   }
}
