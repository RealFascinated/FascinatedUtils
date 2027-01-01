package cc.fascinated.fascinatedutils.mixin.guirenderstate.gui.state;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.state.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes the GUI render state that {@link GuiGraphics} keeps private, so the renderer can submit elements to it directly.
 */
@Mixin(GuiGraphics.class)
public interface GuiGraphicsRenderStateAccessor {
    /**
     * Returns the render state this frame's GUI elements are submitted to.
     *
     * @return the GUI render state of the graphics
     */
    @Accessor("guiRenderState")
    GuiRenderState alumite$guiRenderState();
}
