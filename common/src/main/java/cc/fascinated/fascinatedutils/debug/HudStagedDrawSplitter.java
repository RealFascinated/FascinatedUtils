package cc.fascinated.fascinatedutils.debug;

/**
 * Tracks whether the GUI mesh being built holds HUD elements, so a staged draw can be split when the HUD and vanilla
 * elements switch. Each GUI renderer owns one instance, because the ownership is state of that mesh build.
 */
public class HudStagedDrawSplitter {
    private boolean currentMeshHud;

    /**
     * Resets the HUD ownership of the mesh being built at the start of each element pass.
     */
    public void resetMeshOwner() {
        currentMeshHud = false;
    }

    /**
     * Records the ownership of the element about to be turned into vertices and reports whether it changed.
     *
     * @param elementState the element about to be turned into vertices
     * @return true when the element switches between HUD and vanilla ownership while the profiler is measuring, so the draw must be split
     */
    public boolean splitsDrawFor(Object elementState) {
        HudFrameProfiler profiler = HudFrameProfiler.INSTANCE;
        if (!profiler.isMeasuring()) {
            return false;
        }
        boolean hudElement = profiler.isHudElement(elementState);
        if (hudElement == currentMeshHud) {
            return false;
        }
        currentMeshHud = hudElement;
        return true;
    }
}
