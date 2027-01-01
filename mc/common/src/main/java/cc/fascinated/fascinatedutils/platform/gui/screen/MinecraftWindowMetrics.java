package cc.fascinated.fascinatedutils.platform.gui.screen;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

/**
 * Reads the native framebuffer, GUI and mouse state.
 */
public class MinecraftWindowMetrics implements WindowMetrics {
    private Window window() {
        return Minecraft.getInstance().getWindow();
    }

    @Override
    public int framebufferWidth() {
        return window().getWidth();
    }

    @Override
    public int framebufferHeight() {
        return window().getHeight();
    }

    @Override
    public int guiScale() {
        return window().getGuiScale();
    }

    @Override
    public int guiScaledWidth() {
        return window().getGuiScaledWidth();
    }

    @Override
    public int guiScaledHeight() {
        return window().getGuiScaledHeight();
    }

    @Override
    public double pointerX() {
        Window window = window();
        double ratio = window.getWidth() / (double) Math.max(1, window.getGuiScaledWidth());
        return Minecraft.getInstance().mouseHandler.getScaledXPos(window) * ratio;
    }

    @Override
    public double pointerY() {
        Window window = window();
        double ratio = window.getHeight() / (double) Math.max(1, window.getGuiScaledHeight());
        return Minecraft.getInstance().mouseHandler.getScaledYPos(window) * ratio;
    }

    @Override
    public boolean pointerGrabbed() {
        return Minecraft.getInstance().mouseHandler.isMouseGrabbed();
    }
}
