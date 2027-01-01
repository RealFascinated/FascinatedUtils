package cc.fascinated.fascinatedutils.gui.layout.node;

import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SelfLaidOutNodeTest {

    @Test
    void overrideCallingSuperLayoutIsArrangedOnce() {
        CountingPositionedNode node = new CountingPositionedNode();
        node.full();

        node.arrange(null, 3, 4, 20, 10);

        assertEquals(1, node.layouts);
        assertEquals(20, node.bounds().width());
        assertEquals(10, node.bounds().height());
    }

    @Test
    void plainNodeOverrideCallingSuperLayoutIsArrangedOnce() {
        CountingUiNode node = new CountingUiNode();

        node.arrange(null, 3, 4, 20, 10);

        assertEquals(1, node.layouts);
        assertEquals(3, node.bounds().positionX());
    }

    private static class CountingPositionedNode extends PositionedNode<CountingPositionedNode> {
        private int layouts;

        @Override
        public void layout(AlumiteGuiRenderer renderFrame, int slotX, int slotY, int slotWidth, int slotHeight) {
            layouts++;
            super.layout(renderFrame, slotX, slotY, slotWidth, slotHeight);
        }
    }

    private static class CountingUiNode extends UiNode {
        private int layouts;

        @Override
        public void layout(AlumiteGuiRenderer renderFrame, int slotX, int slotY, int slotWidth, int slotHeight) {
            layouts++;
            super.layout(renderFrame, slotX, slotY, slotWidth, slotHeight);
        }
    }
}
