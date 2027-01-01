package cc.fascinated.fascinatedutils.gui.components;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.gui.core.state.UiState;
import cc.fascinated.fascinatedutils.gui.node.input.TextInputNode;
import cc.fascinated.fascinatedutils.gui.node.input.TextParser;
import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.input.text.TextInput;

/**
 * The search box shared by every list: a magnifier, a placeholder and text bound to a state. Escape clears the search
 * first; with nothing to clear it is left for the screen to handle.
 */
public class SearchInput extends TextInputNode<String> {
    private final UiState<String> search;

    /**
     * Creates a search box bound to a state.
     *
     * @param textInput the platform text input and clipboard
     * @param search the searched text, read when the box is composed and updated as the player types
     * @param placeholder the text shown while the box is empty
     */
    public SearchInput(TextInput textInput, UiState<String> search, String placeholder) {
        super(TextParser.STRING, textInput);
        this.search = search;
        setLeadingIcon(ModUiTextures.SEARCH.texture());
        setPlaceholder(placeholder);
        setOnChange(search::set);
        setValue(search.get());
    }

    @Override
    public boolean onKeyPress(UiEvent.KeyPress event) {
        if (event.key() == Key.ESCAPE && !search.get().isEmpty()) {
            setValue("");
            search.set("");
            return true;
        }
        return super.onKeyPress(event);
    }
}
