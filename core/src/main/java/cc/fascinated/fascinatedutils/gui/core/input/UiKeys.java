package cc.fascinated.fascinatedutils.gui.core.input;

import cc.fascinated.fascinatedutils.platform.input.key.Key;
import lombok.experimental.UtilityClass;

@UtilityClass
public class UiKeys {

    /**
     * Checks whether a key press should activate a focused control.
     *
     * @param key the physical key of the press
     * @return true for Enter, keypad Enter or Space
     */
    public static boolean isActivationKey(Key key) {
        return key == Key.ENTER || key == Key.NUMPAD_ENTER || key == Key.SPACE;
    }
}
