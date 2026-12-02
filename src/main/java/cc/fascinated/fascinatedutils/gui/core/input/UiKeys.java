package cc.fascinated.fascinatedutils.gui.core.input;

import com.mojang.blaze3d.platform.InputConstants;
import lombok.experimental.UtilityClass;

@UtilityClass
public class UiKeys {

    /**
     * Checks whether a key press should activate a focused control.
     *
     * @param keyCode the GLFW key code of the press
     * @return true for Enter, keypad Enter or Space
     */
    public static boolean isActivationKey(int keyCode) {
        return keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER || keyCode == InputConstants.KEY_SPACE;
    }
}
