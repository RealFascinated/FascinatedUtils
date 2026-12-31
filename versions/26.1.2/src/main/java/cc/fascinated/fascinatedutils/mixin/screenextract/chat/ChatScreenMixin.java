package cc.fascinated.fascinatedutils.mixin.screenextract.chat;

import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.input.binding.MinecraftInput;
import cc.fascinated.fascinatedutils.systems.chat.ChatSearchScreenHooks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin extends Screen {
    @Unique
    private static final ChatSearchScreenHooks ALUMITE$CHAT_SEARCH = new ChatSearchScreenHooks();

    @Shadow
    protected EditBox input;

    @Shadow
    public abstract void moveInHistory(int dir);

    @Unique
    private EditBox alumite$searchBox;

    protected ChatScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void alumite$addSearchBox(CallbackInfo ci) {
        alumite$searchBox = ALUMITE$CHAT_SEARCH.createSearchBox(font, input);
        if (alumite$searchBox != null) {
            addRenderableWidget(alumite$searchBox);
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void alumite$updateSearchVisibility(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (alumite$searchBox == null) {
            return;
        }
        alumite$searchBox.visible = input.getValue().isEmpty();
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void alumite$searchMouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if (alumite$searchBox == null) {
            return;
        }
        if (alumite$searchBox.isMouseOver(event.x(), event.y())) {
            input.setCanLoseFocus(true);
            setFocused(alumite$searchBox);
            input.setCanLoseFocus(false);
            alumite$searchBox.mouseClicked(event, doubleClick);
            cir.setReturnValue(true);
        } else if (alumite$searchBox.isFocused()) {
            setFocused(input);
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void alumite$searchKeyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (alumite$searchBox == null) {
            return;
        }
        Key key = MinecraftInput.physicalKey(event.key());
        boolean searchFocused = alumite$searchBox.visible && alumite$searchBox.isFocused();
        if (!searchFocused && (key == Key.UP || key == Key.DOWN)) {
            // Screen arrow navigation would otherwise move focus to the search box instead of browsing history
            if (!input.isFocused()) {
                setFocused(input);
            }
            moveInHistory(key == Key.UP ? -1 : 1);
            cir.setReturnValue(true);
            return;
        }
        if (!searchFocused || key == Key.ESCAPE) {
            return;
        }
        alumite$searchBox.keyPressed(event);
        cir.setReturnValue(true);
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void alumite$clearSearch(CallbackInfo ci) {
        ALUMITE$CHAT_SEARCH.clearSearch();
    }
}
