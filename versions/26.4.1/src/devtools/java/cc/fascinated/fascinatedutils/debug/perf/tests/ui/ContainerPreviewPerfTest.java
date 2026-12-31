package cc.fascinated.fascinatedutils.debug.perf.tests.ui;

import cc.fascinated.fascinatedutils.debug.perf.core.registry.PerfTest;
import cc.fascinated.fascinatedutils.debug.perf.coverage.PerfCoverage;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.entity.IdlePerfScene;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.ContainerPreviewModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.render.ContainerPreviewRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.SimpleContainer;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link ContainerPreviewRenderer#renderPreview} on a hovered shulker box with a few stacks inside, so the contents are read
 * from the container component and the preview tooltip is queued through the graphics invoker every call.
 */
public class ContainerPreviewPerfTest extends PerfTest {
    private static final int SHULKER_SLOTS = 27;
    private static final int FILLED_SLOTS = 3;

    private ContainerPreviewModule containerPreviewModule;
    private boolean wasEnabled;
    private GuiGraphicsExtractor graphics;
    private Slot shulkerSlot;
    private boolean lastPreviewed;

    public ContainerPreviewPerfTest() {
        super("ui.container_preview", "ContainerPreviewModule.renderPreview on a shulker box with three stacks inside", 500, 5_000);
    }

    @Override
    public void setup() {
        containerPreviewModule = ModuleRegistry.INSTANCE.getModule(ContainerPreviewModule.class).orElseThrow();
        wasEnabled = containerPreviewModule.isUserEnabled();
        containerPreviewModule.setEnabled(true);

        List<ItemStack> contents = new ArrayList<>();
        for (int slot = 0; slot < SHULKER_SLOTS; slot++) {
            contents.add(slot < FILLED_SLOTS ? new ItemStack(Items.DIAMOND, slot + 1) : ItemStack.EMPTY);
        }
        ItemStack shulkerBox = new ItemStack(Items.SHULKER_BOX);
        shulkerBox.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents));
        Container holder = new SimpleContainer(1);
        holder.setItem(0, shulkerBox);
        shulkerSlot = new Slot(holder, 0, 0, 0, Slot.Section.CONTAINER);
        graphics = new GuiGraphicsExtractor(Minecraft.getInstance(), new GuiRenderState(), 0, 0);
    }

    @Override
    public void runOnce() {
        lastPreviewed = ContainerPreviewRenderer.renderPreview(containerPreviewModule, graphics, shulkerSlot, 0, 0);
    }

    @Override
    public void teardown() {
        containerPreviewModule.setEnabled(wasEnabled);
        shulkerSlot = null;
        graphics = null;
    }

    /**
     * Item components are only bound once a world is loaded, so this runs inside the idle world scene.
     *
     * @return the idle scene id
     */
    @Override
    public List<String> sceneIds() {
        return List.of(IdlePerfScene.ID);
    }

    @Override
    public List<String> covers() {
        return List.of(PerfCoverage.module(ModuleId.CONTAINER_PREVIEW), PerfCoverage.mixin("inventorytweaks.GuiGraphicsExtractorTooltipInvoker"));
    }
}
