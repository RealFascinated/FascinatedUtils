package cc.fascinated.fascinatedutils.debug.perf.tests.event;

import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.debug.perf.core.registry.PerfTest;
import cc.fascinated.fascinatedutils.debug.perf.coverage.PerfCoverage;
import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.chat.ChatMessageEvent;
import cc.fascinated.fascinatedutils.systems.modules.impl.hypixel.feature.AutoGG;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * One chat line through the event bus, as ChatComponentMixin posts it, without any chat-screen side effects.
 */
public class EventDispatchPerfTest extends PerfTest {
    private final Component chatLine = Component.literal("perf chat line from another player");
    private boolean lastCancelled;

    public EventDispatchPerfTest() {
        super("event.packet_chat_dispatch", "ChatMessageEvent through the event bus", 50, 20_000);
    }

    @Override
    public void runOnce() {
        ChatMessageEvent chatEvent = new ChatMessageEvent(new MinecraftTextLine(chatLine));
        FascinatedEventBus.INSTANCE.postCancellable(chatEvent);
        lastCancelled = chatEvent.isCancelled();
    }

    @Override
    public List<String> covers() {
        return List.of(PerfCoverage.listener(AutoGG.class));
    }
}
