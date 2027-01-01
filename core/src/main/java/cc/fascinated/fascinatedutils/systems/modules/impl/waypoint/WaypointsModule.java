package cc.fascinated.fascinatedutils.systems.modules.impl.waypoint;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerActions;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerView;
import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.input.binding.Keybinds;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.color.SettingColor;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.ColorSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.KeybindSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.event.impl.PlayerDeathEvent;
import cc.fascinated.fascinatedutils.gui.screens.impl.waypoint.WaypointsScreen;
import cc.fascinated.fascinatedutils.systems.waypoint.WaypointRepository;
import cc.fascinated.fascinatedutils.systems.waypoint.WaypointType;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import lombok.Getter;
import meteordevelopment.orbit.EventHandler;

@Getter
public class WaypointsModule extends Module {

    private final KeybindSetting waypointsKeybind;
    private final WaypointRepository waypointRepository;
    private final PlayerView playerView;

    private final BooleanSetting showBeam = BooleanSetting.builder().id("show_beam").defaultValue(true).build();
    private final BooleanSetting labelOnLook = BooleanSetting.builder().id("label_on_look").defaultValue(false).build();
    private final BooleanSetting showBorder = BooleanSetting.builder().id("show_border").defaultValue(true).build();
    private final SliderSetting labelPadding = SliderSetting.builder().id("label_padding").defaultValue(2f).minValue(1f).maxValue(8f).step(1f).build();
    private final BooleanSetting deathPoints = BooleanSetting.builder().id("death_points").defaultValue(true).build();
    private final ColorSetting deathColor = ColorSetting.builder().id("death_color").defaultValue(new SettingColor(255, 50, 50, 255)).build();

    public WaypointsModule(Translator translator, Keybinds keybinds, ScreenContext screenContext, WaypointRepository waypointRepository, PlayerView playerView, PlayerActions playerActions) {
        super(translator, ModuleId.WAYPOINTS, ModUiTextures.MAP_PIN, ModuleCategory.GENERAL);
        this.waypointRepository = waypointRepository;
        this.playerView = playerView;
        waypointsKeybind = new KeybindSetting("waypoints_keybind", keybinds.register(
                "key.alumite.waypoints_keybind",
                "key.keyboard.m",
                () -> {
                    if (isEnabled()) {
                        screenContext.screens().open(new WaypointsScreen(screenContext, getTranslator(), waypointRepository, playerView, playerActions));
                    }
                }
        ));
        addSetting(waypointsKeybind);
        addSetting(showBeam);
        addSetting(labelOnLook);
        addSetting(showBorder);
        addSetting(labelPadding);
        addSetting(deathPoints);
        deathPoints.addSubSetting(deathColor);
        addSetting(deathColor);
    }

    @EventHandler
    private void onPlayerDeath(PlayerDeathEvent event) {
        if (!isEnabled() || !deathPoints.getValue()) {
            return;
        }
        if (!playerView.present()) {
            return;
        }
        AssetId dimensionId = playerView.dimension();
        String dimension = dimensionId.namespace() + ":" + dimensionId.path();
        int deathCount = (int) waypointRepository.getForCurrentWorldKey().stream().filter(waypoint -> waypoint.getType() == WaypointType.DEATH).count() + 1;
        waypointRepository.create("Death #" + deathCount, WaypointType.DEATH, event.x(), event.y(), event.z(), dimension, deathColor.getValue().copy());
    }
}
