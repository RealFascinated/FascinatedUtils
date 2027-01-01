package cc.fascinated.fascinatedutils.systems.modules.impl.armor.hud;

import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.common.color.Colors;
import cc.fascinated.fascinatedutils.common.color.TpsColors;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.RichTextNode;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.ColumnNode;
import cc.fascinated.fascinatedutils.gui.node.display.media.ItemStackNode;
import cc.fascinated.fascinatedutils.platform.gui.item.ItemIcon;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.RowNode;
import cc.fascinated.fascinatedutils.platform.hud.status.EquipmentView;
import cc.fascinated.fascinatedutils.platform.hud.HudInputSignature;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudComposeContext;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import cc.fascinated.fascinatedutils.systems.hud.anchor.HudAnchorLayout;
import cc.fascinated.fascinatedutils.systems.modules.impl.armor.ArmorModule;
import org.jspecify.annotations.Nullable;

import java.util.List;

public class ArmorHudPanel extends HudPanel {

    private final EquipmentView equipmentView;
    private static final int OFF_HAND_ROW_INDEX = 4;
    private static final int MAIN_HAND_ROW_INDEX = 5;
    private static final int ICON_GAP_PX = 2;
    private static final int ICON_TEXT_GAP_PX = 4;

    private final ArmorModule armorModule;

    public ArmorHudPanel(ArmorModule armorModule, TextService textService, EquipmentView equipmentView) {
        super(armorModule, textService, "armor_hud", 0f);
        this.equipmentView = equipmentView;
        this.armorModule = armorModule;
    }

    @Override
    protected void hashInputs(HudInputSignature signature) {
        signature.add(armorModule.armorHudShowOffHandBesideMainHand()).add(armorModule.armorHudHideUnbreakableDurability())
                .add(armorModule.armorHudShowTotalInventoryCount()).add(armorModule.armorHudColorArmorDurability())
                .add(armorModule.armorHudColorOffHandDurability()).add(armorModule.armorHudColorMainHandDurability());
        for (int rowIndex = 0; rowIndex < ArmorModule.ARMOR_HUD_ROW_COUNT; rowIndex++) {
            signature.add(isSlotRowShown(rowIndex));
        }
        equipmentView.hashInto(signature);
    }

    @Override
    protected @Nullable UiNode compose(HudComposeContext context) {
        List<EquipmentView.Row> equipment = equipmentView.read();
        boolean hasVisibleEquippedStack = hasAnyVisibleEquippedStack(equipment);
        boolean showEditorPreview = context.editorMode() && !hasVisibleEquippedStack;
        if (!showEditorPreview && !hasVisibleEquippedStack) {
            return null;
        }
        if (showEditorPreview) {
            equipment = equipmentView.readPreview();
        }

        boolean alignRight = context.contentAlignment() == 1f;
        float alignment = alignRight ? 1f : 0f;
        ColumnNode column = new ColumnNode(Math.round(HudAnchorLayout.LINE_GAP_PX)).alignX(alignment);
        boolean combineHandRows = shouldCombineHandRows(equipment);
        for (int rowIndex = 0; rowIndex < ArmorModule.ARMOR_HUD_ROW_COUNT; rowIndex++) {
            if (!isSlotRowShown(rowIndex) || combineHandRows && rowIndex == OFF_HAND_ROW_INDEX) {
                continue;
            }

            EquipmentView.Row sourceRow = equipment.get(rowIndex);
            if (sourceRow.empty()) {
                continue;
            }

            ItemIcon displayIcon = displayIcon(sourceRow);
            if (combineHandRows && rowIndex == MAIN_HAND_ROW_INDEX) {
                EquipmentView.Row offHandSourceRow = equipment.get(OFF_HAND_ROW_INDEX);
                column.addChild(itemRow(context, alignRight, List.of(displayIcon(offHandSourceRow), displayIcon), combinedHandDurabilityText(offHandSourceRow, sourceRow)));
                continue;
            }

            column.addChild(itemRow(context, alignRight, List.of(displayIcon), durabilityOnlyText(sourceRow, shouldColorRow(rowIndex))));
        }
        return column.childrenView().isEmpty() ? null : column;
    }

