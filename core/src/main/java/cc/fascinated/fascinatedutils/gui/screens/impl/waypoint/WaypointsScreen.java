package cc.fascinated.fascinatedutils.gui.screens.impl.waypoint;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.components.CloseButton;
import cc.fascinated.fascinatedutils.gui.components.IconSlot;
import cc.fascinated.fascinatedutils.gui.components.InputHost;
import cc.fascinated.fascinatedutils.gui.components.PanelCard;
import cc.fascinated.fascinatedutils.gui.components.ScrollHost;
import cc.fascinated.fascinatedutils.gui.components.content.EmptyState;
import cc.fascinated.fascinatedutils.gui.components.content.ListRow;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.core.state.UiState;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.layout.node.SpacerNode;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.control.SwitchNode;
import cc.fascinated.fascinatedutils.gui.node.display.RectNode;
import cc.fascinated.fascinatedutils.gui.node.display.media.TextureNode;
import cc.fascinated.fascinatedutils.gui.node.display.panel.CardNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.node.input.TextInputNode;
import cc.fascinated.fascinatedutils.gui.node.input.TextParser;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.ScrollColumnNode;
import cc.fascinated.fascinatedutils.gui.node.popup.ConfirmPopupNode;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerActions;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerView;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.gui.screen.Screens;
import cc.fascinated.fascinatedutils.platform.gui.screen.UiScreen;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.waypoint.WaypointsModule;
import cc.fascinated.fascinatedutils.systems.waypoint.Waypoint;
import cc.fascinated.fascinatedutils.systems.waypoint.WaypointRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Lists the waypoints of the current world and dimension with search, sorting and per-waypoint actions.
 */
public class WaypointsScreen extends UiScreen {
    private final Translator translator;
    private final WaypointRepository waypointRepository;
    private final PlayerView playerView;
    private final PlayerActions playerActions;

    private static final int MAX_WIDTH = 600;
    private static final int MAX_HEIGHT = 360;
    private static final int SCREEN_MARGIN = 20;
    private static final int BODY_PADDING_Y = 13;
    // Three under the body padding: the compact sort button sits inside a taller line, so its visible gaps match.
    private static final int SORT_TOP = 10;
    private static final int DOT_SIZE = 10;
    private static final int DISTANCE_WIDTH = 52;
    private static final String SEARCH_NODE_ID = "waypoints.search";

    public WaypointsScreen(ScreenContext context, Translator translator, WaypointRepository waypointRepository, PlayerView playerView, PlayerActions playerActions) {
        super(context);
        this.translator = translator;
        this.waypointRepository = waypointRepository;
        this.playerView = playerView;
        this.playerActions = playerActions;
    }

    @Override
    public String titleKey() {
        return "alumite.waypoints.title";
    }

