package cc.fascinated.fascinatedutils.debug.integration.scene.impl.gui;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.common.color.SettingColor;
import cc.fascinated.fascinatedutils.debug.integration.run.version.IntegrationVersionCalls;
import cc.fascinated.fascinatedutils.debug.integration.scene.Scene;
import cc.fascinated.fascinatedutils.debug.integration.scene.SceneContext;
import cc.fascinated.fascinatedutils.systems.waypoint.Waypoint;
import cc.fascinated.fascinatedutils.systems.waypoint.WaypointType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;

/**
 * The player looks at a block (outline and WAWLA), interacts with a sheep every few ticks (reach) and has a waypoint
 * in view (waypoint world render and label). Waypoint saving is disabled during integration world runs.
 */
public class InteractScene extends Scene {
    public static final String ID = "interact";
    private static final int INTERACT_EVERY_TICKS = 5;
    private static final double SHEEP_SEARCH_RADIUS = 6.0;
    private static final double WAYPOINT_DISTANCE = 12.0;
    private static final SettingColor WAYPOINT_COLOR = new SettingColor(80, 200, 255, 255);

    private Waypoint waypoint;
    private Sheep sheep;

    public InteractScene() {
        super(ID, "Looking at a block, interacting with a sheep every 5 ticks, a waypoint in view");
    }

    @Override
    public void setup(SceneContext context) {
        context.command("execute anchored eyes run setblock ^ ^ ^3 stone");
        context.command("summon sheep ~1 ~-1 ~1 {NoAI:1b,Silent:1b,NoGravity:1b}");
        LocalPlayer player = context.getMinecraft().player;
        String dimension = context.getMinecraft().level.dimension().identifier().toString();
        waypoint = AlumiteRuntime.INSTANCE.getWaypointRepository().create("integration", WaypointType.NORMAL, player.getX(), player.getY(), player.getZ() + WAYPOINT_DISTANCE, dimension, WAYPOINT_COLOR);
    }

    @Override
    public void onTick(SceneContext context, int tick) {
        Minecraft minecraft = context.getMinecraft();
        LocalPlayer player = minecraft.player;
        if (sheep == null || sheep.isRemoved()) {
            AABB searchBox = player.getBoundingBox().inflate(SHEEP_SEARCH_RADIUS);
            sheep = minecraft.level.getEntitiesOfClass(Sheep.class, searchBox).stream().findFirst().orElse(null);
        }
        if (sheep != null && tick % INTERACT_EVERY_TICKS == 0) {
            IntegrationVersionCalls.INSTANCE.interactAt(minecraft.gameMode, player, sheep, new EntityHitResult(sheep), InteractionHand.MAIN_HAND);
        }
    }

    @Override
    public void verify(SceneContext context) {
        if (sheep == null || sheep.isRemoved() || waypoint == null) {
            throw new AssertionError("Expected a nearby sheep and a waypoint");
        }
    }

    @Override
    public void teardown(SceneContext context) {
        context.command("execute anchored eyes run setblock ^ ^ ^3 air");
        if (waypoint != null) {
            AlumiteRuntime.INSTANCE.getWaypointRepository().delete(waypoint.getId());
            waypoint = null;
        }
        sheep = null;
    }
}
