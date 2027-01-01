package cc.fascinated.fascinatedutils.debug.perf.core;

import cc.fascinated.fascinatedutils.debug.perf.core.allocation.PerfAllocation;

/**
 * Hook that the game's hot paths call to time sections, count events and mark frames. The release jar attaches no
 * {@link Recorder}, so every call returns at once. The devtools source set attaches one in dev runs, which is the only
 * place that records or reports samples.
 *
 * <p>Usage at a hook site: resolve a {@link Section} once (a static field), then per sample:
 * <pre>
 * long start = SECTION.begin();
 * ... work ...
 * SECTION.end(start);
 * </pre>
 */
public class PerfProbe {
    public static final PerfProbe INSTANCE = new PerfProbe();

    private static final long NOT_RECORDING = Long.MIN_VALUE;
    private static final long NO_ALLOCATION = -1;

    private volatile Recorder recorder;

    /**
     * Receives the samples from the hook sites while it reports {@link #isRecording()}.
     */
    public interface Recorder {
        /**
         * Reports whether a live session is recording. Hook sites skip their work when this is false.
         *
         * @return true while samples should be recorded
         */
        boolean isRecording();

        /**
         * Records one duration under a section name.
         *
         * @param name           the section name
         * @param durationNanos  the duration in nanoseconds
         */
        void recordSection(String name, long durationNanos);

        /**
         * Records the bytes a thread allocated during one section.
         *
         * @param name  the section name
         * @param bytes the bytes allocated
         */
        void recordAllocation(String name, long bytes);

        /**
         * Adds events to a counter for the current client tick.
         *
         * @param name   the counter name
         * @param amount how many events happened
         */
        void recordCounter(String name, long amount);

        /**
         * Called once per rendered frame.
         */
        void markFrame();

        /**
         * Records the CPU time of the frame that just finished.
         *
         * @param cpuNanos the CPU time in nanoseconds
         */
        void recordFrameCpu(long cpuNanos);
    }

    /**
     * Attaches the recorder that receives samples. Called once by the devtools entrypoint, never by release code.
     *
     * @param recorder the recorder to attach
     */
    public void attach(Recorder recorder) {
        this.recorder = recorder;
    }

    /**
     * Reports whether a recorder is attached and recording a live session.
     *
     * @return true while samples are being recorded
     */
    public boolean isRecording() {
        return activeRecorder() != null;
    }

    /**
     * Returns a section handle for a name. Each hook site resolves its handle once, outside hot paths.
     *
     * @param name the section name
     * @return the handle for that name
     */
    public Section section(String name) {
        return new Section(name);
    }

    /**
     * Returns a counter handle for a name. Each hook site resolves its handle once, outside hot paths.
     *
     * @param name the counter name
     * @return the handle for that name
     */
    public Counter counter(String name) {
        return new Counter(name);
    }

    /**
     * Marks the start of a section.
     *
     * @return a token to pass to {@link Section#end(long)}
     */
    public long begin() {
        return activeRecorder() == null ? NOT_RECORDING : System.nanoTime();
    }

    /**
     * Marks the start of an allocation measurement on the calling thread.
     *
     * @return a token to pass to {@link Section#endAllocation(long)}, or -1 when not recording or unsupported
     */
    public long beginAllocation() {
        return activeRecorder() == null ? NO_ALLOCATION : PerfAllocation.INSTANCE.currentThreadBytes();
    }

    /**
     * Call once per rendered frame.
     */
    public void markFrame() {
        Recorder active = activeRecorder();
        if (active != null) {
            active.markFrame();
        }
    }

    /**
     * Records the CPU time of the frame that just finished.
     *
     * @param token the value returned by {@link #begin()} at the start of the frame
     */
    public void endFrameCpu(long token) {
        Recorder active = activeRecorder();
        if (token == NOT_RECORDING || active == null) {
            return;
        }
        active.recordFrameCpu(System.nanoTime() - token);
    }

    /**
     * Returns the attached recorder when it is recording, or null otherwise.
     *
     * @return the recording recorder, or null
     */
    private Recorder activeRecorder() {
        Recorder current = recorder;
        return current != null && current.isRecording() ? current : null;
    }

    /**
     * A named timing hook. Samples go to the attached recorder, if any.
     */
    public class Section {
        private final String name;

        /**
         * Creates a handle for one section name.
         *
         * @param name the section name
         */
        private Section(String name) {
            this.name = name;
        }

        /**
         * Returns the name this section records under.
         *
         * @return the section name
         */
        public String getName() {
            return name;
        }

        /**
         * Marks the start of this section.
         *
         * @return a token to pass to {@link #end(long)}
         */
        public long begin() {
            return PerfProbe.this.begin();
        }

        /**
         * Records the time since {@code token} under this section.
         *
         * @param token the value returned by {@link #begin()}
         */
        public void end(long token) {
            Recorder active = activeRecorder();
            if (token == NOT_RECORDING || active == null) {
                return;
            }
            active.recordSection(name, System.nanoTime() - token);
        }

        /**
         * Records a duration measured by the caller under this section.
         *
         * @param durationNanos the duration in nanoseconds
         */
        public void record(long durationNanos) {
            Recorder active = activeRecorder();
            if (active != null) {
                active.recordSection(name, durationNanos);
            }
        }

        /**
         * Records the bytes the calling thread allocated since {@code token} under this section.
         *
         * @param token the value returned by {@link PerfProbe#beginAllocation()}
         */
        public void endAllocation(long token) {
            Recorder active = activeRecorder();
            if (token < 0 || active == null) {
                return;
            }
            long now = PerfAllocation.INSTANCE.currentThreadBytes();
            if (now >= token) {
                active.recordAllocation(name, now - token);
            }
        }
    }

    /**
     * A named event counter hook. Counts go to the attached recorder, if any.
     */
    public class Counter {
        private final String name;

        /**
         * Creates a handle for one counter name.
         *
         * @param name the counter name
         */
        private Counter(String name) {
            this.name = name;
        }

        /**
         * Counts events. Safe from any thread; does nothing when no session is recording.
         *
         * @param amount how many events to add
         */
        public void add(long amount) {
            Recorder active = activeRecorder();
            if (active != null) {
                active.recordCounter(name, amount);
            }
        }
    }
}
