package cc.fascinated.fascinatedutils.systems.events;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.platform.input.binding.MinecraftInput;
import cc.fascinated.fascinatedutils.renderer.Renderer2D;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.click.VanillaInventoryActions;
import cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.gesture.InventoryScreenListeners;
import cc.fascinated.fascinatedutils.systems.modules.impl.worldsize.WorldSizeModule;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Attaches the pause menu, container and world list listeners that replaced the screen mixins.
 * Fabric's per-screen listeners live on the screen instance, and {@code AFTER_INIT} runs again on every resize, so each
 * screen is wired only the first time it initialises. The per-version subclass only supplies the draw hook, because the
 * screen render event and its graphics type differ between game versions.
 */
public abstract class ScreenEventRegistrarBase {
    private final Set<Screen> wiredScreens = Collections.newSetFromMap(new WeakHashMap<>());
    private final MinecraftInput input;
    private final UiScale uiScale;
    // Draws the pause menu's button panel; the registrar owns it because only it binds the pause screen's canvas.
    protected final Renderer2D actionsCanvas;
    private final InventoryScreenListeners inventoryScreenListeners = new InventoryScreenListeners(new VanillaInventoryActions());

    /**
     * Creates the registrar that wires the pause menu, container and world list listeners.
     *
     * @param textService the Minecraft text service the pause menu's buttons draw text with
     * @param input        the pointer input that turns the pause screen's mouse events into UI events
     * @param uiScale      the canvas scale the pause screen's pointer is read on
     */
    protected ScreenEventRegistrarBase(MinecraftTextService textService, MinecraftInput input, UiScale uiScale) {
        this.input = input;
        this.uiScale = uiScale;
        this.actionsCanvas = new Renderer2D(textService);
    }

    /**
     * Subscribes to screen initialisation, which wires per-screen listeners and refreshes world sizes on every init.
     */
    public void register() {
        ScreenEvents.AFTER_INIT.register((minecraft, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof SelectWorldScreen) {
                ModuleRegistry.INSTANCE.getModule(WorldSizeModule.class).ifPresent(WorldSizeModule::refreshSizes);
            }
            if (wiredScreens.add(screen)) {
                wireScreen(screen);
            }
        });
    }

    /**
     * Subscribes the pause menu's action buttons to the screen render event of the game version, binding the canvas to
     * that event's graphics before calling {@link #drawActionsOverlay()}.
     *
     * @param screen the pause screen instance the draw listener is attached to
     */
    protected abstract void registerActionsOverlayDraw(Screen screen);

    /**
     * Draws the pause menu's action buttons onto {@link #actionsCanvas}, which the caller has already bound.
     */
    protected void drawActionsOverlay() {
        AlumiteRuntime.INSTANCE.getActionsOverlay().render(actionsCanvas);
    }

    /**
     * Attaches the listeners a screen type needs, once per screen instance.
     *
     * @param screen the screen that just initialised
     */
    private void wireScreen(Screen screen) {
        if (screen instanceof PauseScreen) {
            registerActionsOverlayDraw(screen);
            ScreenMouseEvents.allowMouseClick(screen).register((clickedScreen, event) -> !AlumiteRuntime.INSTANCE.getActionsOverlay()
                    .mouseClicked(input.pointerPress(uiScale.screenPointerX(), uiScale.screenPointerY(), event.button())));
            ScreenMouseEvents.allowMouseRelease(screen).register((releasedScreen, event) -> !AlumiteRuntime.INSTANCE.getActionsOverlay()
                    .mouseReleased(input.pointerRelease(uiScale.screenPointerX(), uiScale.screenPointerY(), event.button())));
        }
        if (screen instanceof AbstractContainerScreen<?>) {
            inventoryScreenListeners.wire(screen);
        }
    }
}
