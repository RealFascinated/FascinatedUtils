package cc.fascinated.fascinatedutils.gui.core.input;

import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.core.UiTooltips;
import cc.fascinated.fascinatedutils.platform.input.binding.InputBinding;
import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiInputRouterTest {
    @Test
    void releasesOnlyTheCapturedExtraButton() {
        UiInputRouter router = new UiInputRouter(new UiTooltips());
        InputTarget target = new InputTarget();
        InputBinding captured = new InputBinding("key.mouse.4");

        assertTrue(router.dispatch(target, new UiEvent.PointerPress(4, 5, PointerButton.OTHER, captured)));
        assertFalse(router.dispatch(target, new UiEvent.PointerRelease(4, 5, PointerButton.OTHER, new InputBinding("key.mouse.5"))));
        assertTrue(router.hasPressed());
        assertTrue(target.isPressed());
        assertTrue(router.dispatch(target, new UiEvent.PointerRelease(4, 5, PointerButton.OTHER, new InputBinding(captured.name()))));
        assertFalse(router.hasPressed());
        assertFalse(target.isPressed());
    }

    @Test
    void deliversPhysicalKeyShortcutAndBindingTogetherToTheFocusedNode() {
        UiInputRouter router = new UiInputRouter(new UiTooltips());
        InputTarget target = new InputTarget();
        router.focusManager().focus(target);
        UiEvent.KeyPress event = new UiEvent.KeyPress(Key.Y, Key.Z, 0, new InputBinding("key.keyboard.y"));

        assertTrue(router.dispatch(target, event));
        assertSame(event, target.keyPress);
    }

    private static class InputTarget extends UiNode {
        private UiEvent.KeyPress keyPress;

        @Override
        public boolean contains(float pointerX, float pointerY) {
            return true;
        }

        @Override
        public boolean hitTarget() {
            return true;
        }

        @Override
        public boolean focusable() {
            return true;
        }

        @Override
        public boolean onPointerPress(UiEvent.PointerPress event) {
            return true;
        }

        @Override
        public boolean onPointerRelease(float pointerX, float pointerY, PointerButton button) {
            return true;
        }

        @Override
        public boolean onKeyPress(UiEvent.KeyPress event) {
            keyPress = event;
            return true;
        }
    }
}
