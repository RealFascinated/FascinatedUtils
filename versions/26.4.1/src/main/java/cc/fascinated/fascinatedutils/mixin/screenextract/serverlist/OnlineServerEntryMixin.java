package cc.fascinated.fascinatedutils.mixin.screenextract.serverlist;

import cc.fascinated.fascinatedutils.renderer.Renderer2D;
import cc.fascinated.fascinatedutils.systems.serverlist.ServerListHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.network.chat.FormattedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(ServerSelectionList.OnlineServerEntry.class)
public class OnlineServerEntryMixin {
    @Unique
    private static final ServerListHooks ALUMITE$SERVER_LIST = new ServerListHooks();

    @ModifyArgs(method = "extractContent", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;split(Lnet/minecraft/network/chat/FormattedText;I)Ljava/util/List;"))
    private void alumite$translateServerMotd(Args args) {
        Font font = Minecraft.getInstance().font;
        args.set(0, ALUMITE$SERVER_LIST.translatedMotd(font, args.<FormattedText>get(0), args.<Integer>get(1)));
    }

    @Inject(method = "extractContent", at = @At("TAIL"))
    private void alumite$drawTranslatedIndicator(GuiGraphicsExtractor graphics, boolean hovered, CallbackInfo callbackInfo) {
        ServerSelectionList.OnlineServerEntry entry = (ServerSelectionList.OnlineServerEntry) (Object) this;
        FormattedText motd = entry.getServerData().motd;
        if (!ALUMITE$SERVER_LIST.isTranslated(motd)) {
            return;
        }
        int contentX = entry.getContentX();
        int contentY = entry.getContentY();
        int contentHeight = entry.getContentHeight();
        Renderer2D indicatorCanvas = ALUMITE$SERVER_LIST.indicatorCanvas();
        indicatorCanvas.rebind(graphics);
        ALUMITE$SERVER_LIST.drawIndicator(indicatorCanvas, contentX, contentY, contentHeight);
        if (ALUMITE$SERVER_LIST.isIndicatorHovered(contentX, contentY, contentHeight, graphics.mouseX(), graphics.mouseY())) {
            Font font = Minecraft.getInstance().font;
            graphics.setTooltipForNextFrame(font, ALUMITE$SERVER_LIST.translatedTooltip(font, motd), graphics.mouseX(), graphics.mouseY());
        }
    }
}
