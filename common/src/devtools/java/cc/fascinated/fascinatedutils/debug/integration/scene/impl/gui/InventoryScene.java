package cc.fascinated.fascinatedutils.debug.integration.scene.impl.gui;

import cc.fascinated.fascinatedutils.debug.integration.scene.Scene;
import cc.fascinated.fascinatedutils.debug.integration.scene.SceneContext;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * The inventory open over the world with items in it: scroll and click events go to the screen, the held
 * item's tooltip is built every tick and items are given and cleared so the inventory slot hooks run.
 */
public class InventoryScene extends Scene {
    public static final String ID = "inventory";
    private static final int INPUT_EVERY_TICKS = 5;
    private static final int RESTOCK_EVERY_TICKS = 20;

    private List<?> lastTooltip;

    public InventoryScene() {
        super(ID, "Inventory screen open with items, scroll and click input, tooltips built every tick");
    }

    @Override
    public void setup(SceneContext context) {
        context.command("give @s diamond_sword[enchantments={sharpness:5,unbreaking:3}] 1");
        context.command("give @s stone 64");
        context.command("give @s oak_log 32");
        Minecraft minecraft = context.getMinecraft();
        context.getScreens().open(new InventoryScreen(minecraft.player));
        context.getScreens().allowReplacement(CreativeModeInventoryScreen.class);
    }

    @Override
    public void onTick(SceneContext context, int tick) {
        Minecraft minecraft = context.getMinecraft();
        ItemStack heldStack = minecraft.player.getInventory().getItem(0);
        lastTooltip = heldStack.getTooltipLines(Item.TooltipContext.of(minecraft.level), minecraft.player, TooltipFlag.NORMAL);
        Screen screen = GuiScreens.currentScreen();
        if (screen != null && tick % INPUT_EVERY_TICKS == 0) {
            double centerX = screen.width / 2.0;
            double centerY = screen.height / 2.0;
            screen.mouseScrolled(centerX, centerY, 0.0, tick % 2 == 0 ? 1.0 : -1.0);
            context.getInput().click(screen, centerX, centerY);
        }
        if (tick % RESTOCK_EVERY_TICKS == 0) {
            context.command("clear @s oak_log");
            context.command("give @s oak_log 32");
        }
    }

    @Override
    public void verify(SceneContext context) {
        if (context.getMinecraft().player.getInventory().isEmpty() || lastTooltip == null || lastTooltip.isEmpty()) {
            throw new AssertionError("Expected inventory items and a tooltip");
        }
    }

    @Override
    public void teardown(SceneContext context) {
        context.command("clear @s");
        context.getSteps().await("inventory to clear", () -> context.getMinecraft().player.getInventory().isEmpty());
        lastTooltip = null;
    }
}