    @Override
    public boolean retainsPreviousScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (!playerView.present()) {
            screens.close(this);
        }
    }

    @Override
    public void onEscape(Screens screens) {
        UiState<Waypoint> confirmDelete = stateStore.state("waypoints.confirmDelete", null);
        UiState<Waypoint> confirmTeleport = stateStore.state("waypoints.confirmTeleport", null);
        if (confirmDelete.get() != null || confirmTeleport.get() != null) {
            confirmDelete.set(null);
            confirmTeleport.set(null);
        }
        else {
            screens.close(this);
        }
    }

    @Override
    protected UiNode composeContent() {
        if (!playerView.present()) {
            return new PositionedNode<>().full();
        }

        UiState<Waypoint> confirmDelete = stateStore.state("waypoints.confirmDelete", null);
        UiState<Waypoint> confirmTeleport = stateStore.state("waypoints.confirmTeleport", null);
        UiState<String> search = stateStore.state("waypoints.search", "");
        UiState<Boolean> sortByDistance = stateStore.state("waypoints.sortByDistance", false);

        AssetId dimensionId = playerView.dimension();
        String dimension = dimensionId.namespace() + ":" + dimensionId.path();
        List<Waypoint> allWaypoints = waypointRepository.getForCurrentWorldKey().stream()
                .filter(waypoint -> waypoint.getDimension().equals(dimension))
                .toList();
        String searchLower = search.get().trim().toLowerCase(Locale.ROOT);
        List<Waypoint> waypoints = allWaypoints.stream()
                .filter(waypoint -> searchLower.isEmpty() || waypoint.getName().toLowerCase(Locale.ROOT).contains(searchLower))
                .sorted(sortByDistance.get()
                        ? Comparator.comparingDouble((Waypoint waypoint) -> waypoint.distanceTo(playerView))
                        : Comparator.comparing(Waypoint::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        int width = (int) Math.min(MAX_WIDTH, scale.screenWidth() - 2 * SCREEN_MARGIN);
        int height = (int) Math.min(MAX_HEIGHT, scale.screenHeight() - 2 * SCREEN_MARGIN);
        int rowWidth = width - 2 * PanelCard.INSET;

        CardNode card = new PanelCard()
                .setBar(bar -> buildBar(bar, !allWaypoints.isEmpty(), search))
                .size(width, height)
                .center();
        PositionedNode<?> body = new PositionedNode<>().fullWidth().top(PanelCard.CONTENT_TOP).height(height - PanelCard.CONTENT_TOP);
        if (allWaypoints.isEmpty()) {
            body.addChild(emptyState());
        }
        else if (waypoints.isEmpty()) {
            body.addChild(new EmptyState(null,
                    () -> translator.translate("alumite.waypoints.no_results_title"),
                    () -> translator.translate("alumite.waypoints.no_results_hint"), null));
        }
        else {
            body.addChild(sortLine(allWaypoints.size(), sortByDistance));
            ScrollColumnNode list = new ScrollColumnNode()
                    .setGap(UiMetrics.LIST_ROW_GAP)
                    .setContentBottomPadding(BODY_PADDING_Y)
                    .persistScroll("waypoints.list");
            for (Waypoint waypoint : waypoints) {
                list.addChild(waypointRow(waypoint, rowWidth, confirmTeleport, confirmDelete));
            }
            int listTop = SORT_TOP + UiMetrics.CONTROL_HEIGHT + UiMetrics.LIST_ROW_GAP;
            body.addChild(new ScrollHost(list, height - PanelCard.CONTENT_TOP - listTop)
                    .left(PanelCard.INSET)
                    .right(PanelCard.INSET - ScrollColumnNode.SCROLLBAR_RESERVE)
                    .top(listTop));
        }
        card.addChild(body);

        PositionedNode<?> root = new PositionedNode<>().full();
        root.addChild(card);

        Waypoint pendingTeleport = confirmTeleport.get();
        if (pendingTeleport != null) {
            root.addChild(new ConfirmPopupNode(translator)
                    .setTitle(translator.translate("alumite.waypoints.teleport_popup.title"))
                    .setDescription(translator.translate("alumite.waypoints.teleport_popup.message", pendingTeleport.getName()))
                    .setConfirmLabel(translator.translate("alumite.waypoints.teleport"))
                    .setOnCancel(() -> confirmTeleport.set(null))
                    .setOnConfirm(() -> {
                        confirmTeleport.set(null);
                        playerActions.sendCommand("tp %s %s %s".formatted(pendingTeleport.blockX(), pendingTeleport.blockY(), pendingTeleport.blockZ()));
                        screens.close(this);
                    }));
        }

        Waypoint pendingDelete = confirmDelete.get();
        if (pendingDelete != null) {
            root.addChild(new ConfirmPopupNode(translator)
                    .setTitle(translator.translate("alumite.waypoints.delete_popup.title"))
                    .setDescription(translator.translate("alumite.waypoints.delete_popup.message", pendingDelete.getName()))
                    .setConfirmLabel(translator.translate("alumite.waypoints.delete"))
                    .setDestructive()
                    .setOnCancel(() -> confirmDelete.set(null))
                    .setOnConfirm(() -> {
                        confirmDelete.set(null);
                        waypointRepository.delete(pendingDelete.getId());
                    }));
        }

        return root;
    }

    private void buildBar(PositionedNode<?> bar, boolean hasWaypoints, UiState<String> search) {
        bar.addChild(new TextNode(() -> translator.translate(titleKey()))
                .setBold(true)
                .setTextSize(TextSize.TITLE)
                .alignY(0.5f));
        bar.addChild(new SpacerNode());
        if (hasWaypoints) {
            TextInputNode<String> searchInput = new TextInputNode<>(TextParser.STRING, textInput)
                    .setLeadingIcon(ModUiTextures.SEARCH.texture())
                    .setPlaceholder(translator.translate("alumite.waypoints.search"))
                    .setOnChange(search::set)
                    .setValue(search.get());
            searchInput.setNodeId(SEARCH_NODE_ID);
            bar.addChild(new InputHost(searchInput, UiMetrics.SEARCH_WIDTH));
            bar.addChild(newWaypointButton());
        }
        bar.addChild(new IconSlot(new CloseButton(translator, () -> screens.close(this))));
    }

    private ButtonNode newWaypointButton() {
        return new ButtonNode()
                .setLabel(translator.translate("alumite.waypoints.new_waypoint"))
                .setLeftIcon(ModUiTextures.PLUS.texture())
                .setVariant(ButtonNode.ButtonVariant.PRIMARY)
                .setOnPress(() -> screens.open(new CreateEditWaypointScreen(context, translator, waypointRepository, playerView, CreateEditWaypointScreen.Type.CREATE, null)));
    }

    private PositionedNode<?> sortLine(int waypointCount, UiState<Boolean> sortByDistance) {
        PositionedNode<?> line = new PositionedNode<>()
                .left(PanelCard.INSET).right(PanelCard.INSET)
                .top(SORT_TOP).height(UiMetrics.CONTROL_HEIGHT)
                .rowGap(0);
        line.addChild(new TextNode(() -> translator.translate(waypointCount == 1 ? "alumite.waypoints.count_one" : "alumite.waypoints.count_fmt", waypointCount))
                .setColorResolver(UiTheme::textSubtle)
                .setTextSize(TextSize.SMALL)
                .alignY(0.5f));
        line.addChild(new SpacerNode());
        line.addChild(new ButtonNode(() -> translator.translate(sortByDistance.get() ? "alumite.waypoints.sort.distance" : "alumite.waypoints.sort.name"))
                .setTextSize(TextSize.SMALL)
                .height(UiMetrics.COMPACT_CONTROL_HEIGHT)
                .alignY(0.5f)
                .setOnPress(() -> sortByDistance.set(!sortByDistance.get())));
        return line;
    }

    private EmptyState emptyState() {
        TextureNode icon = ModuleRegistry.INSTANCE.getModule(WaypointsModule.class)
                .map(module -> new TextureNode().setTexture(module.getIcon().texture()))
                .orElse(null);
        return new EmptyState(icon,
                () -> translator.translate("alumite.waypoints.empty"),
                () -> translator.translate("alumite.waypoints.empty_hint"),
                newWaypointButton());
    }

    private ListRow waypointRow(Waypoint waypoint, int rowWidth, UiState<Waypoint> confirmTeleport, UiState<Waypoint> confirmDelete) {
        int nameWidth = ListRow.remainingWidth(rowWidth, DOT_SIZE, DISTANCE_WIDTH,
                IconSlot.WIDTH, IconSlot.WIDTH, IconSlot.WIDTH, IconSlot.WIDTH, SwitchNode.COMPACT_TRACK_WIDTH);

        SwitchNode visibleSwitch = new SwitchNode().setCompact().setChecked(waypoint.isVisible());
        visibleSwitch.alignY(0.5f);
        visibleSwitch.setOnChange(visible -> {
            waypoint.setVisible(visible);
            waypointRepository.save();
        });

        ListRow waypointCard = new ListRow();
        waypointCard.width(rowWidth);
        waypointCard.setItems(row -> {
            row.addChild(new RectNode()
                    .size(DOT_SIZE, DOT_SIZE)
                    .setCornerRadius(DOT_SIZE / 2)
                    .setFillSupplier(() -> waypoint.getColor().getResolvedArgb())
                    .alignY(0.5f));
            row.addChild(ListRow.name(waypoint::getName, nameWidth)
                    .setColorResolver(theme -> waypoint.isVisible() ? theme.textPrimary() : theme.textMuted()));
            row.addChild(new TextNode(() -> translator.translate("alumite.waypoints.distance_fmt", (int) Math.round(waypoint.distanceTo(playerView))))
                    .setColorResolver(UiTheme::textMuted)
                    .setTextSize(TextSize.SMALL)
                    .setTextAlign(1f, 0.5f)
                    .width(DISTANCE_WIDTH).alignY(0.5f));
            row.addChild(new IconSlot(rowButton(ModUiTextures.NAVIGATION, "alumite.waypoints.teleport", () -> confirmTeleport.set(waypoint))));
            row.addChild(new IconSlot(rowButton(ModUiTextures.MESSAGE_CIRCLE, "alumite.waypoints.chat", () -> {
                playerActions.sendChat(translator.translate("alumite.waypoints.chat_message", waypoint.getName(), waypoint.blockX(), waypoint.blockY(), waypoint.blockZ()));
                screens.close(this);
            })));
            row.addChild(new IconSlot(rowButton(ModUiTextures.PENCIL, "alumite.waypoints.edit_action",
                    () -> screens.open(new CreateEditWaypointScreen(context, translator, waypointRepository, playerView, CreateEditWaypointScreen.Type.EDIT, waypoint)))));
            row.addChild(new IconSlot(rowButton(ModUiTextures.TRASH, "alumite.waypoints.delete", () -> confirmDelete.set(waypoint))
                    .setLabelColorResolver(UiTheme::danger)));
            row.addChild(visibleSwitch);
        });
        return waypointCard;
    }

    private ButtonNode rowButton(ModUiTextures icon, String tooltipKey, Runnable onPress) {
        ButtonNode button = new ButtonNode()
                .setIconCenter(icon.texture())
                .setOnPress(onPress);
        button.setTooltip(() -> translator.translate(tooltipKey));
        return button;
    }
}
