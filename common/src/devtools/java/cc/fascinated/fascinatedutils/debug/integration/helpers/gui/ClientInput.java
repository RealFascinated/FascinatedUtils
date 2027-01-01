package cc.fascinated.fascinatedutils.debug.integration.helpers.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;

import java.util.LinkedHashSet;
import java.util.Set;

public class ClientInput {
    private final Set<KeyMapping> held = new LinkedHashSet<>();

    public void hold(KeyMapping mapping) {
        mapping.setDown(true);
        held.add(mapping);
    }

    public void press(String mappingName) {
        KeyMapping.click(InputConstants.getKey(KeyMapping.get(mappingName).saveString()));
    }

    public void click(Screen screen, double mouseX, double mouseY) {
        MouseButtonEvent click = new MouseButtonEvent(mouseX, mouseY, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
        screen.mouseClicked(click, false);
        screen.mouseReleased(click);
    }

    public void reassertHeldKeys() {
        held.forEach(mapping -> mapping.setDown(true));
    }

    public void releaseAll() {
        held.forEach(mapping -> mapping.setDown(false));
        held.clear();
    }
}
