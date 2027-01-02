package cc.fascinated.fascinatedutils.platform.gui.text;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.StringDecomposer;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits literal text that holds legacy formatting codes, such as a section sign followed by a colour code, into runs of one
 * style each. The game's own decomposer reads the codes, so each run carries the style the game draws it with, and the codes
 * are not part of any run.
 */
public class LegacyCodeRuns {
    /**
     * Splits the text at every change of style the formatting codes make.
     *
     * @param content the literal text that may hold formatting codes
     * @return the runs in order, each a native line that keeps the style of its run
     */
    public List<MinecraftTextLine> split(String content) {
        List<Integer> codePoints = new ArrayList<>();
        List<Style> styles = new ArrayList<>();
        StringDecomposer.iterateFormatted(content, Style.EMPTY, (characterIndex, style, codePoint) -> {
            codePoints.add(codePoint);
            styles.add(style);
            return true;
        });
        List<MinecraftTextLine> runs = new ArrayList<>();
        int runStart = 0;
        for (int index = 1; index <= codePoints.size(); index++) {
            if (index < codePoints.size() && styles.get(index).equals(styles.get(runStart))) {
                continue;
            }
            StringBuilder runText = new StringBuilder();
            for (int runIndex = runStart; runIndex < index; runIndex++) {
                runText.appendCodePoint(codePoints.get(runIndex));
            }
            runs.add(new MinecraftTextLine(Component.literal(runText.toString()).setStyle(styles.get(runStart))));
            runStart = index;
        }
        return runs;
    }
}
