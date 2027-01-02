package cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab;

import cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout.SettingsLayout;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.state.SettingsState;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.input.text.TextInput;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.gui.components.ColorPickerController;
import cc.fascinated.fascinatedutils.gui.components.DropdownController;
import cc.fascinated.fascinatedutils.gui.core.state.UiStateStore;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleRestriction;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

/**
 * What the tabs of the settings shell share: state, geometry, the screen refresh hook, the color picker and the dropdown.
 */
@Getter
@RequiredArgsConstructor
public class SettingsTabContext {

    private final UiStateStore stateStore;
    private final SettingsState state;
    private final SettingsLayout layout;
    private final Runnable refresh;
    private final ColorPickerController colorPicker;
    private final DropdownController dropdown;
    private final Translator translator;
    private final TextInput textInput;
    private final TextService textService;

    /**
     * Explains why a module cannot be switched on.
     *
     * @param module the module to check
     * @return the restriction reason, or null when the module is not restricted
     */
    public @Nullable String restrictionReason(Module module) {
        ModuleRestriction restriction = module.findActiveRestriction();
        return restriction == null ? null : restriction.translatedReason(textService, translator);
    }
}
