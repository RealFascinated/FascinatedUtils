package cc.fascinated.fascinatedutils.debug;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import java.util.List;

/**
 * Times the sort of a GUI node's elements when the node belongs to the HUD, for the HUD frame profiler.
 */
public class HudSortTiming {
    /**
     * Runs the vanilla sort and adds its time to the profiler when the node holds HUD elements and the profiler is measuring.
     *
     * @param elements   the node's elements, typed as the GUI element render states
     * @param comparator vanilla's element comparator
     * @param original   the vanilla sort, called with the elements and comparator
     */
    public void timeHudSort(List<?> elements, Object comparator, Operation<Void> original) {
        HudFrameProfiler profiler = HudFrameProfiler.INSTANCE;
        if (!profiler.isMeasuring() || elements.isEmpty() || !profiler.isHudElement(elements.getFirst())) {
            original.call(elements, comparator);
            return;
        }
        long start = System.nanoTime();
        original.call(elements, comparator);
        profiler.addGuiPassNanos(System.nanoTime() - start);
    }
}
