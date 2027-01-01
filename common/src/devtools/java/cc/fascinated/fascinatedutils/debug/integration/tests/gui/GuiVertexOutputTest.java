package cc.fascinated.fascinatedutils.debug.integration.tests.gui;

import cc.fascinated.fascinatedutils.debug.integration.run.version.IntegrationVersionCalls;
import cc.fascinated.fascinatedutils.gui.render.RectCornerRoundMask;
import cc.fascinated.fascinatedutils.renderer.pipeline.FascinatedUiPipelines;
import cc.fascinated.fascinatedutils.renderer.state.GlyphRunRenderState;
import cc.fascinated.fascinatedutils.renderer.state.shape.RoundedRectRenderState;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix3x2f;

import java.util.HexFormat;
import java.util.function.Consumer;
import java.util.function.Function;

public class GuiVertexOutputTest {
    public void verify() {
        roundedRectangle();
        roundedRing();
        texturedRoundedRectangle();
        glyphRun();
    }

    private static final int TOP_COLOR = 0xC91B63A7;
    private static final int BOTTOM_COLOR = 0x623C7DBE;
    private final Matrix3x2f pose = new Matrix3x2f().translate(3.25f, -2.5f).scale(1.25f, 1.5f);
    private final ScreenRectangle scissor = new ScreenRectangle(1, 2, 40, 25);

    private void roundedRectangle() {
        assertVertices("""
                0000b8400000004000007040000008c10000b0c01b63a7c944002c000f000000
                0000b8400000944100007040000008c10000b0403c7dbe6244002c000f000000
                0000d8410000944100007040000008410000b0403c7dbe6244002c000f000000
                0000d8410000004000007040000008410000b0c01b63a7c944002c000f000000
                """, IntegrationVersionCalls.INSTANCE::roundedBuffer, new RoundedRectRenderState(FascinatedUiPipelines.ROUNDED_RECT,
                TextureSetup.noTexture(), pose, 2, 3, 19, 14, TOP_COLOR, BOTTOM_COLOR, 3.75f,
                RectCornerRoundMask.ALL, 0f, scissor)::buildVertices);
    }

    private void roundedRing() {
        assertVertices("""
                0000b8400000004000007040000008c10000b0c01b63a7c944002c000f005800
                0000b8400000944100007040000008c10000b0401b63a7c944002c000f005800
                0000d8410000944100007040000008410000b0401b63a7c944002c000f005800
                0000d8410000004000007040000008410000b0c01b63a7c944002c000f005800
                """, IntegrationVersionCalls.INSTANCE::roundedBuffer, new RoundedRectRenderState(FascinatedUiPipelines.ROUNDED_RECT,
                TextureSetup.noTexture(), pose, 2, 3, 19, 14, TOP_COLOR, TOP_COLOR, 3.75f,
                RectCornerRoundMask.ALL, 1.375f, scissor)::buildVertices);
    }

    private void texturedRoundedRectangle() {
        assertVertices("""
                0000b8400000004000007040000008c10000b0c01b63a7c944002c0000080010
                0000b8400000944100007040000008c10000b0401b63a7c944002c0000080038
                0000d8410000944100007040000008410000b0401b63a7c944002c0000280038
                0000d8410000004000007040000008410000b0c01b63a7c944002c0000280010
                """, IntegrationVersionCalls.INSTANCE::roundedBuffer, new RoundedRectRenderState(FascinatedUiPipelines.ROUNDED_RECT_TEXTURED,
                TextureSetup.noTexture(), pose, 2, 3, 19, 14, TOP_COLOR, TOP_COLOR, 3.75f,
                RectCornerRoundMask.ALL, 0f, 0.125f, 0.25f, 0.625f, 0.875f, scissor)::buildVertices);
    }

    private void glyphRun() {
        float[] glyphs = {
                2f, 3f, 8f, 11f, 0.125f, 0.25f, 0.375f, 0.5f,
                9f, 4f, 16f, 14f, 0.625f, 0.75f, 0.875f, 1f
        };
        assertVertices("""
                0000b84000000040000000000000003e0000803e1b63a7c90000b84000006041
                000000000000003e0000003f1b63a7c90000544100006041000000000000c03e
                0000003f1b63a7c90000544100000040000000000000c03e0000803e1b63a7c9
                0000684100006040000000000000203f0000403f1b63a7c90000684100009441
                000000000000203f0000803f1b63a7c90000ba4100009441000000000000603f
                0000803f1b63a7c90000ba4100006040000000000000603f0000403f1b63a7c9
                """, IntegrationVersionCalls.INSTANCE::glyphBuffer, new GlyphRunRenderState(TextureSetup.noTexture(), pose, glyphs, 2, TOP_COLOR, scissor)::buildVertices);
    }

    // Captured with the 26.3 vertex writers at d3747452.
    private void assertVertices(String expected, Function<ByteBufferBuilder, BufferBuilder> createBuffer, Consumer<BufferBuilder> writeVertices) {
        try (ByteBufferBuilder storage = new ByteBufferBuilder(512)) {
            BufferBuilder buffer = createBuffer.apply(storage);
            writeVertices.accept(buffer);
            try (MeshData mesh = buffer.buildOrThrow()) {
                byte[] actual = new byte[mesh.vertexBuffer().remaining()];
                mesh.vertexBuffer().get(actual);
                if (!HexFormat.of().formatHex(actual).equalsIgnoreCase(expected.replace("\n", ""))) {
                    throw new AssertionError("Expected vertices " + expected + ", got " + HexFormat.of().formatHex(actual));
                }
            }
        }
    }
}
