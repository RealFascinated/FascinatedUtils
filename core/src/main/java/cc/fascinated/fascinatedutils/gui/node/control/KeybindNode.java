package cc.fascinated.fascinatedutils.gui.node.control;

import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;
import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.input.binding.InputBinding;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.common.setting.impl.KeybindSetting;
import cc.fascinated.fascinatedutils.gui.core.input.UiKeys;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;

/**
 * A button that rebinds a key mapping. While listening, the next key or non-primary mouse button becomes the
 * binding, Delete or Backspace clears it and Escape cancels.
 */
public class KeybindNode extends ButtonNode {
    private static final InputBinding UNBOUND = new InputBinding("key.keyboard.unknown");

    private final KeybindSetting keybindSetting;
    private boolean listening;
    // The key that started listening; it is ignored until another key arrives so held-key repeats do not bind it.
    private InputBinding startedByBinding = UNBOUND;

    public KeybindNode(KeybindSetting keybindSetting) {
        super();
        this.keybindSetting = keybindSetting;
        setLabel(() -> listening ? "..." : keybindSetting.currentBindingLabel());
        setDisabled(keybindSetting::isLocked);
        setOnPress(() -> {
            listening = !listening;
            startedByBinding = UNBOUND;
        });
    }

    @Override
    protected void inheritState(UiNode previous) {
        super.inheritState(previous);
        KeybindNode previousKeybind = (KeybindNode) previous;
        listening = previousKeybind.listening;
        startedByBinding = previousKeybind.startedByBinding;
    }

    @Override
    public boolean onKeyPress(UiEvent.KeyPress event) {
        if (!listening) {
            boolean activated = super.onKeyPress(event);
            if (activated && listening && UiKeys.isActivationKey(event.key())) {
                startedByBinding = event.binding();
            }
            return activated;
        }
        if (startedByBinding.equals(event.binding())) {
            return true;
        }
        listening = false;
        if (event.key() == Key.ESCAPE) {
            return true;
        }
        if (event.key() == Key.DELETE || event.key() == Key.BACKSPACE) {
            keybindSetting.applyBinding(UNBOUND);
            return true;
        }
        keybindSetting.applyBinding(event.binding());
        return true;
    }

    @Override
    public boolean onPointerPress(UiEvent.PointerPress event) {
        if (!listening || event.button() == PointerButton.LEFT) {
            return super.onPointerPress(event);
        }
        listening = false;
        keybindSetting.applyBinding(event.binding());
        return true;
    }

    @Override
    public void onFocusLost() {
        listening = false;
        super.onFocusLost();
    }
}
