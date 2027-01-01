package cc.fascinated.fascinatedutils.debug.integration.scene.impl.gui;

import cc.fascinated.fascinatedutils.debug.integration.run.automation.IntegrationScreenshots;
import cc.fascinated.fascinatedutils.debug.integration.run.version.IntegrationVersionCalls;
import cc.fascinated.fascinatedutils.debug.integration.scene.SceneContext;
import cc.fascinated.fascinatedutils.mixin.devtools.integration.ChatLinesAccessor;
import cc.fascinated.fascinatedutils.platform.hud.HudAccess;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;

import java.util.List;

public class ChatScene extends ScreenScene {
    public ChatScene() {
        super("chat", "Stack duplicates and search live chat", () -> new ChatScreen("", false));
    }

    @Override
    public void verify(SceneContext context) {
        if (IntegrationScreenshots.INSTANCE.isEnabled()) {
            return;
        }
        EditBox search = context.getScreens().focusTextField("alumite.module.chat.search_hint");
        send("alu-red");
        send("alu-red");
        send("alu-blue");
        expectLines("alu-blue", "alu-red [x2]");
        search.insertText(" RED ");
        expectLines("alu-red [x2]");
        send("alu-green");
        expectLines("alu-red [x2]");
        search.setValue("");
        expectLines("alu-green", "alu-blue", "alu-red [x2]");
    }

    private void send(String message) {
        IntegrationVersionCalls.INSTANCE.addSystemChatLine(HudAccess.chat(), Component.literal(message));
    }

    private void expectLines(String... expected) {
        List<String> visible = ((ChatLinesAccessor) HudAccess.chat()).alumite$visibleLines().stream().map(line -> {
            StringBuilder text = new StringBuilder();
            line.content().accept((index, style, codePoint) -> {
                text.appendCodePoint(codePoint);
                return true;
            });
            return text.toString();
        }).filter(text -> text.contains("alu-")).map(text -> text.substring(text.indexOf("alu-"))).toList();
        if (!visible.equals(List.of(expected))) {
            throw new AssertionError("Expected chat lines " + List.of(expected) + ", got " + visible);
        }
    }
}
