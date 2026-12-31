package cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.gesture;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.InventoryTweaksModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.click.InventoryActions;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;

/**
 * Attaches the inventory gestures to a container screen through its Fabric mouse events. Each wired screen gets its own
 * gesture state, so a drag or scroll never carries over from one screen to another.
 */
public class InventoryScreenListeners {
    private final InventoryActions actions;

    /**
     * @param actions the version's inventory actions that the gestures click through
     */
    public InventoryScreenListeners(InventoryActions actions) {
        this.actions = actions;
    }

    /**
     * Subscribes the gestures to the mouse events of one container screen.
     *
     * @param screen the container screen that just initialised
     */
    public void wire(Screen screen) {
        InventoryTweaksModule inventoryTweaksModule = ModuleRegistry.INSTANCE.getModule(InventoryTweaksModule.class).orElseThrow();
        InventoryMouseGestures gestures = new InventoryMouseGestures(actions, screen instanceof CreativeModeInventoryScreen, inventoryTweaksModule);
        ScreenMouseEvents.afterMouseClick(screen).register((clickedScreen, event, consumed) -> {
            gestures.afterMouseClick(event, consumed);
            return false;
        });
        ScreenMouseEvents.allowMouseDrag(screen).register((draggedScreen, event, horizontalAmount, verticalAmount) -> gestures.allowMouseDrag(event));
        ScreenMouseEvents.allowMouseRelease(screen).register((releasedScreen, event) -> gestures.allowMouseRelease(event));
        ScreenMouseEvents.allowMouseScroll(screen).register((scrolledScreen, mouseX, mouseY, horizontalAmount, verticalAmount) -> gestures.allowMouseScroll(verticalAmount));
    }
}
