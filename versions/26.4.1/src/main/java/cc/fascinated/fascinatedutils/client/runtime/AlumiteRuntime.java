package cc.fascinated.fascinatedutils.client.runtime;

import cc.fascinated.fascinatedutils.api.Alumite;
import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.gui.core.overlay.UiOverlays;
import cc.fascinated.fascinatedutils.gui.toast.ToastManager;
import cc.fascinated.fascinatedutils.gui.screens.impl.ActionsOverlay;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import cc.fascinated.fascinatedutils.systems.hud.HudManager;
import cc.fascinated.fascinatedutils.systems.hud.element.HudModuleWidgetsElement;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import cc.fascinated.fascinatedutils.systems.texture.TextureManager;
import cc.fascinated.fascinatedutils.systems.turboentities.TurboEntities;
import cc.fascinated.fascinatedutils.systems.turboparticles.TurboParticles;
import cc.fascinated.fascinatedutils.systems.turboweather.TurboWeather;
import cc.fascinated.fascinatedutils.systems.waypoint.WaypointRepository;
import lombok.Getter;

/**
 * The instances the client entrypoint builds, held in one place. Mixins are the only code that reaches this through
 * {@link #INSTANCE}, because Mixin constructs them without arguments; every other class receives its dependencies by
 * constructor.
 */
@Getter
public class AlumiteRuntime {
    /**
     * The runtime built by the client entrypoint, read by mixins.
     */
    public static AlumiteRuntime INSTANCE;

    private final UiScale uiScale;
    private final UiOverlays uiOverlays;
    private final Settings settings;
    private final HudManager hudManager;
    private final HudModuleWidgetsElement hudModuleWidgets;
    private final ActionsOverlay actionsOverlay;
    private final Alumite alumite;
    private final WaypointRepository waypointRepository;
    private final ToastManager toastManager;
    private final TurboEntities turboEntities;
    private final TurboParticles turboParticles;
    private final TurboWeather turboWeather;
    private final MinecraftTextService textService;
    private final TextureManager textureManager;

    /**
     * Creates the runtime and makes it the shared {@link #INSTANCE}.
     *
     * @param uiScale          the canvas scale shared by the screens, overlays and HUD
     * @param uiOverlays       the overlay registry that routes mouse input
     * @param settings         the global settings
     * @param hudManager       the HUD that draws every panel
     * @param hudModuleWidgets the element that draws the module HUD widgets
     * @param actionsOverlay   the pause menu button panel
     * @param alumite          the Alumite account and API client
     * @param waypointRepository the waypoint store for the current world
     * @param toastManager     the toast stack shown above the game
     * @param turboEntities    the entity culling pass
     * @param turboParticles   the particle culling pass
     * @param turboWeather     the weather cache
     * @param textService      the Minecraft text service that the toast and HUD canvases draw text with
     * @param textureManager   the texture manager that loads images for the screens and screenshots
     */
    public AlumiteRuntime(UiScale uiScale, UiOverlays uiOverlays, Settings settings, HudManager hudManager,
                          HudModuleWidgetsElement hudModuleWidgets, ActionsOverlay actionsOverlay, Alumite alumite, WaypointRepository waypointRepository,
                          ToastManager toastManager, TurboEntities turboEntities, TurboParticles turboParticles, TurboWeather turboWeather,
                          MinecraftTextService textService, TextureManager textureManager) {
        this.uiScale = uiScale;
        this.uiOverlays = uiOverlays;
        this.settings = settings;
        this.hudManager = hudManager;
        this.hudModuleWidgets = hudModuleWidgets;
        this.actionsOverlay = actionsOverlay;
        this.alumite = alumite;
        this.waypointRepository = waypointRepository;
        this.toastManager = toastManager;
        this.turboEntities = turboEntities;
        this.turboParticles = turboParticles;
        this.turboWeather = turboWeather;
        this.textService = textService;
        this.textureManager = textureManager;
        INSTANCE = this;
    }
}
