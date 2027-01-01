package cc.fascinated.fascinatedutils.common.timing;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;

/**
 * Feeds {@link FrameCounter} frame times directly, including more frames than its first buffer holds.
 */
class FrameCounterTest {

	private final FrameCounter counter = new FrameCounter();
	private long now = TimeUnit.SECONDS.toNanos(100L);

	private void frames(int count, long frameMillis) {
		for (int index = 0; index < count; index++) {
			now += TimeUnit.MILLISECONDS.toNanos(frameMillis);
			counter.onFrame(now);
		}
	}

	@Test
	void reportsSmoothAndLowFpsAcrossBufferGrowth() {
		counter.onFrame(now);
		frames(20, 20L);
		frames(3050, 2L); // ends exactly on a stats refresh

		Assertions.assertEquals(500, counter.getSmoothFps());
		Assertions.assertEquals(73, counter.getOnePercentLowFps());
		Assertions.assertEquals(50, counter.getPointOnePercentLowFps());
	}

	@Test
	void dropsSamplesOlderThanTheWindowWhileWrapping() {
		counter.onFrame(now);
		frames(100, 100L);
		frames(4000, 10L);

		Assertions.assertEquals(100, counter.getSmoothFps());
		Assertions.assertEquals(100, counter.getPointOnePercentLowFps());
	}

	@Test
	void ignoresGapsThatAreNotFrames() {
		counter.onFrame(now);
		frames(60, 10L);
		frames(1, 5_000L);
		frames(60, 10L);

		Assertions.assertEquals(100, counter.getPointOnePercentLowFps());
	}
}
