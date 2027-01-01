package cc.fascinated.fascinatedutils.gui.screens.impl.waypoint;

import cc.fascinated.fascinatedutils.platform.client.player.PlayerView;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.common.color.Colors;
import cc.fascinated.fascinatedutils.common.color.SettingColor;
import cc.fascinated.fascinatedutils.gui.components.IconGhostButton;
import cc.fascinated.fascinatedutils.gui.components.ColorPickerController;
import cc.fascinated.fascinatedutils.gui.components.PanelCard;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.layout.node.SpacerNode;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.core.state.UiState;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.display.panel.CardNode;
import cc.fascinated.fascinatedutils.gui.node.display.RectNode;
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
import cc.fascinated.fascinatedutils.systems.waypoint.WaypointType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

/**
 * Form for creating a waypoint at the player's position or editing an existing one. Escape and the back button return
 * to the screen that opened the form.
 */
public class CreateEditWaypointScreen extends UiScreen {
    private final Translator translator;
    private final WaypointRepository waypointRepository;

    private static final int WIDTH = 500;
    private static final int CONTENT_PADDING = UiMetrics.SPACE_MD;
    private static final int FIELD_GAP = UiMetrics.SPACE_SM;
    private static final int LABEL_HEIGHT = 12;
    private static final int INPUT_HEIGHT = UiMetrics.CONTROL_HEIGHT;
    private static final int SWATCH_SIZE = 12;
    private static final int FIELD_HEIGHT = LABEL_HEIGHT + UiMetrics.SPACE_XS + INPUT_HEIGHT;
    private static final int HEIGHT = 2 * UiMetrics.HEADER_HEIGHT + 2 * CONTENT_PADDING + 2 * FIELD_HEIGHT + FIELD_GAP;
    private static final int INNER_WIDTH = WIDTH - 2 * CONTENT_PADDING;
    private static final int COLUMN_WIDTH = (INNER_WIDTH - 3 * FIELD_GAP) / 4;
    private static final int MAX_NAME_LENGTH = 32;

    private final PlayerView playerView;
    private final Type type;
    private final Waypoint editWaypoint;
    private final String initialName;
    private final double initialX;
    private final double initialY;
    private final double initialZ;
    private final SettingColor initialColor;
    private final ColorPickerController colorPicker;

    /**
     * Creates the form; escape and the back button return to the screen that opened it.
     *
     * @param context the shared screen services
     * @param translator the active translations for the UI
     * @param playerView reads the player's position and world height for the form
     * @param type     whether a waypoint is created or edited
     * @param waypoint the waypoint to edit, ignored when creating
     */
    public CreateEditWaypointScreen(ScreenContext context, Translator translator, WaypointRepository waypointRepository, PlayerView playerView, Type type, @Nullable Waypoint waypoint) {
        super(context);
        this.translator = translator;
        this.waypointRepository = waypointRepository;
        this.playerView = playerView;
        this.colorPicker = new ColorPickerController(translator, textInput, stateStore, "waypoint.colorpicker.open");
        this.type = type;
        this.editWaypoint = waypoint;
        if (type == Type.CREATE || waypoint == null) {
            this.initialName = "";
            this.initialX = playerView.present() ? Math.floor(playerView.x()) : 0;
            this.initialY = playerView.present() ? Math.floor(playerView.y()) : 0;
            this.initialZ = playerView.present() ? Math.floor(playerView.z()) : 0;
            this.initialColor = new SettingColor();
            this.initialColor.random(); // New waypoints start with a random color so they are distinguishable by default
        }
        else {
            this.initialName = waypoint.getName();
            this.initialX = waypoint.getX();
            this.initialY = waypoint.getY();
            this.initialZ = waypoint.getZ();
            this.initialColor = waypoint.getColor().copy();
        }
    }

    @Override
    public String titleKey() {
        return type.getTitleKey();
    }

    @Override
    public boolean retainsPreviousScreen() {
        return playerView.present();
    }

    @Override
    public void tick() {
        if (!playerView.present()) {
            screens.close(this);
        }
    }

