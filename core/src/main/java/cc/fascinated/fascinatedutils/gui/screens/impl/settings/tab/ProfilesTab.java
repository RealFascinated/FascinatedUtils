package cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.components.IconSlot;
import cc.fascinated.fascinatedutils.gui.components.ScrollHost;
import cc.fascinated.fascinatedutils.gui.components.content.ListRow;
import cc.fascinated.fascinatedutils.gui.core.state.UiState;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.layout.node.SpacerNode;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.node.input.TextInputNode;
import cc.fascinated.fascinatedutils.gui.node.input.TextParser;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.ScrollColumnNode;
import cc.fascinated.fascinatedutils.gui.node.popup.ConfirmPopupNode;
import cc.fascinated.fascinatedutils.gui.node.popup.TextPromptPopupNode;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout.SettingsLayout;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.state.SettingsState;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.systems.config.ModConfig;
import cc.fascinated.fascinatedutils.systems.config.impl.profiles.Profile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

/**
 * The profile manager page: lists profiles and owns the create, rename and delete popups.
 */
@RequiredArgsConstructor
public class ProfilesTab implements SettingsTab {

    private static final String NAME_NODE_ID = "profile.name";
    // Holds the Use button and the Active label, so both line up down the list.
    private static final int STATUS_WIDTH = 52;

    private final SettingsTabContext context;
    private final Translator translator;

    @Override
    public void buildHeader(PositionedNode<?> header) {
        SettingsState state = context.getState();
        header.addChild(new TextNode(() -> translator.translate(SettingsTabType.PROFILES.getTitleKey())).setBold(true).setTextSize(TextSize.TITLE).alignY(0.5f));
        header.addChild(new SpacerNode());
        header.addChild(new ButtonNode(() -> translator.translate("alumite.setting.shell.new_profile_button"))
                .setLeftIcon(ModUiTextures.PLUS.texture())
                .setVariant(ButtonNode.ButtonVariant.PRIMARY)
                .height(SettingsLayout.CONTROL_HEIGHT)
                .setOnPress(() -> openNamePrompt(state.profileCreate()::set, "")));
    }

    @Override
    public void buildContents(PositionedNode<?> contents) {
        SettingsState state = context.getState();
        List<Profile> profiles = new ArrayList<>(ModConfig.profiles().listProfiles());
        profiles.sort((left, right) -> Boolean.compare(
                ModConfig.profiles().isDefaultProfile(right.getProfileId()), ModConfig.profiles().isDefaultProfile(left.getProfileId())));
        UUID activeId = ModConfig.profiles().getActiveProfileId().orElse(null);

        int listWidth = context.getLayout().getListWidth();
        int nameWidth = ListRow.remainingWidth(listWidth, STATUS_WIDTH, IconSlot.WIDTH, IconSlot.WIDTH);
        ScrollColumnNode list = new ScrollColumnNode().setGap(UiMetrics.LIST_ROW_GAP).setContentBottomPadding(SettingsLayout.CONTENT_PADDING_Y)
                .alwaysReserveScrollbar().persistScroll("profiles.list");
        for (Profile profile : profiles) {
            UUID profileId = profile.getProfileId();
            boolean active = profileId.equals(activeId);
            boolean isDefault = ModConfig.profiles().isDefaultProfile(profileId);
            ListRow profileRow = new ListRow();
            profileRow.fullWidth();
            profileRow.setItems(row -> {
                row.addChild(ListRow.name(profile::getProfileName, nameWidth));
                if (active) {
                    row.addChild(new TextNode(() -> translator.translate("alumite.setting.shell.profile_active"))
                            .setColorResolver(UiTheme::textMuted)
                            .width(STATUS_WIDTH).alignY(0.5f));
                }
                else {
                    row.addChild(new ButtonNode(() -> translator.translate("alumite.setting.shell.profile_use"))
                            .size(STATUS_WIDTH, UiMetrics.COMPACT_CONTROL_HEIGHT)
                            .alignY(0.5f)
                            .setOnPress(() -> {
                                if (ModConfig.profiles().switchActiveProfile(profileId)) {
                                    context.getRefresh().run();
                                }
                            }));
                }
                if (isDefault) {
                    // The default profile has no actions; the blanks keep its status in the same column.
                    row.addChild(new PositionedNode<>().width(IconSlot.WIDTH));
                    row.addChild(new PositionedNode<>().width(IconSlot.WIDTH));
                    return;
                }
                ButtonNode rename = new ButtonNode()
                        .setIconCenter(ModUiTextures.PENCIL.texture())
                        .setOnPress(() -> openNamePrompt(open -> state.profileRename().set(open ? profileId : null), profile.getProfileName()));
                rename.setTooltip(() -> translator.translate("alumite.setting.shell.profile_rename_tooltip"));
                row.addChild(new IconSlot(rename));
                ButtonNode delete = new ButtonNode()
                        .setIconCenter(ModUiTextures.TRASH.texture())
                        .setLabelColorResolver(UiTheme::danger)
                        .setOnPress(() -> state.profileDelete().set(profileId));
                delete.setTooltip(() -> translator.translate("alumite.setting.shell.profile_delete_button"));
                row.addChild(new IconSlot(delete));
            });
            list.addChild(profileRow);
        }
        contents.addChild(new ScrollHost(list, context.getLayout().getContentHeight()));
    }

