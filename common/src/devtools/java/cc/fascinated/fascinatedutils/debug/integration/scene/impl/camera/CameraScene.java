package cc.fascinated.fascinatedutils.debug.integration.scene.impl.camera;

import cc.fascinated.fascinatedutils.debug.integration.scene.Scene;
import cc.fascinated.fascinatedutils.debug.integration.scene.SceneContext;
import cc.fascinated.fascinatedutils.mixin.devtools.integration.MouseHandlerIntegrationInvoker;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonInfo;

/**
 * Zoom and freelook held while real mouse movement, scrolling and right clicks go through the vanilla mouse handler.
 */
public class CameraScene extends Scene {
    public static final String ID = "camera";
    private static final String ZOOM_KEY = "key.alumite.zoom";
    private static final String FREELOOK_KEY = "key.alumite.freelook";
    private static final double MOUSE_DELTA = 4.0;
    private static final double MOVEMENT_TIME = 0.05;
    private static final int SCROLL_EVERY_TICKS = 10;
    private static final int CLICK_EVERY_TICKS = 5;

    public CameraScene() {
        super(ID, "Zoom and freelook held, mouse moved every tick, scroll and right click through the mouse handler");
    }

    @Override
    public void setup(SceneContext context) {
        context.getInput().hold(KeyMapping.get(ZOOM_KEY));
        context.getInput().hold(KeyMapping.get(FREELOOK_KEY));
    }

    @Override
    public void onTick(SceneContext context, int tick) {
        Minecraft minecraft = context.getMinecraft();
        MouseHandlerIntegrationInvoker mouseHandler = (MouseHandlerIntegrationInvoker) minecraft.mouseHandler;
        long windowHandle = minecraft.getWindow().handle();
        double direction = tick % 2 == 0 ? 1.0 : -1.0;
        mouseHandler.alumite$setAccumulatedDX(MOUSE_DELTA * direction);
        mouseHandler.alumite$setAccumulatedDY(MOUSE_DELTA * direction);
        mouseHandler.alumite$turnPlayer(MOVEMENT_TIME);
        if (tick % SCROLL_EVERY_TICKS == 0) {
            mouseHandler.alumite$onScroll(windowHandle, 0.0, direction);
        }
        if (tick % CLICK_EVERY_TICKS == 0) {
            MouseButtonInfo rightButton = new MouseButtonInfo(InputConstants.MOUSE_BUTTON_RIGHT, 0);
            mouseHandler.alumite$onButton(windowHandle, rightButton, InputConstants.PRESS);
            mouseHandler.alumite$onButton(windowHandle, rightButton, InputConstants.RELEASE);
        }
    }
}
