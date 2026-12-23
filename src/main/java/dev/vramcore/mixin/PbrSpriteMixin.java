package dev.vramcore.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.vramcore.HalfPbr;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pbr.loader.AtlasPBRLoader$PBRTextureAtlasSprite", remap = false)
public abstract class PbrSpriteMixin {
    @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/irisshaders/iris/mixin/texture/TextureAtlasSpriteAccessor;getPadding()I"))
    private static int vramcore$padding(int original) {
        return HalfPbr.padding(original);
    }
}
