package cc.fascinated.fascinatedutils.renderer.text.atlas;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Chooses the size of vanilla's font sheets. Text starts a new draw whenever the next glyph sits on another sheet, and
 * obfuscated text pulls in tens of thousands of glyphs, which vanilla spreads over dozens of 256px sheets. Putting a
 * font's overflow on large sheets keeps those glyphs together, so the glyph order and pixels stay as vanilla's.
 *
 * <p>The first sheet of a font keeps its vanilla size, as most fonts never need a second one. Glyphs are stitched on the
 * render thread only.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class GlyphSheetSizing {
    public static final GlyphSheetSizing INSTANCE = new GlyphSheetSizing();

    private static final int OVERFLOW_SHEET_SIZE = 2048;
    /**
     * Coloured glyphs take four bytes a pixel, so their sheets are smaller to use the same video memory.
     */
    private static final int COLORED_OVERFLOW_SHEET_SIZE = 1024;

    private int minimumSheetSize;

    /**
     * Records the font whose glyph is about to be stitched, so a sheet created for it gets the right size.
     *
     * @param hasSheets whether the font already has a sheet
     * @param colored   whether the glyph is coloured rather than grayscale
     */
    public void beginStitch(boolean hasSheets, boolean colored) {
        if (!hasSheets) {
            minimumSheetSize = 0;
        }
        else {
            minimumSheetSize = colored ? COLORED_OVERFLOW_SHEET_SIZE : OVERFLOW_SHEET_SIZE;
        }
    }

    /**
     * Returns the size of the sheet being created.
     *
     * @param vanillaSize the width and height vanilla gives the sheet
     * @return the width and height to create the sheet with
     */
    public int sheetSize(int vanillaSize) {
        return Math.max(vanillaSize, minimumSheetSize);
    }
}
