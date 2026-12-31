package cc.fascinated.fascinatedutils.common.culling.snapshot;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CullSnapshotBuffersStressTest {
    private static final int PUBLISH_CYCLES = 50_000;
    private static final int SNAPSHOT_SIZE = 16;

    /**
     * The cull thread must never observe a snapshot that changes while it iterates, even while the main thread publishes
     * as fast as it can.
     */
    @Test
    void readerNeverSeesAPublishedSnapshotChangeWhileIterating() throws Exception {
        CullSnapshotBuffers<Integer> buffers = new CullSnapshotBuffers<>();
        AtomicBoolean publishing = new AtomicBoolean(true);
        AtomicReference<String> failure = new AtomicReference<>();
        ExecutorService reader = Executors.newSingleThreadExecutor();
        Future<Integer> readerResult = reader.submit(() -> {
            int snapshotsRead = 0;
            while (publishing.get() || snapshotsRead == 0) {
                List<Integer> snapshot = buffers.acquire();
                try {
                    int size = snapshot.size();
                    Integer generation = size == 0 ? null : snapshot.get(0);
                    for (int index = 0; index < size; index++) {
                        if (!snapshot.get(index).equals(generation)) {
                            failure.compareAndSet(null, "mixed generations " + generation + " and " + snapshot.get(index));
                            return snapshotsRead;
                        }
                    }
                    if (snapshot.size() != size) {
                        failure.compareAndSet(null, "snapshot resized while read");
                        return snapshotsRead;
                    }
                    snapshotsRead++;
                } finally {
                    buffers.release();
                }
            }
            return snapshotsRead;
        });

        try {
            for (int cycle = 1; cycle <= PUBLISH_CYCLES; cycle++) {
                List<Integer> fill = buffers.beginPublish();
                for (int element = 0; element < SNAPSHOT_SIZE; element++) {
                    fill.add(cycle);
                }
                buffers.publish(fill);
            }
        } finally {
            publishing.set(false);
        }

        int snapshotsRead = readerResult.get();
        reader.shutdownNow();
        assertNull(failure.get(), failure.get());
        assertTrue(snapshotsRead > 0, "reader never acquired a snapshot");
    }

    /**
     * A list the cull thread holds is never handed back to the main thread for filling, and the published list is never
     * handed back either.
     */
    @Test
    void beginPublishNeverReturnsTheListTheReaderHolds() {
        CullSnapshotBuffers<String> buffers = new CullSnapshotBuffers<>();
        buffers.publish(fill(buffers, "first"));
        List<String> held = buffers.acquire();

        List<String> nextFill = buffers.beginPublish();

        assertNotSame(held, nextFill);
        buffers.publish(nextFill);
        List<String> secondFill = buffers.beginPublish();
        assertNotSame(held, secondFill);
        assertNotSame(nextFill, secondFill);
        buffers.release();
    }

    /**
     * Clearing while the cull thread reads must leave the read snapshot intact and publish an empty one afterwards.
     */
    @Test
    void clearLeavesHeldSnapshotIntact() {
        CullSnapshotBuffers<String> buffers = new CullSnapshotBuffers<>();
        buffers.publish(fill(buffers, "kept"));
        List<String> held = buffers.acquire();

        buffers.clear();

        assertTrue(held.stream().allMatch("kept"::equals));
        assertFalse(held.isEmpty());
        buffers.release();
        assertTrue(buffers.acquire().isEmpty());
        buffers.release();
    }

    private static List<String> fill(CullSnapshotBuffers<String> buffers, String value) {
        List<String> fill = buffers.beginPublish();
        fill.add(value);
        return fill;
    }
}
