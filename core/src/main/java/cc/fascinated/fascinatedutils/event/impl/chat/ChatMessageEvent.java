package cc.fascinated.fascinatedutils.event.impl.chat;

import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.event.CancellableFascinatedEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class ChatMessageEvent extends CancellableFascinatedEvent {
    private final TextLine contents;

    /**
     * Returns the plain text of the message, flattening the component on first access only.
     *
     * @return the message contents without any formatting
     */
    public String getRawMessage() {
        return contents.plain();
    }
}
