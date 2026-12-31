package cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.gesture;

import cc.fascinated.fascinatedutils.mixininterface.gui.AbstractContainerScreenAccess;
import cc.fascinated.fascinatedutils.platform.input.binding.MinecraftInput;
import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;
import cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.InventoryTweaksModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.move.QuickMove;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.Slot;

import java.util.HashSet;
import java.util.Set;

/**
 * Drives shift-drag quick move and wheel scrolling over one container screen, fed by that screen's Fabric mouse events.
 * Each instance holds the drag and scroll state of a single screen, so one is created per screen registration.
 */
public class InventoryMouseGestures {
    private final AbstractContainerScreenAccess screen;
    private final boolean creativeScreen;
    private final QuickMove quickMove;
    private final ScrollMove scrollMove;
    private final Set<Integer> visitedSlots = new HashSet<>();
    private boolean shiftDragging = false;
    private boolean didDrag = false;
    private double scrollAccumulator = 0;

    /**
     * @param screen the container screen whose slots and hover state the gestures read
     * @param creativeScreen whether the screen is the creative inventory, where wheel scrolling stays with vanilla
     * @param inventoryTweaksModule the module whose settings enable quick move and scroll move
     */
    public InventoryMouseGestures(AbstractContainerScreenAccess screen, boolean creativeScreen, InventoryTweaksModule inventoryTweaksModule) {
        this.screen = screen;
        this.creativeScreen = creativeScreen;
        this.quickMove = new QuickMove(inventoryTweaksModule);
        this.scrollMove = new ScrollMove(inventoryTweaksModule);
    }

    /**
     * Starts a shift-drag session after vanilla handled a click, when the click left room for one.
     *
     * @param event the click that was handled
     * @param clickConsumed whether vanilla consumed the click
     */
    public void afterMouseClick(MouseButtonEvent event, boolean clickConsumed) {
        if (!quickMove.isEnabled()) {
            abortDragSession();
            return;
        }
        if (!isLeftButton(event)) {
            if (shiftDragging) {
                abortDragSession();
            }
            return;
        }
        if (!event.hasShiftDown()) {
            if (shiftDragging) {
                abortDragSession();
            }
            return;
        }
        Slot hoveredSlot = screen.alumite$getHoveredSlot();
        boolean clickLeftRoomForDragOutsideSlots = hoveredSlot != null || !clickConsumed;
        if (!clickLeftRoomForDragOutsideSlots) {
            abortDragSession();
            return;
        }
        shiftDragging = true;
        didDrag = false;
        visitedSlots.clear();
        if (hoveredSlot != null) {
            int slotId = screen.alumite$getMenu().slots.indexOf(hoveredSlot);
            if (slotId >= 0) {
                visitedSlots.add(slotId);
            }
        }
    }

    /**
     * Quick moves the slots a shift-drag passes over.
     *
     * @param event the drag
     * @return false when the drag was handled here and vanilla must not run it, true otherwise
     */
    public boolean allowMouseDrag(MouseButtonEvent event) {
        if (!shiftDragging || !quickMove.isEnabled()) {
            return true;
        }
        boolean shiftHeld = event.hasShiftDown() || InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), InputConstants.KEY_RSHIFT);
        if (!isLeftButton(event) || !shiftHeld) {
            abortDragSession();
            return true;
        }
        Slot hoveredSlot = screen.alumite$getHoveredSlot();
        if (hoveredSlot == null) {
            return true;
        }
        int slotId = screen.alumite$getMenu().slots.indexOf(hoveredSlot);
        if (slotId >= 0) {
            boolean visited = quickMove.tryVisitSlot(hoveredSlot, slotId, visitedSlots, screen::alumite$clickSlot);
            if (visited) {
                didDrag = true;
            }
        }
        return false;
    }

    /**
     * Ends a shift-drag session and swallows the release when the session quick moved anything.
     *
     * @param event the release
     * @return false when the release ends a quick move drag and must not reach vanilla, true otherwise
     */
    public boolean allowMouseRelease(MouseButtonEvent event) {
        if (!isLeftButton(event)) {
            if (shiftDragging) {
                abortDragSession();
            }
            return true;
        }
        boolean wasDragging = shiftDragging && didDrag;
        abortDragSession();
        return !wasDragging;
    }

    /**
     * Turns wheel ticks over a hovered slot into quick moves.
     *
     * @param scrollY the vertical wheel amount
     * @return false when the scroll was handled here and vanilla must not run it, true otherwise
     */
    public boolean allowMouseScroll(double scrollY) {
        if (!scrollMove.isEnabled()) {
            return true;
        }
        if (creativeScreen) {
            return true;
        }
        Slot hoveredSlot = screen.alumite$getHoveredSlot();
        if (hoveredSlot == null) {
            scrollAccumulator = 0;
            return true;
        }
        if (!Minecraft.getInstance().player.containerMenu.getCarried().isEmpty()) {
            return true;
        }

        scrollAccumulator += scrollY;
        int ticks = (int) scrollAccumulator;
        if (ticks == 0) {
            return false;
        }
        scrollAccumulator -= ticks;

        scrollMove.scroll(ticks, hoveredSlot, screen.alumite$getMenu(), screen::alumite$clickSlot);
        return false;
    }

    /**
     * Resets the drag session so a new one starts from a clean state.
     */
    private void abortDragSession() {
        shiftDragging = false;
        didDrag = false;
        visitedSlots.clear();
    }

    /**
     * @param event the mouse event
     * @return whether the event is the left mouse button
     */
    private static boolean isLeftButton(MouseButtonEvent event) {
        return MinecraftInput.pointerButton(event.button()) == PointerButton.LEFT;
    }
}