    @Override
    public void onEscape(Screens screens) {
        if (colorPicker.isOpen()) {
            colorPicker.close();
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
        int minY = playerView.worldMinY();
        int maxY = playerView.worldMaxY();

        UiState<String> nameState = stateStore.state("waypoint.create.name", initialName);
        UiState<Double> xState = stateStore.state("waypoint.create.x", initialX);
        UiState<Double> yState = stateStore.state("waypoint.create.y", initialY);
        UiState<Double> zState = stateStore.state("waypoint.create.z", initialZ);
        UiState<SettingColor> colorState = stateStore.state("waypoint.create.color", initialColor);

        TextInputNode<String> nameInput = new TextInputNode<>(TextParser.STRING, textInput).setMaxLength(MAX_NAME_LENGTH).setOnChange(nameState::set).setValue(nameState.get());
        TextInputNode<Double> xInput = new TextInputNode<>(TextParser.DOUBLE, textInput).setOnChange(xState::set).setValue(xState.get());
        TextInputNode<Double> yInput = new TextInputNode<>(TextParser.DOUBLE, textInput).setOnChange(yState::set).setValue(yState.get());
        TextInputNode<Double> zInput = new TextInputNode<>(TextParser.DOUBLE, textInput).setOnChange(zState::set).setValue(zState.get());

        PositionedNode<?> colorRow = new PositionedNode<>().fullWidth().height(INPUT_HEIGHT);
        colorRow.addChild(new RectNode()
                .size(SWATCH_SIZE, SWATCH_SIZE)
                .setCornerRadius(3)
                .setFillSupplier(() -> colorState.get().getResolvedArgb())
                .setBorderResolver(theme -> theme.inputBorder())
                .alignY(0.5f));
        colorRow.addChild(new ButtonNode()
                .setLabel(() -> Colors.rgbHex(colorState.get().getPackedArgb()))
                .left(SWATCH_SIZE + UiMetrics.SPACE_XS)
                .right(0)
                .setOnPress(() -> colorPicker.open(colorState.get(), colorState::set)));

        CardNode card = new PanelCard()
                .setTitleHeader(() -> translator.translate(type.getTitleKey()),
                        header -> header.addChild(new IconGhostButton(translator, ModUiTextures.BACK, "alumite.common.back", this::returnToParent)))
                .width(WIDTH)
                .height(HEIGHT)
                .setContents(content -> {
                    content.margin(CONTENT_PADDING);
                    content.columnGap(FIELD_GAP);

                    content.addChild(field("alumite.waypoints.create.name", nameInput, INNER_WIDTH));
                    PositionedNode<?> coordinateRow = new PositionedNode<>().fullWidth().height(FIELD_HEIGHT).rowGap(FIELD_GAP);
                    coordinateRow.addChild(field("alumite.waypoints.coord.x", xInput, COLUMN_WIDTH));
                    coordinateRow.addChild(field("alumite.waypoints.coord.y", yInput, COLUMN_WIDTH));
                    coordinateRow.addChild(field("alumite.waypoints.coord.z", zInput, COLUMN_WIDTH));
                    coordinateRow.addChild(field("alumite.waypoints.color", colorRow, COLUMN_WIDTH));
                    content.addChild(coordinateRow);
                })
                .setFooter(footer -> {
                    footer.right(UiMetrics.SPACE_XS);
                    footer.addChild(new TextNode(() -> validationMessage(nameState.get(), xState.get(), yState.get(), zState.get(), minY, maxY))
                            .setColorResolver(UiTheme::danger)
                            .alignY(0.5f));
                    footer.addChild(new SpacerNode());
                    footer.addChild(new ButtonNode()
                            .setLeftIcon(ModUiTextures.SAVE.texture())
                            .setLabel(translator.translate("alumite.waypoints.save"))
                            .setVariant(ButtonNode.ButtonVariant.PRIMARY)
                            .setDisabled(() -> !isSavable(nameState.get(), xState.get(), zState.get()))
                            .setOnPress(() -> save(nameState.get().trim(), xState.get(), Math.clamp(yState.get(), minY, maxY), zState.get(), colorState.get())));
                })
                .center();

        PositionedNode<?> root = new PositionedNode<>().full();
        root.addChild(card);
        UiNode colorPickerPopup = colorPicker.popupOrNull();
        if (colorPickerPopup != null) {
            root.addChild(colorPickerPopup);
        }
        return root;
    }

    private void returnToParent() {
        screens.close(this);
    }

    private void save(String name, double x, double y, double z, SettingColor color) {
        if (type == Type.CREATE || editWaypoint == null) {
            AssetId dimensionId = playerView.dimension();
            waypointRepository.create(name, WaypointType.NORMAL, x, y, z, dimensionId.namespace() + ":" + dimensionId.path(), color);
        }
        else {
            editWaypoint.setName(name);
            editWaypoint.setX(x);
            editWaypoint.setY(y);
            editWaypoint.setZ(z);
            editWaypoint.setColor(color.copy());
            waypointRepository.save();
        }
        returnToParent();
    }

    private static boolean isSavable(String name, double x, double z) {
        return !name.isBlank() && Double.isFinite(x) && Double.isFinite(z);
    }

    private String validationMessage(String name, double x, double y, double z, int minY, int maxY) {
        if (name.isBlank()) {
            return translator.translate("alumite.waypoints.error.name_required");
        }
        if (!Double.isFinite(x) || !Double.isFinite(z)) {
            return translator.translate("alumite.waypoints.error.coordinates");
        }
        if (y < minY || y > maxY) {
            return translator.translate("alumite.waypoints.error.y_range", minY, maxY);
        }
        return "";
    }

    private PositionedNode<?> field(String labelKey, PositionedNode<?> control, int width) {
        PositionedNode<?> column = new PositionedNode<>().width(width).height(FIELD_HEIGHT).columnGap(UiMetrics.SPACE_XS);
        column.addChild(new TextNode(() -> translator.translate(labelKey))
                .setColorResolver(UiTheme::textMuted)
                .setTextAlign(0f, 0.5f)
                .fullWidth().height(LABEL_HEIGHT));
        control.fullWidth().height(INPUT_HEIGHT);
        column.addChild(control);
        return column;
    }

    @Getter
    @AllArgsConstructor
    public enum Type {
        CREATE("alumite.waypoints.create.title"),
        EDIT("alumite.waypoints.edit.title");

        private final String titleKey;
    }
}
