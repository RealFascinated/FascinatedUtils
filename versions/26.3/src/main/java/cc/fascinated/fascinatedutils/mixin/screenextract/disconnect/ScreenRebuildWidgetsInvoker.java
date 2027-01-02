package cc.fascinated.fascinatedutils.mixin.screenextract.disconnect;

import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Calls the protected widget layout of {@link Screen}. Mixin only shadows members declared by the target class itself, so a
 * screen subclass cannot shadow this inherited method; the declaring class exposes it instead.
 */
@Mixin(Screen.class)
public interface ScreenRebuildWidgetsInvoker {
    /**
     * Lays the screen out again by rebuilding its widgets.
     */
    @Invoker("rebuildWidgets")
    void alumite$rebuildWidgets();
}
