package cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab;

import cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout.SettingSectionsBuilder;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout.SettingsLayout;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import cc.fascinated.fascinatedutils.common.setting.Setting;
import cc.fascinated.fascinatedutils.common.setting.SettingCategoryGrouper;
import cc.fascinated.fascinatedutils.gui.components.ScrollHost;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.layout.node.SpacerNode;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.ScrollColumnNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import cc.fascinated.fascinatedutils.systems.config.ModConfig;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * The global settings page: every registered setting outside of modules.
 */
@RequiredArgsConstructor
public class GlobalSettingsTab implements SettingsTab {

    private final SettingsTabContext context;
    private final Translator translator;
    private final Settings settings;

    @Override
    public void buildHeader(PositionedNode<?> header) {
        header.addChild(new TextNode(() -> translator.translate(SettingsTabType.SETTINGS.getTitleKey())).setBold(true).setTextSize(TextSize.TITLE).alignY(0.5f));
        header.addChild(new SpacerNode());
    }

    @Override
    public void buildContents(PositionedNode<?> contents) {
        List<Setting<?>> allSettings = settings.getSettings().stream()
                .filter(setting -> setting != settings.getModuleSort())
                .toList();
        Runnable save = () -> ModConfig.config().save();
        SettingSectionsBuilder sections = new SettingSectionsBuilder(translator, save, context.getRefresh(),
                setting -> context.getColorPicker().open(setting.getValue(), newColor -> {
                    setting.setValue(newColor);
                    save.run();
                }),
                context.getState().expandedSettings(), "");
        PositionedNode<?> sectionsNode = sections.build(
                SettingCategoryGrouper.topLevelInRegistrationOrder(allSettings),
                SettingCategoryGrouper.categoriesInRegistrationOrder(allSettings));

        ScrollColumnNode list = new ScrollColumnNode().setGap(SettingsLayout.CELL_GAP_Y)
                .setContentBottomPadding(SettingsLayout.CONTENT_PADDING_Y)
                .alwaysReserveScrollbar()
                .persistScroll("settings.registry");
        list.addChild(sectionsNode);
        contents.addChild(new ScrollHost(list, context.getLayout().getContentHeight()));
    }
}
