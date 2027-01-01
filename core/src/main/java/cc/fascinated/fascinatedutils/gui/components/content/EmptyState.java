package cc.fascinated.fascinatedutils.gui.components.content;

import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.display.media.TextureNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

/**
 * What a list shows when it has nothing: an optional icon, a bold title, a muted hint and an optional action, centred in
 * the space the list would take.
 */
public class EmptyState extends PositionedNode<EmptyState> {

    private static final int ICON_SIZE = 32;
    /**
     * Offsets the transparent top edge of icon images, which centres what is visible.
     */
    private static final int ICON_BALANCE_HEIGHT = 5;

    /**
     * Creates the state.
     *
     * @param icon shown above the title, or null for none
     * @param title supplies the headline
     * @param hint supplies the line under it saying what to do, or null for none
     * @param action shown last, or null for none
     */
    public EmptyState(@Nullable TextureNode icon, Supplier<String> title, @Nullable Supplier<String> hint, @Nullable ButtonNode action) {
        fullWidth().columnGap(0).alignY(0.5f);
        if (icon != null) {
            addChild(icon.setTintResolver(UiTheme::textMuted).size(ICON_SIZE).alignX(0.5f));
        }
        TextNode titleNode = new TextNode(title).setBold(true);
        titleNode.alignX(0.5f).top(icon == null ? 0 : UiMetrics.SPACE_MD);
        addChild(titleNode);
        if (hint != null) {
            TextNode hintNode = new TextNode(hint).setColorResolver(UiTheme::textMuted);
            hintNode.alignX(0.5f).top(UiMetrics.SPACE_SM);
            addChild(hintNode);
        }
        if (action != null) {
            addChild(action.alignX(0.5f).top(UiMetrics.SPACE_MD));
        }
        if (icon != null) {
            addChild(new PositionedNode<>().fullWidth().height(ICON_BALANCE_HEIGHT));
        }
    }
}
