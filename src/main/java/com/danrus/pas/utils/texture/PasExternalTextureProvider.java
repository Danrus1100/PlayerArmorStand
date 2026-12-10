package com.danrus.pas.utils.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import java.nio.file.Path;

/**
 * Provider for textures generated in memory. TextureManager releases and recreates
 * the texture on every resource reload, so the pixels are kept on the heap here.
 */
public class PasExternalTextureProvider implements TextureProvider<PasExternalTextureProvider.State, PasTextureResources> {
    private final int width;
    private final int height;
    private final int[] pixels;

    /** Copies the pixels. The caller keeps ownership of the image. */
    public PasExternalTextureProvider(NativeImage image) {
        this.width = image.getWidth();
        this.height = image.getHeight();
        this.pixels = image.getPixelsABGR();
    }

    @Override
    public State prepareState(ResourceManager resourceManager, Identifier identifier) {
        return new State();
    }

    @Override
    public State missingState() {
        return new State();
    }

    @Override
    public PasTextureResources createTexture(State state, Identifier identifier) {
        NativeImage image = new NativeImage(width, height, false);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setPixelABGR(x, y, pixels[x + y * width]);
            }
        }
        return PasTextureResources.from2dImage(identifier::toString, image);
    }

    @Override
    public void dumpContents(Identifier identifier, Path outputDirectory, PasTextureResources texture) {}

    @Override
    public void releaseTexture(PasTextureResources texture) {
        texture.close();
    }

    public record State() implements TextureProvider.IntermediaryResources {
        @Override
        public void close() {}
    }
}
