package cc.fascinated.fascinatedutils.platform.gui.text;

import net.kyori.adventure.platform.modcommon.MinecraftClientAudiences;
import net.kyori.adventure.text.Component;

/**
 * Converts Alumite's Adventure components at the boundary with the native renderer.
 */
public class AdventureText {
    /**
     * Lays out a mod-authored component when its content is built.
     *
     * @param component the mod-authored text
     * @return the line ready for native drawing
     */
    public static TextLine line(Component component) {
        return new MinecraftTextLine(MinecraftClientAudiences.of().asNative(component));
    }

    /**
     * Resolves an authored component to plain text for controls that display strings.
     *
     * @param component the mod-authored text
     * @return the translated text without styling
     */
    public static String plain(Component component) {
        return MinecraftClientAudiences.of().asNative(component).getString();
    }
}
