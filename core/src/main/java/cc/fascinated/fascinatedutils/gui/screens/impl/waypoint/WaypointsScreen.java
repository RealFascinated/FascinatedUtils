package cc.fascinated.fascinatedutils.gui.screens.impl.waypoint;

import cc.fascinated.fascinatedutils.platform.client.player.PlayerActions;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerView;
import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.components.IconGhostButton;
import cc.fascinated.fascinatedutils.gui.components.InputHost;
import cc.fascinated.fascinatedutils.gui.components.PanelCard;
import cc.fascinated.fascinatedutils.gui.components.ScrollHost;
import cc.fascinated.fascinatedutils.gui.components.SurfaceCard;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.layout.node.SpacerNode;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.core.state.UiState;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.display.panel.CardNode;
import cc.fascinated.fascinatedutils.gui.node.popup.ConfirmPopupNode;
import cc.fascinated.fascinatedutils.gui.node.display.RectNode;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.ScrollColumnNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.node.input.TextInputNode;
import cc.fascinated.fascinatedutils.gui.node.input.TextParser;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.gui.screen.UiScreen;
import cc.fascinated.fascinatedutils.platform.gui.screen.Screens;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;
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

    private static final int WIDTH = 500;
    private static final int HEIGHT = 320;
    private static final int EMPTY_STATE_TOP = 90;
    private static final int ROW_HEIGHT = UiMetrics.LIST_ROW_HEIGHT;
    private static final int ROW_BUTTON_HEIGHT = UiMetrics.CONTROL_HEIGHT;
    private static final int SEARCH_WIDTH = 220;
    private static final int SORT_BUTTON_WIDTH = 120;
    private static final int LIST_HEIGHT = HEIGHT - 2 * UiMetrics.HEADER_HEIGHT - 3 * UiMetrics.SPACE_SM - UiMetrics.CONTROL_HEIGHT;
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
        TextInputNode<String> searchInput = new TextInputNode<>(TextParser.STRING, textInput)
                .setPlaceholder(translator.translate("alumite.waypoints.search"))
                .setOnChange(search::set)
                .setValue(search.get());
        searchInput.setNodeId(SEARCH_NODE_ID);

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

        CardNode card = new PanelCard()
                .setTitleHeader(() -> translator.translate("alumite.waypoints.count", allWaypoints.size()),
                        header -> header.addChild(new IconGhostButton(translator, ModUiTextures.CLOSE, "alumite.common.close", () -> screens.close(this))))
                .width(WIDTH)
                .height(HEIGHT)
                .setFooter(footer -> {
                    footer.right(UiMetrics.SPACE_XS);
                    footer.addChild(new SpacerNode());
                    footer.addChild(new ButtonNode()
                            .setLabel(translator.translate("alumite.waypoints.new_waypoint"))
                            .setLeftIcon(ModUiTextures.ADD.texture())
                            .setVariant(ButtonNode.ButtonVariant.PRIMARY)
                            .setOnPress(() -> screens.open(new CreateEditWaypointScreen(context, translator, waypointRepository, playerView, CreateEditWaypointScreen.Type.CREATE, null))));
                })
                .setContents(contents -> {
                    contents.margin(UiMetrics.SPACE_SM);
                    contents.columnGap(UiMetrics.SPACE_SM);
                    PositionedNode<?> toolbar = new PositionedNode<>().fullWidth().height(UiMetrics.CONTROL_HEIGHT).rowGap(UiMetrics.SPACE_SM);
                    toolbar.addChild(new InputHost(searchInput, SEARCH_WIDTH));
                    toolbar.addChild(new SpacerNode());
                    toolbar.addChild(new ButtonNode(() -> translator.translate(sortByDistance.get()
                            ? "alumite.waypoints.sort.distance" : "alumite.waypoints.sort.name"))
                            .width(SORT_BUTTON_WIDTH)
                            .height(UiMetrics.CONTROL_HEIGHT)
                            .setOnPress(() -> sortByDistance.set(!sortByDistance.get())));
                    contents.addChild(toolbar);
                    ScrollColumnNode list = new ScrollColumnNode()
                            .setGap(UiMetrics.SPACE_XS)
                            .persistScroll("waypoints.list");
                    if (waypoints.isEmpty() && !allWaypoints.isEmpty()) {
                        list.addChild(new PositionedNode<>().fullWidth().height(EMPTY_STATE_TOP / 2));
                        list.addChild(new TextNode(() -> translator.translate("alumite.waypoints.no_results"))
                                .setColorResolver(UiTheme::textMuted).setTextAlign(0.5f, 0.5f).fullWidth().height(24));
                    }
                    else if (!waypoints.isEmpty()) {
                        for (Waypoint waypoint : waypoints) {
                            list.addChild(waypointRow(waypoint, confirmTeleport, confirmDelete));
                        }
                    }
                    else {
                        list.addChild(new PositionedNode<>().fullWidth().height(EMPTY_STATE_TOP));
                        list.addChild(new TextNode(() -> translator.translate("alumite.waypoints.empty"))
                                .setBold(true).setTextAlign(0.5f, 0.5f).fullWidth().height(24));
                        list.addChild(new TextNode(() -> translator.translate("alumite.waypoints.empty_hint"))
                                .setColorResolver(UiTheme::textMuted).setTextAlign(0.5f, 0.5f).fullWidth().height(16));
                    }
                    contents.addChild(new ScrollHost(list, LIST_HEIGHT));
                })
                .center();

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
                    .setTitle(translator.translate("alumite.waypoints.remove_popup.title"))
                    .setDescription(translator.translate("alumite.waypoints.delete_popup.message", pendingDelete.getName()))
                    .setConfirmLabel(translator.translate("alumite.waypoints.remove"))
                    .setConfirmLabelColorResolver(UiTheme::danger)
                    .setOnCancel(() -> confirmDelete.set(null))
                    .setOnConfirm(() -> {
                        confirmDelete.set(null);
                        waypointRepository.delete(pendingDelete.getId());
                    }));
        }

        return root;
    }

    private CardNode waypointRow(Waypoint waypoint, UiState<Waypoint> confirmTeleport, UiState<Waypoint> confirmDelete) {
        CardNode waypointCard = new SurfaceCard().height(ROW_HEIGHT).fullWidth();
        waypointCard.setContents(row -> {
            row.rowGap(UiMetrics.SPACE_XS);
            row.left(UiMetrics.SPACE_MD).right((ROW_HEIGHT - ROW_BUTTON_HEIGHT) / 2);

            row.addChild(new RectNode()
                    .size(10, 10)
                    .setCornerRadius(5)
                    .setFillSupplier(() -> waypoint.getColor().getResolvedArgb())
                    .alignY(0.5f));
            row.addChild(new TextNode(() -> translator.translate("alumite.waypoints.distance_fmt", (int) Math.round(waypoint.distanceTo(playerView)))).width(40).alignY(0.5f));
            row.addChild(new TextNode(waypoint::getName).setColorResolver(theme -> waypoint.isVisible() ? theme.textPrimary() : theme.textMuted()).alignY(0.5f));
            row.addChild(new SpacerNode());

            row.addChild(new ButtonNode()
                    .setVariant(ButtonNode.ButtonVariant.GHOST)
                    .alignY(0.5f)
                    .height(ROW_BUTTON_HEIGHT)
                    .width(28)
                    .setLabel(() -> translator.translate(waypoint.isVisible() ? "alumite.waypoints.toggle.on" : "alumite.waypoints.toggle.off"))
                    .setOnPress(() -> {
                        waypoint.setVisible(!waypoint.isVisible());
                        waypointRepository.save();
                    }));
            row.addChild(rowButton("alumite.waypoints.teleport", () -> confirmTeleport.set(waypoint)));
            row.addChild(rowButton("alumite.waypoints.chat", () -> {
                playerActions.sendChat(translator.translate("alumite.waypoints.chat_message", waypoint.getName(), waypoint.blockX(), waypoint.blockY(), waypoint.blockZ()));
                screens.close(this);
            }));
            row.addChild(rowButton("alumite.waypoints.edit_action",
                    () -> screens.open(new CreateEditWaypointScreen(context, translator, waypointRepository, playerView, CreateEditWaypointScreen.Type.EDIT, waypoint))));
            row.addChild(rowButton("alumite.waypoints.remove", () -> confirmDelete.set(waypoint)));
        });
        return waypointCard;
    }

    private ButtonNode rowButton(String labelKey, Runnable onPress) {
        return new ButtonNode()
                .setVariant(ButtonNode.ButtonVariant.GHOST)
                .alignY(0.5f)
                .height(ROW_BUTTON_HEIGHT)
                .setLabel(translator.translate(labelKey))
                .setOnPress(onPress);
    }
}
