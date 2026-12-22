package net.swilia.dailymenupanoramas.mixin;

//? if >=26.4 {
/*import net.minecraft.client.renderer.texture.CubemapTextureProvider;
import net.minecraft.resources.Identifier;
import net.swilia.dailymenupanoramas.client.PanoramaLogic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(CubemapTextureProvider.class)
public class ModernCubeMapRendererMixin {
    @Redirect(
        method = "prepareState(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/texture/TextureContents;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/resources/Identifier;withSuffix(Ljava/lang/String;)Lnet/minecraft/resources/Identifier;")
    )
    private Identifier dmp$chosenFace(Identifier base, String suffix) {
        Identifier chosen = PanoramaLogic.INSTANCE.getPanoramaId();
        String path = chosen.getPath();
        if (!path.endsWith("/panorama")) {
            path = path + "/panorama";
        }
        return Identifier.of(chosen.getNamespace(), path + suffix);
    }
}
*///?} else {
//? if <1.21.6 {
import org.spongepowered.asm.mixin.Mixin;

@Mixin(net.minecraft.client.gui.CubeMapRenderer.class)
public class ModernCubeMapRendererMixin {}
//?} else {
/*import net.minecraft.client.gui.CubeMapRenderer;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.util.Identifier;
import net.swilia.dailymenupanoramas.client.DailyCubemapTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CubeMapRenderer.class)
public class ModernCubeMapRendererMixin {
    @Inject(method = "registerTextures", at = @At("HEAD"), cancellable = true)
    private void dmp$usePanorama(TextureManager textureManager, CallbackInfo ci) {
        Identifier base = Identifier.of("minecraft", "textures/gui/title/background/panorama");
        textureManager.registerTexture(base, (AbstractTexture) new DailyCubemapTexture(base));
        ci.cancel();
    }
}*/
//?}
//?}