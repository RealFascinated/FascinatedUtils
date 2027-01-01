package cc.fascinated.fascinatedutils.systems.chat;

import cc.fascinated.fascinatedutils.platform.hud.HudAccess;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.chat.ChatModule;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.Optional;

/**
 * The chat search box of the chat screen: its creation and its link to the chat search. The chat screen mixin owns the
 * screen focus and input hooks and delegates the search itself here, so it is written once for every game version.
 */
public class ChatSearchScreenHooks {
    private static final int SEARCH_BOX_WIDTH = 150;
    private static final int SEARCH_BOX_HEIGHT = 14;
    private static final int SEARCH_BOX_BOTTOM_PADDING = 6;
    private static final int SEARCH_BOX_MAX_LENGTH = 64;

    /**
     * Creates the search box above the chat input, wired to the chat search. Returns null when the chat search setting is
     * off, so the screen gets no search box.
     *
     * @param font  the font the search box draws with
     * @param input the chat input the search box is placed above
     * @return the search box, or null when chat search is disabled
     */
    public EditBox createSearchBox(Font font, EditBox input) {
        Optional<ChatModule> moduleOptional = ModuleRegistry.INSTANCE.getModule(ChatModule.class);
        if (moduleOptional.isEmpty() || !moduleOptional.get().isEnabled() || !moduleOptional.get().getChatSearch().isEnabled()) {
            return null;
        }
        EditBox searchBox = new EditBox(font, input.getX(), input.getY() - SEARCH_BOX_HEIGHT - SEARCH_BOX_BOTTOM_PADDING, SEARCH_BOX_WIDTH, SEARCH_BOX_HEIGHT, Component.translatable("alumite.module.chat.search_hint"));
        searchBox.setHint(Component.translatable("alumite.module.chat.search_hint").withStyle(ChatFormatting.DARK_GRAY));
        searchBox.setMaxLength(SEARCH_BOX_MAX_LENGTH);
        searchBox.setValue(ChatSearch.INSTANCE.getQuery());
        searchBox.setResponder(query -> ChatSearch.INSTANCE.apply(HudAccess.chat(), query));
        return searchBox;
    }

    /**
     * Clears the chat search when the chat screen closes, so the filter does not outlive the search box.
     */
    public void clearSearch() {
        if (ChatSearch.INSTANCE.isActive()) {
            ChatSearch.INSTANCE.apply(HudAccess.chat(), "");
        }
    }
}
