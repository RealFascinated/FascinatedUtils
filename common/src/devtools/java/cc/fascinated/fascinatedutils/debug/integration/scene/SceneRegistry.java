package cc.fascinated.fascinatedutils.debug.integration.scene;

import cc.fascinated.fascinatedutils.debug.integration.scene.impl.camera.CameraScene;
import cc.fascinated.fascinatedutils.debug.integration.scene.impl.entity.EntitiesScene;
import cc.fascinated.fascinatedutils.debug.integration.scene.impl.entity.IdleScene;
import cc.fascinated.fascinatedutils.debug.integration.scene.impl.environment.ParticlesScene;
import cc.fascinated.fascinatedutils.debug.integration.scene.impl.environment.SoundsScene;
import cc.fascinated.fascinatedutils.debug.integration.scene.impl.environment.WaterScene;
import cc.fascinated.fascinatedutils.debug.integration.scene.impl.gui.HudOverlaysScene;
import cc.fascinated.fascinatedutils.debug.integration.scene.impl.gui.InteractScene;
import cc.fascinated.fascinatedutils.debug.integration.scene.impl.gui.InventoryScene;
import cc.fascinated.fascinatedutils.debug.integration.scene.impl.gui.KeybindsScene;
import cc.fascinated.fascinatedutils.debug.integration.scene.impl.gui.ScreenScenes;
import cc.fascinated.fascinatedutils.debug.integration.scene.impl.gui.ToastsScene;
import cc.fascinated.fascinatedutils.debug.integration.scene.impl.turbo.TurboWorldScene;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public class SceneRegistry {
    private enum Suite {
        QUICK, GUI, SHOTS, FULL
    }

    private record Registration(Scene scene, Set<Suite> suites) {
    }

    private final Map<String, Registration> scenes = new LinkedHashMap<>();

    public SceneRegistry(ScreenScenes screens) {
        register(new IdleScene(), Suite.QUICK, Suite.SHOTS);
        register(new EntitiesScene(EntitiesScene.ID, EntitiesScene.GRID_SIZE), Suite.QUICK);
        register(new TurboWorldScene(TurboWorldScene.DISPLAYS, "75 block, text and item displays at 50 to 60 blocks"));
        register(new TurboWorldScene(TurboWorldScene.NAMETAGS, "100 named sheep at 20 to 32 blocks, behind a wall at 16 blocks"));
        register(new ParticlesScene(), Suite.QUICK);
        register(new HudOverlaysScene(), Suite.SHOTS);
        register(new ToastsScene(), Suite.GUI, Suite.SHOTS);
        register(new CameraScene());
        register(new InteractScene());
        register(new WaterScene());
        register(new SoundsScene());
        register(new KeybindsScene(), Suite.GUI);
        register(new InventoryScene(), Suite.GUI, Suite.SHOTS);
        screens.scenes().forEach(screen -> register(screen, Suite.GUI, Suite.SHOTS));
    }

    private void register(Scene scene, Suite... selected) {
        if (scenes.putIfAbsent(scene.getId(), new Registration(scene, Set.of(selected))) != null) {
            throw new IllegalArgumentException("Duplicate integration scene " + scene.getId());
        }
    }

    /**
     * Selects scenes in execution order.
     *
     * @param scenario the requested suite
     * @param requested optional comma-separated scene names
     * @return the scenes to run
     * @throws IllegalArgumentException when a suite or scene is unknown
     */
    public List<Scene> select(String scenario, String requested) {
        Stream<Scene> selected;
        if (requested != null) {
            selected = Arrays.stream(requested.split(",", -1)).map(String::trim).distinct().map(this::requireScene);
        } else {
            Suite suite = Suite.valueOf(scenario.toUpperCase(Locale.ROOT));
            selected = scenes.values().stream()
                    .filter(entry -> suite == Suite.FULL || entry.suites().contains(suite))
                    .map(Registration::scene);
        }
        return selected.sorted(Comparator.comparing(Scene::requiresTitleMenu)).toList();
    }

    private Scene requireScene(String name) {
        Registration entry = scenes.get(name);
        if (entry == null) {
            throw new IllegalArgumentException("Unknown integration scene " + name);
        }
        return entry.scene();
    }
}
