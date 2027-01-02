package cc.fascinated.fascinatedutils.platform.gui.text;

import net.kyori.adventure.platform.modcommon.MinecraftClientAudiences;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.minecraft.ChatFormatting;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Converts Alumite's Adventure components at the boundary with the native renderer, and runs translations on game-authored
 * text. Every screen that shows translated text uses {@link #translate}, so the conversion is written once. Legacy formatting
 * codes in literal text are turned into styles before a translation, the way the game draws them, so a translation never
 * receives the codes.
 */
public class AdventureText {
    /**
     * Splits literal text that holds legacy formatting codes into runs of one style each.
     */
    private static final LegacyCodeRuns LEGACY_CODE_RUNS = new LegacyCodeRuns();

    /**
     * Lays out a mod-authored component when its content is built.
     *
     * @param component the mod-authored text
     * @return the line ready for native drawing
     */
    public static TextLine line(Component component) {
        return new MinecraftTextLine(MinecraftClientAudiences.of().asNative(component));
    }

    /**
     * Translates a game-authored line. Its legacy formatting codes are turned into styles first, then the translation is
     * applied to the Adventure form of the text.
     *
     * @param original    the line the game sent
     * @param translation the translation of an Adventure component, which returns the same instance when nothing changed
     * @return the line to show, which is {@code original} itself when the translation changed nothing
     */
    public static TextLine translate(TextLine original, UnaryOperator<Component> translation) {
        Component expanded = expandNode(adventureOf(original));
        Component translated = translation.apply(expanded);
        return translated == expanded ? original : line(translated);
    }

    /**
     * Turns the legacy formatting codes of a game-authored line into styles, so the text holds no codes. The game draws the codes
     * as styles too, so the result reads the same.
     *
     * @param original the line the game sent
     * @return the line without codes in its text, which is {@code original} itself when it holds none
     */
    public static TextLine expandLegacyCodes(TextLine original) {
        Component adventure = adventureOf(original);
        Component expanded = expandNode(adventure);
        return expanded == adventure ? original : line(expanded);
    }

    /**
     * Converts a game-authored line to Adventure form.
     *
     * @param original the line to convert, which must hold native contents
     * @return the Adventure component of the line's contents
     */
    private static Component adventureOf(TextLine original) {
        return MinecraftClientAudiences.of().asAdventure(((MinecraftTextLine) original).getContents());
    }

    /**
     * Expands the legacy formatting codes of every literal node of an Adventure tree, keeping the nodes that hold none.
     *
     * @param node the Adventure component that may hold formatting codes
     * @return the component with its codes turned into styles, which is the input when nothing changed
     */
    private static Component expandNode(Component node) {
        if (!(node instanceof TextComponent textComponent)) {
            return node;
        }
        List<Component> children = node.children();
        List<Component> expandedChildren = new ArrayList<>(children.size());
        boolean childrenChanged = false;
        for (Component child : children) {
            Component expandedChild = expandNode(child);
            childrenChanged |= expandedChild != child;
            expandedChildren.add(expandedChild);
        }
        String content = textComponent.content();
        boolean hasCodes = content.indexOf(ChatFormatting.PREFIX_CODE) >= 0;
        if (!hasCodes && !childrenChanged) {
            return node;
        }
        if (!hasCodes) {
            return node.children(expandedChildren);
        }
        // The node's own text is replaced by its runs, which come first and inherit the node's style.
        List<Component> runs = new ArrayList<>();
        for (MinecraftTextLine run : LEGACY_CODE_RUNS.split(content)) {
            runs.add(adventureOf(run));
        }
        expandedChildren.addAll(0, runs);
        return Component.text("", node.style()).children(expandedChildren);
    }
}
