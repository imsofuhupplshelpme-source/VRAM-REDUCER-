package dev.vramcore.mixin;

import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TextureAtlas.class)
public interface TextureAtlasInfoAccessor {
    @Accessor("width")
    int vramcore$width();

    @Accessor("height")
    int vramcore$height();

    @Accessor("maxMipLevel")
    int vramcore$mipLevel();
}
