package net.zaminmc.zaminshop.libs.deluxemenus.schedule;

import com.tcoded.folialib.FoliaLib;
import com.tcoded.folialib.impl.PlatformScheduler;
import com.tcoded.folialib.wrapper.task.WrappedTask;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.logging.Level;

/**
 * Threading facade for the embedded DeluxeMenus engine.
 * <p>
 * Upstream DeluxeMenus schedules everything through the global
 * {@code BukkitScheduler}. That API has no defined region ownership: on Folia
 * the async timer variants throw {@code UnsupportedOperationException} and the
 * sync variants run on the global region, which is not the thread that owns a
 * player's inventory. The engine therefore routes every scheduling decision
 * through this facade:
 * <ul>
 *   <li>context-free work (cooldown sweep, item build with placeholder
 *       resolution) stays on the async pool via {@link #runAsyncTimer(Runnable, long, long)}
 *       and {@link #runAsync(Runnable)} — identical semantics on Paper and
 *       Folia;</li>
 *   <li>work that touches a viewer's inventory, its items or the player's own
 *       state (menu open/close, item writes, placeholder updates, click
 *       actions) is routed to the viewer's entity scheduler so it always runs
 *       on the thread that owns the player's region. On Paper that is the same
 *       main thread the global scheduler used, so upstream behavior is
 *       unchanged;</li>
 *   <li>the placeholder-update timer, which mutates open-inventory item meta,
 *       uses the viewer's entity scheduler on Folia and the plain async timer
 *       on Paper (exactly the upstream behavior there).</li>
 * </ul>
 * The production backend wraps the host plugin's shared {@link FoliaLib}
 * instance, which delegates to the Bukkit scheduler on Paper/Spigot and to the
 * regionized schedulers on Folia. No Folia-specific Bukkit classes are
 * referenced, so nothing Folia-specific is ever loaded on Paper.
 * <p>
 * {@link Backend} is injectable so the routing decisions are unit-testable
 * without a running server (see {@code EngineSchedulersTest}).
 */
public final class EngineSchedulers {

    /**
     * Cancellable handle for an engine-owned scheduled task. The engine is not
     * a {@code Plugin}, so Bukkit cannot cancel its tasks by owner; every
     * repeating task is cancelled through its handle instead.
     */
    public interface Cancelable {

        /**
         * Cancels the task. Best effort; safe to call more than once and from
         * any thread.
         */
        void cancel();
    }

    /**
     * Pluggable scheduling backend. One implementation wraps FoliaLib for
     * production; tests supply a recording fake.
     */
    public interface Backend {

        /** @return true when running under Folia's regionized threading */
        boolean isFolia();

        /** @return true when the calling thread owns the player's region */
        boolean isOwnedByCurrentRegion(@NotNull Player player);

        /** Global next-tick execution (main thread on Paper, global region on Folia). */
        void runNextTick(@NotNull Runnable runnable);

        /** Global delayed execution (main thread on Paper, global region on Folia). */
        void runLater(@NotNull Runnable runnable, long delayTicks);

        /** Async pool execution. */
        void runAsync(@NotNull Runnable runnable);

        /** Repeating async-pool task; returns a cancellable handle. */
        @NotNull Cancelable runAsyncTimer(@NotNull Runnable runnable, long delayTicks, long periodTicks);

        /** Repeating task on the player's region thread; returns a cancellable handle. */
        @NotNull Cancelable runEntityTimer(@NotNull Player viewer, @NotNull Runnable runnable, long delayTicks, long periodTicks);

        /** Runs the body on the player's region thread (main thread on Paper). */
        void runAtEntity(@NotNull Player viewer, @NotNull Runnable runnable);

        /** Delayed run on the player's region thread (main thread on Paper). */
        void runAtEntityLater(@NotNull Player viewer, @NotNull Runnable runnable, long delayTicks);
    }

    private final Backend backend;
    private final boolean folia;

    public EngineSchedulers(@NotNull Backend backend) {
        this.backend = Objects.requireNonNull(backend);
        this.folia = backend.isFolia();
    }

