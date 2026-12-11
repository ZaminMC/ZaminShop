package net.zaminmc.zaminshop.config.canonical;

import net.zaminmc.zaminshop.config.ConfigurationKeys;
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
      List<String> flags = section.isList("flags") ? section.getStringList("flags") : ConfigurationKeys.getStringList(section, "item-flags");
      String model = section.isSet("model") ? section.getString("model") : ConfigurationKeys.getString(section, "custom-model-data");
      String damage = section.getString("damage", "0");
      String name = section.isSet("name") ? section.getString("name") : ConfigurationKeys.getString(section, "display-name");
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