    /**
     * One row: the icons side by side and the durability text, icons first unless the panel hangs from the right.
     */
    private static RowNode itemRow(HudComposeContext context, boolean alignRight, List<ItemIcon> icons, String text) {
        RowNode iconRow = new RowNode(ICON_GAP_PX).alignY(0.5f);
        for (ItemIcon icon : icons) {
            iconRow.addChild(new ItemStackNode(icon));
        }
        // Blank text must not reserve the gap between icon and text.
        RichTextNode textNode = text.isBlank() ? null : context.text(text).alignY(0.5f);
        RowNode row = new RowNode(0).alignX(alignRight ? 1f : 0f);
        if (alignRight) {
            row.addChild(textNode);
            row.addChild(textNode == null ? iconRow : iconRow.left(ICON_TEXT_GAP_PX));
        }
        else {
            row.addChild(iconRow);
            row.addChild(textNode == null ? null : textNode.left(ICON_TEXT_GAP_PX));
        }
        return row;
    }

    /**
     * The icon to draw for a row: its inventory total when that option is on and the item has one.
     *
     * @param row the equipment row
     * @return the icon to draw
     */
    private ItemIcon displayIcon(EquipmentView.Row row) {
        return armorModule.armorHudShowTotalInventoryCount() ? row.totalIcon() : row.icon();
    }

    private boolean shouldColorRow(int rowIndex) {
        if (rowIndex < OFF_HAND_ROW_INDEX) {
            return armorModule.armorHudColorArmorDurability();
        }
        if (rowIndex == OFF_HAND_ROW_INDEX) {
            return armorModule.armorHudColorOffHandDurability();
        }
        return armorModule.armorHudColorMainHandDurability();
    }

    private String combinedHandDurabilityText(EquipmentView.Row offHandRow, EquipmentView.Row mainHandRow) {
        String offHandText = durabilityOnlyText(offHandRow, armorModule.armorHudColorOffHandDurability());
        String mainHandText = durabilityOnlyText(mainHandRow, armorModule.armorHudColorMainHandDurability());
        if (offHandText.isBlank()) {
            return mainHandText;
        }
        if (mainHandText.isBlank()) {
            return offHandText;
        }
        return offHandText + " <white>|</white> " + mainHandText;
    }

    private boolean shouldCombineHandRows(List<EquipmentView.Row> equipment) {
        if (!armorModule.armorHudShowOffHandBesideMainHand() || !isSlotRowShown(OFF_HAND_ROW_INDEX) || !isSlotRowShown(MAIN_HAND_ROW_INDEX)) {
            return false;
        }
        return !equipment.get(OFF_HAND_ROW_INDEX).empty() && !equipment.get(MAIN_HAND_ROW_INDEX).empty();
    }

    private String durabilityOnlyText(EquipmentView.Row row, boolean useColor) {
        if (row.empty() || row.maxDurability() <= 0) {
            return "";
        }
        if (armorModule.armorHudHideUnbreakableDurability() && row.unbreakable()) {
            return "";
        }
        int durability = row.durability();
        if (useColor) {
            float percent = (float) durability / row.maxDurability();
            String colorHex = Colors.rgbHex(TpsColors.getTpsColor(percent * 20f));
            return "<color:" + colorHex + ">" + durability + "</color>";
        }
        return "<white>" + durability + "</white>";
    }

    private boolean isSlotRowShown(int rowIndex) {
        return armorModule.armorHudSlotRowEnabled(rowIndex);
    }

    private boolean hasAnyVisibleEquippedStack(List<EquipmentView.Row> equipment) {
        for (int rowIndex = 0; rowIndex < ArmorModule.ARMOR_HUD_ROW_COUNT; rowIndex++) {
            if (isSlotRowShown(rowIndex) && !equipment.get(rowIndex).empty()) {
                return true;
            }
        }
        return false;
    }
}
