package net.minecraft.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import net.minecraft.util.Identifier;
import net.minecraft.client.gl.RenderPipelines;

import java.util.Optional;

/**
 * Custom line layer that deliberately skips depth testing so radar outlines
 * remain visible behind opaque blocks.
 */
public final class NetherScoutSeeThroughLayer {
    private static final RenderLayer LAYER = create();

    private NetherScoutSeeThroughLayer() {}

    public static RenderLayer get() {
        return LAYER;
    }

    private static RenderLayer create() {
        RenderPipeline base = RenderPipelines.LINES;
        RenderPipeline.Snippet lines = new RenderPipeline.Snippet(
                Optional.of(base.getVertexShader()),
                Optional.of(base.getFragmentShader()),
                Optional.of(base.getShaderDefines()),
                Optional.of(base.getSamplers()),
                Optional.of(base.getUniforms()),
                base.getBlendFunction(),
                Optional.of(DepthTestFunction.NO_DEPTH_TEST),
                Optional.of(base.getPolygonMode()),
                Optional.of(base.isCull()),
                Optional.of(base.isWriteColor()),
                Optional.of(base.isWriteAlpha()),
                Optional.of(false),
                Optional.of(base.getColorLogic()),
                Optional.of(base.getVertexFormat()),
                Optional.of(base.getVertexFormatMode())
        );

        RenderPipeline pipeline = RenderPipeline.builder(lines)
                .withLocation(Identifier.of("netherscout", "pipeline/radar_lines_see_through"))
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withDepthWrite(false)
                .build();

        RenderSetup setup = RenderSetup.builder(pipeline)
                .translucent()
                .expectedBufferSize(256)
                .build();
        return RenderLayer.of("netherscout_radar_lines_see_through", setup);
    }
}
