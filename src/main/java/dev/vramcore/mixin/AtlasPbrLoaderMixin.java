package dev.vramcore.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.vramcore.HalfPbr;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pbr.loader.AtlasPBRLoader", remap = false)
public abstract class AtlasPbrLoaderMixin {
    @ModifyExpressionValue(method = "load", at = @At(value = "INVOKE",
            target = "Lnet/irisshaders/iris/mixin/texture/TextureAtlasAccessor;callGetWidth()I"))
    private int vramcore$width(int original, @Local(argsOnly = true) TextureAtlas atlas) {
        TextureAtlasInfoAccessor info = (TextureAtlasInfoAccessor) atlas;
        HalfPbr.begin(info.vramcore$width(), info.vramcore$height(), info.vramcore$mipLevel());
        return HalfPbr.size(original);
    }

    @ModifyExpressionValue(method = "load", at = @At(value = "INVOKE",
            target = "Lnet/irisshaders/iris/mixin/texture/TextureAtlasAccessor;callGetHeight()I"))
    private int vramcore$height(int original) {
        return HalfPbr.size(original);
    }

    @Inject(method = "load", at = @At("RETURN"))
    private void vramcore$end(CallbackInfo ci) {
        HalfPbr.active = false;
    }

    @ModifyExpressionValue(method = "createPBRSprite", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/texture/SpriteContents;width()I", remap = true))
    private int vramcore$spriteWidth(int original) {
        return HalfPbr.size(original);
    }

    @ModifyExpressionValue(method = "createPBRSprite", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/texture/SpriteContents;height()I", remap = true))
    private int vramcore$spriteHeight(int original) {
        return HalfPbr.size(original);
    }

    @ModifyExpressionValue(method = "createPBRSprite", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;getX()I", remap = true))
    private int vramcore$spriteX(int original, @Local(argsOnly = true) TextureAtlasSprite sprite) {
        return HalfPbr.position(original, ((SpritePaddingAccessor) sprite).vramcore$padding());
    }

    @ModifyExpressionValue(method = "createPBRSprite", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;getY()I", remap = true))
    private int vramcore$spriteY(int original, @Local(argsOnly = true) TextureAtlasSprite sprite) {
        return HalfPbr.position(original, ((SpritePaddingAccessor) sprite).vramcore$padding());
    }
}
