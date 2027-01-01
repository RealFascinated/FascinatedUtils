package cc.fascinated.fascinatedutils.systems.modules.impl.statuseffects.hud;

import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import java.util.HashMap;
import java.util.Map;
import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.asset.GuiAssets;
import cc.fascinated.fascinatedutils.platform.gui.texture.SpriteRef;
import cc.fascinated.fascinatedutils.platform.hud.HudInputSignature;
import cc.fascinated.fascinatedutils.platform.hud.status.StatusEffectView;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.node.display.AlphaNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.RichTextNode;
import cc.fascinated.fascinatedutils.gui.node.display.media.SpriteNode;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.ColumnNode;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.RowNode;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudComposeContext;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import cc.fascinated.fascinatedutils.systems.modules.impl.statuseffects.StatusEffectsModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.statuseffects.StatusEffectsModule.DisplayMode;
import cc.fascinated.fascinatedutils.systems.modules.impl.statuseffects.StatusEffectsModule.SortMode;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class StatusEffectsHudPanel extends HudPanel {

    private final StatusEffectView statusEffectView;
    private static final int ICON_SIZE = 18;
    private static final int ICON_TEXT_GAP = 5;
    private static final int TEXT_LINE_GAP = 1;
    private static final int ROW_GAP = 2;
    private static final float TICKS_PER_SECOND = 20f;
    private final GuiAssets assets;
    private final SpriteRef previewSpeedIcon;
    private final SpriteRef previewPoisonIcon;

    private final Map<AssetId, SpriteRef> effectSprites = new HashMap<>();
    private final StatusEffectsModule statusEffectsModule;

    public StatusEffectsHudPanel(StatusEffectsModule statusEffectsModule, TextService textService, GuiAssets assets, StatusEffectView statusEffectView) {
        super(statusEffectsModule, textService, "status_effects", 56f);
        this.statusEffectView = statusEffectView;
        this.statusEffectsModule = statusEffectsModule;
        this.assets = assets;
        previewSpeedIcon = assets.sprite(new AssetId("minecraft", "mob_effect/speed"));
        previewPoisonIcon = assets.sprite(new AssetId("minecraft", "mob_effect/poison"));
    }

    private String formatEffectNameWithAmplifier(StatusEffectView.Effect effect, boolean includeAmplifier) {
        String effectName = effect.name();
        if (!includeAmplifier) {
            return effectName;
        }
        int amplifier = effect.amplifier();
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
                .add(statusEffectsModule.effectsShowAmplifier()).add(statusEffectsModule.effectsSortMode())
                .add(statusEffectsModule.effectsFlashEndingSeconds());
        statusEffectView.hashInto(signature);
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

    /**
     * The flash alpha of an effect that is about to end: it blinks once per second inside the flash window. Ambient and
     * infinite effects never blink.
     *
     * @param effect the effect as read from the game
     * @return 1 when drawn, 0 when blinked off
     */
    private float durationFlashAlpha(StatusEffectView.Effect effect) {
        if (effect.ambient()) {
            return 1f;
        }
        int flashWindowTicks = Math.round(statusEffectsModule.effectsFlashEndingSeconds() * TICKS_PER_SECOND);
        if (flashWindowTicks <= 0) {
            return 1f;
        }
        if (effect.durationTicks() < 0 || effect.durationTicks() > flashWindowTicks) {
            return 1f;
        }
        int remainingSeconds = effect.durationTicks() / (int) TICKS_PER_SECOND;
        return (remainingSeconds % 2 == 0) ? 1f : 0f;
    }

    private List<EffectRow> resolveEffectRows(boolean editorMode) {
        boolean includeAmplifier = statusEffectsModule.effectsShowAmplifier();

        List<StatusEffectView.Effect> activeEffects = new ArrayList<>(statusEffectView.read());
        if (!activeEffects.isEmpty()) {
            if (statusEffectsModule.effectsSortMode() == SortMode.ALPHABETICAL) {
                activeEffects.sort(Comparator.comparing(StatusEffectView.Effect::name, String.CASE_INSENSITIVE_ORDER));
            }
            else {
                activeEffects.sort(Comparator.comparingInt(StatusEffectView.Effect::durationTicks).reversed());
            }
            List<EffectRow> newRows = new ArrayList<>(activeEffects.size());
            for (StatusEffectView.Effect effect : activeEffects) {
                String effectName = formatEffectNameWithAmplifier(effect, includeAmplifier);
                String durationText = effect.durationTicks() < 0 ? statusEffectsModule.getTranslator().translate("effect.duration.infinite") : effect.durationText();
                newRows.add(new EffectRow(effectSprites.computeIfAbsent(effect.sprite(), assets::sprite), effectName, durationText, durationFlashAlpha(effect)));
            }
            return newRows;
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
