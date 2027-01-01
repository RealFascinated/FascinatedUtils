package cc.fascinated.fascinatedutils.platform.hud.view;

import cc.fascinated.fascinatedutils.mixin.common.bossbar.BossHealthOverlayEventsAccessor;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.platform.hud.HudAccess;
import cc.fascinated.fascinatedutils.platform.hud.HudInputSignature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.world.BossEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Reads the vanilla client's boss bars. Progress is read live from each bar, so it is part of the fingerprint.
 */
public class MinecraftBossBarView implements BossBarView {

    @Override
    public int lineHeight() {
        return Minecraft.getInstance().font.lineHeight;
    }

    @Override
    public void hashInto(HudInputSignature signature) {
        for (LerpingBossEvent event : events().values()) {
            signature.add(event.getName()).add(event.getColor().ordinal()).add(event.getOverlay().ordinal()).add(event.getProgress());
        }
    }

    @Override
    public List<Bar> read() {
        Map<UUID, LerpingBossEvent> events = events();
        List<Bar> bars = new ArrayList<>(events.size());
        for (BossEvent event : events.values()) {
            TextLine name = new MinecraftTextLine(event.getName());
            bars.add(new Bar(name, event.getProgress(), event.getColor().ordinal(), event.getOverlay().ordinal()));
        }
        return bars;
    }

    /**
     * The bars the game is showing, keyed by their UUID and in the game's own order.
     *
     * @return the live bar map, empty when none are shown
     */
    private static Map<UUID, LerpingBossEvent> events() {
        return ((BossHealthOverlayEventsAccessor) HudAccess.bossOverlay()).getEvents();
    }
}
