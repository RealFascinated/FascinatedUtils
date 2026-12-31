package cc.fascinated.fascinatedutils.platform.gui;

import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Retains a native component so game-authored formatting survives measurement and drawing.
 */
public class MinecraftTextLine implements TextLine {
    @Getter
    private final Component contents;
    private String plain;

    public MinecraftTextLine(Component contents) {
        this.contents = contents;
    }

    @Override
    public int width() {
        return Minecraft.getInstance().font.width(contents);
    }

    @Override
    public String plain() {
        if (plain == null) {
            plain = contents.getString();
        }
        return plain;
    }
}
