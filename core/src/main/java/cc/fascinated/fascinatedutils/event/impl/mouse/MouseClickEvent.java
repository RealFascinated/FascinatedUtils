package cc.fascinated.fascinatedutils.event.impl.mouse;

import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;
import cc.fascinated.fascinatedutils.event.CancellableFascinatedEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

@Getter
@RequiredArgsConstructor
@Accessors(fluent = true)
public class MouseClickEvent extends CancellableFascinatedEvent {
    private final long windowHandle;
    private final PointerButton button;
    private final boolean pressed;
}
