package cc.fascinated.fascinatedutils.platform.hud;

import cc.fascinated.fascinatedutils.platform.gui.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.MinecraftAsset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.util.StringUtil;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Reads the local player's active effects from the vanilla client. Durations are hashed in whole seconds so the
 * panel is not rebuilt on every tick.
 */
public class MinecraftStatusEffectView implements StatusEffectView {

    private static final float TICKS_PER_SECOND = 20f;

    @Override
    public void hashInto(HudInputSignature signature) {
        Collection<MobEffectInstance> activeEffects = activeEffects();
        if (activeEffects == null) {
            return;
        }
        // Effects are combined without regard to order, except that each effect contributes its rank by duration.
        long effectsHash = 0L;
        for (MobEffectInstance effectInstance : activeEffects) {
            if (!effectInstance.showIcon()) {
                continue;
            }
            long effectHash = effectInstance.getEffect().hashCode();
            effectHash = effectHash * 31L + effectInstance.getAmplifier();
            effectHash = effectHash * 31L + (effectInstance.isInfiniteDuration() ? -1 : effectInstance.getDuration() / 20);
            effectHash = effectHash * 31L + (effectInstance.isAmbient() ? 1 : 0);
            int rank = 0;
            for (MobEffectInstance other : activeEffects) {
                if (other.showIcon() && other.getDuration() > effectInstance.getDuration()) {
                    rank++;
                }
            }
            effectHash = effectHash * 31L + rank;
            effectsHash += effectHash * 0x9E3779B97F4A7C15L;
        }
        signature.add(effectsHash);
    }

    @Override
    public List<Effect> read() {
        Collection<MobEffectInstance> activeEffects = activeEffects();
        if (activeEffects == null) {
            return List.of();
        }
        List<Effect> effects = new ArrayList<>(activeEffects.size());
        for (MobEffectInstance effectInstance : activeEffects) {
            if (!effectInstance.showIcon()) {
                continue;
            }
            AssetId sprite = MinecraftAsset.id(Hud.getMobEffectSprite(effectInstance.getEffect()));
            String name = effectInstance.getEffect().value().getDisplayName().getString();
            int durationTicks = effectInstance.isInfiniteDuration() ? -1 : effectInstance.getDuration();
            String durationText = durationTicks < 0 ? "" : StringUtil.formatTickDuration(durationTicks, TICKS_PER_SECOND);
            effects.add(new Effect(sprite, name, effectInstance.getAmplifier(), effectInstance.isAmbient(), durationTicks, durationText));
        }
        return effects;
    }

    /**
     * The local player's active effects in the game's order.
     *
     * @return the active effects, or {@code null} when there is no local player
     */
    private static Collection<MobEffectInstance> activeEffects() {
        if (Minecraft.getInstance().player == null) {
            return null;
        }
        return Minecraft.getInstance().player.getActiveEffects();
    }
}
