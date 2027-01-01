package cc.fascinated.fascinatedutils.systems.modules.impl.movement;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerActions;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerView;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.hud.anchor.HUDWidgetAnchor;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.movement.hud.MovementHudPanel;
import lombok.Getter;

import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

@Getter
public class MovementModule extends HudHostModule {

    private final BooleanSupplier sprintHeld;
    private final PlayerView playerView;

    private final BooleanSetting toggleSprint;

    private final BooleanSetting toggleSneak;

    private final BooleanSetting enableFlightSpeedModifier = BooleanSetting.builder().id("enable_flight_speed_modifier").defaultValue(false).categoryDisplayKey("alumite.setting.category.flight_speed").build();

    private final SliderSetting flightSpeedModifier = SliderSetting.builder().id("flight_speed_modifier").defaultValue(2f).minValue(1f).maxValue(10f).step(1f).categoryDisplayKey("alumite.setting.category.flight_speed").build();


    public MovementModule(Translator translator, BooleanSupplier sprintHeld, PlayerView playerView, PlayerActions playerActions, TextService textService) {
        super(translator, textService, ModuleId.MOVEMENT, ModUiTextures.RUN, HudDefaults.builder().defaultState(true).defaultAnchor(HUDWidgetAnchor.TOP_RIGHT).defaultXOffset(5).defaultYOffset(5).build());
        this.sprintHeld = sprintHeld;
        this.playerView = playerView;
        toggleSprint = toggleSetting("toggle_sprint", playerActions::toggleSprint, playerActions::setToggleSprint);
        toggleSneak = toggleSetting("toggle_sneak", playerActions::toggleSneak, playerActions::setToggleSneak);
        addAppearanceSettings(true);
        addSetting(toggleSprint);
        addSetting(toggleSneak);
        addSetting(enableFlightSpeedModifier);
        addSetting(flightSpeedModifier);
        enableFlightSpeedModifier.addSubSetting(flightSpeedModifier);
        registerHudPanel(new MovementHudPanel(this, textService));
    }

    private static BooleanSetting toggleSetting(String id, Supplier<Boolean> getter, Consumer<Boolean> setter) {
        return BooleanSetting.builder().id(id).defaultValue(false).bind(getter, setter).build();
    }

    @Override
    protected boolean appearanceDefaultShowBackground() {
        return false;
    }

    @Override
    protected float appearanceDefaultPadding() {
        return 0f;
    }

    private List<String> resolveMovementLines(boolean editorMode) {
        if (!playerView.present()) {
            return editorMode ? List.of("<grey>Movement</grey>") : null;
        }

        boolean sprintPhysicallyHeld = sprintHeld.getAsBoolean();
        boolean sprintToggledOn = playerView.sprintKeyDown() && !sprintPhysicallyHeld;
        boolean flying = playerView.isFlying();

        String line;
        if (flying) {
            line = "Flying";
        }
        else if (sprintToggledOn) {
            line = "Sprinting (Toggled)";
        }
        else if (playerView.isSprinting()) {
            line = "Sprinting";
        }
        else {
            return editorMode ? List.of("<grey>Movement</grey>") : null;
        }

        if (isFlyBoostActive(sprintPhysicallyHeld)) {
            line += " (%sx Fly Boost)".formatted(formatMultiplier(flightSpeedModifier.getValue().floatValue()));
        }
        return List.of(line);
    }

    boolean isFlyBoostActive(boolean sprintPhysicallyHeld) {
        if (!enableFlightSpeedModifier.isEnabled()) {
            return false;
        }
        if (!playerView.isFlying()) {
            return false;
        }
        if (!playerView.isCreativeOrSpectator() || !sprintPhysicallyHeld) {
            return false;
        }
        return flightSpeedModifier.getValue().floatValue() > 1f;
    }

    private String formatMultiplier(float multiplier) {
        if (Math.rint(multiplier) == multiplier) {
            return Integer.toString((int) multiplier);
        }
        return String.format(Locale.ENGLISH, "%.1f", multiplier);
    }

    /**
     * HUD text lines for the movement widget, or {@code null} when nothing should show in-game.
     *
     * @param editorMode layout editor preview
     * @return formatted lines, or {@code null}
     */
    public List<String> resolveMovementHudLines(boolean editorMode) {
        return resolveMovementLines(editorMode);
    }
}
