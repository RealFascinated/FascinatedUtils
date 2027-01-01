package cc.fascinated.fascinatedutils.debug.integration.scene.impl.entity;

import cc.fascinated.fascinatedutils.debug.integration.scene.Scene;
import cc.fascinated.fascinatedutils.debug.integration.scene.SceneContext;
import cc.fascinated.fascinatedutils.debug.integration.tests.entity.CullCorrectnessTest;

/**
 * A grid of sheep and armor stands plus signs, chests and item frames in front of the camera, so entity and block
 * entity culling and rendering do real work. The grid is square; its side length sets the density.
 */
public class EntitiesScene extends Scene {
    public static final String ID = "entities";
    public static final int GRID_SIZE = 10;

    private static final int GRID_SPACING = 3;
    private static final int GRID_START_Z = 8;

    private final int gridSize;

    /**
     * Creates a grid scene.
     *
     * @param id       the scene id
     * @param gridSize the grid side length in entity cells
     */
    public EntitiesScene(String id, int gridSize) {
        super(id, gridSize * gridSize + " sheep, " + gridSize * gridSize + " armor stands and a row of signs, chests, item frames, block displays and villagers");
        this.gridSize = gridSize;
    }

    @Override
    public void setup(SceneContext context) {
        for (int row = 0; row < gridSize; row++) {
            for (int column = 0; column < gridSize; column++) {
                int offsetX = (column - gridSize / 2) * GRID_SPACING;
                int offsetZ = GRID_START_Z + row * GRID_SPACING;
                context.surfaceCommand(offsetX, offsetZ, "summon sheep ~ ~ ~ {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
                context.surfaceCommand(offsetX + 1, offsetZ + 1, "summon armor_stand ~ ~ ~ {NoGravity:1b,Silent:1b}");
                context.surfaceCommand(offsetX + 2, offsetZ + 1, "summon block_display ~ ~ ~ {block_state:{Name:\"minecraft:stone\"}}");
                context.surfaceCommand(offsetX, offsetZ + 2, "summon villager ~ ~ ~ {VillagerData:{profession:\"minecraft:farmer\",level:1,type:\"minecraft:plains\"},NoAI:1b,Silent:1b,PersistenceRequired:1b}");
            }
        }
        for (int column = 0; column < gridSize; column++) {
            int offsetX = (column - gridSize / 2) * GRID_SPACING;
            context.surfaceCommand(offsetX, GRID_START_Z - 2, "setblock ~ ~ ~ oak_sign{front_text:{messages:[\"integration\",\"sign\",\"\",\"\"]}}");
            context.surfaceCommand(offsetX + 1, GRID_START_Z - 2, "setblock ~ ~ ~ chest");
            context.surfaceCommand(offsetX + 2, GRID_START_Z - 2, "summon item_frame ~ ~ ~ {Facing:1b,Item:{id:\"minecraft:diamond\",count:1}}");
        }
    }

    @Override
    public void verify(SceneContext context) {
        new CullCorrectnessTest().verify(false);
    }

    @Override
    public void teardown(SceneContext context) {
        context.command("kill @e[type=!player]");
        for (int column = 0; column < gridSize; column++) {
            int offsetX = (column - gridSize / 2) * GRID_SPACING;
            context.surfaceCommand(offsetX, GRID_START_Z - 2, "fill ~ ~-1 ~ ~2 ~ ~ air replace #minecraft:all_signs");
            context.surfaceCommand(offsetX + 1, GRID_START_Z - 2, "fill ~ ~-1 ~ ~ ~ ~ air replace chest");
        }
    }
}
