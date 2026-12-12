package net.zaminmc.zaminshop.platform.capability;

import net.zaminmc.zaminshop.platform.reflect.ClassLocator;
import net.zaminmc.zaminshop.platform.reflect.PresenceProbe;
import net.zaminmc.zaminshop.platform.reflect.ReflectionCache;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Detects server capabilities by probing the ACTUAL server API at runtime; the parsed
 * version string is supporting metadata only. Every capability is probed on its own:
 * the detector never derives one capability from another (flattening does not imply
 * modern sounds, offhand support does not imply long inventory titles).
 * <p>
 * Probes used (each documented with the API fact it checks):
 * <ul>
 *   <li><b>flattening</b> — {@code Material.RED_WOOL} is registered. Wool was split into
 *       per-color materials in 1.13, so this directly probes the modern registry.</li>
 *   <li><b>legacy durability data</b> — {@code Material.WOOL} is registered. The generic
 *       wool material (short data values 0-15) only exists while the pre-1.13 legacy
 *       registry is primary; probed directly, not as "not flattening".</li>
 *   <li><b>custom model data</b> — {@code ItemMeta#hasCustomModelData()} exists (1.14+).</li>
 *   <li><b>hex colors</b> — the bungee chat {@code ChatColor} class exposes the static
 *       {@code of(String)} factory; hex codes route through it.</li>
 *   <li><b>modern sounds</b> — the {@code Sound} type has the {@code UI_BUTTON_CLICK}
 *       constant (the 1.9+ long name of the legacy {@code CLICK}). Probed on the enum
 *       itself because the {@code SoundResolver} modern path resolves long names.</li>
 *   <li><b>offhand</b> — {@code PlayerInventory#getItemInOffHand()} exists (1.9+).</li>
 *   <li><b>adventure components</b> — {@code net.kyori.adventure.text.Component} is
 *       loadable.</li>
 *   <li><b>long inventory titles</b> — {@code Material.COMPOSTER} is registered. This is
 *       one of the two narrowly-scoped documented version rules: the 32 character window
 *       title cap was a protocol limit lifted in 1.14 when titles became chat components.
 *       The truncation behavior has no API of its own (identical
 *       {@code createInventory(..., String)} signature before and after), so a 1.14
 *       registry marker is probed instead of parsing the version string.</li>
 * </ul>
 * Class presence probes run through the shared {@link ReflectionCache}, so negative
 * results (a class absent on this runtime) are cached by name and repeated detection
 * passes stay cheap.
 */
public class ServerCapabilityDetector {
   /** Registry marker of the modern (1.13+) block/item registry. */
   static final String FLATTENING_MARKER_MATERIAL = "RED_WOOL";
   /** Registry marker of the pre-flattening legacy registry (short data values). */
   static final String LEGACY_REGISTRY_MATERIAL = "WOOL";
   /** Registry marker of 1.14+, where inventory titles stopped being capped at 32 chars. */
   static final String LONG_TITLE_MARKER_MATERIAL = "COMPOSTER";
   /** Sound constant introduced with the 1.9 long sound names. */
   static final String MODERN_SOUND_MARKER = "UI_BUTTON_CLICK";

   private final PresenceProbe probe;

   public ServerCapabilityDetector() {
      this(new PresenceProbe(ClassLocator.own(), ReflectionCache.shared()));
   }

   /** Detection against an explicit probe; used by tests to simulate runtimes. */
   public ServerCapabilityDetector(PresenceProbe probe) {
      this.probe = probe;
   }

   public ServerCapabilities detect() {
      String version = "unknown";
      try {
         version = Bukkit.getBukkitVersion();
      } catch (RuntimeException ignored) {
      }

      boolean hasLiveServer = false;
      try {
         hasLiveServer = Bukkit.getServer() != null;
      } catch (RuntimeException ignored) {
      }

      return this.detectFromApi(version, hasLiveServer);
   }

   ServerCapabilities detectFromApi(String version, boolean liveServer) {
      boolean flattening = this.probe.materialRegistered(FLATTENING_MARKER_MATERIAL);
      boolean legacyDurabilityData = this.probe.materialRegistered(LEGACY_REGISTRY_MATERIAL);
      boolean customModelData = this.probe.methodPresent(ItemMeta.class, "hasCustomModelData");
      boolean hexColors = this.probeHexColors();
      boolean modernSounds = this.probe.enumConstantPresent(Sound.class, MODERN_SOUND_MARKER);
      boolean offhand = this.probe.methodPresent(PlayerInventory.class, "getItemInOffHand");
      boolean adventureComponents = this.probe.classPresent("net.kyori.adventure.text.Component");
      boolean longInventoryTitles = this.probe.materialRegistered(LONG_TITLE_MARKER_MATERIAL);
      return new ServerCapabilities(version, liveServer, flattening, legacyDurabilityData, customModelData, hexColors, modernSounds, offhand, adventureComponents, longInventoryTitles);
   }

   private boolean probeHexColors() {
      return this.probe.classPresence("net.md_5.bungee.api.ChatColor")
         .map(type -> this.probe.methodPresent(type, "of", String.class))
         .orElse(false);
   }
}
