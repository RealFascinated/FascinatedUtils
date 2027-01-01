package cc.fascinated.fascinatedutils.mixin.guirenderstate.worldsize;

import cc.fascinated.fascinatedutils.systems.worldsize.WorldListEntryHooks;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.screens.worldselection.WorldSelectionList$WorldListEntry")
public class WorldListEntryMixin {
    @Unique
    private static final WorldListEntryHooks ALUMITE$WORLD_LIST_ENTRY = new WorldListEntryHooks();

    @Shadow
    private LevelSummary summary;

    @Shadow
    private StringWidget infoText;

    @Shadow
    private WorldSelectionList list;

    @Shadow
    private int getTextX() {
        throw new AssertionError();
    }

    @Inject(method = "extractContent", at = @At("HEAD"))
    private void alumite$prependSizeToInfoText(CallbackInfo ci) {
        ALUMITE$WORLD_LIST_ENTRY.prependSizeToInfoText(this.summary, this.infoText, this.list, this.getTextX());
    }
}