    public EngineSchedulers(@NotNull FoliaLib foliaLib) {
        this(new FoliaLibBackend(foliaLib));
    }

    /**
     * Production constructor: uses the host plugin's shared FoliaLib when the
     * plugin initialized it (always the case at runtime), falling back to the
     * plain Bukkit scheduler otherwise. The fallback exists so the engine can
     * be constructed in unit tests and is also the documented non-Folia route:
     * no Folia-specific classes are loaded there in either case.
     */
    public EngineSchedulers(@NotNull org.bukkit.plugin.Plugin host) {
        this(host instanceof ZaminShopPlugin && ((ZaminShopPlugin) host).foliaLib() != null
                ? new FoliaLibBackend(((ZaminShopPlugin) host).foliaLib())
                : new BukkitSchedulerBackend(host));
    }

    /** @return true when running under Folia's regionized threading */
    public boolean isFolia() {
        return this.folia;
    }

    /**
     * @return true when the calling thread owns the viewer's region (always
     *         true on the main thread of a Paper server)
     */
    public boolean isOwnedByCurrentRegion(@NotNull Player viewer) {
        return this.backend.isOwnedByCurrentRegion(viewer);
    }

    /**
     * Runs the body now if the calling thread already owns the viewer's
     * region, otherwise hops to it. Used at menu-open entry points so a caller
     * on a transaction or timer thread can never touch Bukkit state from a
     * foreign thread.
     */
    public void runOnViewerThread(@NotNull Player viewer, @NotNull Runnable body) {
        if (this.backend.isOwnedByCurrentRegion(viewer)) {
            body.run();
        } else {
            this.backend.runAtEntity(viewer, body);
        }
    }

    /**
     * Timer that mutates open-inventory item state (menu placeholder updates).
     * Paper: the plain async timer, exactly the upstream scheduling. Folia:
     * the viewer's entity scheduler, because inventory item mutation is region
     * state.
     */
    @NotNull
    public Cancelable runMenuUpdateTimer(@NotNull Player viewer, @NotNull Runnable body, long delayTicks, long periodTicks) {
        if (this.folia) {
            return this.backend.runEntityTimer(viewer, body, delayTicks, periodTicks);
        }
        return this.backend.runAsyncTimer(body, delayTicks, periodTicks);
    }

    // Context-free primitives -------------------------------------------------

    public void runNextTick(@NotNull Runnable runnable) {
        this.backend.runNextTick(runnable);
    }

    public void runLater(@NotNull Runnable runnable, long delayTicks) {
        this.backend.runLater(runnable, delayTicks);
    }

    public void runAsync(@NotNull Runnable runnable) {
        this.backend.runAsync(runnable);
    }

    public @NotNull Cancelable runAsyncTimer(@NotNull Runnable runnable, long delayTicks, long periodTicks) {
        return this.backend.runAsyncTimer(runnable, delayTicks, periodTicks);
    }

    // Viewer-context primitives ------------------------------------------------

    public void runAtEntity(@NotNull Player viewer, @NotNull Runnable runnable) {
        this.backend.runAtEntity(viewer, runnable);
    }

    public void runAtEntityLater(@NotNull Player viewer, @NotNull Runnable runnable, long delayTicks) {
        this.backend.runAtEntityLater(viewer, runnable, delayTicks);
    }

    /** Production backend delegating to the host plugin's shared FoliaLib. */
    public static final class FoliaLibBackend implements Backend {

        private final PlatformScheduler scheduler;
        private final boolean folia;

        public FoliaLibBackend(@NotNull FoliaLib foliaLib) {
            this.scheduler = foliaLib.getScheduler();
            this.folia = foliaLib.isFolia();
        }

        @Override
        public boolean isFolia() {
            return this.folia;
        }

        @Override
        public boolean isOwnedByCurrentRegion(@NotNull Player player) {
            return this.scheduler.isOwnedByCurrentRegion(player);
        }

        @Override
        public void runNextTick(@NotNull Runnable runnable) {
            this.scheduler.runNextTick(task -> runnable.run());
        }

