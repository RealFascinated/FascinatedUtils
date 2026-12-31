package cc.fascinated.fascinatedutils.systems.events;

import cc.fascinated.fascinatedutils.client.AlumiteRuntime;
import cc.fascinated.fascinatedutils.mixininterface.AbstractContainerScreenAccess;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.InventoryMouseGestures;
import cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.InventoryTweaksModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.worldsize.WorldSizeModule;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Attaches the pause menu, container and world list listeners that replaced the screen mixins.
 * Fabric's per-screen listeners live on the screen instance, and {@code AFTER_INIT} runs again on every resize, so each
 * screen is wired only the first time it initialises.
 */
public class ScreenEventRegistrar {
    private final Set<Screen> wiredScreens = Collections.newSetFromMap(new WeakHashMap<>());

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
     * Attaches the listeners a screen type needs, once per screen instance.
     *
     * @param screen the screen that just initialised
     */
    private static void wireScreen(Screen screen) {
        if (screen instanceof PauseScreen) {
            ScreenEvents.afterExtract(screen).register((extractedScreen, graphics, mouseX, mouseY, partialTick) -> AlumiteRuntime.INSTANCE.getActionsOverlay().render(graphics));
            ScreenMouseEvents.allowMouseClick(screen).register((clickedScreen, event) -> !AlumiteRuntime.INSTANCE.getActionsOverlay().mouseClicked(event));
            ScreenMouseEvents.allowMouseRelease(screen).register((releasedScreen, event) -> !AlumiteRuntime.INSTANCE.getActionsOverlay().mouseReleased(event));
        }
        if (screen instanceof AbstractContainerScreen<?> && screen instanceof AbstractContainerScreenAccess access) {
            InventoryTweaksModule inventoryTweaksModule = ModuleRegistry.INSTANCE.getModule(InventoryTweaksModule.class).orElseThrow();
            InventoryMouseGestures gestures = new InventoryMouseGestures(access, screen instanceof CreativeModeInventoryScreen, inventoryTweaksModule);
            ScreenMouseEvents.afterMouseClick(screen).register((clickedScreen, event, consumed) -> {
                gestures.afterMouseClick(event, consumed);
                return false;
            });
            ScreenMouseEvents.allowMouseDrag(screen).register((draggedScreen, event, horizontalAmount, verticalAmount) -> gestures.allowMouseDrag(event));
            ScreenMouseEvents.allowMouseRelease(screen).register((releasedScreen, event) -> gestures.allowMouseRelease(event));
            ScreenMouseEvents.allowMouseScroll(screen).register((scrolledScreen, mouseX, mouseY, horizontalAmount, verticalAmount) -> gestures.allowMouseScroll(verticalAmount));
        }
    }
}
