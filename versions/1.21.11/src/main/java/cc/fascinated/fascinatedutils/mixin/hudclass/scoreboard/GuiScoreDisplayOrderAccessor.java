package cc.fascinated.fascinatedutils.mixin.hudclass.scoreboard;

import net.minecraft.client.gui.Gui;
import net.minecraft.world.scores.PlayerScoreEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Comparator;

/**
 * Reads the vanilla sidebar ordering of scoreboard entries, so the custom sidebar sorts them the same way.
 */
@Mixin(Gui.class)
public interface GuiScoreDisplayOrderAccessor {
    /**
     * Returns the vanilla comparator that orders scoreboard sidebar entries.
     *
     * @return the score display order comparator
     */
    @Accessor("SCORE_DISPLAY_ORDER")
    static Comparator<PlayerScoreEntry> scoreDisplayOrder() {
        throw new AssertionError();
    }
}
