package net.zaminmc.zaminshop.libs.deluxemenus.utils;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Material;

/**
 * Documented legacy material fallback for engine menu items.
 *
 * <p>The bundled engine menus under {@code shops/menus/} are written with
 * modern (Minecraft 1.13+ flattened) material names such as
 * {@code GRAY_STAINED_GLASS_PANE}, {@code OAK_SIGN} or
 * {@code WRITABLE_BOOK}. Those enum constants do not exist in the pre-1.13
 * material registry, so on legacy servers the fail-loud menu validation
 * rejects the menus and menu items would be skipped or rendered as stone.</p>
 *
 * <p>This class holds the single hand-curated modern-to-legacy mapping table
 * for the engine menus. It covers exactly the material names used by the
 * bundled menus plus the obvious siblings of those flattening families (all
 * 16 stained glass / stained glass pane colours, the wooden sign family and
 * the six pre-1.13 plank types). It is deliberately small: names with no
 * pre-1.13 equivalent (for example {@code CRIMSON_PLANKS},
 * {@code NAUTILUS_SHELL}) are intentionally absent so the surrounding
 * fail-loud validation keeps rejecting them instead of silently substituting
 * a wrong item. Identity mappings ({@code PAPER}, {@code ARROW}, ...) need no
 * entry because the name already exists in both registries. Shop item
 * resolution has its own, much larger alias table in
 * {@code net.zaminmc.zaminshop.platform.item.MaterialAliasRegistry}; that
 * table covers item stacks compiled from shop configuration, while this one
 * covers only the engine menu palette.</p>
 *
 * <p>Consumers:
 * <ul>
 *   <li>{@code DeluxeMenusConfig.isValidMaterial} keeps menu items with
 *       mapped materials from being skipped at load time,</li>
 *   <li>{@code MenuItem.getItemStack} renders the mapped legacy material with
 *       its data value (durability) instead of a stone placeholder,</li>
 *   <li>the ZaminShop menu validator reports a mapped material as a warning
 *       instead of a boot-blocking error.</li>
 * </ul>
 * On modern (1.13+) servers {@link #tryResolve(String)} is a no-op because
 * the name already resolves in the runtime registry, so behaviour there is
 * unchanged. Data-value suffixes ({@code MATERIAL:data}, {@code MATERIAL-data})
 * are engine syntax handled elsewhere and are not mapped here.</p>
 */
public final class LegacyMaterialFallback {
   /**
    * Legacy wool colour data order (0-15) which also drives the pre-1.13
    * stained glass, stained glass pane and related colour families.
    */
   private static final String[] COLOR_ORDER = new String[]{
      "WHITE", "ORANGE", "MAGENTA", "LIGHT_BLUE", "YELLOW", "LIME", "PINK",
      "GRAY", "LIGHT_GRAY", "CYAN", "PURPLE", "BLUE", "BROWN", "GREEN", "RED", "BLACK"};

   /**
    * Modern wood types whose planks have a pre-1.13 {@code WOOD} data value.
    * Later woods (crimson, warped, mangrove, cherry, bamboo) have no legacy
    * equivalent and are therefore not mapped.
    */
   private static final String[] LEGACY_WOODS = new String[]{
      "OAK", "SPRUCE", "BIRCH", "JUNGLE", "ACACIA", "DARK_OAK"};

   /**
    * Modern wood types whose signs all collapse onto the single pre-1.13
    * {@code SIGN} material. Includes the later woods that can plausibly
    * appear in menu configs copied from newer setups.
    */
   private static final String[] SIGN_WOODS = new String[]{
      "OAK", "SPRUCE", "BIRCH", "JUNGLE", "ACACIA", "DARK_OAK",
      "CRIMSON", "WARPED", "MANGROVE", "CHERRY", "BAMBOO"};

   /** Modern material name (upper-case) to legacy reference; built once. */
   private static final Map<String, LegacyMaterial> MODERN_TO_LEGACY;

