package cc.fascinated.fascinatedutils.systems.modules.metadata;

import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import lombok.Getter;
import net.kyori.adventure.text.Component;

import java.util.function.BooleanSupplier;

/**
 * A condition that keeps a module switched off while it holds, together with the reason shown to the player.
 * Register one with {@link Module#addRestriction(ModuleRestriction)}; the module resumes once it stops holding.
 */
public class ModuleRestriction {

    private final BooleanSupplier violated;
    private final Component reason;
    @Getter
    private final boolean hidesModule;
    private int reasonGeneration;
    private String translatedReason;

    private ModuleRestriction(BooleanSupplier violated, Component reason, boolean hidesModule) {
        this.violated = violated;
        this.reason = reason;
        this.hidesModule = hidesModule;
    }

    /**
     * Resolves the text explaining the restriction for a plain-text UI control.
     *
     * @param textService lays out the reason so it can be read as plain text
     * @param translator the active translations for the UI
     * @return the reason in the active language
     */
    public String translatedReason(TextService textService, Translator translator) {
        int generation = translator.generation();
        if (translatedReason == null || generation != reasonGeneration) {
            translatedReason = textService.component(reason).plain();
            reasonGeneration = generation;
        }
        return translatedReason;
    }

    /**
     * Creates a restriction that keeps the module off while the condition holds.
     *
     * @param violated supplies true while the module must stay off
     * @param reason   explains to the player why the module cannot run
     * @return the restriction
     */
    public static ModuleRestriction when(BooleanSupplier violated, Component reason) {
        return new ModuleRestriction(violated, reason, false);
    }

    /**
     * Restricts a module to single player. Outside of a world the restriction does not apply.
     *
     * @return the restriction
     */
    public static ModuleRestriction singleplayerOnly(ClientView clientView) {
        return when(() -> clientView.inWorld() && !clientView.isSingleplayer(),
                Component.translatable("alumite.module.restriction.singleplayer_only"));
    }

    /**
     * Restricts a module to multiplayer. Outside of a world the restriction does not apply.
     *
     * @return the restriction
     */
    public static ModuleRestriction multiplayerOnly(ClientView clientView) {
        return when(() -> clientView.inWorld() && clientView.isSingleplayer(),
                Component.translatable("alumite.module.restriction.multiplayer_only"));
    }

    /**
     * Restricts a module to one server. The module is hidden from the settings screen while elsewhere.
     *
     * @param serverName  display name of the server
     * @param onServer    supplies true while connected to that server
     * @return the restriction
     */
    public static ModuleRestriction serverOnly(String serverName, BooleanSupplier onServer) {
        return new ModuleRestriction(() -> !onServer.getAsBoolean(),
                Component.translatable("alumite.module.restriction.server_only", Component.text(serverName)), true);
    }

    /**
     * Whether the module must currently stay off because of this restriction.
     *
     * @return true while the restriction holds
     */
    public boolean isViolated() {
        return violated.getAsBoolean();
    }
}
