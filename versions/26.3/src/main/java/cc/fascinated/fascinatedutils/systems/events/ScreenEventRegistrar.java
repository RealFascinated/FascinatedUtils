package cc.fascinated.fascinatedutils.systems.events;

import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.platform.input.binding.MinecraftInput;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.Screen;

/**
 * Draws the pause menu's action buttons through the game's screen render event. The listener wiring lives in
 * {@link ScreenEventRegistrarBase}; this class only binds the canvas to the game's graphics.
 */
public class ScreenEventRegistrar extends ScreenEventRegistrarBase {

    /**
     * Creates the registrar that wires the pause menu, container and world list listeners.
     *
     * @param textService the Minecraft text service the pause menu's buttons draw text with
     * @param input        the pointer input that turns the pause screen's mouse events into UI events
     * @param uiScale      the canvas scale the pause screen's pointer is read on
     */
    public ScreenEventRegistrar(MinecraftTextService textService, MinecraftInput input, UiScale uiScale) {
        super(textService, input, uiScale);
    }

    @Override
    protected void registerActionsOverlayDraw(Screen screen) {
        ScreenEvents.afterExtract(screen).register((extractedScreen, graphics, mouseX, mouseY, partialTick) -> {
            actionsCanvas.rebind(graphics);
            drawActionsOverlay();
        });
    }
}