   static {
      Map<String, LegacyMaterial> table = new HashMap<>();
      for (int index = 0; index < COLOR_ORDER.length; ++index) {
         table.put(COLOR_ORDER[index] + "_STAINED_GLASS_PANE",
            new LegacyMaterial("STAINED_GLASS_PANE", (short) index));
         table.put(COLOR_ORDER[index] + "_STAINED_GLASS",
            new LegacyMaterial("STAINED_GLASS", (short) index));
      }
      for (short index = 0; index < LEGACY_WOODS.length; ++index) {
         table.put(LEGACY_WOODS[index] + "_PLANKS", new LegacyMaterial("WOOD", index));
      }
      for (String wood : SIGN_WOODS) {
         table.put(wood + "_SIGN", new LegacyMaterial("SIGN", (short) 0));
         table.put(wood + "_WALL_SIGN", new LegacyMaterial("SIGN", (short) 0));
      }
      // One-off renames used by the bundled menus.
      table.put("WRITABLE_BOOK", new LegacyMaterial("BOOK_AND_QUILL", (short) 0));
      MODERN_TO_LEGACY = Collections.unmodifiableMap(table);
   }

   private LegacyMaterialFallback() {
   }

   /**
    * Pure table lookup: the documented legacy reference for a modern
    * (1.13+ flattened) material name, or {@code null} when the name has no
    * legacy equivalent. Case, surrounding whitespace and spaces are
    * normalized; no runtime registry is consulted, so this is safe to assert
    * against in tests.
    *
    * @param materialName modern material name as written in a menu config
    * @return the legacy material reference, or {@code null}
    */
   public static LegacyMaterial legacyFallbackFor(String materialName) {
      if (materialName == null) {
         return null;
      }

      String token = normalizeToken(materialName);
      if (token.isEmpty()) {
         return null;
      }

      return MODERN_TO_LEGACY.get(token);
   }

   /**
    * Runtime-aware resolution used by the menu validator and the engine.
    * Returns {@code null} (the caller keeps its fail-loud behaviour) when
    * <ul>
    *   <li>the name is blank,</li>
    *   <li>the name already resolves in the runtime registry (modern servers,
    *       where the fallback must be a no-op),</li>
    *   <li>the name has no entry in the legacy table, or</li>
    *   <li>the mapped legacy material itself is unknown to the runtime.</li>
    * </ul>
    *
    * @param materialName material string as written in a menu config
    * @return the resolved legacy material, or {@code null}
    */
   public static LegacyMaterial tryResolve(String materialName) {
      if (materialName == null) {
         return null;
      }

      String token = normalizeToken(materialName);
      if (token.isEmpty()) {
         return null;
      }

      // The name resolves natively: nothing to fall back for. This is what
      // keeps the method a no-op on modern (1.13+) servers.
      if (Material.matchMaterial(token) != null) {
         return null;
      }

      LegacyMaterial mapped = MODERN_TO_LEGACY.get(token);
      if (mapped == null) {
         return null;
      }

      // The mapped legacy material must exist in this runtime's registry;
      // otherwise keep the fail-loud behaviour instead of guessing.
      if (Material.getMaterial(mapped.getMaterialName()) == null) {
         return null;
      }

      return mapped;
   }

   /** Upper-cases, trims and space-normalizes a material token. */
   private static String normalizeToken(String materialName) {
      return materialName.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
   }

   /** A resolved legacy material reference: legacy enum name plus data value. */
   public static final class LegacyMaterial {
      private final String materialName;
      private final short dataValue;

      LegacyMaterial(String materialName, short dataValue) {
         this.materialName = materialName;
         this.dataValue = dataValue;
      }

      /** Legacy (pre-1.13) material enum name, e.g. {@code STAINED_GLASS_PANE}. */
      public String getMaterialName() {
         return this.materialName;
      }

      /** Legacy data value / durability, e.g. {@code 7} for the grey pane. */
      public short getDataValue() {
         return this.dataValue;
      }

      @Override
      public String toString() {
         return this.materialName + ":" + this.dataValue;
      }
   }
}
