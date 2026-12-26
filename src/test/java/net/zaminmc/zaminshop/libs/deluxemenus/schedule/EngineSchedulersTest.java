package net.zaminmc.zaminshop.libs.deluxemenus.schedule;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * Routing checks for the embedded engine's scheduling facade. The recording
 * backend stands in for FoliaLib, so the Paper-vs-Folia decisions are verified
 * without a running server.
 */
class EngineSchedulersTest {

    /** Records every scheduling call instead of talking to a server. */
    private static final class RecordingBackend implements EngineSchedulers.Backend {

        final boolean folia;
        boolean ownedByCurrentRegion = true;

        final List<String> calls = new ArrayList<>();
        final AtomicReference<Player> lastEntityViewer = new AtomicReference<>();
        final AtomicReference<Player> lastEntityTimerViewer = new AtomicReference<>();
        final AtomicReference<Runnable> lastAsyncBody = new AtomicReference<>();
        long lastDelay = -1;
        long lastPeriod = -1;
        final AtomicInteger handles = new AtomicInteger();

        RecordingBackend(boolean folia) {
            this.folia = folia;
        }

        @Override
        public boolean isFolia() {
            return this.folia;
        }

        @Override
        public boolean isOwnedByCurrentRegion(Player player) {
            this.calls.add("isOwned");
            return this.ownedByCurrentRegion;
        }

        @Override
        public void runNextTick(Runnable runnable) {
            this.calls.add("nextTick");
        }

        @Override
        public void runLater(Runnable runnable, long delayTicks) {
            this.calls.add("later");
            this.lastDelay = delayTicks;
        }

        @Override
        public void runAsync(Runnable runnable) {
            this.calls.add("async");
            this.lastAsyncBody.set(runnable);
        }

        @Override
        public EngineSchedulers.Cancelable runAsyncTimer(Runnable runnable, long delayTicks, long periodTicks) {
            this.calls.add("asyncTimer");
            this.lastAsyncBody.set(runnable);
            this.lastDelay = delayTicks;
            this.lastPeriod = periodTicks;
            return () -> this.handles.incrementAndGet();
        }

        @Override
        public EngineSchedulers.Cancelable runEntityTimer(Player viewer, Runnable runnable, long delayTicks, long periodTicks) {
            this.calls.add("entityTimer");
            this.lastEntityTimerViewer.set(viewer);
            this.lastDelay = delayTicks;
            this.lastPeriod = periodTicks;
            return () -> this.handles.incrementAndGet();
        }

        @Override
        public void runAtEntity(Player viewer, Runnable runnable) {
            this.calls.add("entity");
            this.lastEntityViewer.set(viewer);
            // Deliberately does NOT run the body: the fake records the hop,
            // it does not execute it.
        }

        @Override
        public void runAtEntityLater(Player viewer, Runnable runnable, long delayTicks) {
            this.calls.add("entityLater");
            this.lastEntityViewer.set(viewer);
            this.lastDelay = delayTicks;
        }
    }

    private final Player viewer = mock(Player.class);

    @Test
    void paperServerReportsNonFolia() {
        assertFalse(new EngineSchedulers(new RecordingBackend(false)).isFolia());
        assertTrue(new EngineSchedulers(new RecordingBackend(true)).isFolia());
    }

    @Test
    void menuUpdateTimerStaysOnAsyncPoolOnPaper() {
        RecordingBackend backend = new RecordingBackend(false);
        EngineSchedulers schedulers = new EngineSchedulers(backend);
        Runnable body = () -> { };

        EngineSchedulers.Cancelable handle = schedulers.runMenuUpdateTimer(viewer, body, 20L, 100L);

        // Upstream Paper behavior: the placeholder update task is a plain async timer.
        assertTrue(backend.calls.contains("asyncTimer"), "expected an async timer on Paper");
        assertFalse(backend.calls.contains("entityTimer"), "no entity scheduler on Paper");
        assertSame(body, backend.lastAsyncBody.get());
        assertEquals(20L, backend.lastDelay);
        assertEquals(100L, backend.lastPeriod);
        handle.cancel();
        assertEquals(1, backend.handles.get(), "cancel must reach the backend handle");
    }

