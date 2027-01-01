package cc.fascinated.fascinatedutils.mixin.hudclass.scoreboard;

import net.minecraft.client.gui.Gui;
import net.minecraft.world.scores.PlayerScoreEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Comparator;

/**
 * Exposes the sidebar's score display order, which 26.1.2 keeps on {@link Gui} rather than on the HUD class.
 */
@Mixin(Gui.class)
public interface GuiScoreDisplayOrderAccessor {

    @Accessor("SCORE_DISPLAY_ORDER")
    static Comparator<PlayerScoreEntry> scoreDisplayOrder() {
        throw new AssertionError();
    }
}
