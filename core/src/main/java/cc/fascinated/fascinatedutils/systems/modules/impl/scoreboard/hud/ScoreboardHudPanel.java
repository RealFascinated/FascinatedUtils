package cc.fascinated.fascinatedutils.systems.modules.impl.scoreboard.hud;

import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.platform.hud.HudInputSignature;
import cc.fascinated.fascinatedutils.platform.hud.view.SidebarView;
import net.kyori.adventure.text.Component;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.RichTextNode;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.ColumnNode;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.SplitRowNode;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudComposeContext;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import cc.fascinated.fascinatedutils.systems.modules.impl.scoreboard.ScoreboardModule;
import org.jspecify.annotations.Nullable;

import java.util.List;

public class ScoreboardHudPanel extends HudPanel {

    private final SidebarView sidebarView;
    private final TextLine valueSeparator;
    private static final int MAX_ROWS = 15;
    private static final int PREVIEW_PLAYER_COUNT = 4;

    private final ScoreboardModule scoreboardModule;
    private final TextService textService;

    public ScoreboardHudPanel(ScoreboardModule scoreboardModule, TextService textService, SidebarView sidebarView) {
        super(scoreboardModule, textService, "scoreboard", 0f);
        this.sidebarView = sidebarView;
        this.scoreboardModule = scoreboardModule;
        this.textService = textService;
        this.valueSeparator = textService.component(Component.text(": "));
    }

    @Override
    protected void hashInputs(HudInputSignature signature) {
        signature.add(scoreboardModule.scoreboardHideScoreLines());
        sidebarView.hashInto(signature);
    }

    @Override
    protected @Nullable UiNode compose(HudComposeContext context) {
        SidebarView.Snapshot sidebar = sidebarView.read();
        if (sidebar.title() == null) {
            return context.editorMode() ? previewColumn(context) : null;
        }
        return sidebarColumn(context, sidebar);
    }

    /**
     * Builds the sidebar in display order: the centered title, then at most {@link #MAX_ROWS} rows with the name on the
     * left and the score on the right edge.
     */
    private ColumnNode sidebarColumn(HudComposeContext context, SidebarView.Snapshot sidebar) {
        boolean hideScores = scoreboardModule.scoreboardHideScoreLines();
        ColumnNode column = titledColumn(context, sidebar.title());
        int separatorWidth = valueSeparator.width();
        List<SidebarView.Row> rows = sidebar.rows();
        int count = Math.min(rows.size(), MAX_ROWS);
        for (int index = 0; index < count; index++) {
            SidebarView.Row row = rows.get(index);
            RichTextNode name = RichTextNode.line(row.name(), context.textShadow());
            RichTextNode score = null;
            if (!hideScores && row.score().width() > 0) {
                score = RichTextNode.line(row.score(), context.textShadow());
            }
            column.addChild(new SplitRowNode(name, score, separatorWidth));
        }
        return column;
    }

    private ColumnNode previewColumn(HudComposeContext context) {
        ColumnNode column = titledColumn(context, textService.component(Component.text(hudText("preview_title"))));
        for (int playerNumber = 1; playerNumber <= PREVIEW_PLAYER_COUNT; playerNumber++) {
            column.addChild(context.text(Component.text(hudText("preview_player_" + playerNumber))));
        }
        return column;
    }

    private static ColumnNode titledColumn(HudComposeContext context, TextLine title) {
        ColumnNode column = new ColumnNode(0);
        column.addChild(RichTextNode.line(title, context.textShadow()).alignX(0.5f));
        return column;
    }
}
