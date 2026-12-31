package cc.fascinated.fascinatedutils.gui.core.input;

import cc.fascinated.fascinatedutils.platform.input.binding.InputBinding;
import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;

public sealed interface UiEvent {

    record PointerMove(float pointerX, float pointerY) implements UiEvent {}

    record PointerPress(float pointerX, float pointerY, PointerButton button, InputBinding binding) implements UiEvent {}

    record PointerRelease(float pointerX, float pointerY, PointerButton button, InputBinding binding) implements UiEvent {}

    record PointerScroll(float pointerX, float pointerY, float delta) implements UiEvent {}

    /**
     * A key press.
     *
     * @param key the physical key used for navigation
     * @param shortcut the layout-aware key used for shortcuts such as Ctrl+C
     * @param modifiers the platform-independent modifier bits
     * @param binding the stable binding for the physical key
     */
    record KeyPress(Key key, Key shortcut, int modifiers, InputBinding binding) implements UiEvent {}

    /**
     * A typed character.
     *
     * @param codePoint the Unicode code point, which may lie outside the basic multilingual plane
     */
    record CharType(int codePoint) implements UiEvent {}
}
