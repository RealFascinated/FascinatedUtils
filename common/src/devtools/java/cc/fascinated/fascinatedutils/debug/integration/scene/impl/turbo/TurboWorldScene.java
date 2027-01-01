package cc.fascinated.fascinatedutils.debug.integration.scene.impl.turbo;

import cc.fascinated.fascinatedutils.debug.integration.scene.Scene;
import cc.fascinated.fascinatedutils.debug.integration.scene.SceneContext;
import cc.fascinated.fascinatedutils.debug.integration.tests.entity.CullCorrectnessTest;

/**
 * One Turbo workload per scene: a field of displays in front of the camera, or sheep behind a wall. Vanilla shows the
 * name tags of the named sheep through the wall, so only the unnamed rows behind them may be culled.
 */
public class TurboWorldScene extends Scene {
    public static final String ID_PREFIX = "turbo_";
    public static final String DISPLAYS = "displays";
    public static final String NAMETAGS = "nametags";

    private static final int COLUMNS = 25;
    private static final int ROWS = 4;
    private static final int UNNAMED_ROWS = 2;
    private static final double COLUMN_SPACING = 1.5;
    private static final double NAMETAG_COLUMN_SPACING = 1.0;
    private static final int ROW_SPACING = 4;
    private static final int NAMETAG_WALL_Z = 16;
    private static final int NAMETAG_START_Z = 20;

    private final String workload;

    public TurboWorldScene(String workload, String description) {
        super(ID_PREFIX + workload, description);
        this.workload = workload;
    }

    @Override
    public void setup(SceneContext context) {
        if (workload.equals(NAMETAGS)) {
            // Solid wall between the camera and the sheep. Bedrock only fills air, and the teardown removes it again.
            context.surfaceCommand(0, NAMETAG_WALL_Z, "fill ~-24 ~-3 ~ ~24 ~12 ~ bedrock keep");
        }
        int rows = workload.equals(NAMETAGS) ? ROWS + UNNAMED_ROWS : ROWS;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                double columnSpacing = workload.equals(NAMETAGS) ? NAMETAG_COLUMN_SPACING : COLUMN_SPACING;
                int offsetX = (int) ((column - COLUMNS / 2) * columnSpacing);
                if (workload.equals(DISPLAYS)) {
                    int offsetZ = 10 + row * ROW_SPACING;
                    context.surfaceCommand(offsetX, offsetZ, "summon block_display ~ ~1 ~ {block_state:{Name:\"minecraft:stone\"},width:1f,height:1f}");
                    context.surfaceCommand(offsetX, offsetZ + 1, "summon text_display ~ ~1 ~ {text:\"integration\",width:1f,height:1f}");
                    context.surfaceCommand(offsetX, offsetZ + 2, "summon item_display ~ ~1 ~ {item:{id:\"minecraft:diamond\",count:1},width:1f,height:1f}");
                } else {
                    int offsetZ = NAMETAG_START_Z + row * ROW_SPACING;
                    String name = row < ROWS ? ",CustomName:\"integration\",CustomNameVisible:1b" : "";
                    context.surfaceCommand(offsetX, offsetZ, "summon sheep ~ ~ ~ {NoAI:1b,Silent:1b,PersistenceRequired:1b" + name + "}");
                }
            }
        }
    }

    @Override
    public void verify(SceneContext context) {
        if (workload.equals(NAMETAGS)) {
            new CullCorrectnessTest().verify(true);
        }
    }

    @Override
    public void teardown(SceneContext context) {
        context.command("kill @e[type=!player]");
        context.command("fill -24 0 " + NAMETAG_WALL_Z + " 24 319 " + NAMETAG_WALL_Z + " air replace bedrock");
    }
}
