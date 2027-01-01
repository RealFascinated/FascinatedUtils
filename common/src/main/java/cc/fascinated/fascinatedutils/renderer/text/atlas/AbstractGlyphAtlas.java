package cc.fascinated.fascinatedutils.renderer.text.atlas;

import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.renderer.state.GlyphRunRenderState;
import cc.fascinated.fascinatedutils.renderer.AbstractMeshRenderer;
import com.mojang.blaze3d.platform.NativeImage;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTTPackContext;
import org.lwjgl.stb.STBTTPackedchar;
import org.lwjgl.stb.STBTTAlignedQuad;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * A TrueType font rasterized with stb_truetype for each size it is shown at and drawn as quads on the framebuffer's pixel
 * grid. One texture row is one framebuffer row, baselines sit on whole pixels, and each size is nudged vertically so the
 * lowercase letters end on a whole pixel too. Shrinking one large atlas instead skips texels and leaves strokes uneven.
 *
 * <p>Measuring uses the font's own metrics, so text takes the same logical width at every size. Each version's
 * {@code GlyphAtlas} extends this class and implements {@link #uploadAtlas} with its own texture type.
 */
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
@Slf4j
public abstract class AbstractGlyphAtlas {
    /**
     * Height of one GUI font line, in logical pixels. Larger than the glyph em so accents and descenders have room.
     */
    public static final int LINE_HEIGHT = 16;
    /**
     * Distance from the layout line top down to the text baseline, in logical pixels.
     */
    public static final float BASELINE_OFFSET = 13f;
    /**
     * Scale that takes the vanilla font sequence up to the GUI font size when the atlas cannot draw a string.
     */
    public static final float VANILLA_FALLBACK_SCALE = 1.5f;
    private static final int MIN_SHEET_SIZE = 256;
    private static final int MAX_SHEET_SIZE = 4096;
    private static final float EM_LOGICAL_PX = 14.4f;
    /**
     * Sizes closer than one step share a sheet, so odd window sizes do not each bake their own.
     */
    private static final int SIZE_STEPS_PER_PX = 4;
    /**
     * Extra horizontal resolution, which lets glyphs sit between pixels so letter spacing stays even.
     */
    private static final int HORIZONTAL_OVERSAMPLE = 3;
    private static final double COVERAGE_GAMMA = 0.8;
    /**
     * First code point and length of each baked range: ASCII, Latin-1, and dashes, quotes, bullet and ellipsis.
     */
    private static final int[][] RANGES = {{32, 95}, {160, 96}, {0x2013, 20}};
    private static final int GLYPH_TABLE_SIZE = 0x2027;

    private final String resourcePath;
    private final float[] advances = new float[GLYPH_TABLE_SIZE];
    private final boolean[] supported = new boolean[GLYPH_TABLE_SIZE];
    private final Map<Integer, Sheet> sheets = new HashMap<>();
    /**
     * The font file, kept in native memory because further sizes are baked from it later.
     */
    @Nullable
    private ByteBuffer fontBuffer;
    private float xHeightPerEm;
    private boolean failed;

    /**
     * Whether every character of the text has a glyph; callers fall back to the vanilla font otherwise.
     *
     * @param text the text to check
     * @return true when the atlas can measure and draw the whole string
     */
    public boolean canRender(String text) {
        ensureLoaded();
        if (failed) {
            return false;
        }
        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            if (character >= GLYPH_TABLE_SIZE || !supported[character]) {
                return false;
            }
        }
        return true;
    }

    /**
     * Measures the text in logical pixels. Only valid when {@link #canRender} returned true.
     *
     * @param text the text to measure
     * @return the advance width in logical pixels
     */
    public float measure(String text) {
        float width = 0f;
        for (int index = 0; index < text.length(); index++) {
            width += advances[text.charAt(index)];
        }
        return width;
    }

    /**
     * Submits the text as one glyph run. Only valid when {@link #canRender} returned true. The origin and the baseline are
     * rounded to whole framebuffer pixels; glyph advances stay fractional.
     *
     * @param mesh      renderer that receives the glyph run
     * @param text      text to draw
     * @param originX   left origin in logical pixels
     * @param lineTopY  layout line top in logical pixels
     * @param colorArgb final packed ARGB color
     */
    public void draw(AbstractMeshRenderer mesh, String text, float originX, float lineTopY, int colorArgb) {
        Matrix3x2f pose = mesh.pose();
        int guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        float scaleX = pose.m00() * guiScale;
        float scaleY = pose.m11() * guiScale;
        if (scaleX <= 0f || scaleY <= 0f) {
            return;
        }
        float translateX = pose.m20() * guiScale;
        float translateY = pose.m21() * guiScale;
        Sheet sheet = sheets.computeIfAbsent(Math.max(SIZE_STEPS_PER_PX, Math.round(EM_LOGICAL_PX * scaleY * SIZE_STEPS_PER_PX)), this::bake);

        float[] quads = new float[text.length() * GlyphRunRenderState.FLOATS_PER_GLYPH];
        int glyphCount = 0;
        float penX = Math.round(originX * scaleX + translateX);
        float baselineY = Math.round((lineTopY + BASELINE_OFFSET) * scaleY + translateY);
        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            Glyph glyph = sheet.glyphs[character];
            if (glyph.visible) {
                int base = glyphCount * GlyphRunRenderState.FLOATS_PER_GLYPH;
                quads[base] = (penX + glyph.x0 - translateX) / scaleX;
                quads[base + 1] = (baselineY + glyph.y0 - translateY) / scaleY;
                quads[base + 2] = (penX + glyph.x1 - translateX) / scaleX;
                quads[base + 3] = (baselineY + glyph.y1 - translateY) / scaleY;
                quads[base + 4] = glyph.u0;
                quads[base + 5] = glyph.v0;
                quads[base + 6] = glyph.u1;
                quads[base + 7] = glyph.v1;
                glyphCount++;
            }
            penX += advances[character] * scaleX;
        }
        if (glyphCount > 0) {
            mesh.glyphRun(sheet.textureSetup, quads, glyphCount, colorArgb);
        }
    }

    /**
     * Uploads baked coverage pixels as a GPU texture and returns the setup that samples it linearly. Called once per text
     * size; the version keeps whatever objects own the GPU textures alive.
     *
     * @param label the debug label of the GPU texture
     * @param image the baked pixels; the implementation takes ownership and must close or hand off the image
     * @return the texture setup the glyph run is drawn with
     */
    protected abstract TextureSetup uploadAtlas(Supplier<String> label, NativeImage image);

    private void ensureLoaded() {
        if (fontBuffer != null || failed) {
            return;
        }
        try {
            load();
        }
        catch (IOException | RuntimeException exception) {
            log.error("Failed to load font {}", resourcePath, exception);
            failed = true;
        }
    }

    private void load() throws IOException {
        byte[] fontBytes;
        Identifier fontId = Identifier.fromNamespaceAndPath(BuildInfo.MOD_ID, resourcePath);
        try (InputStream stream = Minecraft.getInstance().getResourceManager().open(fontId)) {
            fontBytes = stream.readAllBytes();
        }
        ByteBuffer buffer = MemoryUtil.memAlloc(fontBytes.length);
        buffer.put(fontBytes).flip();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            STBTTFontinfo fontInfo = STBTTFontinfo.malloc(stack);
            if (!STBTruetype.stbtt_InitFont(fontInfo, buffer)) {
                MemoryUtil.memFree(buffer);
                throw new IllegalStateException("stbtt_InitFont failed");
            }
            float unitsToEm = STBTruetype.stbtt_ScaleForMappingEmToPixels(fontInfo, 1f);
            IntBuffer advance = stack.mallocInt(1);
            IntBuffer bearing = stack.mallocInt(1);
            for (int[] range : RANGES) {
                for (int codePoint = range[0]; codePoint < range[0] + range[1]; codePoint++) {
                    STBTruetype.stbtt_GetCodepointHMetrics(fontInfo, codePoint, advance, bearing);
                    advances[codePoint] = advance.get(0) * unitsToEm * EM_LOGICAL_PX;
                    supported[codePoint] = true;
                }
            }
            IntBuffer top = stack.mallocInt(1);
            STBTruetype.stbtt_GetCodepointBox(fontInfo, 'x', null, null, null, top);
            xHeightPerEm = top.get(0) * unitsToEm;
        }
        fontBuffer = buffer;
    }

    private Sheet bake(int sizeSteps) {
        float emPixels = (float) sizeSteps / SIZE_STEPS_PER_PX;
        // Bake at the size whose lowercase letters are a whole number of pixels tall, then undo the change in width.
        float bakedEmPixels = Math.max(1, Math.round(emPixels * xHeightPerEm)) / xHeightPerEm;
        float widthCorrection = emPixels / bakedEmPixels;
        for (int sheetSize = MIN_SHEET_SIZE; sheetSize <= MAX_SHEET_SIZE; sheetSize *= 2) {
            Sheet sheet = tryBake(bakedEmPixels, widthCorrection, sheetSize);
            if (sheet != null) {
                return sheet;
            }
        }
        throw new IllegalStateException("No glyph sheet is large enough for " + resourcePath + " at " + emPixels + " px");
    }

    @Nullable
    private Sheet tryBake(float emPixels, float widthCorrection, int sheetSize) {
        ByteBuffer bitmap = MemoryUtil.memAlloc(sheetSize * sheetSize);
        STBTTPackedchar.Buffer[] packed = new STBTTPackedchar.Buffer[RANGES.length];
        try (MemoryStack stack = MemoryStack.stackPush()) {
            STBTTPackContext packContext = STBTTPackContext.malloc(stack);
            if (!STBTruetype.stbtt_PackBegin(packContext, bitmap, sheetSize, sheetSize, 0, 1, MemoryUtil.NULL)) {
                throw new IllegalStateException("stbtt_PackBegin failed");
            }
            STBTruetype.stbtt_PackSetOversampling(packContext, HORIZONTAL_OVERSAMPLE, 1);
            boolean fits = true;
            for (int rangeIndex = 0; rangeIndex < RANGES.length && fits; rangeIndex++) {
                packed[rangeIndex] = STBTTPackedchar.malloc(RANGES[rangeIndex][1]);
                // A negative size asks stb for an em-based pixel size instead of ascent-to-descent.
                fits = STBTruetype.stbtt_PackFontRange(packContext, fontBuffer, 0, -emPixels, RANGES[rangeIndex][0], packed[rangeIndex]);
            }
            STBTruetype.stbtt_PackEnd(packContext);
            return fits ? new Sheet(readGlyphs(packed, widthCorrection, sheetSize, stack), uploadCoverage(bitmap, sheetSize)) : null;
        }
        finally {
            for (STBTTPackedchar.Buffer range : packed) {
                if (range != null) {
                    range.free();
                }
            }
            MemoryUtil.memFree(bitmap);
        }
    }

    private Glyph[] readGlyphs(STBTTPackedchar.Buffer[] packed, float widthCorrection, int sheetSize, MemoryStack stack) {
        Glyph[] glyphs = new Glyph[GLYPH_TABLE_SIZE];
        FloatBuffer penX = stack.mallocFloat(1);
        FloatBuffer penY = stack.mallocFloat(1);
        STBTTAlignedQuad quad = STBTTAlignedQuad.malloc(stack);
        for (int rangeIndex = 0; rangeIndex < RANGES.length; rangeIndex++) {
            for (int offset = 0; offset < RANGES[rangeIndex][1]; offset++) {
                penX.put(0, 0f);
                penY.put(0, 0f);
                STBTruetype.stbtt_GetPackedQuad(packed[rangeIndex], sheetSize, sheetSize, offset, penX, penY, quad, false);
                glyphs[RANGES[rangeIndex][0] + offset] = new Glyph(quad.x0() * widthCorrection, quad.y0(), quad.x1() * widthCorrection, quad.y1(),
                        quad.s0(), quad.t0(), quad.s1(), quad.t1(), quad.x1() > quad.x0() && quad.y1() > quad.y0());
            }
        }
        return glyphs;
    }

    private TextureSetup uploadCoverage(ByteBuffer bitmap, int sheetSize) {
        int[] colors = new int[256];
        for (int coverage = 0; coverage < colors.length; coverage++) {
            colors[coverage] = ARGB.white((int) Math.round(Math.pow(coverage / 255.0, COVERAGE_GAMMA) * 255.0));
        }
        NativeImage image = new NativeImage(NativeImage.Format.RGBA, sheetSize, sheetSize, false);
        for (int pixelY = 0; pixelY < sheetSize; pixelY++) {
            for (int pixelX = 0; pixelX < sheetSize; pixelX++) {
                image.setPixel(pixelX, pixelY, colors[bitmap.get(pixelY * sheetSize + pixelX) & 0xFF]);
            }
        }
        return uploadAtlas(() -> BuildInfo.MOD_ID + "/glyph_atlas/" + resourcePath, image);
    }

    /**
     * The glyphs of one text size and the texture they are on.
     */
    private record Sheet(Glyph[] glyphs, TextureSetup textureSetup) {}

    /**
     * A glyph's quad in framebuffer pixels from the pen position, and its place on the sheet.
     */
    private record Glyph(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, boolean visible) {}
}
