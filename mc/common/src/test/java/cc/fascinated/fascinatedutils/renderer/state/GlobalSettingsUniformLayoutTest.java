package cc.fascinated.fascinatedutils.renderer.state;

import net.minecraft.client.renderer.GlobalSettingsUniform;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins the std140 layout of the {@code Globals} block in the mod's {@code globals.glsl}, which every target's
 * {@code GlobalSettingsUniform} writer fills field by field. The writers (the renderpearl mixin on 26.3 and 26.4.1, and
 * the hard-coded offset writers on 26.1.2, 26.2 and 1.21.11) must produce these offsets and this block size; a field
 * added to the shader without a writer update fails here.
 */
class GlobalSettingsUniformLayoutTest {
    private static final String GLOBALS_RESOURCE = "assets/minecraft/shaders/include/globals.glsl";
    private static final String BLOCK_START = "uniform Globals {";
    private static final String BLOCK_END = "};";
    private static final int STD140_VEC4_ALIGNMENT = 16;

    @Test
    void globalsBlockOffsetsMatchTheWriters() throws IOException {
        List<GlslField> fields = readGlobalsFields();

        assertEquals(List.of("CameraBlockPos", "GlintAlpha", "CameraOffset", "GameTime", "ScreenSize", "MenuBlurRadius", "UseRgss"),
                fields.stream().map(GlslField::name).toList());
        assertEquals(List.of(0, 12, 16, 28, 32, 40, 44), std140Offsets(fields));
    }

    /**
     * The shader block must fit the vanilla uniform buffer. The vanilla size is 48 on 26.3 and 26.4.1 but 56 on 26.1.2,
     * 26.2 and 1.21.11, so only the fit is asserted here; the shared writers fill the first 48 bytes on every target.
     */
    @Test
    void globalsBlockFitsInTheVanillaUniformBuffer() throws IOException {
        int blockSize = std140BlockSize(readGlobalsFields());

        assertEquals(48, blockSize);
        assertTrue(blockSize <= GlobalSettingsUniform.UBO_SIZE);
    }

    private static List<GlslField> readGlobalsFields() throws IOException {
        String source;
        try (InputStream stream = GlobalSettingsUniformLayoutTest.class.getClassLoader().getResourceAsStream(GLOBALS_RESOURCE)) {
            if (stream == null) {
                throw new IOException("Missing " + GLOBALS_RESOURCE + " on the test classpath");
            }
            source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        int blockStart = source.indexOf(BLOCK_START) + BLOCK_START.length();
        String body = source.substring(blockStart, source.indexOf(BLOCK_END, blockStart));
        List<GlslField> fields = new ArrayList<>();
        for (String declaration : body.split(";")) {
            String trimmed = declaration.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            String[] parts = trimmed.split("\\s+");
            fields.add(new GlslField(parts[0], parts[1]));
        }
        return fields;
    }

    private static List<Integer> std140Offsets(List<GlslField> fields) {
        List<Integer> offsets = new ArrayList<>();
        int cursor = 0;
        for (GlslField field : fields) {
            int alignment = std140Alignment(field.type());
            cursor = roundUp(cursor, alignment);
            offsets.add(cursor);
            cursor += std140Size(field.type());
        }
        return offsets;
    }

    private static int std140BlockSize(List<GlslField> fields) {
        List<Integer> offsets = std140Offsets(fields);
        GlslField last = fields.getLast();
        int end = offsets.getLast() + std140Size(last.type());
        return roundUp(end, STD140_VEC4_ALIGNMENT);
    }

    private static int std140Alignment(String type) {
        return switch (type) {
            case "float", "int" -> 4;
            case "vec2" -> 8;
            case "vec3", "ivec3", "vec4", "ivec4" -> STD140_VEC4_ALIGNMENT;
            default -> throw new IllegalArgumentException("Unsupported std140 type: " + type);
        };
    }

    private static int std140Size(String type) {
        return switch (type) {
            case "float", "int" -> 4;
            case "vec2" -> 8;
            case "vec3", "ivec3" -> 12;
            case "vec4", "ivec4" -> 16;
            default -> throw new IllegalArgumentException("Unsupported std140 type: " + type);
        };
    }

    private static int roundUp(int value, int alignment) {
        return (value + alignment - 1) / alignment * alignment;
    }

    /**
     * One declaration inside the {@code Globals} block.
     *
     * @param type the GLSL type name
     * @param name the field name
     */
    private record GlslField(String type, String name) {}
}