    @Override
    public void addPopups(PositionedNode<?> root) {
        SettingsState state = context.getState();
        UiState<String> profileName = state.profileName();
        if (state.profileCreate().get()) {
            root.addChild(new TextPromptPopupNode(translator,
                    () -> translator.translate("alumite.setting.shell.profile_popup_title"),
                    nameInput(profileName),
                    () -> translator.translate("alumite.setting.shell.profile_popup_create"),
                    () -> profileName.get().isBlank() || ModConfig.profiles().profileNameExists(profileName.get()))
                    .setErrorSupplier(() -> !profileName.get().isBlank() && ModConfig.profiles().profileNameExists(profileName.get())
                            ? translator.translate("alumite.setting.shell.profile_name_error_duplicate_create") : null)
                    .setOnCancel(() -> state.profileCreate().set(false))
                    .setOnConfirm(() -> {
                        String requestedName = profileName.get().trim();
                        if (requestedName.isEmpty() || ModConfig.profiles().profileNameExists(requestedName)) {
                            return;
                        }
                        ModConfig.profiles().createProfile(requestedName);
                        state.profileCreate().set(false);
                        context.getRefresh().run();
                    }));
        }
        UUID renaming = state.profileRename().get();
        if (renaming != null) {
            root.addChild(new TextPromptPopupNode(translator,
                    () -> translator.translate("alumite.setting.shell.profile_rename_popup_title"),
                    nameInput(profileName),
                    () -> translator.translate("alumite.setting.shell.profile_rename_popup_confirm"),
                    () -> profileName.get().isBlank() || ModConfig.profiles().profileNameTakenByOtherProfile(profileName.get(), renaming))
                    .setErrorSupplier(() -> {
                        if (profileName.get().isBlank()) {
                            return translator.translate("alumite.setting.shell.profile_name_error_empty");
                        }
                        if (ModConfig.profiles().profileNameTakenByOtherProfile(profileName.get(), renaming)) {
                            return translator.translate("alumite.setting.shell.profile_name_error_duplicate_rename");
                        }
                        return null;
                    })
                    .setOnCancel(() -> state.profileRename().set(null))
                    .setOnConfirm(() -> {
                        if (ModConfig.profiles().renameProfile(renaming, profileName.get())) {
                            state.profileRename().set(null);
                            context.getRefresh().run();
                        }
                    }));
        }
        UUID deleting = state.profileDelete().get();
        if (deleting != null) {
            root.addChild(new ConfirmPopupNode(translator)
                    .setTitle(translator.translate("alumite.setting.shell.profile_delete_popup_title"))
                    .setDescription(translator.translate("alumite.setting.shell.profile_delete_popup_message", profileNameOf(deleting)))
                    .setConfirmLabel(translator.translate("alumite.setting.shell.profile_delete_button"))
                    .setDestructive()
                    .setOnCancel(() -> state.profileDelete().set(null))
                    .setOnConfirm(() -> {
                        ModConfig.profiles().deleteProfile(deleting);
                        state.profileDelete().set(null);
                        context.getRefresh().run();
                    }));
        }
    }

    private String profileNameOf(UUID profileId) {
        return ModConfig.profiles().listProfiles().stream()
                .filter(profile -> profile.getProfileId().equals(profileId))
                .map(Profile::getProfileName)
                .findFirst().orElse("");
    }

    private TextInputNode<String> nameInput(UiState<String> profileName) {
        TextInputNode<String> input = new TextInputNode<>(TextParser.STRING, context.getTextInput())
                .setPlaceholder(translator.translate("alumite.setting.shell.profile_name_placeholder"))
                .setOnChange(profileName::set)
                .setValue(profileName.get());
        input.setNodeId(NAME_NODE_ID);
        return input;
    }

    private void openNamePrompt(Consumer<Boolean> open, String initialName) {
        context.getState().profileName().set(initialName);
        context.getStateStore().requestFocus(NAME_NODE_ID);
        open.accept(true);
    }
}
