package cc.fascinated.fascinatedutils.debug.perf.scene.impl.entity;

import cc.fascinated.fascinatedutils.common.color.RainbowColors;
import cc.fascinated.fascinatedutils.debug.perf.coverage.PerfCoverage;
import cc.fascinated.fascinatedutils.debug.perf.scene.PerfScene;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.blur.BlurModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.fogcustomizer.FogCustomizerModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.freelook.FreelookModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.fullbright.FullbrightModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.hurtcam.HurtcamModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.timechanger.TimeChangerModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.vibrancy.VibrancyModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.zoom.ZoomModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.clock.ClockWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.coordinates.CoordinatesWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.days.DaysCounterWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.fps.FpsWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.memory.MemoryWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.movement.MovementModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.music.MusicModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.ping.PingWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.speed.SpeedWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.systemcpu.SystemCpuUsageWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.tps.TpsWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.waypoint.WaypointLabelHudElement;

import java.util.List;

/**
 * The fixed camera over terrain with every module enabled and the HUD drawn. The baseline for every other scene.
 */
public class IdlePerfScene extends PerfScene {
    public static final String ID = "idle";

    public IdlePerfScene() {
        super(ID, "Fixed camera over terrain, every module enabled, HUD drawn");
    }

    @Override
    public List<String> covers() {
        return List.of(PerfCoverage.mixin("GameRendererMixin"), PerfCoverage.mixin("gui.GuiRendererMixin"), PerfCoverage.mixin("network.ClientPacketListenerMixin"), PerfCoverage.mixin("blur.GlobalSettingsUniformMixin"), PerfCoverage.mixin("fogcustomizer.AtmosphericFogModifierMixin"), PerfCoverage.mixin("fullbright.LightmapRenderStateExtractorMixin"), PerfCoverage.mixin("movement.ClientPlayerEntityMixin"), PerfCoverage.mixin("movement.PlayerEntityMixin"), PerfCoverage.mixin("minecraft.MinecraftMixin"), PerfCoverage.mixin("music.MusicManagerMixin"), PerfCoverage.mixin("timechanger.ClientClockManagerMixin"), PerfCoverage.mixin("zoom.HeldItemRendererMixin"), PerfCoverage.mixin("camera.CameraMixin"),
                PerfCoverage.module(ModuleId.FPS_WIDGET), PerfCoverage.module(ModuleId.CLOCK_WIDGET), PerfCoverage.module(ModuleId.DAYS_COUNTER_WIDGET), PerfCoverage.module(ModuleId.COORDINATES_WIDGET), PerfCoverage.module(ModuleId.PING_WIDGET), PerfCoverage.module(ModuleId.MEMORY_WIDGET), PerfCoverage.module(ModuleId.SYSTEM_CPU_USAGE_WIDGET), PerfCoverage.module(ModuleId.TPS_WIDGET), PerfCoverage.module(ModuleId.SPEED_WIDGET), PerfCoverage.module(ModuleId.MOVEMENT), PerfCoverage.module(ModuleId.FULLBRIGHT), PerfCoverage.module(ModuleId.HURTCAM), PerfCoverage.module(ModuleId.FOG_CUSTOMIZER), PerfCoverage.module(ModuleId.TIME_CHANGER), PerfCoverage.module(ModuleId.VIBRANCY), PerfCoverage.module(ModuleId.BLUR), PerfCoverage.module(ModuleId.MUSIC),
                PerfCoverage.listener(RainbowColors.class), PerfCoverage.listener(VibrancyModule.class), PerfCoverage.listener(SpeedWidget.class), PerfCoverage.listener(TpsWidget.class), PerfCoverage.listener(FreelookModule.class), PerfCoverage.listener(ZoomModule.class), PerfCoverage.listener(WaypointLabelHudElement.class),
                PerfCoverage.system("hud"), PerfCoverage.system("modules"), PerfCoverage.system("texture"), PerfCoverage.gui("render"), PerfCoverage.gui("core"), PerfCoverage.renderer("Renderer2D"), PerfCoverage.renderer("MeshRenderer"), PerfCoverage.renderer("pipeline"), PerfCoverage.renderer("state"), PerfCoverage.renderer("geometry"), PerfCoverage.renderer("text"),
                PerfCoverage.common("timing"), PerfCoverage.common("color"), PerfCoverage.common("util"), PerfCoverage.common("collection"), PerfCoverage.common("culling"), PerfCoverage.system("settings"), PerfCoverage.mixin("level.LevelMixin"), PerfCoverage.mixin("gui.GuiRenderStateMixin"), PerfCoverage.mixin("render.GlyphRenderStateMixin"), PerfCoverage.mixin("render.TextureSetupMixin"), PerfCoverage.mixin("timechanger.ClientClockInstanceMixin"));
    }
}
