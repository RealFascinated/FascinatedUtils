package cc.fascinated.fascinatedutils.gui.screens.impl.settings.state;

import cc.fascinated.fascinatedutils.common.setting.Setting;
import cc.fascinated.fascinatedutils.gui.core.state.UiState;
import cc.fascinated.fascinatedutils.gui.core.state.UiStateStore;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab.SettingsTabType;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

import java.util.Set;
import java.util.UUID;

/**
 * Typed access to the settings shell's UI state, so every tab reads and writes the same keys.
 */
@RequiredArgsConstructor
public class SettingsState {

    private final UiStateStore store;
    private final @Nullable Module initialModule;
    private final SettingsTabType initialTab;

    public UiState<SettingsTabType> tab() {
        return store.state("tab", initialTab);
    }

    public UiState<Module> openModule() {
        return store.state("module", initialModule);
    }

    public UiState<Integer> revision() {
        return store.state("revision", 0);
    }

    public UiState<String> moduleSearch() {
        return store.state("modules.search", "");
    }

    public UiState<ModuleCategory> moduleFilter() {
        return store.state("modules.filter", (ModuleCategory) null);
    }

    public UiState<String> detailSearch() {
        return store.state("detail.search", "");
    }

    /**
     * Settings whose sub-settings the player has unfolded. Lives only as long as the screen.
     *
     * @return the expanded parent settings
     */
    public UiState<Set<Setting<?>>> expandedSettings() {
        return store.state("settings.expanded", Set.of());
    }

    public UiState<Boolean> moduleReset() {
        return store.state("module.reset", false);
    }

    public UiState<Boolean> settingsReset() {
        return store.state("settings.reset", false);
    }

    public UiState<Boolean> profileCreate() {
        return store.state("profile.create", false);
    }

    public UiState<UUID> profileRename() {
        return store.state("profile.rename", (UUID) null);
    }

    public UiState<UUID> profileDelete() {
        return store.state("profile.delete", (UUID) null);
    }

    public UiState<String> profileName() {
        return store.state("profile.name", "");
    }

    /**
     * Whether any profile popup is open.
     *
     * @return true while the create, rename or delete popup is shown
     */
    public boolean profilePopupOpen() {
        return profileCreate().get() || profileRename().get() != null || profileDelete().get() != null;
    }

    /**
     * Closes every profile popup.
     */
    public void closeProfilePopups() {
        profileCreate().set(false);
        profileRename().set(null);
        profileDelete().set(null);
    }
}
