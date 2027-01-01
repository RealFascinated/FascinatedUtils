package cc.fascinated.fascinatedutils.systems.zoom;

import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.render.FirstPersonHeldItemRenderEvent;

/**
 * Decides whether the first-person hands and held item are hidden. The held item mixins only hook the vanilla hand
 * submission and delegate here, so the rule is written once for every game version.
 */
public class HeldItemZoomHooks {
    /**
     * Posts the first-person held item event and reports whether a listener cancelled it, which hides the hands and item.
     *
     * @return true when the held item should not be drawn this frame
     */
    public boolean hidesHeldItem() {
        FirstPersonHeldItemRenderEvent event = new FirstPersonHeldItemRenderEvent();
        FascinatedEventBus.INSTANCE.postCancellable(event);
        return event.isCancelled();
    }
}
