package net.zaminmc.zaminshop.platform.item;

import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import net.zaminmc.zaminshop.platform.reflect.ClassLocator;
import net.zaminmc.zaminshop.platform.reflect.PresenceProbe;
import net.zaminmc.zaminshop.platform.reflect.ReflectionCache;
import org.bukkit.Bukkit;
import org.bukkit.inventory.meta.BannerMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import com.google.common.collect.Multimap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Runtime support matrix for item features. Every capability is decided by probing the
 * ACTUAL server API through {@link PresenceProbe} (member shape, not names of the version
 * string); the parsed version number is supporting metadata only and is used exclusively
 * for the narrowly-scoped documented rules listed below — cases where the behavior
 * genuinely differs although the API signature is identical, or where the probe cannot be
 * expressed against this build's compile classpath:
 * <ul>
 *   <li><b>legacy spawn egg EntityTag</b> — spawn eggs between 1.11 and 1.12.5 carry the
 *       entity through an {@code EntityTag} compound; before 1.11 the entity is encoded
 *       in the egg's data value and since 1.13 every mob has its own egg material. The
 *       signature ({@code MONSTER_EGG}) is identical across all three eras, so the rule
 *       is probed as "SPAWNER material present (the 1.11 rename of MOB_SPAWNER) while the
 *       registry is still legacy (not flattened)".</li>
 *   <li><b>legacy banner base color</b> — before 1.13 the banner base color lives in the
 *       meta ({@code BannerMeta#setBaseColor}); since 1.13 it moved into the block state.
 *       {@code BannerMeta} is returned by {@code getItemMeta()} in both eras, so the rule
 *       is probed against the legacy registry directly ("WOOL present").</li>
 *   <li><b>item components (1.21+)</b> — {@code item-model}, {@code tooltip-style},
 *       {@code hide-tooltip} and {@code enchantment-glint-override} arrive with the
 *       1.20.5+/1.21.2+ component APIs. The probe cannot be expressed against this build's
 *       compile classpath (1.20.4), so this stays a version rule; the version string is the
 *       only available runtime signal here.</li>
 * </ul>
 * Probe outcomes are memoized per instance: an instance is bound to one runtime snapshot
 * ({@link ServerCapabilities} + probe), so a memoized probe cannot go stale. Probe-backed
 * capability methods are called per compiled item; without the memo every call would walk
 * the member hierarchy again.
 * <p>
 * The optional {@link PresenceProbe} constructor argument lets tests simulate runtimes
 * (for example a 1.8.8 server where the modern members are absent).
 */
public final class VersionCapabilityMatrix {
   private static final Pattern VERSION_PATTERN = Pattern.compile("(\\d+)\\.(\\d+)(?:\\.(\\d+))?");
   /** Material added in 1.11 together with EntityTag spawn eggs (rename of MOB_SPAWNER). */
   static final String ENTITY_TAG_ERA_MATERIAL = "SPAWNER";
   /** Registry marker of the pre-flattening legacy registry (short data values). */
   static final String LEGACY_REGISTRY_MATERIAL = "WOOL";

   private final ServerCapabilities capabilities;
   private final PresenceProbe probe;
   private final ConcurrentHashMap<String, Boolean> probeMemo = new ConcurrentHashMap<String, Boolean>();

   public VersionCapabilityMatrix(ServerCapabilities capabilities) {
      this(capabilities, new PresenceProbe(ClassLocator.own(), ReflectionCache.shared()));
   }

   /** Matrix over an explicit probe; used by tests to simulate server runtimes. */
   public VersionCapabilityMatrix(ServerCapabilities capabilities, PresenceProbe probe) {
      this.capabilities = capabilities;
      this.probe = probe;
   }

   public boolean supportsFlattening() {
      return this.capabilities.supportsFlattening();
   }

   /** {@code PotionMeta#getCustomEffects()} exists (the 1.9+ custom-effect API). */
   public boolean supportsPotionMeta() {
      return this.memoized("potionMeta", () -> this.probe.methodPresent(PotionMeta.class, "getCustomEffects"));
   }

   /**
    * Documented version rule: EntityTag spawn eggs were carried by the legacy registry
    * between 1.11 (SPAWNER rename) and the 1.13 flattening. See the class javadoc.
    */
   public boolean supportsLegacySpawnEggEntityTag() {
      return this.supportsPotionMeta()
         && !this.supportsFlattening()
         && this.probe.materialRegistered(ENTITY_TAG_ERA_MATERIAL);
   }

   /** {@code PotionMeta#setBasePotionType(PotionType)} exists (the 1.20.2+ base API). */
   public boolean supportsModernPotionBaseType() {
      return this.memoized("modernPotionBaseType",
         () -> this.probe.methodPresent(PotionMeta.class, "setBasePotionType", org.bukkit.potion.PotionType.class));
   }

   /**
    * {@code org.bukkit.inventory.meta.OminousBottleMeta} is loadable (1.21+) and the
    * {@code OMINOUS_BOTTLE} material is registered.
    */
   public boolean supportsOminousBottleMeta() {
      return this.memoized("ominousBottleMeta", () ->
         this.probe.classPresent("org.bukkit.inventory.meta.OminousBottleMeta")
            && this.probe.materialRegistered("OMINOUS_BOTTLE"));
   }

   /**
    * {@code org.bukkit.profile.PlayerProfile} is loadable (1.20.2+... the API actually
    * arrived earlier) and {@code Bukkit#createPlayerProfile(UUID, String)} exists.
    */
   public boolean supportsPlayerProfileHeads() {
      return this.memoized("playerProfileHeads", () ->
         this.probe.classPresent("org.bukkit.profile.PlayerProfile")
            && this.probe.methodPresent(Bukkit.class, "createPlayerProfile", java.util.UUID.class, String.class));
   }

   /**
    * Legacy skull owners ({@code SkullMeta#setOwner(String)}) and the NMS head-texture
    * fallback behind {@code NmsUtils#setHeadSkin} are available on every runtime this
    * plugin supports (the API was deprecated in 1.20 but never removed), so this stays a
    * documented constant; the fallback itself degrades gracefully.
    */
   public boolean supportsLegacyHeadProfile() {
      return true;
   }

   /** {@code BannerMeta#addPattern(Pattern)} exists; banner patterns are meta-driven. */
   public boolean supportsBannerMeta() {
      return this.memoized("bannerMeta", () -> this.probe.methodPresent(BannerMeta.class, "addPattern", org.bukkit.block.banner.Pattern.class));
   }

   /**
    * Documented version rule: before 1.13 the banner base color is set through
    * {@code BannerMeta#setBaseColor}; since the flattening it moved into the block state.
    * Probed against the legacy registry marker directly. See the class javadoc.
    */
   public boolean requiresLegacyBannerBaseColor() {
      return this.probe.materialRegistered(LEGACY_REGISTRY_MATERIAL);
   }

   /** {@code SHIELD} is registered (1.9+) and shields are edited through {@code BlockStateMeta}. */
   public boolean supportsShieldMeta() {
      return this.memoized("shieldMeta", () ->
         this.probe.materialRegistered("SHIELD")
            && this.probe.classPresent("org.bukkit.inventory.meta.BlockStateMeta"));
   }

   /**
    * {@code GOAT_HORN} is registered (1.19+) and the {@code MusicInstrument} API is loadable
    * (1.19.3+; the class is absent on 1.19-1.19.2). Probed by binary name like the other
    * optional-API probes: referencing {@code MusicInstrument.class} directly would plant a
    * constant-pool class reference and {@link NoClassDefFoundError} during enable on the
    * runtimes that lack the class.
    */
   public boolean supportsGoatHorns() {
      return this.memoized("goatHorns", () ->
         this.probe.materialRegistered("GOAT_HORN")
            && this.probe.classPresent("org.bukkit.MusicInstrument"));
   }

   /** {@code org.bukkit.inventory.meta.trim.ArmorTrim} is loadable (1.20+). */
   public boolean supportsArmorTrim() {
      return this.memoized("armorTrim", () -> this.probe.classPresent("org.bukkit.inventory.meta.trim.ArmorTrim"));
   }

   /**
    * Documented version rule (1.21+): the item component APIs cannot be probed from the
    * 1.20.4 compile classpath. See the class javadoc.
    */
   public boolean supportsItemComponents() {
      return this.isVersionAtLeast(1, 21, 0);
   }

   /** {@code ItemMeta#setAttributeModifiers(Multimap)} exists (1.20.4+ reset behavior). */
   public boolean supportsAttributeModifierReset() {
      return this.memoized("attributeModifierReset",
         () -> this.probe.methodPresent(ItemMeta.class, "setAttributeModifiers", Multimap.class));
   }

   /** {@code ItemMeta#hasCustomModelData()} exists (probed capability from the detector). */
   public boolean supportsCustomModelData() {
      return this.capabilities.supportsCustomModelData();
   }

   /** {@code ItemMeta#setUnbreakable(boolean)} exists (1.11+). */
   public boolean supportsUnbreakableApi() {
      return this.memoized("unbreakableApi", () -> this.probe.methodPresent(ItemMeta.class, "setUnbreakable", Boolean.TYPE));
   }

   private boolean memoized(String key, java.util.function.Supplier<Boolean> probeCall) {
      Boolean cached = this.probeMemo.get(key);
      if (cached != null) {
         return cached.booleanValue();
      }
      return this.probeMemo.computeIfAbsent(key, ignored -> probeCall.get()).booleanValue();
   }

   private boolean isVersionAtLeast(int major, int minor, int patch) {
      int[] runningVersion = this.readServerVersion();
      if (runningVersion[0] != major) {
         return runningVersion[0] > major;
      }

      if (runningVersion[1] != minor) {
         return runningVersion[1] > minor;
      }

      return runningVersion[2] >= patch;
   }

   private int[] readServerVersion() {
      String version = this.capabilities.getServerVersion();
      if (version == null) {
         return new int[]{0, 0, 0};
      }

      Matcher matcher = VERSION_PATTERN.matcher(version);
      if (!matcher.find()) {
         return new int[]{0, 0, 0};
      }

      return new int[]{
         Integer.parseInt(matcher.group(1)),
         Integer.parseInt(matcher.group(2)),
         matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3))
      };
   }
}