    @Test
    void menuUpdateTimerMovesToViewerRegionOnFolia() {
        RecordingBackend backend = new RecordingBackend(true);
        EngineSchedulers schedulers = new EngineSchedulers(backend);
        Runnable body = () -> { };

        EngineSchedulers.Cancelable handle = schedulers.runMenuUpdateTimer(viewer, body, 20L, 100L);

        // Inventory item mutation is region state on Folia: must run on the
        // viewer's entity scheduler, never on the global async pool.
        assertTrue(backend.calls.contains("entityTimer"), "expected an entity timer on Folia");
        assertFalse(backend.calls.contains("asyncTimer"), "no global async timer on Folia");
        assertSame(viewer, backend.lastEntityTimerViewer.get());
        assertEquals(20L, backend.lastDelay);
        assertEquals(100L, backend.lastPeriod);
        handle.cancel();
        assertEquals(1, backend.handles.get(), "cancel must reach the backend handle");
    }

    @Test
    void runOnViewerThreadRunsInlineWhenRegionOwned() {
        RecordingBackend backend = new RecordingBackend(true);
        backend.ownedByCurrentRegion = true;
        EngineSchedulers schedulers = new EngineSchedulers(backend);

        AtomicInteger runs = new AtomicInteger();
        schedulers.runOnViewerThread(viewer, runs::incrementAndGet);

        assertEquals(1, runs.get(), "owned region: body runs immediately");
        assertFalse(backend.calls.contains("entity"), "no hop when already owned");
    }

    @Test
    void runOnViewerThreadHopsToEntityWhenNotOwned() {
        RecordingBackend backend = new RecordingBackend(true);
        backend.ownedByCurrentRegion = false;
        EngineSchedulers schedulers = new EngineSchedulers(backend);

        AtomicInteger inlineRuns = new AtomicInteger();
        AtomicReference<Player> hoppedViewer = new AtomicReference<>();
        schedulers.runOnViewerThread(viewer, () -> inlineRuns.incrementAndGet());

        assertEquals(0, inlineRuns.get(), "foreign thread must not run the body inline");
        assertEquals("entity", backend.calls.get(backend.calls.size() - 1), "body must hop to the entity scheduler");
        assertSame(viewer, backend.lastEntityViewer.get());
        assertNull(backend.lastAsyncBody.get());
    }

    @Test
    void contextFreePrimitivesDelegateUntouched() {
        RecordingBackend backend = new RecordingBackend(false);
        EngineSchedulers schedulers = new EngineSchedulers(backend);

        schedulers.runNextTick(() -> { });
        schedulers.runLater(() -> { }, 5L);
        assertTrue(backend.calls.contains("nextTick"));
        assertTrue(backend.calls.contains("later"));
        assertEquals(5L, backend.lastDelay);
        schedulers.runAsync(() -> { });
        EngineSchedulers.Cancelable handle = schedulers.runAsyncTimer(() -> { }, 1L, 2L);
        assertTrue(backend.calls.contains("async"));
        assertTrue(backend.calls.contains("asyncTimer"));
        assertEquals(1L, backend.lastDelay);
        assertEquals(2L, backend.lastPeriod);
        handle.cancel();
        assertEquals(1, backend.handles.get());
    }

    @Test
    void viewerContextPrimitivesRouteToEntityScheduler() {
        RecordingBackend backend = new RecordingBackend(true);
        EngineSchedulers schedulers = new EngineSchedulers(backend);

        Runnable body = () -> { };
        schedulers.runAtEntity(viewer, body);
        schedulers.runAtEntityLater(viewer, body, 7L);

        assertTrue(backend.calls.contains("entity"));
        assertTrue(backend.calls.contains("entityLater"));
        assertSame(viewer, backend.lastEntityViewer.get());
        assertEquals(7L, backend.lastDelay);
    }
}