        @Override
        public void runLater(@NotNull Runnable runnable, long delayTicks) {
            this.scheduler.runLater(runnable, delayTicks);
        }

        @Override
        public void runAsync(@NotNull Runnable runnable) {
            this.scheduler.runAsync(task -> runnable.run());
        }

        @Override
        public @NotNull Cancelable runAsyncTimer(@NotNull Runnable runnable, long delayTicks, long periodTicks) {
            final WrappedTask task = this.scheduler.runTimerAsync(runnable, delayTicks, periodTicks);
            return toCancelable(task);
        }

        @Override
        public @NotNull Cancelable runEntityTimer(@NotNull Player viewer, @NotNull Runnable runnable, long delayTicks, long periodTicks) {
            final WrappedTask task = this.scheduler.runAtEntityTimer(viewer, runnable, delayTicks, periodTicks);
            return toCancelable(task);
        }

        @Override
        public void runAtEntity(@NotNull Player viewer, @NotNull Runnable runnable) {
            this.scheduler.runAtEntity(viewer, task -> runnable.run());
        }

        @Override
        public void runAtEntityLater(@NotNull Player viewer, @NotNull Runnable runnable, long delayTicks) {
            this.scheduler.runAtEntityLater(viewer, runnable, delayTicks);
        }

        private static @NotNull Cancelable toCancelable(final WrappedTask task) {
            if (task == null) {
                // Scheduling refused the task (e.g. entity already gone); nothing to cancel.
                return () -> { };
            }
            return task::cancel;
        }
    }

    /**
     * Plain Bukkit-scheduler backend (Paper/Spigot semantics). Used when the
     * host has no shared FoliaLib instance (unit tests); at runtime the
     * FoliaLib backend delegates to exactly these scheduler calls on Paper.
     */
    public static final class BukkitSchedulerBackend implements Backend {

        private final org.bukkit.plugin.Plugin owner;

        public BukkitSchedulerBackend(@NotNull org.bukkit.plugin.Plugin owner) {
            this.owner = owner;
        }

        @Override
        public boolean isFolia() {
            return false;
        }

        @Override
        public boolean isOwnedByCurrentRegion(@NotNull Player player) {
            return org.bukkit.Bukkit.isPrimaryThread();
        }

        @Override
        public void runNextTick(@NotNull Runnable runnable) {
            org.bukkit.Bukkit.getScheduler().runTask(this.owner, runnable);
        }

        @Override
        public void runLater(@NotNull Runnable runnable, long delayTicks) {
            org.bukkit.Bukkit.getScheduler().runTaskLater(this.owner, runnable, delayTicks);
        }

        @Override
        public void runAsync(@NotNull Runnable runnable) {
            org.bukkit.Bukkit.getScheduler().runTaskAsynchronously(this.owner, runnable);
        }

        @Override
        public @NotNull Cancelable runAsyncTimer(@NotNull Runnable runnable, long delayTicks, long periodTicks) {
            final org.bukkit.scheduler.BukkitTask task =
                    org.bukkit.Bukkit.getScheduler().runTaskTimerAsynchronously(this.owner, runnable, delayTicks, periodTicks);
            return task::cancel;
        }

        @Override
        public @NotNull Cancelable runEntityTimer(@NotNull Player viewer, @NotNull Runnable runnable, long delayTicks, long periodTicks) {
            // Non-Folia servers have no region ownership: the main thread owns everything.
            final org.bukkit.scheduler.BukkitTask task =
                    org.bukkit.Bukkit.getScheduler().runTaskTimer(this.owner, runnable, delayTicks, periodTicks);
            return task::cancel;
        }

        @Override
        public void runAtEntity(@NotNull Player viewer, @NotNull Runnable runnable) {
            org.bukkit.Bukkit.getScheduler().runTask(this.owner, runnable);
        }

        @Override
        public void runAtEntityLater(@NotNull Player viewer, @NotNull Runnable runnable, long delayTicks) {
            org.bukkit.Bukkit.getScheduler().runTaskLater(this.owner, runnable, delayTicks);
        }
    }
}
