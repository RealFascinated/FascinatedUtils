package cc.fascinated.fascinatedutils.debug.integration.run.world;

import cc.fascinated.fascinatedutils.debug.integration.IntegrationOut;
import cc.fascinated.fascinatedutils.debug.integration.run.automation.IntegrationScreenshots;
import cc.fascinated.fascinatedutils.debug.integration.run.version.IntegrationVersionCalls;
import cc.fascinated.fascinatedutils.debug.integration.scene.Scene;
import cc.fascinated.fascinatedutils.debug.integration.scene.SceneContext;
import cc.fascinated.fascinatedutils.debug.integration.scene.SceneRegistry;
import cc.fascinated.fascinatedutils.debug.integration.tests.gui.GuiVertexOutputTest;
import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import cc.fascinated.fascinatedutils.platform.client.ClientAccess;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import lombok.extern.slf4j.Slf4j;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

@Slf4j
public class IntegrationWorldScenario {
    private static final int SETTLE_TICKS = 60;
    private static final int TITLE_SETTLE_TICKS = 60;
    private static final int WORLD_SETTLE_TICKS = 100;
    private static final int TITLE_TIMEOUT_TICKS = 6_000;
    private static final int WORLD_TIMEOUT_TICKS = 12_000;
    private static final int SHOT_TIMEOUT_TICKS = 200;
    private static final int RELOAD_TIMEOUT_TICKS = 60 * 20;
    private static final Set<ModuleId> NETWORKED_MODULE_IDS = Set.of(ModuleId.MCUTILS, ModuleId.HYPIXEL);

