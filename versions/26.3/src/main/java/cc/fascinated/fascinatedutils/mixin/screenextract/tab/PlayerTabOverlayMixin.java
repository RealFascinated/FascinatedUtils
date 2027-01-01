package cc.fascinated.fascinatedutils.mixin.screenextract.tab;

import cc.fascinated.fascinatedutils.systems.modules.impl.tab.TabModule;
import cc.fascinated.fascinatedutils.systems.tab.TabListHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
public class PlayerTabOverlayMixin {
    @Unique
    private static final TabListHooks ALUMITE$TAB_LIST = new TabListHooks();

    @ModifyConstant(constant = @Constant(longValue = 80L), method = "getPlayerInfos")
    private long alumite$modifyCount(long count) {
        return ALUMITE$TAB_LIST.maxPlayerSlots(count);
    }

    @ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = 13))
    private int alumite$tabListPingColumnWidthWhenMs(int original) {
        return ALUMITE$TAB_LIST.pingColumnWidth(original);
    }

    @Inject(method = "extractPingIcon", at = @At("HEAD"), cancellable = true)
    private void alumite$tabPingMode(GuiGraphicsExtractor graphics, int slotWidth, int xo, int yo, PlayerInfo info, CallbackInfo callbackInfo) {
        TabModule tabModule = ALUMITE$TAB_LIST.enabledTabModule();
        if (tabModule == null) {
            return;
        }
        switch (tabModule.getPingMode().getValue()) {
            case BARS -> {
            }
            case NONE -> callbackInfo.cancel();
            case MILLISECONDS -> {
                callbackInfo.cancel();
                Font textRenderer = Minecraft.getInstance().font;
                int latency = info.getLatency();
                Component pingLabel = ALUMITE$TAB_LIST.millisecondsPingLabel(tabModule, latency);
                int textX = slotWidth + xo - textRenderer.width(pingLabel) - 1;
                graphics.text(textRenderer, pingLabel, textX, yo, ALUMITE$TAB_LIST.pingColor(tabModule, latency), true);
            }
        }
    }
}
