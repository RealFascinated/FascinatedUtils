package cc.fascinated.fascinatedutils.systems.modules.impl.statuseffects.hud;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import java.util.IdentityHashMap;
import java.util.Map;
import cc.fascinated.fascinatedutils.platform.gui.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.MinecraftAsset;
import cc.fascinated.fascinatedutils.platform.gui.GuiAssets;
import cc.fascinated.fascinatedutils.platform.gui.SpriteRef;
import cc.fascinated.fascinatedutils.gui.layout.PositionedNode;
import cc.fascinated.fascinatedutils.gui.core.UiNode;
import cc.fascinated.fascinatedutils.gui.node.display.AlphaNode;
import cc.fascinated.fascinatedutils.gui.node.display.RichTextNode;
import cc.fascinated.fascinatedutils.gui.node.display.SpriteNode;
import cc.fascinated.fascinatedutils.gui.node.layout.ColumnNode;
import cc.fascinated.fascinatedutils.gui.node.layout.RowNode;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudComposeContext;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudInputSignature;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import cc.fascinated.fascinatedutils.systems.modules.impl.statuseffects.StatusEffectsModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.statuseffects.StatusEffectsModule.DisplayMode;
import cc.fascinated.fascinatedutils.systems.modules.impl.statuseffects.StatusEffectsModule.SortMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.util.StringUtil;
import net.minecraft.world.effect.MobEffectInstance;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collection;
import java.util.List;

public class StatusEffectsHudPanel extends HudPanel {

    private static final int ICON_SIZE = 18;
    private static final int ICON_TEXT_GAP = 5;
    private static final int TEXT_LINE_GAP = 1;
    private static final int ROW_GAP = 2;
    private final GuiAssets assets;
    private final SpriteRef previewSpeedIcon;
    private final SpriteRef previewPoisonIcon;

    private final Map<Holder<MobEffect>, SpriteRef> effectSprites = new IdentityHashMap<>();
    private final StatusEffectsModule statusEffectsModule;
    private final Minecraft minecraft = Minecraft.getInstance();

    public StatusEffectsHudPanel(StatusEffectsModule statusEffectsModule, GuiAssets assets) {
        super(statusEffectsModule, "status_effects", 56f);
        this.statusEffectsModule = statusEffectsModule;
        this.assets = assets;
        previewSpeedIcon = assets.sprite(new AssetId("minecraft", "mob_effect/speed"));
        previewPoisonIcon = assets.sprite(new AssetId("minecraft", "mob_effect/poison"));
    }

    private SpriteRef resolveEffectSprite(Holder<MobEffect> effect) {
        return assets.sprite(MinecraftAsset.id(Hud.getMobEffectSprite(effect)));
    }

    private String formatEffectNameWithAmplifier(MobEffectInstance effectInstance, boolean includeAmplifier) {
        String effectName = effectInstance.getEffect().value().getDisplayName().getString();
        if (!includeAmplifier) {
            return effectName;
        }
        int amplifier = effectInstance.getAmplifier();
        if (amplifier <= 0) {
            return effectName;
        }

        int level = amplifier + 1;
        String levelKey = "enchantment.level." + level;
        String translatedLevel = statusEffectsModule.getTranslator().translate(levelKey);
        String levelText = translatedLevel.equals(levelKey) ? Integer.toString(level) : translatedLevel;
        return effectName + " " + levelText;
    }

    private static String compactText(String effectName, String durationText, boolean includeDuration) {
        if (!includeDuration || durationText == null || durationText.isBlank()) {
            return effectName;
        }
        return effectName + " " + durationText;
    }

    @Override
    protected void hashInputs(HudInputSignature signature) {
        signature.add(statusEffectsModule.effectsShowDurationSetting()).add(statusEffectsModule.effectsDisplayMode())
                .add(statusEffectsModule.effectsShowAmplifier()).add(statusEffectsModule.effectsSortMode());
        if (minecraft.player == null) {
            return;
        }
        boolean sortByDuration = statusEffectsModule.effectsSortMode() != SortMode.ALPHABETICAL;
        Collection<MobEffectInstance> activeEffects = minecraft.player.getActiveEffects();
        // Effects are combined without regard to order, except that duration sorting contributes each effect's rank.
        long effectsHash = 0L;
        for (MobEffectInstance effectInstance : activeEffects) {
            if (!effectInstance.showIcon()) {
                continue;
            }
            long effectHash = effectInstance.getEffect().hashCode();
            effectHash = effectHash * 31L + effectInstance.getAmplifier();
            effectHash = effectHash * 31L + (effectInstance.isInfiniteDuration() ? -1 : effectInstance.getDuration() / 20);
            effectHash = effectHash * 31L + Float.floatToIntBits(durationFlashAlpha(effectInstance));
            if (sortByDuration) {
                int rank = 0;
                for (MobEffectInstance other : activeEffects) {
                    if (other.showIcon() && other.getDuration() > effectInstance.getDuration()) {
                        rank++;
                    }
                }
                effectHash = effectHash * 31L + rank;
            }
            effectsHash += effectHash * 0x9E3779B97F4A7C15L;
        }
        signature.add(effectsHash);
    }

