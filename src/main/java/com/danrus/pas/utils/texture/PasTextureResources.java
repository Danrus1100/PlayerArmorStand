package com.danrus.pas.utils.texture;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.TextureHandle;

import java.util.function.Supplier;

/**
 * Like net.minecraft.client.renderer.texture.TextureResources, but keeps (and owns) the CPU image.
 */
public record PasTextureResources(
        GpuTexture texture,
        GpuTextureView textureView,
        NativeImage image,
        GpuSampler sampler
) implements TextureHandle {
    public static PasTextureResources from2dImage(Supplier<String> label, NativeImage image) {
        GpuDevice device = RenderSystem.getDevice();
        GpuTexture texture = device.createTexture(label, 5, GpuFormat.RGBA8_UNORM, image.getWidth(), image.getHeight(), 1, 1);
        GpuTextureView textureView = device.createTextureView(texture);
        image.writeToGpuTexture(device.createCommandEncoder(), texture);
        return new PasTextureResources(texture, textureView, image, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST));
    }

    public void close() {
        this.textureView.close();
        this.texture.close();
        this.image.close();
    }
}
