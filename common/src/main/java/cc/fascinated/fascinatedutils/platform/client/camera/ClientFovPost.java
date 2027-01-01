package cc.fascinated.fascinatedutils.platform.client.camera;

import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.render.ClientFovEvent;

/**
 * Posts the client FOV event after vanilla computes the field of view, so modules can replace the vertical FOV. The FOV
 * hooks of each game version hand their vanilla value here.
 */
public class ClientFovPost {

    /**
     * Posts the client FOV event and returns the FOV the event resolved to.
     *
     * @param partialTick the partial tick of the frame
     * @param useFovSetting whether the FOV option is applied to the vanilla FOV
     * @param vanillaFov the vertical FOV in degrees that vanilla computed
     * @return the vertical FOV in degrees after the event's listeners ran
     */
    public float applyClientFov(float partialTick, boolean useFovSetting, float vanillaFov) {
        ClientFovEvent event = new ClientFovEvent(partialTick, useFovSetting, vanillaFov);
        FascinatedEventBus.INSTANCE.post(event);
        return event.fovDegrees();
    }
}