    private static final List<String> CAMERA_COMMANDS = List.of("gamemode creative", "time set noon", "weather clear", "kill @e[type=!player]", "execute positioned 0 0 0 positioned over world_surface run tp @s ~ ~18 ~ 0 20");
    /**
     * Stops everything in the world that changes between captures: the day clock, weather, mob spawning, random block
     * ticks and mob AI. Only sent for screenshot runs, after each scene's own setup, so scene-spawned mobs are frozen too.
     */
    private static final List<String> SHOT_FREEZE_COMMANDS = List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "gamerule random_tick_speed 0", "data merge entity @e[type=!player] {NoAI:1b}");

    private enum Phase {
        IDLE, WAIT_TITLE, WAIT_WORLD, SCENE_CAMERA, SCENE_SETUP, SCENE_SETTLE, SCENE_SHOT, SCENE_TEARDOWN, RELOAD, DONE
    }

    private final SceneRegistry registry;
    private final IntegrationClientOptions clientOptions = new IntegrationClientOptions();
    private List<Scene> scenes = List.of();
    private Phase phase = Phase.IDLE;
    private boolean optionsApplied;
    private boolean shotRequested;
    private volatile boolean shotSaved;
    private long shotOverlayFrameTime;
    private int sceneIndex;
    private int phaseTicks;
    private int sceneTick;
    private CompletableFuture<Void> reloadFuture;
    private SceneContext context;

    public IntegrationWorldScenario(SceneRegistry registry) {
        this.registry = registry;
    }

    public void register() {
        phase = Phase.WAIT_TITLE;
        FascinatedEventBus.INSTANCE.subscribe(this);
    }

    @EventHandler
    private void alumite$onClientTick(ClientTickEvent event) {
        if (phase == Phase.IDLE || phase == Phase.DONE) {
            return;
        }
        phaseTicks++;
        Minecraft minecraft = Minecraft.getInstance();
        try {
            if (!optionsApplied) {
                clientOptions.apply(minecraft);
                IntegrationScreenshots.INSTANCE.applyWindowSize(minecraft);
                optionsApplied = true;
            }
            if (minecraft.level != null && GuiScreens.currentScreen() instanceof PauseScreen && (context == null || !context.getScreens().ownsScreen())) {
                // A pause screen stops the game ticking; only a scene that opened it on purpose keeps it.
                GuiScreens.setCurrentScreen(null);
            }
            keepFlying(minecraft);
            if (context != null) {
                context.getInput().reassertHeldKeys();
                context.flushCommands();
            }
            switch (phase) {
                case WAIT_TITLE -> waitForTitle(minecraft);
                case WAIT_WORLD -> waitForWorld(minecraft);
                case SCENE_CAMERA -> waitForSceneCamera(minecraft);
                case SCENE_SETUP -> {
                    if (!context.hasPendingCommands()) {
                        enter(Phase.SCENE_SETTLE);
                    }
                }
                case SCENE_SETTLE -> settle(minecraft);
                case SCENE_SHOT -> shoot(minecraft);
                case SCENE_TEARDOWN -> finishSceneTeardown();
                case RELOAD -> waitForReload(minecraft);
                default -> {
                }
            }
        } catch (Throwable throwable) {
            String location = context == null ? phase.name() : scenes.get(sceneIndex).getId();
            log.error("Integration failure in {}", location, throwable);
            fail(minecraft, location + " " + throwable);
        }
    }

    private void waitForTitle(Minecraft minecraft) {
        if (phaseTicks > TITLE_TIMEOUT_TICKS) {
            fail(minecraft, "timed out waiting for the title screen");
            return;
        }
        if (ClientAccess.hasOverlay() || !(GuiScreens.currentScreen() instanceof TitleScreen)) {
            return;
        }
        if (phaseTicks < TITLE_SETTLE_TICKS) {
            return;
        }
        scenes = registry.select(System.getProperty("alumite.integration.scenario"), System.getProperty("alumite.integration.scenes"));
        String worldName = "alumite_integration";
        if (minecraft.getLevelSource().levelExists(worldName)) {
            minecraft.createWorldOpenFlows().openWorld(worldName, () -> fail(minecraft, "world open was cancelled"));
        } else {
            LevelSettings settings = IntegrationVersionCalls.INSTANCE.creativeWorldSettings(worldName);
            WorldOptions options = new WorldOptions(7_340_193L, false, false);
            minecraft.createWorldOpenFlows().createFreshLevel(worldName, settings, options, WorldPresets::createNormalWorldDimensions, new TitleScreen());
        }
        enter(Phase.WAIT_WORLD);
    }

    private void waitForWorld(Minecraft minecraft) {
        if (phaseTicks > WORLD_TIMEOUT_TICKS) {
            fail(minecraft, "timed out waiting for the world to load");
            return;
        }
        boolean loaded = minecraft.level != null && minecraft.player != null && GuiScreens.currentScreen() == null && minecraft.player.tickCount > WORLD_SETTLE_TICKS && minecraft.levelRenderer.hasRenderedAllSections();
        if (!loaded) {
            return;
        }
        prepareClient(minecraft);
        startScene(minecraft);
    }

    private void prepareClient(Minecraft minecraft) {
        new GuiVertexOutputTest().verify();
        IntegrationVersionCalls.INSTANCE.verifyInput();
        for (Module module : ModuleRegistry.INSTANCE.getModules()) {
            if (!NETWORKED_MODULE_IDS.contains(module.getModuleId())) {
                module.setEnabled(true);
            }
        }
        if (IntegrationScreenshots.INSTANCE.isEnabled()) {
            // The clock draws wall-clock time, which changes between captures and overlaps the reach panel.
            ModuleRegistry.INSTANCE.getModules().stream().filter(module -> module.getModuleId() == ModuleId.CLOCK_WIDGET).forEach(module -> module.setEnabled(false));
        }
        IntegrationScreenshots.INSTANCE.applyGuiScale(minecraft);
        if (IntegrationScreenshots.INSTANCE.isEnabled()) {
            minecraft.getTutorial().setStep(TutorialSteps.NONE);
        }
        keepFlying(minecraft);
    }

    /**
     * Holds the player in flight. A teleport or a game mode change can clear flying, which would drop the camera out of
     * its fixed position, so this runs every tick once the player exists.
     */
    private void keepFlying(Minecraft minecraft) {
        if (minecraft.player == null || phase == Phase.WAIT_TITLE) {
            return;
        }
        Abilities abilities = minecraft.player.getAbilities();
        if (!abilities.mayfly || !abilities.flying) {
            abilities.mayfly = true;
            abilities.flying = true;
            minecraft.player.onUpdateAbilities();
        }
    }

    private void startScene(Minecraft minecraft) {
        if (sceneIndex >= scenes.size()) {
            if (IntegrationScreenshots.INSTANCE.isEnabled()) {
                finish(minecraft);
            } else {
                startResourceReload(minecraft);
            }
            return;
        }
        Scene scene = scenes.get(sceneIndex);
        IntegrationOut.INSTANCE.printAndLog("scene " + scene.getId() + " - " + scene.getDescription());
        context = new SceneContext(minecraft);
        if (scene.requiresTitleMenu()) {
            // The level list cannot read the integrated server's locked save until it has closed.
            if (minecraft.level != null) {
                enter(Phase.IDLE);
                minecraft.disconnectFromWorld(Component.empty());
            }
            setupScene();
            return;
        }
        CAMERA_COMMANDS.forEach(context::command);
        enter(Phase.SCENE_CAMERA);
    }

    private void waitForSceneCamera(Minecraft minecraft) {
        if (context.hasPendingCommands()) {
            return;
        }
        // A scene can pause the player tick, so finish any previous equip animation before setup opens its screen.
        if (!IntegrationScreenshots.INSTANCE.isEnabled() || IntegrationScreenshots.INSTANCE.isFrameReady(minecraft)) {
            setupScene();
        } else if (phaseTicks > SHOT_TIMEOUT_TICKS) {
            fail(minecraft, "timed out waiting for render readiness before setup in " + scenes.get(sceneIndex).getId());
        }
    }

    private void setupScene() {
        scenes.get(sceneIndex).setup(context);
        if (IntegrationScreenshots.INSTANCE.isEnabled() && !scenes.get(sceneIndex).requiresTitleMenu()) {
            SHOT_FREEZE_COMMANDS.forEach(context::command);
        }
        sceneTick = 0;
        enter(Phase.SCENE_SETUP);
    }

    private void settle(Minecraft minecraft) {
        Scene scene = scenes.get(sceneIndex);
        context.getScreens().verifyScreen();
        scene.onTick(context, sceneTick++);
        if (!context.getSteps().advance() || phaseTicks < SETTLE_TICKS) {
            return;
        }
        context.getScreens().verifyFrame();
        scene.verify(context);
        if (IntegrationScreenshots.INSTANCE.isEnabled()) {
            shotRequested = false;
            shotSaved = false;
            if (minecraft.level != null) {
                IntegrationScreenshots.INSTANCE.prepareOverlays(minecraft);
            }
            shotOverlayFrameTime = minecraft.getFrameTimeNs();
            enter(Phase.SCENE_SHOT);
            return;
        }
        beginTeardown();
    }

    private void shoot(Minecraft minecraft) {
        // The scene stops ticking here, so nothing it sends (chat, titles) lands in the frame being captured.
        context.getScreens().verifyScreen();
        if (shotSaved) {
            beginTeardown();
        } else if (phaseTicks > SHOT_TIMEOUT_TICKS) {
            String waitingFor = shotRequested ? "saving the screenshot for " : "waiting for render readiness in ";
            fail(minecraft, "timed out " + waitingFor + scenes.get(sceneIndex).getId());
        } else if (!shotRequested && minecraft.getFrameTimeNs() != shotOverlayFrameTime && IntegrationScreenshots.INSTANCE.isFrameReady(minecraft)) {
            shotRequested = true;
            IntegrationScreenshots.INSTANCE.capture(minecraft, scenes.get(sceneIndex).getId(), () -> shotSaved = true, reason -> minecraft.execute(() -> fail(minecraft, reason)));
        }
    }

    private void beginTeardown() {
        enter(Phase.SCENE_TEARDOWN);
        scenes.get(sceneIndex).teardown(context);
    }

    private void finishSceneTeardown() {
        if (context.hasPendingCommands() || !context.getSteps().advance()) {
            return;
        }
        nextScene();
    }

    private void nextScene() {
        context.releaseAll();
        context = null;
        IntegrationOut.INSTANCE.printAndLog("PASS " + scenes.get(sceneIndex).getId());
        sceneIndex++;
        startScene(Minecraft.getInstance());
    }

    private void startResourceReload(Minecraft minecraft) {
        reloadFuture = minecraft.reloadResourcePacks();
        enter(Phase.RELOAD);
    }

    private void waitForReload(Minecraft minecraft) {
        if (phaseTicks > RELOAD_TIMEOUT_TICKS) {
            fail(minecraft, "resource reload did not complete within 60 seconds");
            return;
        }
        if (!reloadFuture.isDone()) {
            return;
        }
        if (reloadFuture.isCompletedExceptionally()) {
            fail(minecraft, "resource reload failed");
            return;
        }
        finish(minecraft);
    }

    private void finish(Minecraft minecraft) {
        phase = Phase.DONE;
        IntegrationOut.INSTANCE.done();
        minecraft.execute(minecraft::stop);
    }

    private void fail(Minecraft minecraft, String reason) {
        boolean teardownStarted = phase == Phase.SCENE_TEARDOWN;
        phase = Phase.DONE;
        IntegrationOut.INSTANCE.printAndLog("FAILED " + reason);
        if (context != null) {
            try {
                if (sceneIndex < scenes.size() && !teardownStarted) {
                    scenes.get(sceneIndex).teardown(context);
                }
            } catch (Throwable throwable) {
                IntegrationOut.INSTANCE.printAndLog("FAILED teardown after failure: " + throwable);
            }
            try {
                context.releaseAll();
            } catch (Throwable throwable) {
                IntegrationOut.INSTANCE.printAndLog("FAILED release after failure: " + throwable);
            }
            context = null;
        }
        minecraft.execute(minecraft::stop);
    }

    private void enter(Phase next) {
        phase = next;
        phaseTicks = 0;
    }
}
