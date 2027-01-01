package cc.fascinated.fascinatedutils.debug;

/**
 * Keeps HUD elements and vanilla elements in separate meshes while the HUD is profiled, and times each contiguous run of
 * HUD elements. Each GUI renderer owns one instance, because the run and the mesh owner are state of that renderer.
 */
public class HudMeshRunTimer {
    private boolean currentMeshHud;
    private long hudRunStart;

    /**
     * Resets the HUD ownership of the mesh being built at the start of each element pass.
     */
    public void resetMeshOwner() {
        currentMeshHud = false;
    }

    /**
     * Returns whether the mesh being built holds HUD elements.
     *
     * @return true while the current mesh belongs to the HUD
     */
    public boolean isCurrentMeshHud() {
        return currentMeshHud;
    }

    /**
     * Updates the run timer for the element about to be turned into vertices. The HUD owns its strata, so its elements are
     * contiguous: the clock runs from the first element of a HUD run to the first vanilla element after it, never once per
     * element.
     *
     * @param elementState the element about to be turned into vertices, typed as the GUI element render state
     */
    public void beginElement(Object elementState) {
        HudFrameProfiler profiler = HudFrameProfiler.INSTANCE;
        if (!profiler.isMeasuring()) {
            return;
        }
        boolean hudElement = profiler.isHudElement(elementState);
        if (hudElement != currentMeshHud) {
            currentMeshHud = hudElement;
            if (!hudElement) {
                endHudRun();
            }
        }
        if (hudElement && hudRunStart == 0L) {
            hudRunStart = System.nanoTime();
        }
    }

    /**
     * Ends a HUD run that is still open when the element pass ends.
     */
    public void endPass() {
        endHudRun();
    }

    /**
     * Adds the time of the open HUD run to the profiler and closes the run.
     */
    private void endHudRun() {
        if (hudRunStart != 0L) {
            HudFrameProfiler.INSTANCE.addGuiPassNanos(System.nanoTime() - hudRunStart);
            hudRunStart = 0L;
        }
    }
}
