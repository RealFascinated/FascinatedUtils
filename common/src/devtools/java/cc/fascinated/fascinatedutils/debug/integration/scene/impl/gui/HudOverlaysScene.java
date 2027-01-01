package cc.fascinated.fascinatedutils.debug.integration.scene.impl.gui;

import cc.fascinated.fascinatedutils.debug.integration.scene.Scene;
import cc.fascinated.fascinatedutils.debug.integration.scene.SceneContext;

/**
 * Every vanilla overlay the mod restyles at once: sidebar scoreboard, boss bar, status effects, armor, titles, chat
 * lines and the held tab list.
 */
public class HudOverlaysScene extends Scene {
    public static final String ID = "hud_overlays";
    private static final int CHAT_EVERY_TICKS = 10;
    private static final int TITLE_EVERY_TICKS = 40;

    public HudOverlaysScene() {
        super(ID, "Scoreboard, boss bar, effects, armor, titles, chat and the tab list on screen together");
    }

    @Override
    public void setup(SceneContext context) {
        context.command("scoreboard objectives add alumite_test dummy");
        context.command("scoreboard objectives setdisplay sidebar alumite_test");
        context.command("scoreboard players set @s alumite_test 10");
        context.command("scoreboard players set integration_row alumite_test 5");
        context.command("bossbar add alumite:integration \"Integration\"");
        context.command("bossbar set alumite:integration players @s");
        context.command("effect give @s speed infinite 1 true");
        context.command("effect give @s night_vision 600 0 true");
        context.command("item replace entity @s armor.head with diamond_helmet");
        context.command("item replace entity @s armor.chest with diamond_chestplate");
        context.getInput().hold(context.getMinecraft().options.keyPlayerList);
    }

    @Override
    public void onTick(SceneContext context, int tick) {
        if (tick % CHAT_EVERY_TICKS == 0) {
            context.command("tellraw @s \"integration chat line\"");
        }
        if (tick % TITLE_EVERY_TICKS == 0) {
            context.command("title @s title \"Integration\"");
        }
    }

    @Override
    public void verify(SceneContext context) {
        if (context.getMinecraft().level.getScoreboard().getObjective("alumite_test") == null) {
            throw new AssertionError("Missing sidebar objective");
        }
    }

    @Override
    public void teardown(SceneContext context) {
        context.command("scoreboard objectives remove alumite_test");
        context.command("bossbar remove alumite:integration");
        context.command("effect clear @s");
        context.command("title @s clear");
        context.command("item replace entity @s armor.head with air");
        context.command("item replace entity @s armor.chest with air");
    }
}