    @Override
    protected @Nullable UiNode compose(HudComposeContext context) {
        boolean includeDuration = statusEffectsModule.effectsShowDurationSetting();
        List<EffectRow> rows = resolveEffectRows(context.editorMode());
        if (rows.isEmpty()) {
            return null;
        }
        boolean detailedLayout = statusEffectsModule.effectsDisplayMode() == DisplayMode.DETAILED && includeDuration;
        float alignment = context.contentAlignment() == 1f ? 1f : 0f;
        ColumnNode column = new ColumnNode(ROW_GAP).alignX(alignment);
        for (EffectRow effectRow : rows) {
            column.addChild(effectRowNode(context, effectRow, detailedLayout, includeDuration, alignment));
        }
        return column;
    }

    /**
     * One effect: the sprite beside its text, sprite first unless the panel hangs from the right. The duration fades
     * out while the effect is about to end.
     */
    private RowNode effectRowNode(HudComposeContext context, EffectRow effectRow, boolean detailedLayout, boolean includeDuration, float alignment) {
        String nameText = escapeMiniMessage(effectRow.name());
        String durationText = escapeMiniMessage(effectRow.duration());
        PositionedNode<?> textBlock;
        if (detailedLayout) {
            ColumnNode lines = new ColumnNode(TEXT_LINE_GAP);
            lines.addChild(context.text(nameText).alignX(alignment));
            lines.addChild(fading(effectRow.flashAlpha(), context.text(durationText)).alignX(alignment));
            textBlock = lines.alignY(0.5f);
        }
        else {
            textBlock = fading(effectRow.flashAlpha(), context.text(compactText(nameText, durationText, includeDuration))).alignY(0.5f);
        }
        SpriteNode icon = new SpriteNode(effectRow.sprite()).size(ICON_SIZE).alignY(0.5f);
        RowNode row = new RowNode(0).alignX(alignment);
        if (alignment == 1f) {
            row.addChild(textBlock);
            row.addChild(icon.left(ICON_TEXT_GAP));
        }
        else {
            row.addChild(icon);
            row.addChild(textBlock.left(ICON_TEXT_GAP));
        }
        return row;
    }

    private static AlphaNode fading(float alpha, RichTextNode text) {
        return new AlphaNode(() -> alpha).columnGap(0).addChild(text);
    }

    private float durationFlashAlpha(MobEffectInstance effectInstance) {
        if (effectInstance.isAmbient()) {
            return 1f;
        }
        int flashWindowTicks = Math.round(statusEffectsModule.effectsFlashEndingSeconds() * 20f);
        if (flashWindowTicks <= 0) {
            return 1f;
        }
        if (!effectInstance.endsWithin(flashWindowTicks)) {
            return 1f;
        }
        int remainingSeconds = effectInstance.getDuration() / 20;
        return (remainingSeconds % 2 == 0) ? 1f : 0f;
    }

    private List<EffectRow> resolveEffectRows(boolean editorMode) {
        boolean includeAmplifier = statusEffectsModule.effectsShowAmplifier();

        if (minecraft.player != null) {
            List<MobEffectInstance> activeEffects = new ArrayList<>(minecraft.player.getActiveEffects());
            activeEffects.removeIf(effectInstance -> !effectInstance.showIcon());
            if (statusEffectsModule.effectsSortMode() == SortMode.ALPHABETICAL) {
                activeEffects.sort(Comparator.comparing(effectInstance -> effectInstance.getEffect().value().getDisplayName().getString(), String.CASE_INSENSITIVE_ORDER));
            }
            else {
                activeEffects.sort(Comparator.comparingInt(MobEffectInstance::getDuration).reversed());
            }
            List<EffectRow> newRows = new ArrayList<>(activeEffects.size());
            for (MobEffectInstance effectInstance : activeEffects) {
                String effectName = formatEffectNameWithAmplifier(effectInstance, includeAmplifier);
                String durationText = effectInstance.isInfiniteDuration() ? statusEffectsModule.getTranslator().translate("effect.duration.infinite") : StringUtil.formatTickDuration(effectInstance.getDuration(), 20f);
                newRows.add(new EffectRow(effectSprites.computeIfAbsent(effectInstance.getEffect(), this::resolveEffectSprite), effectName, durationText, durationFlashAlpha(effectInstance)));
            }
            if (!newRows.isEmpty()) {
                return newRows;
            }
        }

        if (editorMode) {
            return previewRows(includeAmplifier);
        }
        return List.of();
    }

    private List<EffectRow> previewRows(boolean includeAmplifier) {
        return List.of(
                new EffectRow(previewSpeedIcon, hudText(includeAmplifier ? "preview_speed_amplified" : "preview_speed"), "01:25", 1f),
                new EffectRow(previewPoisonIcon, hudText(includeAmplifier ? "preview_poison_amplified" : "preview_poison"), "00:37", 0.9f));
    }

    private record EffectRow(SpriteRef sprite, String name, String duration, float flashAlpha) {}
}
